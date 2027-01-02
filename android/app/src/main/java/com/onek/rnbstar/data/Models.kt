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
    PLAYLISTS,
    DOWNLOADS,
    CONTACT,
    DETAIL
}

enum class TrackSource {
    ONLINE,
    LOCAL
}

enum class MusicSourceFilter(val label: String) {
    ALL("All"),
    RNBSTAR("RnBStar"),
    LOCAL("Local")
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
        desc = "Studio master lossless audio"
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
    val flac: String = ""
) {
    fun urlFor(format: AudioFormat = AudioFormat.FLAC): String = when (format) {
        AudioFormat.FLAC -> flac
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
    val downloads: TrackDownloads = TrackDownloads(),
    val source: TrackSource = TrackSource.ONLINE
) {
    val isLocal: Boolean get() = source == TrackSource.LOCAL
}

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

data class RnBPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val sortOrder: Int = 0,
    val releaseIds: List<String> = emptyList()
)

data class RnBPoll(
    val id: String,
    val question: String,
    val subtitle: String = "Tap once to vote — check back when voting closes to see the winner",
    val optionA: String,
    val optionB: String,
    val votesA: Int = 0,
    val votesB: Int = 0,
    val totalVotes: Int = 0,
    val status: String = "open",
    val winnerOption: String = "",
    val winnerReleaseId: String = "",
    val endsAt: String = "",
    val userVote: String? = null
)

data class LyricShareRequest(
    val title: String,
    val artist: String,
    val allLines: List<String>,
    val preselectedIndices: List<Int> = emptyList()
)

data class RnBHomeCard(
    val id: String,
    val cardType: String = "note",
    val badge: String = "",
    val title: String,
    val body: String = "",
    val linkUrl: String = "",
    val linkLabel: String = "",
    val status: String = "published",
    val pinned: Boolean = false,
    val sortOrder: Int = 0,
    val expiresAt: String = ""
)

data class CatalogResponse(
    val artists: List<RnBArtist>,
    val releases: List<RnBRelease>,
    val playlists: List<RnBPlaylist> = emptyList(),
    val poll: RnBPoll? = null,
    val homeCards: List<RnBHomeCard> = emptyList()
)

object RnBStarJsonCodec {
    private fun optCleanString(obj: JSONObject?, key: String): String {
        if (obj == null || obj.isNull(key)) return ""
        return obj.optString(key, "").trim()
    }

