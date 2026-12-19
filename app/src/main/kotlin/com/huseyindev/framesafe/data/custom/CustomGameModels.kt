package com.huseyindev.framesafe.data.custom

import kotlinx.serialization.Serializable

/**
 * User-added custom game/app picked via Android's Play-safe `Intent.ACTION_PICK_ACTIVITY`
 * (zero `QUERY_ALL_PACKAGES`, zero extra `<queries>`).
 */
@Serializable
data class CustomDockGame(
    val packageName: String,
    val label: String,
    val addedAtEpochMs: Long
) {
    val syntheticGameId: String get() = "$CUSTOM_ID_PREFIX$packageName"

    companion object {
        const val CUSTOM_ID_PREFIX = "custom_"

        fun isCustomGameId(gameId: String): Boolean = gameId.startsWith(CUSTOM_ID_PREFIX)

        fun packageNameFromId(gameId: String): String? =
            if (isCustomGameId(gameId)) gameId.removePrefix(CUSTOM_ID_PREFIX).takeIf { it.isNotBlank() } else null
    }
}
