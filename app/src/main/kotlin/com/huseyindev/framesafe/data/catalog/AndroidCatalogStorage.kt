package com.huseyindev.framesafe.data.catalog

import android.content.Context
import com.huseyindev.framesafe.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class FileCatalogLocalStore(
    private val context: Context,
    private val bundledAssetName: String = BUNDLED_ASSET_NAME
) : CatalogLocalStore {

    private val cacheDir: File
        get() = File(context.filesDir, CACHE_DIR_NAME)

    private val cachedFile: File
        get() = File(cacheDir, CACHED_FILE_NAME)

    override suspend fun readBundledCatalogJson(): String = withContext(Dispatchers.IO) {
        context.assets.open(bundledAssetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    override suspend fun readCachedCatalogJson(): String? = withContext(Dispatchers.IO) {
        val file = cachedFile
        if (!file.exists() || !file.isFile) return@withContext null
        file.readText(Charsets.UTF_8)
    }

    override suspend fun writeCachedCatalogJson(rawJson: String): Unit = withContext(Dispatchers.IO) {
        val dir = cacheDir
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val tmpFile = File(dir, "$CACHED_FILE_NAME.tmp")
        tmpFile.writeText(rawJson, Charsets.UTF_8)
        val target = cachedFile
        if (target.exists()) {
            target.delete()
        }
        if (!tmpFile.renameTo(target)) {
            target.writeText(rawJson, Charsets.UTF_8)
            tmpFile.delete()
        }
        Unit
    }

    override suspend fun clearCachedCatalog(): Unit = withContext(Dispatchers.IO) {
        val file = cachedFile
        if (file.exists()) {
            file.delete()
        }
        Unit
    }

    companion object {
        const val BUNDLED_ASSET_NAME = "profiles_v1.json"
        private const val CACHE_DIR_NAME = "catalog_cache"
        private const val CACHED_FILE_NAME = "profiles_cached.json"
    }
}

/**
 * Zero-dependency HTTPS client using [HttpURLConnection] for passive CDN JSON fetches.
 * Enforces HTTPS, strict timeouts, and a 2 MiB maximum response cap.
 */
class HttpUrlConnectionCatalogClient(
    private val connectTimeoutMs: Int = 8_000,
    private val readTimeoutMs: Int = 10_000,
    private val maxResponseBytes: Int = 2 * 1024 * 1024
) : CatalogHttpClient {

    override suspend fun getText(url: String): String = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://", ignoreCase = true)) {
            throw IOException("Only HTTPS URLs are permitted for catalog updates")
        }

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "FpsPal-Android/${BuildConfig.VERSION_NAME}")
        }

        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code while fetching catalog")
            }

            BufferedInputStream(connection.inputStream).use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxResponseBytes) {
                        throw IOException("Catalog payload exceeds $maxResponseBytes byte limit")
                    }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            connection.disconnect()
        }
    }
}
