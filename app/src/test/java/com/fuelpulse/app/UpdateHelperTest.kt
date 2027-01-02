package com.fuelpulse.app

import com.fuelpulse.app.update.UpdateHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateHelperTest {

    @Test
    fun isNewerVersion_comparesSemverCorrectly() {
        assertTrue(UpdateHelper.isNewerVersion("v2.12.0", "2.11.0"))
        assertTrue(UpdateHelper.isNewerVersion("2.10.0", "2.9.5"))
        assertTrue(UpdateHelper.isNewerVersion("2.7.1", "2.7.0"))
        assertFalse(UpdateHelper.isNewerVersion("2.12.0", "2.12.0"))
        assertFalse(UpdateHelper.isNewerVersion("2.11.0", "2.12.0"))
        assertFalse(UpdateHelper.isNewerVersion("v2.9.9", "2.10.0"))
    }

    @Test
    fun isNewerVersion_prefersVersionCodeWhenProvided() {
        assertTrue(UpdateHelper.isNewerVersion("2.12.0", "2.12.0", remoteVersionCode = 20, localVersionCode = 19))
        assertFalse(UpdateHelper.isNewerVersion("3.0.0", "2.12.0", remoteVersionCode = 19, localVersionCode = 19))
    }

    @Test
    fun extractSha256_extractsValidHexFromReleaseNotes() {
        val hash = "86990de5ddaa5ee95e21f182f530be2ea95c8d7b32486ca489514025bb29a9d4"
        val body = """
            ### Build & Verification
            - **SHA-256:** `${hash.uppercase()}`
        """.trimIndent()
        assertEquals(hash, UpdateHelper.extractSha256(body))
        assertNull(UpdateHelper.extractSha256("SHA-256: too_short_hash"))
    }

    @Test
    fun parseGitHubRelease_prefersApkAssetOverApksBranchFallback() {
        val hash = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        val json = """
            {
              "tag_name": "v2.13.0",
              "name": "FuelPulse v2.13.0 — Auto Update Test",
              "draft": false,
              "prerelease": false,
              "body": "### What's New\n- **Version:** `v2.13.0` (`versionCode = 20`)\n- **SHA-256:** `$hash`",
              "assets": [
                {
                  "name": "notes.txt",
                  "size": 120,
                  "browser_download_url": "https://github.com/aseemtak7-art/fuelpulse/releases/download/v2.13.0/notes.txt"
                },
                {
                  "name": "FuelPulse-v2.13.0.apk",
                  "size": 20123456,
                  "browser_download_url": "https://github.com/aseemtak7-art/fuelpulse/releases/download/v2.13.0/FuelPulse-v2.13.0.apk"
                }
              ]
            }
        """.trimIndent()

        val info = UpdateHelper.parseGitHubRelease(json)
        assertNotNull(info)
        assertEquals("2.13.0", info!!.versionName)
        assertEquals(20, info.versionCode)
        assertTrue(info.isFromReleaseAsset)
        assertEquals(
            "https://github.com/aseemtak7-art/fuelpulse/releases/download/v2.13.0/FuelPulse-v2.13.0.apk",
            info.apkUrl
        )
        assertEquals(20123456L, info.fileSizeBytes)
        assertEquals(hash, info.sha256)
    }

    @Test
    fun parseGitHubRelease_fallsBackToApksBranchWhenNoAssetAttached() {
        val json = """
            {
              "tag_name": "v2.13.0",
              "name": "FuelPulse v2.13.0",
              "draft": false,
              "prerelease": false,
              "body": "Bug fixes and improvements.",
              "assets": []
            }
        """.trimIndent()

        val info = UpdateHelper.parseGitHubRelease(json)
        assertNotNull(info)
        assertFalse(info!!.isFromReleaseAsset)
        assertEquals(
            "https://raw.githubusercontent.com/aseemtak7-art/fuelpulse/apks/FuelPulse-v2.13.0.apk",
            info.apkUrl
        )
    }

    @Test
    fun parseGitHubRelease_skipsDraftAndPrerelease() {
        val draftJson = """{"tag_name":"v2.13.0","draft":true,"prerelease":false,"assets":[]}"""
        val preJson = """{"tag_name":"v2.13.0-beta","draft":false,"prerelease":true,"assets":[]}"""
        assertNull(UpdateHelper.parseGitHubRelease(draftJson))
        assertNull(UpdateHelper.parseGitHubRelease(preJson))
    }

    @Test
    fun parseUpdateManifest_parsesFallbackJsonAccurately() {
        val hash = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        val json = """
            {
              "versionName": "2.12.0",
              "versionCode": 19,
              "tagName": "v2.12.0",
              "title": "FuelPulse v2.12.0 — In-App Updater",
              "releaseNotes": "Updates now download & install directly inside the app.",
              "apkUrl": "https://raw.githubusercontent.com/aseemtak7-art/fuelpulse/apks/FuelPulse-v2.12.0.apk",
              "sha256": "$hash",
              "fileSizeBytes": 20100000
            }
        """.trimIndent()

        val info = UpdateHelper.parseUpdateManifest(json)
        assertNotNull(info)
        assertEquals("2.12.0", info!!.versionName)
        assertEquals(19, info.versionCode)
        assertEquals("v2.12.0", info.tagName)
        assertEquals(hash, info.sha256)
        assertEquals(20100000L, info.fileSizeBytes)
        assertFalse(info.isFromReleaseAsset)
    }
}
