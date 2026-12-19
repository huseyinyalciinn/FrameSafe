package com.huseyindev.framesafe.data.beast

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * C1 Play Store Flavor Isolation gate: verifies that `src/main` and `src/play`
 * contain ZERO privileged shell strings, OEM throttler/antivirus package names,
 * or `beast_rules_v1.json`.
 */
class PlayFlavorC1IsolationTest {

    private val forbiddenTokens = listOf(
        "pm disable-user",
        "disable-user",
        "device_config",
        "devicesecurity",
        "game.gos",
        "smartfpsadjuster",
        "verifier_timeout",
        "am kill-all",
        "rikka.shizuku"
    )

    private fun resolveAppDir(): File {
        val candidates = listOf(File("src/main"), File("app/src/main"))
        val mainDir = candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate app/src/main directory")
        return mainDir.absoluteFile.parentFile!!.parentFile!!
    }

    @Test
    fun `play flavor source sets contain zero privileged Beast Mode strings or rules asset`() {
        val appDir = resolveAppDir()
        assertFalse(
            "beast_rules_v1.json must NOT exist in src/main/assets",
            File(appDir, "src/main/assets/beast_rules_v1.json").exists()
        )
        assertFalse(
            "beast_rules_v1.json must NOT exist in src/play/assets",
            File(appDir, "src/play/assets/beast_rules_v1.json").exists()
        )

        val scanRoots = listOf(File(appDir, "src/main"), File(appDir, "src/play"))
            .filter { it.isDirectory }
        val violations = mutableListOf<String>()

        for (root in scanRoots) {
            root.walkTopDown()
                .filter { it.isFile && it.extension in setOf("kt", "java", "xml", "json") }
                .forEach { file ->
                    val content = file.readText(Charsets.UTF_8)
                    for (token in forbiddenTokens) {
                        if (content.contains(token, ignoreCase = true)) {
                            violations += "${file.relativeTo(appDir)} contains '$token'"
                        }
                    }
                }
        }

        assertTrue(
            "Play flavor C1 isolation violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }
}
