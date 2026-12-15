package com.huseyindev.framesafe.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String?) {
    SYSTEM(null),
    TURKISH("tr"),
    ENGLISH("en");

    companion object {
        fun fromStored(value: String?): AppLanguage = when (value?.lowercase()) {
            "tr" -> TURKISH
            "en" -> ENGLISH
            else -> SYSTEM
        }
    }
}

data class UserPreferencesSnapshot(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val lastCatalogCheckEpochMs: Long = 0L,
    val checkedRecipeEntries: Set<String> = emptySet(),
    val dndEnabledByFrameSafe: Boolean = false
)

object RecipeChecklistCodec {
    private const val SEPARATOR = "::"

    fun encode(profileId: String, settingKey: String): String = "$profileId$SEPARATOR$settingKey"

    fun isChecked(checkedEntries: Set<String>, profileId: String, settingKey: String): Boolean {
        return encode(profileId, settingKey) in checkedEntries
    }

    fun checkedCountForProfile(
        checkedEntries: Set<String>,
        profileId: String,
        settingKeys: List<String>
    ): Int {
        return settingKeys.count { key -> isChecked(checkedEntries, profileId, key) }
    }

    fun toggle(
        checkedEntries: Set<String>,
        profileId: String,
        settingKey: String
    ): Set<String> {
        val token = encode(profileId, settingKey)
        return if (token in checkedEntries) {
            checkedEntries - token
        } else {
            checkedEntries + token
        }
    }

    fun clearForProfile(checkedEntries: Set<String>, profileId: String): Set<String> {
        val prefix = "$profileId$SEPARATOR"
        return checkedEntries.filterNot { it.startsWith(prefix) }.toSet()
    }
}

private val Context.frameSafeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "framesafe_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val LAST_CATALOG_CHECK_MS = longPreferencesKey("last_catalog_check_ms")
        val CHECKED_RECIPE_ENTRIES = stringSetPreferencesKey("checked_recipe_entries")
        val DND_ENABLED_BY_APP = booleanPreferencesKey("dnd_enabled_by_app")
    }

    val preferencesFlow: Flow<UserPreferencesSnapshot> = context.frameSafeDataStore.data.map { prefs ->
        UserPreferencesSnapshot(
            language = AppLanguage.fromStored(prefs[Keys.LANGUAGE]),
            lastCatalogCheckEpochMs = prefs[Keys.LAST_CATALOG_CHECK_MS] ?: 0L,
            checkedRecipeEntries = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet(),
            dndEnabledByFrameSafe = prefs[Keys.DND_ENABLED_BY_APP] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.frameSafeDataStore.edit { prefs ->
            val code = language.code
            if (code == null) {
                prefs.remove(Keys.LANGUAGE)
            } else {
                prefs[Keys.LANGUAGE] = code
            }
        }
    }

    suspend fun setLastCatalogCheckEpochMs(epochMs: Long) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.LAST_CATALOG_CHECK_MS] = epochMs
        }
    }

    suspend fun toggleRecipeItem(profileId: String, settingKey: String) {
        context.frameSafeDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet()
            prefs[Keys.CHECKED_RECIPE_ENTRIES] =
                RecipeChecklistCodec.toggle(current, profileId, settingKey)
        }
    }

    suspend fun clearRecipeChecklist(profileId: String) {
        context.frameSafeDataStore.edit { prefs ->
            val current = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet()
            prefs[Keys.CHECKED_RECIPE_ENTRIES] =
                RecipeChecklistCodec.clearForProfile(current, profileId)
        }
    }

    suspend fun setDndEnabledByFrameSafe(enabled: Boolean) {
        context.frameSafeDataStore.edit { prefs ->
            prefs[Keys.DND_ENABLED_BY_APP] = enabled
        }
    }
}