    private fun decodeDownloads(obj: JSONObject?): TrackDownloads {
        if (obj == null) return TrackDownloads()
        return TrackDownloads(
            flac = optCleanString(obj, "flac")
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

        val playlistsArr = root.optJSONArray("playlists") ?: JSONArray()
        val playlists = buildList {
            for (i in 0 until playlistsArr.length()) {
                val pObj = playlistsArr.optJSONObject(i) ?: continue
                val id = optCleanString(pObj, "id")
                val name = optCleanString(pObj, "name")
                if (id.isEmpty() || name.isEmpty()) continue
                val relIdsArr = pObj.optJSONArray("releaseIds") ?: JSONArray()
                val relIds = buildList {
                    for (j in 0 until relIdsArr.length()) {
                        val relId = relIdsArr.optString(j, "").trim()
                        if (relId.isNotEmpty()) add(relId)
                    }
                }
                add(
                    RnBPlaylist(
                        id = id,
                        name = name,
                        description = optCleanString(pObj, "description"),
                        sortOrder = pObj.optInt("sortOrder", i),
                        releaseIds = relIds
                    )
                )
            }
        }

        val poll = root.optJSONObject("poll")?.let { decodePoll(it) }

        val homeCardsArr = root.optJSONArray("homeCards") ?: JSONArray()
        val homeCards = buildList {
            for (i in 0 until homeCardsArr.length()) {
                val cObj = homeCardsArr.optJSONObject(i) ?: continue
                val id = optCleanString(cObj, "id")
                val title = optCleanString(cObj, "title")
                if (id.isEmpty() || title.isEmpty()) continue
                add(
                    RnBHomeCard(
                        id = id,
                        cardType = optCleanString(cObj, "cardType").lowercase().ifEmpty { "note" },
                        badge = optCleanString(cObj, "badge"),
                        title = title,
                        body = optCleanString(cObj, "body"),
                        linkUrl = optCleanString(cObj, "linkUrl"),
                        linkLabel = optCleanString(cObj, "linkLabel"),
                        status = optCleanString(cObj, "status").ifEmpty { "published" },
                        pinned = cObj.optBoolean("pinned", false),
                        sortOrder = cObj.optInt("sortOrder", i),
                        expiresAt = optCleanString(cObj, "expiresAt")
                    )
                )
            }
        }

        return CatalogResponse(
            artists = artists,
            releases = releases,
            playlists = playlists,
            poll = poll,
            homeCards = homeCards
        )
    }

    fun decodePoll(obj: JSONObject): RnBPoll? {
        val id = optCleanString(obj, "id")
        val question = optCleanString(obj, "question")
        val optionA = optCleanString(obj, "optionA")
        val optionB = optCleanString(obj, "optionB")
        if (id.isEmpty() || question.isEmpty() || optionA.isEmpty() || optionB.isEmpty()) return null
        val rawVote = optCleanString(obj, "userVote").uppercase()
        val userVote = if (rawVote == "A" || rawVote == "B") rawVote else null
        return RnBPoll(
            id = id,
            question = question,
            subtitle = optCleanString(obj, "subtitle")
                .ifEmpty { "Tap once to vote — check back when voting closes to see the winner" },
            optionA = optionA,
            optionB = optionB,
            votesA = max(0, obj.optInt("votesA", 0)),
            votesB = max(0, obj.optInt("votesB", 0)),
            totalVotes = max(0, obj.optInt("totalVotes", 0)),
            status = optCleanString(obj, "status").ifEmpty { "open" },
            winnerOption = optCleanString(obj, "winnerOption").uppercase(),
            winnerReleaseId = optCleanString(obj, "winnerReleaseId"),
            endsAt = optCleanString(obj, "endsAt"),
            userVote = userVote
        )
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

    fun stripLrcTimestamps(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(Regex("\\r?\\n"))
            .map { line -> line.replace(LRC_PREFIX_REGEX, "").trim() }
            .filter { it.isNotEmpty() }
    }

    fun extractCleanLyricsLines(release: RnBRelease?, track: RnBTrack? = null): List<String> {
        val raw = track?.lyrics?.takeIf { it.isNotBlank() }
            ?: release?.tracks?.firstOrNull { it.lyrics.isNotBlank() }?.lyrics
            ?: return emptyList()

        return stripLrcTimestamps(raw)
    }

    fun inferTrackFormat(release: RnBRelease?, track: RnBTrack?): String = "FLAC"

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
        sourceFilter: MusicSourceFilter,
        query: String
    ): List<FlatTrackItem> {
        val needle = query.trim().lowercase()
        return tracks.filter { track ->
            val matchesSource = when (sourceFilter) {
                MusicSourceFilter.ALL -> true
                MusicSourceFilter.RNBSTAR -> track.source == TrackSource.ONLINE
                MusicSourceFilter.LOCAL -> track.source == TrackSource.LOCAL
            }
            val matchesQuery = needle.isEmpty() ||
                track.title.lowercase().contains(needle) ||
                track.artistName.lowercase().contains(needle) ||
                track.genre.lowercase().contains(needle)
            matchesSource && matchesQuery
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

    fun hasExactFormat(
        release: RnBRelease,
        track: RnBTrack?,
        format: AudioFormat = AudioFormat.FLAC
    ): Boolean {
        val activeTrack = track ?: release.tracks.firstOrNull()
        return activeTrack?.downloads?.urlFor(format)?.isNotBlank() == true ||
            release.downloads.urlFor(format).isNotBlank()
    }

    fun resolveDownloadUrl(
        release: RnBRelease,
        track: RnBTrack?,
        format: AudioFormat = AudioFormat.FLAC
    ): String {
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

    fun normalizeHandle(raw: String): String {
        val stripped = raw.replace(Regex("\\s+"), "")
        if (stripped.isEmpty() || stripped == "@") return ""
        val withAt = if (stripped.startsWith("@")) stripped else "@$stripped"
        return withAt.take(21)
    }

    fun validateContactMessage(sender: String?, message: String): String? {
        if (sender.isNullOrBlank()) {
            return "Please sign in to send a message."
        }
        if (message.trim().length < 3) {
            return "Message must be at least 3 characters."
        }
        return null
    }

    fun formatPollTimeRemaining(
        endsAtIso: String,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        val raw = endsAtIso.trim()
        if (raw.isEmpty()) return null
        val endMs = runCatching { java.time.Instant.parse(raw).toEpochMilli() }.getOrNull() ?: return null
        val diffMs = endMs - nowMs
        if (diffMs <= 0L) return "Ended"
        val hourMs = 3_600_000L
        val dayMs = 24L * hourMs
        return when {
            diffMs >= dayMs -> {
                val days = diffMs / dayMs
                val hours = (diffMs % dayMs) / hourMs
                if (hours > 0L) "${days}d ${hours}h left" else "${days}d left"
            }
            diffMs >= hourMs -> {
                val hours = diffMs / hourMs
                val mins = (diffMs % hourMs) / 60_000L
                if (mins > 0L) "${hours}h ${mins}m left" else "${hours}h left"
            }
            else -> {
                val mins = max(1L, (diffMs + 59_999L) / 60_000L)
                "${mins}m left"
            }
        }
    }

    fun extractYouTubeVideoId(url: String): String? {
        val raw = url.trim()
        if (raw.isEmpty()) return null
        val patterns = listOf(
            Regex("""(?:https?://)?(?:www\.|m\.)?youtube\.com/watch\?[^#\s]*v=([A-Za-z0-9_-]{11})"""),
            Regex("""(?:https?://)?youtu\.be/([A-Za-z0-9_-]{11})"""),
            Regex("""(?:https?://)?(?:www\.|m\.)?youtube\.com/shorts/([A-Za-z0-9_-]{11})"""),
            Regex("""(?:https?://)?(?:www\.|m\.)?youtube\.com/embed/([A-Za-z0-9_-]{11})""")
        )
        for (p in patterns) {
            val match = p.find(raw)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    fun resolvePlaylistTracks(
        playlist: RnBPlaylist,
        artists: List<RnBArtist>,
        releases: List<RnBRelease>
    ): List<FlatTrackItem> {
        val online = flattenTracks(artists, releases)
        val byRelease = online.groupBy { it.releaseId }
        return buildList {
            playlist.releaseIds.forEach { relId ->
                byRelease[relId]?.let { addAll(it) }
            }
        }
    }
}
