package com.huseyindev.framesafe.data.catalog

import com.huseyindev.framesafe.data.model.CatalogJsonParser
import com.huseyindev.framesafe.data.model.ProfileCatalog
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale

interface CatalogHttpClient {
    @Throws(IOException::class)
    suspend fun getText(url: String): String
}

interface CatalogLocalStore {
    suspend fun readBundledCatalogJson(): String
    suspend fun readCachedCatalogJson(): String?
    suspend fun writeCachedCatalogJson(rawJson: String)
    suspend fun clearCachedCatalog()
}

fun interface CatalogClock {
    fun nowEpochMs(): Long
}

data class CatalogUpdaterConfig(
    val manifestUrl: String = DEFAULT_MANIFEST_URL,
    val supportedSchemaVersion: Int = SUPPORTED_SCHEMA_VERSION,
    val silentCheckIntervalMs: Long = DEFAULT_SILENT_INTERVAL_MS
) {
    companion object {
        const val DEFAULT_MANIFEST_URL =
            "https://framesafe-api.huseyinyalciinn.workers.dev/v1/catalog/manifest.json"
        const val SUPPORTED_SCHEMA_VERSION = 1
        const val DEFAULT_SILENT_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}

enum class CatalogSource {
    BUNDLED,
    CACHED_CDN
}

data class LoadedCatalog(
    val catalog: ProfileCatalog,
    val source: CatalogSource
)

sealed interface CatalogUpdateResult {
    data class Updated(
        val catalog: ProfileCatalog,
        val previousVersion: String
    ) : CatalogUpdateResult

    data class UpToDate(
        val currentVersion: String
    ) : CatalogUpdateResult

    data class Throttled(
        val currentVersion: String,
        val nextAllowedAtEpochMs: Long
    ) : CatalogUpdateResult

    data class IncompatibleSchema(
        val remoteSchemaVersion: Int,
        val supportedSchemaVersion: Int
    ) : CatalogUpdateResult

    data class ChecksumMismatch(
        val expectedSha256: String,
        val actualSha256: String
    ) : CatalogUpdateResult

    data class InvalidPayload(
        val reason: String
    ) : CatalogUpdateResult

    data class NetworkError(
        val message: String
    ) : CatalogUpdateResult
}

/**
 * Offline-first profile catalog repository with silent, 24h-throttled CDN updates.
 *
 * - First launch and offline sessions always work immediately from bundled `assets/profiles_v1.json`.
 * - If a valid cached CDN catalog exists and is >= bundled version, it takes precedence.
 * - If a Play Store app update ships a newer bundled catalog than the cache, bundled wins automatically.
 */
class CatalogRepository(
    private val localStore: CatalogLocalStore,
    private val httpClient: CatalogHttpClient,
    private val clock: CatalogClock = CatalogClock { System.currentTimeMillis() },
    private val config: CatalogUpdaterConfig = CatalogUpdaterConfig(),
    private val onCatalogUpdated: () -> Unit = {}
) {

    suspend fun loadOfflineFirst(): LoadedCatalog {
        val bundledRaw = localStore.readBundledCatalogJson()
        val bundled = CatalogJsonParser.decodeCatalog(bundledRaw)

        val cachedRaw = runCatching { localStore.readCachedCatalogJson() }.getOrNull()
        if (!cachedRaw.isNullOrBlank()) {
            val cached = runCatching { CatalogJsonParser.decodeCatalog(cachedRaw) }.getOrNull()
            if (cached != null &&
                isCatalogValid(cached) &&
                CatalogVersionComparator.compare(cached.catalogVersion, bundled.catalogVersion) >= 0
            ) {
                return LoadedCatalog(catalog = cached, source = CatalogSource.CACHED_CDN)
            } else {
                runCatching { localStore.clearCachedCatalog() }
            }
        }

        return LoadedCatalog(catalog = bundled, source = CatalogSource.BUNDLED)
    }

    suspend fun checkAndUpdate(
        currentCatalog: ProfileCatalog,
        lastCheckEpochMs: Long,
        force: Boolean = false
    ): CatalogUpdateResult {
        val now = clock.nowEpochMs()
        if (!force && lastCheckEpochMs > 0L) {
            val elapsed = now - lastCheckEpochMs
            if (elapsed in 0 until config.silentCheckIntervalMs) {
                return CatalogUpdateResult.Throttled(
                    currentVersion = currentCatalog.catalogVersion,
                    nextAllowedAtEpochMs = lastCheckEpochMs + config.silentCheckIntervalMs
                )
            }
        }

        val manifestRaw = try {
            httpClient.getText(config.manifestUrl)
        } catch (e: Exception) {
            return CatalogUpdateResult.NetworkError(e.message ?: "Manifest download failed")
        }

        val manifest = try {
            CatalogJsonParser.decodeManifest(manifestRaw)
        } catch (e: Exception) {
            return CatalogUpdateResult.InvalidPayload("Invalid manifest JSON: ${e.message}")
        }

        if (manifest.schemaVersion != config.supportedSchemaVersion) {
            return CatalogUpdateResult.IncompatibleSchema(
                remoteSchemaVersion = manifest.schemaVersion,
                supportedSchemaVersion = config.supportedSchemaVersion
            )
        }

        if (!CatalogVersionComparator.isNewer(manifest.catalogVersion, currentCatalog.catalogVersion)) {
            return CatalogUpdateResult.UpToDate(currentCatalog.catalogVersion)
        }

        if (!manifest.profilesUrl.startsWith("https://", ignoreCase = true)) {
            return CatalogUpdateResult.InvalidPayload("Catalog URL must use HTTPS")
        }

        val profilesRaw = try {
            httpClient.getText(manifest.profilesUrl)
        } catch (e: Exception) {
            return CatalogUpdateResult.NetworkError(e.message ?: "Catalog download failed")
        }

        val expectedSha = manifest.sha256?.trim().orEmpty()
        if (expectedSha.isNotEmpty()) {
            val actualSha = sha256Hex(profilesRaw)
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                return CatalogUpdateResult.ChecksumMismatch(
                    expectedSha256 = expectedSha,
                    actualSha256 = actualSha
                )
            }
        }

        val decodedCatalog = try {
            CatalogJsonParser.decodeCatalog(profilesRaw)
        } catch (e: Exception) {
            return CatalogUpdateResult.InvalidPayload("Invalid catalog JSON: ${e.message}")
        }

        if (!isCatalogValid(decodedCatalog)) {
            return CatalogUpdateResult.InvalidPayload("Catalog failed schema or non-empty validation")
        }

        if (!CatalogVersionComparator.isNewer(decodedCatalog.catalogVersion, currentCatalog.catalogVersion)) {
            return CatalogUpdateResult.UpToDate(currentCatalog.catalogVersion)
        }

        try {
            localStore.writeCachedCatalogJson(profilesRaw)
            onCatalogUpdated()
        } catch (e: Exception) {
            return CatalogUpdateResult.InvalidPayload("Failed to persist cached catalog: ${e.message}")
        }

        return CatalogUpdateResult.Updated(
            catalog = decodedCatalog,
            previousVersion = currentCatalog.catalogVersion
        )
    }

    private fun isCatalogValid(catalog: ProfileCatalog): Boolean {
        return catalog.schemaVersion == config.supportedSchemaVersion &&
            catalog.catalogVersion.isNotBlank() &&
            catalog.games.isNotEmpty() &&
            catalog.socCatalog.isNotEmpty()
    }

    companion object {
        internal fun sha256Hex(content: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(content.toByteArray(Charsets.UTF_8))
            return digest.joinToString(separator = "") { byte ->
                "%02x".format(Locale.US, byte)
            }
        }
    }
}
