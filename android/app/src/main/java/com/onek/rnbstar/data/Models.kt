package com.onek.rnbstar.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class RnBView {
    DISCOVER,
    ARTISTS,
    CATALOG,
    SAVED,
    DOWNLOADS,
    DETAIL
}

enum class TypeFilter(val label: String) {
    ALL("All"),
    SINGLE("Singles"),
    ALBUM("Albums")
}

enum class AudioFormat(
    val label: String,
    val ext: String,
    val mimeType: String,
    val title: String,
    val desc: String
) {
    FLAC(
        label = "FLAC",
        ext = "flac",
        mimeType = "audio/flac",
        title = "FLAC Lossless",
        desc = "24-bit / 48kHz studio master • Archival quality"
    ),
    WAV(
        label = "WAV",
        ext = "wav",
        mimeType = "audio/wav",
        title = "WAV Uncompressed",
        desc = "16-bit / 44.1kHz PCM • Ready for DJs & DAWs"
    ),
    MP3(
        label = "MP3",
        ext = "mp3",
        mimeType = "audio/mpeg",
        title = "MP3 320 kbps",
        desc = "Universal mobile playback • Compact file size"
    )
}

data class RnBArtist(
    val id: String,
    val name: String,
    val genre: String = "R&B",
    val location: String = "",
    val initials: String = "",
    val avatarKey: String = "",
    val avatarUrl: String = "",
    val createdAt: String = ""
)

data class TrackDownloads(
    val flac: String = "",
    val wav: String = "",
    val mp3: String = ""
) {
    fun urlFor(format: AudioFormat): String = when (format) {
        AudioFormat.FLAC -> flac
        AudioFormat.WAV -> wav
        AudioFormat.MP3 -> mp3
    }
}

data class RnBTrack(
    val id: String,
    val trackNumber: Int = 1,
    val title: String,
    val durationSec: Int = 0,
    val format: String = "FLAC",
    val audioUrl: String = "",
    val downloads: TrackDownloads = TrackDownloads(),
    val lyrics: String = ""
)

data class RnBRelease(
    val id: String,
    val artistId: String,
    val title: String,
    val type: String = "Single",
    val genre: String = "R&B",
    val year: Int = 2026,
    val coverKey: String = "",
    val coverUrl: String = "",
    val status: String = "published",
    val createdAt: String = "",
    val updatedAt: String = "",
    val downloads: TrackDownloads = TrackDownloads(),
    val tracks: List<RnBTrack> = emptyList()
)

data class FlatTrackItem(
    val key: String,
    val releaseId: String,
    val trackIndex: Int,
    val title: String,
    val artistId: String,
    val artistName: String,
    val type: String,
    val genre: String,
    val durationSec: Int,
    val formatLabel: String,
    val audioUrl: String,
    val coverUrl: String,
    val lyricsLines: List<String>,
    val downloads: TrackDownloads = TrackDownloads()
)

data class DownloadHistoryEntry(
    val id: String,
    val releaseId: String,
    val title: String,
    val artistName: String,
    val format: String,
    val downloadedAt: String,
    val downloadManagerId: Long = -1L,
    val audioUrl: String = ""
)

data class CatalogResponse(
    val artists: List<RnBArtist>,
    val releases: List<RnBRelease>
)

object RnBStarJsonCodec {
    private fun optCleanString(obj: JSONObject?, key: String): String {
        if (obj == null || obj.isNull(key)) return ""
        return obj.optString(key, "").trim()
    }

    private fun decodeDownloads(obj: JSONObject?): TrackDownloads {
        if (obj == null) return TrackDownloads()
        return TrackDownloads(
            flac = optCleanString(obj, "flac"),
            wav = optCleanString(obj, "wav"),
            mp3 = optCleanString(obj, "mp3")
        )
    }

