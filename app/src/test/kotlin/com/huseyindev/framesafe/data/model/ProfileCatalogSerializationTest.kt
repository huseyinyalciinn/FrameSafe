package com.huseyindev.framesafe.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ProfileCatalogSerializationTest {

    @Test
    fun `decodes PRD catalog JSON with unknown future fields safely`() {
        val sampleJson = """
            {
              "schemaVersion": 1,
              "catalogVersion": "2026.12.13.1",
              "futureExperimentalFlag": true,
              "games": [
                {
                  "id": "pubg_mobile",
                  "packageNames": ["com.tencent.ig"],
                  "title": "PUBG Mobile",
                  "genre": "Battle Royale",
                  "profilesByTier": {
                    "TIER_S": {
                      "cool_battery": {
                        "profileId": "pubg_tier_s_cool_v1",
                        "targetFps": 60,
                        "summary": { "tr": "Uzun maçlarda minimum ısınma", "en": "Minimal heat in long matches" },
                        "settings": [
                          {
                            "key": "graphics",
                            "label": { "tr": "Grafikler", "en": "Graphics" },
                            "value": { "tr": "Akıcı", "en": "Smooth" },
                            "reason": { "tr": "GPU yükünü düşük tutar.", "en": "Keeps GPU load low." }
                          }
                        ],
                        "tips": {
                          "tr": ["Parlaklığı %70 tutun."],
                          "en": ["Keep brightness at 70%."]
                        }
                      }
                    }
                  }
                }
              ],
              "socCatalog": [
                {
                  "id": "sd_8_gen_3",
                  "displayName": "Snapdragon 8 Gen 3",
                  "socModels": ["SM8650"],
                  "gpuPatterns": ["Adreno (TM) 750"],
                  "tier": "TIER_S"
                }
              ],
              "deviceOverrides": [
                {
                  "manufacturer": "xiaomi",
                  "modelPatterns": ["POCO X6 Pro"],
                  "forcedTier": "TIER_A",
                  "thermalNote": {
                    "tr": "Dengeli mod önerilir.",
                    "en": "Balanced mode recommended."
                  }
                }
              ]
            }
        """.trimIndent()

        val catalog = CatalogJsonParser.decodeCatalog(sampleJson)

        assertEquals(1, catalog.schemaVersion)
        assertEquals("2026.12.13.1", catalog.catalogVersion)
        assertEquals(1, catalog.games.size)

        val pubg = catalog.games.first()
        val profile = pubg.profilesByTier[ComfortTier.TIER_S]?.get(ComfortMode.COOL_BATTERY)
        assertNotNull(profile)
        assertEquals("pubg_tier_s_cool_v1", profile!!.profileId)
        assertEquals(60, profile.targetFps)
        assertEquals("Uzun maçlarda minimum ısınma", profile.summary.resolve("tr-TR"))
        assertEquals("Minimal heat in long matches", profile.summary.resolve("en-US"))
        assertEquals(1, profile.settings.size)
        assertEquals("Akıcı", profile.settings.first().value.resolve("tr"))
        assertEquals(listOf("Keep brightness at 70%."), profile.tips.resolve("en"))

        assertEquals(ComfortTier.TIER_A, catalog.deviceOverrides.first().forcedTier)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects invalid schemaVersion below 1`() {
        val invalidJson = """
            {
              "schemaVersion": 0,
              "catalogVersion": "0.0.0"
            }
        """.trimIndent()

        CatalogJsonParser.decodeCatalog(invalidJson)
    }

    @Test
    fun `localized text falls back to non-empty language when target missing`() {
        val trOnly = LocalizedText(tr = "Sadece Türkçe", en = "")
        assertEquals("Sadece Türkçe", trOnly.resolve("en"))

        val enOnly = LocalizedText(tr = "", en = "English Only")
        assertEquals("English Only", enOnly.resolve("tr"))
    }

    @Test
    fun `comfort tier stepDown clamps at TIER_D`() {
        assertEquals(ComfortTier.TIER_A, ComfortTier.TIER_S.stepDown())
        assertEquals(ComfortTier.TIER_B, ComfortTier.TIER_A.stepDown())
        assertEquals(ComfortTier.TIER_C, ComfortTier.TIER_B.stepDown())
        assertEquals(ComfortTier.TIER_D, ComfortTier.TIER_C.stepDown())
        assertEquals(ComfortTier.TIER_D, ComfortTier.TIER_D.stepDown())
    }
}
