package com.onek.rnbstar.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin embedded lyrics tag reader supporting:
 * - FLAC (Vorbis Comment: LYRICS / UNSYNCEDLYRICS / SYNCEDLYRICS)
 * - MP3 (ID3v2.3 / ID3v2.4: USLT and TXXX:LYRICS)
 * - M4A / MP4 (©lyr atom)
 * - OGG / Opus (Vorbis / OpusTags comments)
 *
 * Works seamlessly with both `file://` and Android `content://` MediaStore URIs.
 */
object AudioLyricsExtractor {

    private const val MAX_SCAN_BYTES = 4 * 1024 * 1024 // 4 MB cap for header/tag scanning

    suspend fun extractLyrics(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val embedded = runCatching {
            openStream(context, uri)?.use { raw ->
                extractFromStream(raw)
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }

        if (embedded != null) return@withContext embedded

        // Optional fallback: sidecar .lrc file for file:// downloads
        if (uri.scheme == "file") {
            val path = uri.path ?: return@withContext null
            val audioFile = File(path)
            val lrcFile = File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.lrc")
            if (lrcFile.isFile && lrcFile.length() in 1..512_000) {
                return@withContext runCatching { cleanLyricsText(lrcFile.readText(StandardCharsets.UTF_8)) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
            }
        }
        null
    }

    private fun openStream(context: Context, uri: Uri): InputStream? {
        return if (uri.scheme == "file" && uri.path != null) {
            File(uri.path!!).takeIf { it.isFile }?.inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }

    internal fun extractFromBytes(bytes: ByteArray): String? {
        return extractFromStream(ByteArrayInputStream(bytes))
    }

    internal fun extractFromStream(input: InputStream): String? {
        val bis = BufferedInputStream(input, 32 * 1024)
        bis.mark(64)
        val magic = ByteArray(12)
        val read = readFullyOrPartial(bis, magic)
        if (read < 4) return null
        bis.reset()

        val raw = when {
            magic[0] == 'f'.code.toByte() && magic[1] == 'L'.code.toByte() &&
                magic[2] == 'a'.code.toByte() && magic[3] == 'C'.code.toByte() -> {
                parseFlacLyrics(bis)
            }
            magic[0] == 'I'.code.toByte() && magic[1] == 'D'.code.toByte() &&
                magic[2] == '3'.code.toByte() -> {
                parseId3v2Lyrics(bis)
            }
            read >= 8 && magic[4] == 'f'.code.toByte() && magic[5] == 't'.code.toByte() &&
                magic[6] == 'y'.code.toByte() && magic[7] == 'p'.code.toByte() -> {
                parseMp4Lyrics(bis)
            }
            magic[0] == 'O'.code.toByte() && magic[1] == 'g'.code.toByte() &&
                magic[2] == 'g'.code.toByte() && magic[3] == 'S'.code.toByte() -> {
                parseOggLyrics(bis)
            }
            else -> null
        }

        return raw?.let { cleanLyricsText(it) }?.takeIf { it.isNotBlank() }
    }

    internal fun cleanLyricsText(raw: String): String {
        return raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
    }

    // ==================== FLAC (Vorbis Comment block type 4) ====================

    private fun parseFlacLyrics(input: InputStream): String? {
        val dis = DataInputStream(input)
        val sig = ByteArray(4)
        dis.readFully(sig)
        var scanned = 4

        while (scanned < MAX_SCAN_BYTES) {
            val header = dis.read()
            if (header == -1) break
            val isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val b1 = dis.read()
            val b2 = dis.read()
            val b3 = dis.read()
            if (b1 == -1 || b2 == -1 || b3 == -1) break
            val blockLen = (b1 shl 16) or (b2 shl 8) or b3
            scanned += 4

            if (blockType == 4 && blockLen in 8..MAX_SCAN_BYTES) {
                val payload = ByteArray(blockLen)
                dis.readFully(payload)
                val lyrics = parseVorbisComments(payload, 0)
                if (!lyrics.isNullOrBlank()) return lyrics
                scanned += blockLen
            } else {
                skipExact(dis, blockLen.toLong())
                scanned += blockLen
            }
            if (isLast) break
        }
        return null
    }

    private fun parseVorbisComments(data: ByteArray, startOffset: Int): String? {
        if (startOffset + 8 > data.size) return null
        val buf = ByteBuffer.wrap(data, startOffset, data.size - startOffset).order(ByteOrder.LITTLE_ENDIAN)
        val vendorLen = buf.int
        if (vendorLen < 0 || vendorLen > buf.remaining()) return null
        buf.position(buf.position() + vendorLen)
        if (buf.remaining() < 4) return null
        val count = buf.int
        if (count < 0 || count > 10_000) return null

        var fallback: String? = null
        repeat(count) {
            if (buf.remaining() < 4) return fallback
            val len = buf.int
            if (len < 0 || len > buf.remaining()) return fallback
            val entryBytes = ByteArray(len)
            buf.get(entryBytes)
            val entry = String(entryBytes, StandardCharsets.UTF_8)
            val eqIdx = entry.indexOf('=')
            if (eqIdx > 0) {
                val key = entry.substring(0, eqIdx).trim().uppercase()
                val value = entry.substring(eqIdx + 1)
                if (key == "LYRICS" && value.isNotBlank()) return value
                if ((key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS" || key == "LYRIC") && value.isNotBlank()) {
                    fallback = value
                }
            }
        }
        return fallback
    }

    // ==================== MP3 (ID3v2.3 / ID3v2.4 USLT & TXXX) ====================

    private fun parseId3v2Lyrics(input: InputStream): String? {
        val dis = DataInputStream(input)
        val header = ByteArray(10)
        if (readFullyOrPartial(dis, header) < 10) return null
        val majorVersion = header[3].toInt() and 0xFF
        val flags = header[5].toInt() and 0xFF
        val tagSize = syncSafeToInt(header[6], header[7], header[8], header[9])
        if (tagSize <= 0 || tagSize > MAX_SCAN_BYTES) return null

        val tagBytes = ByteArray(tagSize)
        val actual = readFullyOrPartial(dis, tagBytes)
        if (actual <= 0) return null

        var pos = 0
        // Skip extended header if present
        if ((flags and 0x40) != 0 && pos + 4 <= actual) {
            val extSize = if (majorVersion >= 4) {
                syncSafeToInt(tagBytes[pos], tagBytes[pos + 1], tagBytes[pos + 2], tagBytes[pos + 3])
            } else {
                bigEndianInt(tagBytes, pos) + 4
            }
            pos += extSize.coerceAtLeast(4)
        }

        val frameHeaderSize = if (majorVersion == 2) 6 else 10
        var fallback: String? = null

        while (pos + frameHeaderSize <= actual) {
            if (tagBytes[pos] == 0.toByte()) break

            val frameId: String
            val frameSize: Int
            if (majorVersion == 2) {
                frameId = String(tagBytes, pos, 3, StandardCharsets.ISO_8859_1)
                frameSize = ((tagBytes[pos + 3].toInt() and 0xFF) shl 16) or
                    ((tagBytes[pos + 4].toInt() and 0xFF) shl 8) or
                    (tagBytes[pos + 5].toInt() and 0xFF)
            } else {
                frameId = String(tagBytes, pos, 4, StandardCharsets.ISO_8859_1)
                frameSize = if (majorVersion >= 4) {
                    syncSafeToInt(tagBytes[pos + 4], tagBytes[pos + 5], tagBytes[pos + 6], tagBytes[pos + 7])
                } else {
                    bigEndianInt(tagBytes, pos + 4)
                }
            }

            pos += frameHeaderSize
            if (frameSize <= 0 || pos + frameSize > actual) break

            if (frameId == "USLT" || frameId == "ULT") {
                val parsed = decodeUsltFrame(tagBytes, pos, frameSize)
                if (!parsed.isNullOrBlank()) return parsed
            } else if (frameId == "TXXX") {
                val parsed = decodeTxxxLyricsFrame(tagBytes, pos, frameSize)
                if (!parsed.isNullOrBlank()) fallback = parsed
            }

            pos += frameSize
        }

        return fallback
    }

    private fun decodeUsltFrame(data: ByteArray, offset: Int, length: Int): String? {
        if (length < 5) return null
        val encoding = data[offset].toInt() and 0xFF
        // Bytes offset+1..offset+3 are 3-byte ISO-639-2 language code
        val descStart = offset + 4
        val end = offset + length
        val isTwoByteNull = encoding == 1 || encoding == 2
        val textStart = skipNullTerminated(data, descStart, end, isTwoByteNull)
        if (textStart >= end) return null
        return decodeId3Text(data, textStart, end - textStart, encoding)
    }

    private fun decodeTxxxLyricsFrame(data: ByteArray, offset: Int, length: Int): String? {
        if (length < 3) return null
        val encoding = data[offset].toInt() and 0xFF
        val descStart = offset + 1
        val end = offset + length
        val isTwoByteNull = encoding == 1 || encoding == 2
        val valueStart = skipNullTerminated(data, descStart, end, isTwoByteNull)
        val descLen = (valueStart - descStart - if (isTwoByteNull) 2 else 1).coerceAtLeast(0)
        val desc = decodeId3Text(data, descStart, descLen, encoding).trim().uppercase()
        if (desc == "LYRICS" || desc == "UNSYNCEDLYRICS" || desc == "SYNCEDLYRICS") {
            if (valueStart < end) {
                return decodeId3Text(data, valueStart, end - valueStart, encoding)
            }
        }
        return null
    }

    private fun skipNullTerminated(data: ByteArray, start: Int, end: Int, twoByte: Boolean): Int {
        var i = start
        if (twoByte) {
            while (i + 1 < end) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) {
                    return i + 2
                }
                i += 2
            }
            return end
        } else {
            while (i < end) {
                if (data[i] == 0.toByte()) {
                    return i + 1
                }
                i++
            }
            return end
        }
    }

    private fun decodeId3Text(data: ByteArray, offset: Int, length: Int, encoding: Int): String {
        if (length <= 0) return ""
        val charset: Charset = when (encoding) {
            0 -> StandardCharsets.ISO_8859_1
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            else -> StandardCharsets.UTF_8
        }
        return String(data, offset, length, charset).trimEnd('\u0000')
    }

    // ==================== MP4 / M4A (©lyr atom) ====================

    private fun parseMp4Lyrics(input: InputStream): String? {
        val bytes = readUpTo(input, MAX_SCAN_BYTES)
        return scanMp4Atoms(bytes, 0, bytes.size)
    }

    private fun scanMp4Atoms(data: ByteArray, start: Int, end: Int): String? {
        var pos = start
        while (pos + 8 <= end) {
            val rawSize = bigEndianInt(data, pos).toLong() and 0xFFFFFFFFL
            val type = String(data, pos + 4, 4, StandardCharsets.ISO_8859_1)
            var headerSize = 8
            val atomSize = when (rawSize) {
                0L -> (end - pos).toLong()
                1L -> {
                    if (pos + 16 > end) return null
                    headerSize = 16
                    ByteBuffer.wrap(data, pos + 8, 8).order(ByteOrder.BIG_ENDIAN).long
                }
                else -> rawSize
            }
            if (atomSize < headerSize || pos + atomSize > end) break
            val contentStart = pos + headerSize
            val atomEnd = (pos + atomSize).toInt()

            when (type) {
                "moov", "udta", "ilst" -> {
                    val found = scanMp4Atoms(data, contentStart, atomEnd)
                    if (!found.isNullOrBlank()) return found
                }
                "meta" -> {
                    // FullBox: 4 bytes version+flags before child atoms
                    if (contentStart + 4 < atomEnd) {
                        val found = scanMp4Atoms(data, contentStart + 4, atomEnd)
                        if (!found.isNullOrBlank()) return found
                    }
                }
                "\u00A9lyr" -> {
                    val found = extractMp4DataAtom(data, contentStart, atomEnd)
                    if (!found.isNullOrBlank()) return found
                }
            }
            pos = atomEnd
        }
        return null
    }

    private fun extractMp4DataAtom(data: ByteArray, start: Int, end: Int): String? {
        var pos = start
        while (pos + 16 <= end) {
            val size = bigEndianInt(data, pos)
            val type = String(data, pos + 4, 4, StandardCharsets.ISO_8859_1)
            if (size < 16 || pos + size > end) break
            if (type == "data") {
                val textStart = pos + 16
                val textLen = size - 16
                if (textLen > 0) {
                    return String(data, textStart, textLen, StandardCharsets.UTF_8)
                }
            }
            pos += size
        }
        return null
    }

    // ==================== OGG / Opus (Vorbis / OpusTags comments) ====================

    private fun parseOggLyrics(input: InputStream): String? {
        val bytes = readUpTo(input, 512 * 1024)
        // Search for "OpusTags" or "\x03vorbis"
        val opusMarker = "OpusTags".toByteArray(StandardCharsets.ISO_8859_1)
        val opusIdx = indexOfBytes(bytes, opusMarker)
        if (opusIdx >= 0) {
            val lyrics = parseVorbisComments(bytes, opusIdx + opusMarker.size)
            if (!lyrics.isNullOrBlank()) return lyrics
        }
        val vorbisMarker = byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())
        val vorbisIdx = indexOfBytes(bytes, vorbisMarker)
        if (vorbisIdx >= 0) {
            val lyrics = parseVorbisComments(bytes, vorbisIdx + vorbisMarker.size)
            if (!lyrics.isNullOrBlank()) return lyrics
        }
        return null
    }

    // ==================== Binary helpers ====================

    private fun syncSafeToInt(b0: Byte, b1: Byte, b2: Byte, b3: Byte): Int {
        return ((b0.toInt() and 0x7F) shl 21) or
            ((b1.toInt() and 0x7F) shl 14) or
            ((b2.toInt() and 0x7F) shl 7) or
            (b3.toInt() and 0x7F)
    }

    private fun bigEndianInt(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)
    }

    private fun readFullyOrPartial(input: InputStream, dest: ByteArray): Int {
        var total = 0
        while (total < dest.size) {
            val n = input.read(dest, total, dest.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun readUpTo(input: InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var remaining = maxBytes
        while (remaining > 0) {
            val n = input.read(buf, 0, minOf(buf.size, remaining))
            if (n <= 0) break
            out.write(buf, 0, n)
            remaining -= n
        }
        return out.toByteArray()
    }

    private fun skipExact(input: InputStream, count: Long) {
        var remaining = count
        val scratch = ByteArray(8 * 1024)
        while (remaining > 0) {
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                val r = input.read(scratch, 0, minOf(scratch.size.toLong(), remaining).toInt())
                if (r <= 0) break
                remaining -= r
            }
        }
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
