package com.onek.rnbstar

import com.onek.rnbstar.update.PortalAppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalAppUpdaterTest {

    @Test
    fun parseCatalogJson_matchesRnBStarEntry() {
        val sha = "c".repeat(64)
        val raw = """
            {
              "siteUrl": "https://download.elfumoja.com",
              "apps": [
                {
                  "id": "rnbstar",
                  "packageId": "com.onek.rnbstar",
                  "versionCode": 8,
                  "versionName": "1.0.7",
                  "sizeBytes": 18940795,
                  "sha256": "$sha",
                  "downloadUrl": "https://download.elfumoja.com/RnBStar.apk",
                  "releaseNotes": "In-app portal updates"
                }
              ]
            }
        """.trimIndent()
        val info = PortalAppUpdater.parseCatalogJson(raw)
        assertNotNull(info)
        assertEquals(8, info!!.versionCode)
        assertEquals("1.0.7", info.versionName)
        assertEquals("https://download.elfumoja.com/RnBStar.apk", info.downloadUrl)
        assertEquals(sha, info.sha256)
        assertEquals(18940795L, info.sizeBytes)
        assertEquals("In-app portal updates", info.releaseNotes)
    }

    @Test
    fun parseCatalogJson_rejectsUntrustedUrl() {
        val raw = """
            {
              "apps": [
                {
                  "id": "rnbstar",
                  "packageId": "com.onek.rnbstar",
                  "versionCode": 8,
                  "versionName": "1.0.7",
                  "downloadUrl": "https://evil.example/RnBStar.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(PortalAppUpdater.parseCatalogJson(raw))
    }

    @Test
    fun shouldOfferUpdate_checksCodeAndSemver() {
        val info = PortalAppUpdater.parseCatalogJson(
            """
            {
              "apps": [
                {
                  "id": "rnbstar",
                  "packageId": "com.onek.rnbstar",
                  "versionCode": 8,
                  "versionName": "1.0.7",
                  "downloadUrl": "https://download.elfumoja.com/RnBStar.apk"
                }
              ]
            }
            """.trimIndent()
        )!!
        assertTrue(PortalAppUpdater.shouldOfferUpdate(info, 7, "1.0.6"))
        assertTrue(PortalAppUpdater.shouldOfferUpdate(info, 7, "1.0.7"))
        assertFalse(PortalAppUpdater.shouldOfferUpdate(info, 8, "1.0.7"))
        assertFalse(PortalAppUpdater.shouldOfferUpdate(info, 9, "1.0.8"))
    }
}
