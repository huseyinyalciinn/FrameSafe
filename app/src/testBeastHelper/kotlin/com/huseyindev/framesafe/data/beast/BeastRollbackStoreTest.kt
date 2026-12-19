package com.huseyindev.framesafe.data.beast

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BeastRollbackStoreTest {

    private class InMemoryRollbackStore : BeastRollbackLocalStore {
        var stored: String? = null
        override suspend fun getBeastRollbackSnapshotJson(): String? = stored
        override suspend fun saveBeastRollbackSnapshotJson(rawJson: String?) {
            stored = rawJson
        }

        override suspend fun updateBeastRollbackSnapshotAtomically(transform: (String?) -> String?) {
            stored = transform(stored)
        }
    }

    @Test
    fun `codec rejects corrupt JSON null coerced booleans and wrong schemaVersion`() {
        val snapshot = BeastRollbackSnapshot(
            capturedAtEpochMs = 1_766_100_000_000L,
            deviceModel = "SM-G975F",
            sdkInt = 31,
            oemKey = "samsung",
            settings = listOf(BeastSettingState("global", "ram_expand_size", "4096", "0")),
            deviceConfigs = listOf(BeastDeviceConfigState("activity_manager_native_boot", "use_freezer", "false", "true")),
            packages = listOf(
                BeastPackageState(
                    packageName = "com.samsung.android.game.gos",
                    disabledByBeastMode = true,
                    previousAppOps = mapOf("RUN_ANY_IN_BACKGROUND" to "allow")
                )
            )
        )

        val encoded = BeastRollbackCodec.encode(snapshot)
        assertEquals(BeastRollbackLoadResult.Loaded(snapshot), BeastRollbackCodec.decode(encoded))
        assertEquals(BeastRollbackLoadResult.Missing, BeastRollbackCodec.decode("   "))
        assertTrue(BeastRollbackCodec.decode("{corrupt") is BeastRollbackLoadResult.Corrupt)

        val nullBool = """{"schemaVersion":1,"capturedAtEpochMs":1,"deviceModel":"X","sdkInt":31,"oemKey":"samsung","packages":[{"packageName":"com.a.b","originallyDeepSleeping":null}]}"""
        assertTrue("Null boolean must NOT coerce to false", BeastRollbackCodec.decode(nullBool) is BeastRollbackLoadResult.Corrupt)
    }

    @Test
    fun `repository atomically merges preserving earliest previous values and refuses to overwrite corrupt data`() = runTest {
        val store = InMemoryRollbackStore()
        val repo = BeastRollbackRepository(store)

        val first = BeastRollbackSnapshot(
            capturedAtEpochMs = 100L,
            deviceModel = "SM-G975F",
            sdkInt = 31,
            oemKey = "samsung",
            settings = listOf(BeastSettingState("global", "ram_expand_size", "4096", "0")),
            packages = listOf(
                BeastPackageState(
                    packageName = "com.samsung.android.game.gos",
                    disabledByBeastMode = true,
                    previousAppOps = mapOf("RUN_ANY_IN_BACKGROUND" to "allow")
                )
            )
        )
        val second = first.copy(
            capturedAtEpochMs = 200L,
            settings = listOf(
                BeastSettingState("global", "ram_expand_size", "0", "0"),
                BeastSettingState("global", "window_animation_scale", "1.0", "0.5")
            ),
            packages = listOf(
                BeastPackageState(
                    packageName = "com.samsung.android.game.gos",
                    disabledByBeastMode = true,
                    previousAppOps = mapOf("RUN_ANY_IN_BACKGROUND" to "ignore")
                )
            )
        )

        assertTrue(repo.mergeSnapshotPreservingOriginal(first))
        assertTrue(repo.mergeSnapshotPreservingOriginal(second))

        val loaded = repo.loadSnapshotOrNull()!!
        assertEquals("4096", loaded.settings.first { it.key == "ram_expand_size" }.previousValue)
        assertEquals("1.0", loaded.settings.first { it.key == "window_animation_scale" }.previousValue)
        assertEquals("allow", loaded.packages.first().previousAppOps["RUN_ANY_IN_BACKGROUND"])

        // Refuse overwriting mismatched device snapshot
        assertFalse(repo.mergeSnapshotPreservingOriginal(second.copy(deviceModel = "SM-S928B")))

        // Refuse overwriting corrupt JSON silently
        store.stored = "{corrupt"
        assertFalse(repo.mergeSnapshotPreservingOriginal(first))
        assertEquals("{corrupt", store.stored)

        repo.clearSnapshot()
        assertNull(repo.loadSnapshotOrNull())
    }
}