    fun decodeCatalog(rawJson: String): CatalogResponse {
        val root = JSONObject(rawJson)
        val artistsArr = root.optJSONArray("artists") ?: JSONArray()
        val releasesArr = root.optJSONArray("releases") ?: JSONArray()

        val artists = buildList {
            for (i in 0 until artistsArr.length()) {
                val obj = artistsArr.optJSONObject(i) ?: continue
                val id = optCleanString(obj, "id")
                val name = optCleanString(obj, "name")
                if (id.isEmpty() || name.isEmpty()) continue
                add(
                    RnBArtist(
                        id = id,
                        name = name,
                        genre = optCleanString(obj, "genre").ifEmpty { "R&B" },
                        location = optCleanString(obj, "location"),
                        initials = optCleanString(obj, "initials").ifEmpty { RnBStarDomain.inferInitials(name) },
                        avatarKey = optCleanString(obj, "avatarKey"),
                        avatarUrl = optCleanString(obj, "avatarUrl"),
                        createdAt = optCleanString(obj, "createdAt")
                    )
                )
            }
        }

        val releases = buildList {
            for (i in 0 until releasesArr.length()) {
                val obj = releasesArr.optJSONObject(i) ?: continue
                val id = optCleanString(obj, "id")
                val title = optCleanString(obj, "title")
                if (id.isEmpty() || title.isEmpty()) continue

                val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
                val tracks = buildList {
                    for (j in 0 until tracksArr.length()) {
                        val tObj = tracksArr.optJSONObject(j) ?: continue
                        val trackId = optCleanString(tObj, "id").ifEmpty { "$id-t${j + 1}" }
                        val trackTitle = optCleanString(tObj, "title").ifEmpty { title }
                        add(
                            RnBTrack(
                                id = trackId,
                                trackNumber = tObj.optInt("trackNumber", j + 1),
                                title = trackTitle,
                                durationSec = max(0, tObj.optInt("duration", 0)),
                                format = optCleanString(tObj, "format"),
                                audioUrl = optCleanString(tObj, "audioUrl"),
                                downloads = decodeDownloads(tObj.optJSONObject("downloads")),
                                lyrics = if (tObj.isNull("lyrics")) "" else tObj.optString("lyrics", "")
                            )
                        )
                    }
                }

                add(
                    RnBRelease(
                        id = id,
                        artistId = optCleanString(obj, "artistId"),
                        title = title,
                        type = if (optCleanString(obj, "type").equals("Album", ignoreCase = true)) "Album" else "Single",
                        genre = optCleanString(obj, "genre").ifEmpty { "R&B" },
                        year = obj.optInt("year", 2026),
                        coverKey = optCleanString(obj, "coverKey"),
                        coverUrl = optCleanString(obj, "coverUrl"),
                        status = optCleanString(obj, "status").ifEmpty { "published" },
                        createdAt = optCleanString(obj, "createdAt"),
                        updatedAt = optCleanString(obj, "updatedAt"),
                        downloads = decodeDownloads(obj.optJSONObject("downloads")),
                        tracks = tracks
                    )
                )
            }
        }

        return CatalogResponse(artists = artists, releases = releases)
    }

    fun encodeDownloadHistory(entries: List<DownloadHistoryEntry>): String {
        val arr = JSONArray()
        entries.take(50).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("releaseId", entry.releaseId)
                    put("title", entry.title)
                    put("artistName", entry.artistName)
                    put("format", entry.format)
                    put("downloadedAt", entry.downloadedAt)
                    put("downloadManagerId", entry.downloadManagerId)
                    put("audioUrl", entry.audioUrl)
                }
            )
        }
        return arr.toString()
    }

    fun decodeDownloadHistory(rawJson: String): List<DownloadHistoryEntry> {
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = optCleanString(obj, "id")
                val releaseId = optCleanString(obj, "releaseId")
                if (id.isEmpty()) continue
                add(
                    DownloadHistoryEntry(
                        id = id,
                        releaseId = releaseId,
                        title = optCleanString(obj, "title").ifEmpty { "Release" },
                        artistName = optCleanString(obj, "artistName"),
                        format = optCleanString(obj, "format").ifEmpty { "FLAC" },
                        downloadedAt = optCleanString(obj, "downloadedAt"),
                        downloadManagerId = obj.optLong("downloadManagerId", -1L),
                        audioUrl = optCleanString(obj, "audioUrl")
                    )
                )
            }
        }
    }
}

