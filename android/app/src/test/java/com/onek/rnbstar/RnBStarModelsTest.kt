package com.onek.rnbstar

import com.onek.rnbstar.data.AudioFormat
import com.onek.rnbstar.data.RnBStarDomain
import com.onek.rnbstar.data.RnBStarJsonCodec
import com.onek.rnbstar.data.TypeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
              "coverKey": "covers/mv.jpg",
              "coverUrl": "https://rnbstar-api.1archarisma.workers.dev/media/covers/mv.jpg",
              "status": "published",
              "downloads": {
                "flac": "https://example.com/mv.flac?download=1",
                "wav": "",
                "mp3": "https://example.com/mv.mp3?download=1"
              },
              "tracks": [
                {
                  "id": "t1",
                  "trackNumber": 1,
                  "title": "Midnight Velvet",
                  "duration": 215,
                  "format": "FLAC",
                  "audioUrl": "https://example.com/mv.mp3",
                  "downloads": {
                    "flac": "https://example.com/mv.flac?download=1",
                    "wav": "",
                    "mp3": "https://example.com/mv.mp3?download=1"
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
                  "format": "",
                  "audioUrl": "https://example.com/intro.wav",
                  "downloads": {},
                  "lyrics": ""
                },
                {
                  "id": "a2",
                  "trackNumber": 2,
                  "title": "Slow Glow",
                  "duration": 185,
                  "format": "MP3",
                  "audioUrl": "https://example.com/glow.mp3",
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
    }

    @Test
    fun flattensAndFiltersTracksAndReleases() {
        val catalog = RnBStarJsonCodec.decodeCatalog(sampleCatalogJson)
        val flat = RnBStarDomain.flattenTracks(catalog.artists, catalog.releases)
        assertEquals(3, flat.size)
        assertEquals("FLAC", flat[0].formatLabel)
        assertEquals("FLAC", flat[1].formatLabel)
        assertEquals("FLAC", flat[2].formatLabel)

        val onlySingles = RnBStarDomain.filterTracks(flat, TypeFilter.SINGLE, null, "")
        assertEquals(1, onlySingles.size)
        assertEquals("Midnight Velvet", onlySingles[0].title)

        val byArtist = RnBStarDomain.filterTracks(flat, TypeFilter.ALL, "kaidon-2", "")
        assertEquals(2, byArtist.size)

        val byQuery = RnBStarDomain.filterTracks(flat, TypeFilter.ALL, null, "slow")
        assertEquals(1, byQuery.size)
        assertEquals("Slow Glow", byQuery[0].title)

        val relAlbums = RnBStarDomain.filterReleases(catalog.releases, catalog.artists, TypeFilter.ALBUM, "horizon")
        assertEquals(1, relAlbums.size)
        assertEquals("Blue Horizon", relAlbums[0].title)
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
            "https://example.com/intro.wav",
            RnBStarDomain.resolveDownloadUrl(catalog.releases[1], albumTrack, AudioFormat.FLAC)
        )
        assertEquals(
            "1KARZMA - Midnight_Velvet.flac",
            RnBStarDomain.sanitizeFilename("1KARZMA", "Midnight:Velvet", "FLAC")
        )
    }
}
