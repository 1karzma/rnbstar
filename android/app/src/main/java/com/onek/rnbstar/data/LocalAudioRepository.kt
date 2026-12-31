package com.onek.rnbstar.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LocalAudioRepository {
    private val AUDIO_EXTENSIONS = setOf("flac", "mp3", "wav", "m4a", "ogg", "aac", "opus")

    fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun hasAudioPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            requiredAudioPermission()
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadLocalAudioTracks(context: Context): List<FlatTrackItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<FlatTrackItem>()
        val seenPaths = HashSet<String>()

        // 1. Device storage audio via MediaStore
        if (hasAudioPermission(context)) {
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.DATA
            )
            val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"
            runCatching {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Audio.Media.SIZE} > 0",
                    null,
                    sortOrder
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                    while (cursor.moveToNext()) {
                        val path = cursor.getString(dataCol)
                        if (!path.isNullOrBlank()) {
                            seenPaths.add(path)
                        }

                        val id = cursor.getLong(idCol)
                        val displayName = cursor.getString(nameCol).orEmpty()
                        val rawTitle = cursor.getString(titleCol).orEmpty()
                        val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }
                            .ifBlank { "Untitled Audio" }
                        val rawArtist = cursor.getString(artistCol).orEmpty()
                        val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") {
                            "Local Music"
                        } else {
                            rawArtist
                        }
                        val durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                        val mime = cursor.getString(mimeCol).orEmpty()
                        val format = displayName.substringAfterLast('.', "").uppercase()
                            .ifBlank { mime.substringAfter('/').uppercase() }
                            .ifBlank { "AUDIO" }
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        )

                        results.add(
                            FlatTrackItem(
                                key = "local_ms_$id",
                                releaseId = "",
                                trackIndex = 0,
                                title = title,
                                artistId = "",
                                artistName = artist,
                                type = "Local",
                                genre = "",
                                durationSec = (durationMs / 1000L).toInt(),
                                formatLabel = format,
                                audioUrl = contentUri.toString(),
                                coverUrl = "",
                                lyricsLines = emptyList(),
                                source = TrackSource.LOCAL
                            )
                        )
                    }
                }
            }
        }

        // 2. App-scoped external Downloads folder (covers API 26-28 DownloadManager files)
        val appDownloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        appDownloadsDir?.listFiles()
            ?.filter {
                it.isFile &&
                    it.length() > 0L &&
                    it.extension.lowercase() in AUDIO_EXTENSIONS &&
                    it.absolutePath !in seenPaths
            }
            ?.sortedByDescending { it.lastModified() }
            ?.forEach { file ->
                seenPaths.add(file.absolutePath)
                val meta = extractFileMetadata(file)
                results.add(
                    FlatTrackItem(
                        key = "local_file_${file.absolutePath}",
                        releaseId = "",
                        trackIndex = 0,
                        title = meta.title,
                        artistId = "",
                        artistName = meta.artist,
                        type = "Local",
                        genre = "",
                        durationSec = (meta.durationMs / 1000L).toInt(),
                        formatLabel = file.extension.uppercase().ifBlank { "AUDIO" },
                        audioUrl = Uri.fromFile(file).toString(),
                        coverUrl = "",
                        lyricsLines = emptyList(),
                        source = TrackSource.LOCAL
                    )
                )
            }

        results
    }

    private data class FileMeta(val title: String, val artist: String, val durationMs: Long)

    private fun extractFileMetadata(file: File): FileMeta {
        val fallbackTitle = file.nameWithoutExtension.ifBlank { file.name }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: fallbackTitle
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Local Music"
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            FileMeta(title, artist, dur)
        } catch (_: Exception) {
            FileMeta(fallbackTitle, "Local Music", 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }
}
