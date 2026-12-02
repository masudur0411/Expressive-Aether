package com.expressiveaether.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateRepositoryTest {

    // Trimmed fixture shaped like the real GitHub API response for
    // GET /repos/masudur0411/Expressive-Aether/releases/latest (v1.0.1),
    // with extra non-APK assets mixed in to exercise asset selection.
    private val releaseJson = """
        {
          "tag_name": "v1.1.0",
          "name": "Expressive Aether v1.1.0",
          "body": "South Asia Pack release.\n\n- Cyclone Watch\n- Bangladesh Flood Watch",
          "html_url": "https://github.com/masudur0411/Expressive-Aether/releases/tag/v1.1.0",
          "assets": [
            {
              "name": "Expressive-Aether-v1.1.0.aab",
              "browser_download_url": "https://github.com/masudur0411/Expressive-Aether/releases/download/v1.1.0/Expressive-Aether-v1.1.0.aab",
              "size": 9000000
            },
            {
              "name": "checksums.txt",
              "browser_download_url": "https://github.com/masudur0411/Expressive-Aether/releases/download/v1.1.0/checksums.txt",
              "size": 120
            },
            {
              "name": "Expressive-Aether-v1.1.0.apk",
              "browser_download_url": "https://github.com/masudur0411/Expressive-Aether/releases/download/v1.1.0/Expressive-Aether-v1.1.0.apk",
              "size": 10963117
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parseRelease_picksFirstApkAssetAndStripsV() {
        val info = AppUpdateRepository.parseRelease(JSONObject(releaseJson))
        assertNotNull(info)
        info!!
        assertEquals("1.1.0", info.version)
        assertEquals("Expressive Aether v1.1.0", info.title)
        assertEquals("Expressive-Aether-v1.1.0.apk", info.apkName)
        assertTrue(info.apkUrl.endsWith("Expressive-Aether-v1.1.0.apk"))
        assertEquals(10963117L, info.apkSizeBytes)
        assertTrue(info.notes.contains("Cyclone Watch"))
        assertTrue(info.pageUrl.endsWith("v1.1.0"))
    }

    @Test
    fun parseRelease_tagWithoutLeadingV() {
        val json = JSONObject(releaseJson)
        json.put("tag_name", "1.2.3")
        val info = AppUpdateRepository.parseRelease(json)
        assertNotNull(info)
        assertEquals("1.2.3", info!!.version)
    }

    @Test
    fun parseRelease_noApkAsset_returnsNull() {
        val json = JSONObject(releaseJson)
        val assets = json.getJSONArray("assets")
        // Keep only the .aab and .txt assets
        val filtered = org.json.JSONArray()
        filtered.put(assets.getJSONObject(0))
        filtered.put(assets.getJSONObject(1))
        json.put("assets", filtered)
        assertNull(AppUpdateRepository.parseRelease(json))
    }

    @Test
    fun parseRelease_blankTag_returnsNull() {
        val json = JSONObject(releaseJson)
        json.put("tag_name", "")
        assertNull(AppUpdateRepository.parseRelease(json))
    }

    @Test
    fun compareVersions_newerEqualOlder() {
        assertTrue(AppUpdateRepository.compareVersions("1.1.0", "1.0.1") > 0)
        assertTrue(AppUpdateRepository.compareVersions("1.0.1", "1.1.0") < 0)
        assertEquals(0, AppUpdateRepository.compareVersions("1.0.1", "1.0.1"))
        assertTrue(AppUpdateRepository.isNewerVersion("1.1.0", "1.0.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("1.0.1", "1.0.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("1.0.0", "1.0.1"))
    }

    @Test
    fun compareVersions_multiDigitSegments() {
        assertTrue(AppUpdateRepository.compareVersions("1.10.0", "1.9.9") > 0)
        assertTrue(AppUpdateRepository.compareVersions("2.0.0", "1.99.99") > 0)
        assertTrue(AppUpdateRepository.compareVersions("0.2.0", "1.0.1") < 0)
    }

    @Test
    fun compareVersions_missingSegmentsAndVPrefix() {
        assertEquals(0, AppUpdateRepository.compareVersions("1.0", "1.0.0"))
        assertEquals(0, AppUpdateRepository.compareVersions("v1.0.1", "1.0.1"))
        assertTrue(AppUpdateRepository.compareVersions("1.0.1", "1.0") > 0)
    }

    @Test
    fun shouldAutoPrompt_respectsSkippedVersion() {
        val info = AppUpdateRepository.parseRelease(JSONObject(releaseJson))!!
        assertTrue(AppUpdateRepository.shouldAutoPrompt(null, info))
        assertTrue(AppUpdateRepository.shouldAutoPrompt("1.0.1", info))
        assertFalse(AppUpdateRepository.shouldAutoPrompt("1.1.0", info))
        assertFalse(AppUpdateRepository.shouldAutoPrompt("v1.1.0", info))
    }
}
