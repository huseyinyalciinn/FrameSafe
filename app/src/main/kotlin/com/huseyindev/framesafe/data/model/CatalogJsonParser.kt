package com.huseyindev.framesafe.data.model

import kotlinx.serialization.json.Json

/**
 * Shared JSON configuration for loading bundled and CDN-cached profile catalogs.
 * `ignoreUnknownKeys = true` ensures forward compatibility when new fields are added remotely.
 */
object CatalogJsonParser {
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun decodeCatalog(rawJson: String): ProfileCatalog {
        val catalog = json.decodeFromString<ProfileCatalog>(rawJson)
        require(catalog.schemaVersion >= 1) {
            "Unsupported catalog schemaVersion: ${catalog.schemaVersion}"
        }
        return catalog
    }

    fun decodeManifest(rawJson: String): CatalogManifest {
        return json.decodeFromString<CatalogManifest>(rawJson)
    }
}
