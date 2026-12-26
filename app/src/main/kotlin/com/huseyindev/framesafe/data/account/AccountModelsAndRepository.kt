package com.huseyindev.framesafe.data.account

import com.huseyindev.framesafe.BuildConfig
import com.huseyindev.framesafe.domain.pro.EliteTheme
import com.huseyindev.framesafe.domain.pro.MembershipTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

@Serializable
data class ConnectedGoogleAccount(
    val email: String,
    val displayName: String,
    val connectedAtEpochMs: Long,
    val lastSyncedEpochMs: Long = 0L,
    val welcomeReceiptId: String? = null
) {
    val avatarInitial: String
        get() = displayName.trim().firstOrNull()?.uppercaseChar()?.toString()
            ?: email.trim().firstOrNull()?.uppercaseChar()?.toString()
            ?: "F"

    companion object {
        fun deriveDisplayName(email: String): String {
            val local = email.substringBefore('@')
                .replace('.', ' ')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
            if (local.isBlank()) return "Player"
            return local.split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" ") { part ->
                    part.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                    }
                }
                .take(32)
        }
    }
}

@Serializable
data class AccountSyncRequestDto(
    val email: String,
    val tokenHash: String,
    val displayName: String,
    val tier: String,
    val activeSku: String,
    val eliteTheme: String,
    val appIcon: String = "DEFAULT",
    val purchaseToken: String = "",
    val explicitDowngrade: Boolean = false,
    val savedModesJson: String = "{}",
    val customGamesJson: String = "[]"
)

@Serializable
data class AccountSyncResponseDto(
    val status: String = "synced",
    val tier: String = "FREE",
    val activeSku: String = "",
    val eliteTheme: String = "CLASSIC",
    val appIcon: String = "DEFAULT",
    val displayName: String = "",
    val savedModesJson: String = "{}",
    val customGamesJson: String = "[]",
    val welcomeReceiptId: String? = null,
    val welcomeSentAt: Long = 0L,
    val purchaseVerified: Boolean = false,
    val previewMode: Boolean = false,
    val updatedAt: Long = 0L
)

@Serializable
data class AccountDeleteRequestDto(
    val email: String,
    val tokenHash: String
)

interface AccountSyncApiClient {
    suspend fun syncAccount(request: AccountSyncRequestDto): AccountSyncResponseDto?
    suspend fun deleteAccount(request: AccountDeleteRequestDto): Boolean
}

class HttpUrlConnectionAccountSyncClient(
    private val baseUrl: String = DEFAULT_API_BASE_URL
) : AccountSyncApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun syncAccount(request: AccountSyncRequestDto): AccountSyncResponseDto? =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = "$baseUrl/v1/account/sync"
                require(target.startsWith("https://")) { "HTTPS required" }
                val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("User-Agent", "FpsPal-Android/${BuildConfig.VERSION_NAME}")
                }
                try {
                    val payload = json.encodeToString(AccountSyncRequestDto.serializer(), request)
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                    if (conn.responseCode in 200..299) {
                        val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        json.decodeFromString(AccountSyncResponseDto.serializer(), raw)
                    } else {
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

    override suspend fun deleteAccount(request: AccountDeleteRequestDto): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = "$baseUrl/v1/account"
                require(target.startsWith("https://")) { "HTTPS required" }
                val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                    requestMethod = "DELETE"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("User-Agent", "FpsPal-Android/${BuildConfig.VERSION_NAME}")
                }
                try {
                    val payload = json.encodeToString(AccountDeleteRequestDto.serializer(), request)
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                    conn.responseCode in 200..299
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
        }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://framesafe-api.huseyinyalciinn.workers.dev"
    }
}

class AccountRepository(
    private val apiClient: AccountSyncApiClient
) {
    fun buildTokenHash(localSalt: String, email: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${localSalt.trim()}:${email.trim().lowercase(Locale.ROOT)}".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun syncWithCloud(
        account: ConnectedGoogleAccount,
        localSalt: String,
        tier: MembershipTier,
        activeSku: String,
        eliteTheme: EliteTheme,
        appIcon: String = "DEFAULT",
        purchaseToken: String = "",
        explicitDowngrade: Boolean = false,
        savedModesJson: String = "{}",
        customGamesJson: String = "[]"
    ): AccountSyncResponseDto? {
        val tokenHash = buildTokenHash(localSalt, account.email)
        return apiClient.syncAccount(
            AccountSyncRequestDto(
                email = account.email.trim().lowercase(Locale.ROOT),
                tokenHash = tokenHash,
                displayName = account.displayName,
                tier = tier.name,
                activeSku = activeSku,
                eliteTheme = eliteTheme.name,
                appIcon = appIcon,
                purchaseToken = purchaseToken,
                explicitDowngrade = explicitDowngrade,
                savedModesJson = savedModesJson,
                customGamesJson = customGamesJson
            )
        )
    }

    suspend fun deleteFromCloud(account: ConnectedGoogleAccount, localSalt: String): Boolean {
        val tokenHash = buildTokenHash(localSalt, account.email)
        return apiClient.deleteAccount(
            AccountDeleteRequestDto(
                email = account.email.trim().lowercase(Locale.ROOT),
                tokenHash = tokenHash
            )
        )
    }
}
