package com.huseyindev.framesafe.data.beast

import kotlinx.serialization.json.Json

/**
 * Pure-Kotlin strict JSON codec for persisting and restoring pre-maintenance rollback snapshots.
 * `coerceInputValues = false` prevents corrupt null booleans (like `originallyDeepSleeping`)
 * from silently coercing to `false`.
 */
object BeastRollbackCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = false
    }

    fun encode(snapshot: BeastRollbackSnapshot): String {
        return json.encodeToString(BeastRollbackSnapshot.serializer(), snapshot)
    }

    fun decode(rawJson: String?): BeastRollbackLoadResult {
        if (rawJson.isNullOrBlank()) return BeastRollbackLoadResult.Missing
        return runCatching {
            val decoded = json.decodeFromString(BeastRollbackSnapshot.serializer(), rawJson)
            if (decoded.schemaVersion == 1) {
                BeastRollbackLoadResult.Loaded(decoded)
            } else {
                BeastRollbackLoadResult.Corrupt(rawJson.length)
            }
        }.getOrElse {
            BeastRollbackLoadResult.Corrupt(rawJson.length)
        }
    }
}

/**
 * Repository guarding the pre-maintenance device snapshot for 1-tap full rollback.
 * Preserves earliest captured previous values per setting/device_config/package while
 * refusing to overwrite a corrupt snapshot silently.
 */
class BeastRollbackRepository(
    private val localStore: BeastRollbackLocalStore
) {
    suspend fun loadResult(): BeastRollbackLoadResult {
        return BeastRollbackCodec.decode(localStore.getBeastRollbackSnapshotJson())
    }

    suspend fun loadSnapshotOrNull(): BeastRollbackSnapshot? {
        return (loadResult() as? BeastRollbackLoadResult.Loaded)?.snapshot
    }

    /**
     * Atomically merges new entries into an existing snapshot (preserving the earliest
     * recorded `previousValue` for any already-captured key or package) or stores [incoming]
     * if none exists. Never overwrites a corrupt snapshot — returns `false` on corruption.
     */
    suspend fun mergeSnapshotPreservingOriginal(incoming: BeastRollbackSnapshot): Boolean {
        var applied = false
        localStore.updateBeastRollbackSnapshotAtomically { currentRaw ->
            when (val current = BeastRollbackCodec.decode(currentRaw)) {
                BeastRollbackLoadResult.Missing -> {
                    applied = true
                    BeastRollbackCodec.encode(incoming)
                }
                is BeastRollbackLoadResult.Corrupt -> {
                    applied = false
                    currentRaw
                }
                is BeastRollbackLoadResult.Loaded -> {
                    val base = current.snapshot
                    if (base.deviceModel != incoming.deviceModel ||
                        base.sdkInt != incoming.sdkInt ||
                        base.oemKey != incoming.oemKey
                    ) {
                        applied = false
                        currentRaw
                    } else {
                        val merged = mergeSnapshots(base, incoming)
                        applied = true
                        BeastRollbackCodec.encode(merged)
                    }
                }
            }
        }
        return applied
    }

    suspend fun clearSnapshot() {
        localStore.saveBeastRollbackSnapshotJson(null)
    }

    private fun mergeSnapshots(
        base: BeastRollbackSnapshot,
        incoming: BeastRollbackSnapshot
    ): BeastRollbackSnapshot {
        val settingsByKey = LinkedHashMap<Pair<String, String>, BeastSettingState>()
        base.settings.forEach { settingsByKey[it.namespace to it.key] = it }
        incoming.settings.forEach { entry ->
            val key = entry.namespace to entry.key
            val existing = settingsByKey[key]
            settingsByKey[key] = if (existing == null) entry else existing.copy(appliedValue = entry.appliedValue)
        }

        val configsByKey = LinkedHashMap<Pair<String, String>, BeastDeviceConfigState>()
        base.deviceConfigs.forEach { configsByKey[it.namespace to it.key] = it }
        incoming.deviceConfigs.forEach { entry ->
            val key = entry.namespace to entry.key
            val existing = configsByKey[key]
            configsByKey[key] = if (existing == null) entry else existing.copy(appliedValue = entry.appliedValue)
        }

        val pkgsByName = LinkedHashMap<String, BeastPackageState>()
        base.packages.forEach { pkgsByName[it.packageName] = it }
        incoming.packages.forEach { entry ->
            val existing = pkgsByName[entry.packageName]
            if (existing == null) {
                pkgsByName[entry.packageName] = entry
            } else {
                val mergedOps = LinkedHashMap<String, String>(existing.previousAppOps)
                entry.previousAppOps.forEach { (op, prevMode) -> mergedOps.putIfAbsent(op, prevMode) }
                pkgsByName[entry.packageName] = existing.copy(
                    disabledByBeastMode = existing.disabledByBeastMode || entry.disabledByBeastMode,
                    previousAppOps = mergedOps
                )
            }
        }

        return base.copy(
            requiresRebootToRestoreSwap = base.requiresRebootToRestoreSwap || incoming.requiresRebootToRestoreSwap,
            settings = settingsByKey.values.toList(),
            deviceConfigs = configsByKey.values.toList(),
            packages = pkgsByName.values.toList()
        )
    }
}