object RnBStarDomain {
    private val LRC_PREFIX_REGEX = Regex("""^\s*(?:\[\d{1,2}:\d{2}(?:\.\d{1,3})?]\s*)+""")
    private val UNSAFE_FILENAME_REGEX = Regex("""[\\/:*?"<>|\r\n]+""")

    fun inferInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "??"
        if (parts.size == 1) return parts[0].take(2).uppercase()
        return "${parts[0].first()}${parts[1].first()}".uppercase()
    }

    fun extractCleanLyricsLines(release: RnBRelease?, track: RnBTrack? = null): List<String> {
        val raw = track?.lyrics?.takeIf { it.isNotBlank() }
            ?: release?.tracks?.firstOrNull { it.lyrics.isNotBlank() }?.lyrics
            ?: return emptyList()

        return raw.split(Regex("\\r?\\n"))
            .map { line -> line.replace(LRC_PREFIX_REGEX, "").trim() }
            .filter { it.isNotEmpty() }
    }

    fun inferTrackFormat(release: RnBRelease?, track: RnBTrack?): String {
        val direct = track?.format?.trim().orEmpty()
        if (direct.isNotEmpty()) return direct.uppercase()
        if (track?.downloads?.flac?.isNotBlank() == true || release?.downloads?.flac?.isNotBlank() == true) {
            return "FLAC"
        }
        if (track?.downloads?.wav?.isNotBlank() == true || release?.downloads?.wav?.isNotBlank() == true) {
            return "WAV"
        }
        if (track?.downloads?.mp3?.isNotBlank() == true || release?.downloads?.mp3?.isNotBlank() == true) {
            return "MP3"
        }
        val url = track?.audioUrl?.lowercase().orEmpty()
        return when {
            url.endsWith(".flac") -> "FLAC"
            url.endsWith(".wav") -> "WAV"
            url.endsWith(".mp3") -> "MP3"
            url.endsWith(".m4a") -> "M4A"
            else -> "FLAC"
        }
    }

    fun flattenTracks(artists: List<RnBArtist>, releases: List<RnBRelease>): List<FlatTrackItem> {
        val artistMap = artists.associateBy { it.id }
        return buildList {
            releases.forEach { rel ->
                val artistName = artistMap[rel.artistId]?.name ?: "Unknown Artist"
                rel.tracks.forEachIndexed { idx, track ->
                    add(
                        FlatTrackItem(
                            key = "${rel.id}::$idx",
                            releaseId = rel.id,
                            trackIndex = idx,
                            title = track.title.ifBlank { rel.title.ifBlank { "Untitled" } },
                            artistId = rel.artistId,
                            artistName = artistName,
                            type = rel.type,
                            genre = rel.genre,
                            durationSec = track.durationSec,
                            formatLabel = inferTrackFormat(rel, track),
                            audioUrl = track.audioUrl,
                            coverUrl = rel.coverUrl,
                            lyricsLines = extractCleanLyricsLines(rel, track),
                            downloads = track.downloads
                        )
                    )
                }
            }
        }
    }

    fun filterTracks(
        tracks: List<FlatTrackItem>,
        typeFilter: TypeFilter,
        artistId: String?,
        query: String
    ): List<FlatTrackItem> {
        val needle = query.trim().lowercase()
        val artistFilter = artistId?.takeIf { it.isNotBlank() }
        return tracks.filter { track ->
            val matchesType = when (typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.SINGLE -> track.type.equals("Single", ignoreCase = true)
                TypeFilter.ALBUM -> track.type.equals("Album", ignoreCase = true)
            }
            val matchesArtist = artistFilter == null || track.artistId == artistFilter
            val matchesQuery = needle.isEmpty() ||
                track.title.lowercase().contains(needle) ||
                track.artistName.lowercase().contains(needle) ||
                track.genre.lowercase().contains(needle)
            matchesType && matchesArtist && matchesQuery
        }
    }

    fun filterReleases(
        releases: List<RnBRelease>,
        artists: List<RnBArtist>,
        typeFilter: TypeFilter,
        query: String
    ): List<RnBRelease> {
        val artistMap = artists.associateBy { it.id }
        val needle = query.trim().lowercase()
        return releases.filter { rel ->
            val matchesType = when (typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.SINGLE -> rel.type.equals("Single", ignoreCase = true)
                TypeFilter.ALBUM -> rel.type.equals("Album", ignoreCase = true)
            }
            if (!matchesType) return@filter false
            if (needle.isEmpty()) return@filter true
            val artistName = artistMap[rel.artistId]?.name.orEmpty().lowercase()
            rel.title.lowercase().contains(needle) ||
                artistName.contains(needle) ||
                rel.genre.lowercase().contains(needle) ||
                rel.tracks.any { it.title.lowercase().contains(needle) }
        }
    }

    fun filterArtists(artists: List<RnBArtist>, query: String): List<RnBArtist> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return artists
        return artists.filter { artist ->
            artist.name.lowercase().contains(needle) ||
                artist.genre.lowercase().contains(needle) ||
                artist.location.lowercase().contains(needle)
        }
    }

    fun formatDurationSeconds(sec: Int): String {
        val safe = max(0, sec)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val rem = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, rem)
        } else {
            "%d:%02d".format(minutes, rem)
        }
    }

    fun formatDurationMs(ms: Long): String {
        return formatDurationSeconds((max(0L, ms) / 1000L).toInt())
    }

    fun buildWaveformHeights(seed: String, count: Int = 48): List<Float> {
        if (count <= 0) return emptyList()
        var hash = 2166136261L.toInt()
        for (ch in seed) {
            hash = hash xor ch.code
            hash *= 16777619
        }
        val denom = max(1, count - 1)
        return List(count) { i ->
            hash = hash xor (hash shl 13)
            hash = hash xor (hash ushr 17)
            hash = hash xor (hash shl 5)
            val norm = (abs(hash.toLong()) % 100L) / 100f
            val arch = sin((i.toDouble() / denom.toDouble()) * PI).toFloat()
            val pct = (22f + (norm * 0.65f + arch * 0.35f) * 74f).roundToInt()
            min(96, max(18, pct)) / 100f
        }
    }

    fun hasExactFormat(release: RnBRelease, track: RnBTrack?, format: AudioFormat): Boolean {
        val activeTrack = track ?: release.tracks.firstOrNull()
        return activeTrack?.downloads?.urlFor(format)?.isNotBlank() == true ||
            release.downloads.urlFor(format).isNotBlank()
    }

    fun resolveDownloadUrl(release: RnBRelease, track: RnBTrack?, format: AudioFormat): String {
        val activeTrack = track ?: release.tracks.firstOrNull()
        return activeTrack?.downloads?.urlFor(format)?.takeIf { it.isNotBlank() }
            ?: release.downloads.urlFor(format).takeIf { it.isNotBlank() }
            ?: activeTrack?.audioUrl?.takeIf { it.isNotBlank() }
            ?: release.tracks.firstOrNull()?.audioUrl?.takeIf { it.isNotBlank() }
            ?: ""
    }

    fun sanitizeFilename(artistName: String, title: String, ext: String): String {
        val baseRaw = if (artistName.isNotBlank()) "$artistName - $title" else title
        val cleaned = baseRaw
            .replace(UNSAFE_FILENAME_REGEX, "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
            .ifBlank { "rnbstar-track" }
        val safeExt = ext.trim().trimStart('.').lowercase().ifBlank { "mp3" }
        return "$cleaned.$safeExt"
    }
}
