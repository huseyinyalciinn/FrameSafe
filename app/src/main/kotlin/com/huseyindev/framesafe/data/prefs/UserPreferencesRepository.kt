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
import com.huseyindev.framesafe.data.voting.CommunityVoteLocalStore
import com.huseyindev.framesafe.data.voting.PendingVoteEntry
import com.huseyindev.framesafe.data.voting.VoteChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID

enum class AppLanguage(val code: String?) {
    SYSTEM(null),
    TURKISH("tr"),
    ENGLISH("en"),
    INDONESIAN("id"),
    PORTUGUESE_BR("pt-BR"),
    SPANISH("es");

    companion object {
        fun fromStored(value: String?): AppLanguage = when (value?.trim()?.lowercase(Locale.ROOT)) {
            "tr" -> TURKISH
            "en" -> ENGLISH
            "id", "in" -> INDONESIAN
            "pt-br", "pt_br", "pt" -> PORTUGUESE_BR
            "es", "es-419", "es_419" -> SPANISH
            else -> SYSTEM
        }
    }
}

data class UserPreferencesSnapshot(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val lastCatalogCheckEpochMs: Long = 0L,
    val checkedRecipeEntries: Set<String> = emptySet(),
    val dndEnabledByFrameSafe: Boolean = false,
    val recordedVotes: Map<String, VoteChoice> = emptyMap()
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

class UserPreferencesRepository(private val context: Context) : CommunityVoteLocalStore {

    private val voteJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val LAST_CATALOG_CHECK_MS = longPreferencesKey("last_catalog_check_ms")
        val CHECKED_RECIPE_ENTRIES = stringSetPreferencesKey("checked_recipe_entries")
        val DND_ENABLED_BY_APP = booleanPreferencesKey("dnd_enabled_by_app")
        val LOCAL_VOTE_SALT = stringPreferencesKey("local_vote_salt")
        val RECORDED_VOTES_JSON = stringPreferencesKey("recorded_votes_json")
        val PENDING_VOTES_JSON = stringPreferencesKey("pending_votes_json")
    }

    val preferencesFlow: Flow<UserPreferencesSnapshot> = context.frameSafeDataStore.data.map { prefs ->
        UserPreferencesSnapshot(
            language = AppLanguage.fromStored(prefs[Keys.LANGUAGE]),
            lastCatalogCheckEpochMs = prefs[Keys.LAST_CATALOG_CHECK_MS] ?: 0L,
            checkedRecipeEntries = prefs[Keys.CHECKED_RECIPE_ENTRIES] ?: emptySet(),
            dndEnabledByFrameSafe = prefs[Keys.DND_ENABLED_BY_APP] ?: false,
            recordedVotes = decodeRecordedVotes(prefs[Keys.RECORDED_VOTES_JSON])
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

    override suspend fun getOrCreateVoterSalt(): String {
        val existing = context.frameSafeDataStore.data.first()[Keys.LOCAL_VOTE_SALT]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        context.frameSafeDataStore.edit { prefs ->
            if (prefs[Keys.LOCAL_VOTE_SALT].isNullOrBlank()) {
                prefs[Keys.LOCAL_VOTE_SALT] = generated
            }
        }
        return context.frameSafeDataStore.data.first()[Keys.LOCAL_VOTE_SALT] ?: generated
    }

    override suspend fun getRecordedVotes(): Map<String, VoteChoice> {
        val raw = context.frameSafeDataStore.data.first()[Keys.RECORDED_VOTES_JSON]
        return decodeRecordedVotes(raw)
    }

    override suspend fun saveRecordedVote(entryKey: String, choice: VoteChoice) {
        context.frameSafeDataStore.edit { prefs ->
            val updated = decodeRecordedVotes(prefs[Keys.RECORDED_VOTES_JSON]).toMutableMap()
            updated[entryKey] = choice
            prefs[Keys.RECORDED_VOTES_JSON] = voteJson.encodeToString(
                MapSerializer(String.serializer(), VoteChoice.serializer()),
                updated
            )
        }
    }

    override suspend fun getPendingVotes(): List<PendingVoteEntry> {
        val raw = context.frameSafeDataStore.data.first()[Keys.PENDING_VOTES_JSON]
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            voteJson.decodeFromString(ListSerializer(PendingVoteEntry.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    override suspend fun savePendingVotes(entries: List<PendingVoteEntry>) {
        context.frameSafeDataStore.edit { prefs ->
            if (entries.isEmpty()) {
                prefs.remove(Keys.PENDING_VOTES_JSON)
            } else {
                prefs[Keys.PENDING_VOTES_JSON] = voteJson.encodeToString(
                    ListSerializer(PendingVoteEntry.serializer()),
                    entries
                )
            }
        }
    }

    private fun decodeRecordedVotes(raw: String?): Map<String, VoteChoice> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            voteJson.decodeFromString(
                MapSerializer(String.serializer(), VoteChoice.serializer()),
                raw
            )
        }.getOrDefault(emptyMap())
    }
}
