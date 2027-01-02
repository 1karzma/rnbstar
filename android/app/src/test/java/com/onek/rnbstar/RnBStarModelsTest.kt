package com.onek.rnbstar

import com.onek.rnbstar.data.AudioFormat
import com.onek.rnbstar.data.FlatTrackItem
import com.onek.rnbstar.data.MusicSourceFilter
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBStarJsonCodec
import com.onek.rnbstar.data.RnBView
import com.onek.rnbstar.data.TrackSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RnBStarModelsTest {

    private val sampleCatalogJson = """
        {
          "artists": [
            {
              "id": "1karzma-1",
              "name": "1KARZMA",
              "genre": "R&B",
              "location": "Dar es Salaam",
              "initials": "1K",
              "avatarKey": "",
              "avatarUrl": "",
              "createdAt": "2026-12-29 16:21:13"
            },
            {
              "id": "kaidon-2",
              "name": "Kai Don",
              "genre": "Neo-Soul",
              "location": "",
              "initials": "",
              "avatarKey": "",
              "avatarUrl": "",
              "createdAt": "2026-12-29 16:21:27"
            }
          ],
          "releases": [
            {
              "id": "rel-single-1",
              "artistId": "1karzma-1",
              "title": "Midnight Velvet",
              "type": "Single",
              "genre": "R&B",
              "year": 2026,
              "coverKey": "",
              "coverUrl": "",
              "status": "published",
              "downloads": {
                "flac": "https://example.com/mv.flac?download=1"
              },
              "tracks": [
                {
                  "id": "t1",
                  "trackNumber": 1,
                  "title": "Midnight Velvet",
                  "duration": 215,
                  "format": "FLAC",
                  "audioUrl": "https://example.com/mv.flac",
                  "downloads": {
                    "flac": "https://example.com/mv.flac?download=1"
                  },
                  "lyrics": "[00:12.50] Late night driving\n[00:16.00] City lights fading\n\n[01:02.00][01:05.00] Hold me close"
                }
              ]
            },
            {
              "id": "rel-album-1",
              "artistId": "kaidon-2",
              "title": "Blue Horizon",
              "type": "Album",
              "genre": "Neo-Soul",
              "year": 2026,
              "coverUrl": "",
              "status": "published",
              "downloads": {},
              "tracks": [
                {
                  "id": "a1",
                  "trackNumber": 1,
                  "title": "Intro Rain",
                  "duration": 95,
                  "format": "FLAC",
                  "audioUrl": "https://example.com/intro.flac",
                  "downloads": {},
                  "lyrics": ""
                },
                {
                  "id": "a2",
                  "trackNumber": 2,
                  "title": "Slow Glow",
                  "duration": 185,
                  "format": "FLAC",
                  "audioUrl": "https://example.com/glow.flac",
                  "downloads": {},
                  "lyrics": "Golden skies tonight"
                }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun decodesCatalogAndStripsLrcTimestamps() {
        val catalog = RnBStarJsonCodec.decodeCatalog(sampleCatalogJson)
        assertEquals(2, catalog.artists.size)
        assertEquals("KD", catalog.artists[1].initials)
        assertEquals(2, catalog.releases.size)

        val single = catalog.releases[0]
        val lines = RnBStarDomain.extractCleanLyricsLines(single, single.tracks[0])
        assertEquals(
            listOf("Late night driving", "City lights fading", "Hold me close"),
            lines
        )
        assertEquals(
            listOf("Line one", "Line two"),
            RnBStarDomain.stripLrcTimestamps("[00:01.00] Line one\n\n[00:05.25] Line two")
        )
    }

    @Test
    fun filtersOnlineAndLocalTracksBySourceAndQuery() {
        val catalog = RnBStarJsonCodec.decodeCatalog(sampleCatalogJson)
        val online = RnBStarDomain.flattenTracks(catalog.artists, catalog.releases)
        val local = listOf(
            FlatTrackItem(
                key = "local_ms_1",
                releaseId = "",
                trackIndex = 0,
                title = "Phone Demo",
                artistId = "",
                artistName = "Local Music",
                type = "Local",
                genre = "",
                durationSec = 140,
                formatLabel = "FLAC",
                audioUrl = "content://media/external/audio/media/1",
                coverUrl = "",
                lyricsLines = emptyList(),
                source = TrackSource.LOCAL
            )
        )
        val combined = online + local
        assertEquals(4, combined.size)
        assertTrue(combined.all { it.formatLabel == "FLAC" })

        assertEquals(4, RnBStarDomain.filterTracks(combined, MusicSourceFilter.ALL, "").size)
        assertEquals(3, RnBStarDomain.filterTracks(combined, MusicSourceFilter.RNBSTAR, "").size)
        val onlyLocal = RnBStarDomain.filterTracks(combined, MusicSourceFilter.LOCAL, "")
        assertEquals(1, onlyLocal.size)
        assertEquals("Phone Demo", onlyLocal[0].title)
        assertTrue(onlyLocal[0].isLocal)

        val byQuery = RnBStarDomain.filterTracks(combined, MusicSourceFilter.ALL, "slow")
        assertEquals(1, byQuery.size)
        assertEquals("Slow Glow", byQuery[0].title)
    }

    @Test
    fun formatsDurationsAndGeneratesBoundedDeterministicWaveforms() {
        assertEquals("0:00", RnBStarDomain.formatDurationSeconds(0))
        assertEquals("3:35", RnBStarDomain.formatDurationSeconds(215))
        assertEquals("1:01:02", RnBStarDomain.formatDurationSeconds(3662))
        assertEquals("0:09", RnBStarDomain.formatDurationMs(9500L))

        val w1 = RnBStarDomain.buildWaveformHeights("rel-single-1t1", 48)
        val w2 = RnBStarDomain.buildWaveformHeights("rel-single-1t1", 48)
        assertEquals(48, w1.size)
        assertEquals(w1, w2)
        assertTrue(w1.all { it in 0.18f..0.96f })
    }

    @Test
    fun resolvesDownloadUrlsAndSanitizesFilenames() {
        val catalog = RnBStarJsonCodec.decodeCatalog(sampleCatalogJson)
        val single = catalog.releases[0]
        val track = single.tracks[0]
        val albumTrack = catalog.releases[1].tracks[0]

        assertTrue(RnBStarDomain.hasExactFormat(single, track, AudioFormat.FLAC))
        assertFalse(RnBStarDomain.hasExactFormat(catalog.releases[1], albumTrack, AudioFormat.FLAC))
        assertEquals(
            "https://example.com/mv.flac?download=1",
            RnBStarDomain.resolveDownloadUrl(single, track, AudioFormat.FLAC)
        )
        assertEquals(
            "https://example.com/intro.flac",
            RnBStarDomain.resolveDownloadUrl(catalog.releases[1], albumTrack, AudioFormat.FLAC)
        )
        assertEquals(
            "1KARZMA - Midnight_Velvet.flac",
            RnBStarDomain.sanitizeFilename("1KARZMA", "Midnight:Velvet", "FLAC")
        )
    }

    @Test
    fun normalizesHandlesAndValidatesContactMessage() {
        assertTrue(RnBView.entries.contains(RnBView.CONTACT))
        assertTrue(RnBView.entries.contains(RnBView.PLAYLISTS))

        assertEquals("@1K", RnBStarDomain.normalizeHandle("1K"))
        assertEquals("@YourHandle", RnBStarDomain.normalizeHandle("  @Your Handle  "))
        assertEquals("", RnBStarDomain.normalizeHandle("   "))
        assertEquals("", RnBStarDomain.normalizeHandle("@"))
        assertEquals(21, RnBStarDomain.normalizeHandle("a".repeat(30)).length)

        assertEquals(
            "Please sign in to send a message.",
            RnBStarDomain.validateContactMessage(null, "Hello there")
        )
        assertEquals(
            "Please sign in to send a message.",
            RnBStarDomain.validateContactMessage("   ", "Hello there")
        )
        assertEquals(
            "Message must be at least 3 characters.",
            RnBStarDomain.validateContactMessage("@1K", "hi")
        )
        assertNull(RnBStarDomain.validateContactMessage("@1K", "Requesting a track"))
    }

    @Test
    fun decodesPlaylistsAndPollWithBackwardCompatibility() {
        val oldCatalog = RnBStarJsonCodec.decodeCatalog(sampleCatalogJson)
        assertTrue(oldCatalog.playlists.isEmpty())
        assertNull(oldCatalog.poll)

        val extendedJson = """
            {
              "artists": [
                { "id": "a1", "name": "Chris Brown" }
              ],
              "releases": [
                {
                  "id": "puppet",
                  "artistId": "a1",
                  "title": "Puppet",
                  "type": "Single",
                  "tracks": [
                    { "id": "t1", "title": "Puppet", "duration": 180, "audioUrl": "https://example.com/p.flac" }
                  ]
                }
              ],
              "playlists": [
                {
                  "id": "late-night-rnb",
                  "name": "Late-Night R&B",
                  "description": "Smooth after-hours vibes",
                  "sortOrder": 8,
                  "releaseIds": ["puppet", "missing-rel"]
                }
              ],
              "poll": {
                "id": "mv-vote-1",
                "question": "Next Music Video Vote",
                "subtitle": "Tap once to vote",
                "optionA": "Bedroom Safari",
                "optionB": "Dopamine",
                "votesA": 12,
                "votesB": 8,
                "totalVotes": 20,
                "status": "open",
                "winnerOption": "",
                "winnerReleaseId": "",
                "userVote": "A"
              }
            }
        """.trimIndent()

        val extended = RnBStarJsonCodec.decodeCatalog(extendedJson)
        assertEquals(1, extended.playlists.size)
        val pl = extended.playlists[0]
        assertEquals("Late-Night R&B", pl.name)
        val tracks = RnBStarDomain.resolvePlaylistTracks(pl, extended.artists, extended.releases)
        assertEquals(1, tracks.size)
        assertEquals("Puppet", tracks[0].title)

        val poll = extended.poll!!
        assertEquals("mv-vote-1", poll.id)
        assertEquals("Bedroom Safari", poll.optionA)
        assertEquals("Dopamine", poll.optionB)
        assertEquals(12, poll.votesA)
        assertEquals(8, poll.votesB)
        assertEquals(20, poll.totalVotes)
        assertEquals("A", poll.userVote)
    }

    @Test
    fun formatsPollRemainingTimeAcrossDurations() {
        val now = java.time.Instant.parse("2027-01-02T09:00:00Z").toEpochMilli()
        assertEquals(
            "3d 4h left",
            RnBStarDomain.formatPollTimeRemaining("2027-01-05T13:00:00Z", now)
        )
        assertEquals(
            "2d left",
            RnBStarDomain.formatPollTimeRemaining("2027-01-04T09:00:00Z", now)
        )
        assertEquals(
            "5h 30m left",
            RnBStarDomain.formatPollTimeRemaining("2027-01-02T14:30:00Z", now)
        )
        assertEquals(
            "15m left",
            RnBStarDomain.formatPollTimeRemaining("2027-01-02T09:15:00Z", now)
        )
        assertEquals(
            "Ended",
            RnBStarDomain.formatPollTimeRemaining("2027-01-02T08:59:59Z", now)
        )
        assertNull(RnBStarDomain.formatPollTimeRemaining("", now))
        assertNull(RnBStarDomain.formatPollTimeRemaining("not-a-date", now))
    }

    @Test
    fun decodesHomeCardsAndExtractsYouTubeIds() {
        val oldCatalog = RnBStarJsonCodec.decodeCatalog(sampleCatalogJson)
        assertTrue(oldCatalog.homeCards.isEmpty())

        val jsonWithCards = """
            {
              "artists": [],
              "releases": [],
              "homeCards": [
                {
                  "id": "hc-yt-1",
                  "cardType": "video",
                  "badge": "YOUTUBE",
                  "title": "Puppet Visualiser",
                  "body": "Watch the official drop now.",
                  "linkUrl": "https://youtu.be/dQw4w9WgXcQ",
                  "linkLabel": "Watch on YouTube",
                  "status": "published",
                  "pinned": true,
                  "sortOrder": 1,
                  "expiresAt": "2027-01-10T12:00:00Z"
                }
              ]
            }
        """.trimIndent()

        val decoded = RnBStarJsonCodec.decodeCatalog(jsonWithCards)
        assertEquals(1, decoded.homeCards.size)
        assertEquals("video", decoded.homeCards[0].cardType)
        assertTrue(decoded.homeCards[0].pinned)
        assertEquals("YOUTUBE", decoded.homeCards[0].badge)

        assertEquals(
            "dQw4w9WgXcQ",
            RnBStarDomain.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=10s")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            RnBStarDomain.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            RnBStarDomain.extractYouTubeVideoId("https://youtube.com/shorts/dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            RnBStarDomain.extractYouTubeVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ")
        )
        assertNull(RnBStarDomain.extractYouTubeVideoId("https://vimeo.com/123456"))
    }
}
