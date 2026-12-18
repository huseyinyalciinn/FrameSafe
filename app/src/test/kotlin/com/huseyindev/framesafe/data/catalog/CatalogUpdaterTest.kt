package com.huseyindev.framesafe.data.catalog

import com.huseyindev.framesafe.data.model.CatalogJsonParser
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CatalogUpdaterTest {

    private class FakeLocalStore(
        private val bundledJson: String,
        var cachedJson: String? = null
    ) : CatalogLocalStore {
        override suspend fun readBundledCatalogJson(): String = bundledJson
        override suspend fun readCachedCatalogJson(): String? = cachedJson
        override suspend fun writeCachedCatalogJson(rawJson: String) {
            cachedJson = rawJson
        }
        override suspend fun clearCachedCatalog() {
            cachedJson = null
        }
    }

    private class FakeHttpClient(
        private val responses: Map<String, Result<String>>
    ) : CatalogHttpClient {
        val requestedUrls = mutableListOf<String>()
        override suspend fun getText(url: String): String {
            requestedUrls += url
            val res = responses[url] ?: throw IOException("404: $url")
            return res.getOrThrow()
        }
    }

    private fun sampleCatalogJson(version: String, schemaVersion: Int = 1): String = """
        {
          "schemaVersion": $schemaVersion,
          "catalogVersion": "$version",
          "games": [
            {
              "id": "pubg_mobile",
              "packageNames": ["com.tencent.ig"],
              "title": "PUBG Mobile",
              "genre": "Battle Royale",
              "profilesByTier": {
                "TIER_B": {
                  "balanced": {
                    "profileId": "pubg_b_bal",
                    "targetFps": 60,
                    "summary": { "tr": "Dengeli", "en": "Balanced" },
                    "settings": []
                  }
                }
              }
            }
          ],
          "socCatalog": [
            {
              "id": "sd_778g",
              "displayName": "Snapdragon 778G",
              "socModels": ["SM7325"],
              "gpuPatterns": ["Adreno (TM) 642L"],
              "tier": "TIER_B"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `loadOfflineFirst returns bundled when cache is absent`() = runTest {
        val store = FakeLocalStore(bundledJson = sampleCatalogJson("2026.12.13.1"))
        val repo = CatalogRepository(store, FakeHttpClient(emptyMap()))

        val loaded = repo.loadOfflineFirst()
        assertEquals(CatalogSource.BUNDLED, loaded.source)
        assertEquals("2026.12.13.1", loaded.catalog.catalogVersion)
    }

    @Test
    fun `loadOfflineFirst prefers valid newer cached catalog`() = runTest {
        val store = FakeLocalStore(
            bundledJson = sampleCatalogJson("2026.12.13.1"),
            cachedJson = sampleCatalogJson("2026.12.15.2")
        )
        val repo = CatalogRepository(store, FakeHttpClient(emptyMap()))

        val loaded = repo.loadOfflineFirst()
        assertEquals(CatalogSource.CACHED_CDN, loaded.source)
        assertEquals("2026.12.15.2", loaded.catalog.catalogVersion)
    }

    @Test
    fun `loadOfflineFirst clears corrupt cache and falls back to bundled`() = runTest {
        val store = FakeLocalStore(
            bundledJson = sampleCatalogJson("2026.12.13.1"),
            cachedJson = "{ corrupt json"
        )
        val repo = CatalogRepository(store, FakeHttpClient(emptyMap()))

        val loaded = repo.loadOfflineFirst()
        assertEquals(CatalogSource.BUNDLED, loaded.source)
        assertNull(store.cachedJson)
    }

    @Test
    fun `loadOfflineFirst prefers newer bundled catalog after app update`() = runTest {
        val store = FakeLocalStore(
            bundledJson = sampleCatalogJson("2026.12.20.1"),
            cachedJson = sampleCatalogJson("2026.12.15.1")
        )
        val repo = CatalogRepository(store, FakeHttpClient(emptyMap()))

        val loaded = repo.loadOfflineFirst()
        assertEquals(CatalogSource.BUNDLED, loaded.source)
        assertEquals("2026.12.20.1", loaded.catalog.catalogVersion)
        assertNull(store.cachedJson)
    }

    @Test
    fun `silent check is throttled within 24 hours unless forced`() = runTest {
        val bundled = sampleCatalogJson("2026.12.13.1")
        val store = FakeLocalStore(bundled)
        val http = FakeHttpClient(emptyMap())
        val now = 1_000_000_000L
        val lastCheck = now - (2L * 60L * 60L * 1000L) // 2 hours ago
        val repo = CatalogRepository(store, http, clock = { now })
        val current = CatalogJsonParser.decodeCatalog(bundled)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = lastCheck, force = false)
        assertTrue(result is CatalogUpdateResult.Throttled)
        assertTrue(http.requestedUrls.isEmpty())
    }

    @Test
    fun `downloads verifies sha256 and caches newer catalog`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val v2 = sampleCatalogJson("2026.12.15.1")
        val sha = CatalogRepository.sha256Hex(v2)
        val profilesUrl = "https://cdn.example.com/profiles_v2.json"
        val manifestJson = """
            {
              "schemaVersion": 1,
              "catalogVersion": "2026.12.15.1",
              "profilesUrl": "$profilesUrl",
              "sha256": "$sha"
            }
        """.trimIndent()

        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(
                CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.success(manifestJson),
                profilesUrl to Result.success(v2)
            )
        )
        val repo = CatalogRepository(store, http)
        val current = CatalogJsonParser.decodeCatalog(v1)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(result is CatalogUpdateResult.Updated)
        val updated = result as CatalogUpdateResult.Updated
        assertEquals("2026.12.15.1", updated.catalog.catalogVersion)
        assertEquals("2026.12.13.1", updated.previousVersion)
        assertEquals(v2, store.cachedJson)
    }

    @Test
    fun `rejects payload on sha256 mismatch`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val v2 = sampleCatalogJson("2026.12.15.1")
        val profilesUrl = "https://cdn.example.com/profiles_v2.json"
        val manifestJson = """
            {
              "schemaVersion": 1,
              "catalogVersion": "2026.12.15.1",
              "profilesUrl": "$profilesUrl",
              "sha256": "0000000000000000000000000000000000000000000000000000000000000000"
            }
        """.trimIndent()

        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(
                CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.success(manifestJson),
                profilesUrl to Result.success(v2)
            )
        )
        val repo = CatalogRepository(store, http)
        val current = CatalogJsonParser.decodeCatalog(v1)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(result is CatalogUpdateResult.ChecksumMismatch)
        assertNull(store.cachedJson)
    }

    @Test
    fun `rejects incompatible remote schema version`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val manifestJson = """
            {
              "schemaVersion": 2,
              "catalogVersion": "2026.12.20.1",
              "profilesUrl": "https://cdn.example.com/profiles_v2.json"
            }
        """.trimIndent()

        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.success(manifestJson))
        )
        val repo = CatalogRepository(store, http)
        val current = CatalogJsonParser.decodeCatalog(v1)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(result is CatalogUpdateResult.IncompatibleSchema)
    }

    @Test
    fun `rejects non-https catalog url`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val manifestJson = """
            {
              "schemaVersion": 1,
              "catalogVersion": "2026.12.20.1",
              "profilesUrl": "http://insecure.example.com/profiles.json"
            }
        """.trimIndent()

        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.success(manifestJson))
        )
        val repo = CatalogRepository(store, http)
        val current = CatalogJsonParser.decodeCatalog(v1)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(result is CatalogUpdateResult.InvalidPayload)
    }

    @Test
    fun `returns UpToDate when remote version is not newer`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val manifestJson = """
            {
              "schemaVersion": 1,
              "catalogVersion": "2026.12.13.1",
              "profilesUrl": "https://cdn.example.com/profiles_v1.json"
            }
        """.trimIndent()

        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.success(manifestJson))
        )
        val repo = CatalogRepository(store, http)
        val current = CatalogJsonParser.decodeCatalog(v1)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(result is CatalogUpdateResult.UpToDate)
    }

    @Test
    fun `returns NetworkError gracefully when offline`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.failure(IOException("No network")))
        )
        val repo = CatalogRepository(store, http)
        val current = CatalogJsonParser.decodeCatalog(v1)

        val result = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(result is CatalogUpdateResult.NetworkError)
    }

    @Test
    fun `invokes onCatalogUpdated callback only when newer catalog is persisted`() = runTest {
        val v1 = sampleCatalogJson("2026.12.13.1")
        val v2 = sampleCatalogJson("2026.12.15.1")
        val sha = CatalogRepository.sha256Hex(v2)
        val profilesUrl = "https://cdn.example.com/profiles_v2.json"
        val manifestV2 = """
            {
              "schemaVersion": 1,
              "catalogVersion": "2026.12.15.1",
              "profilesUrl": "$profilesUrl",
              "sha256": "$sha"
            }
        """.trimIndent()

        var callbackCount = 0
        val store = FakeLocalStore(v1)
        val http = FakeHttpClient(
            mapOf(
                CatalogUpdaterConfig.DEFAULT_MANIFEST_URL to Result.success(manifestV2),
                profilesUrl to Result.success(v2)
            )
        )
        val repo = CatalogRepository(store, http, onCatalogUpdated = { callbackCount++ })
        val current = CatalogJsonParser.decodeCatalog(v1)

        val updated = repo.checkAndUpdate(current, lastCheckEpochMs = 0L, force = true)
        assertTrue(updated is CatalogUpdateResult.Updated)
        assertEquals(1, callbackCount)

        val upToDate = repo.checkAndUpdate(CatalogJsonParser.decodeCatalog(v2), lastCheckEpochMs = 0L, force = true)
        assertTrue(upToDate is CatalogUpdateResult.UpToDate)
        assertEquals(1, callbackCount)
    }
}
