package com.huseyindev.framesafe.data.prefs

import com.huseyindev.framesafe.data.model.LocalizedText
import com.huseyindev.framesafe.ui.common.resolveLanguageCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class RecipeChecklistCodecTest {

    @Test
    fun `toggle adds and removes items scoped by profileId`() {
        val initial = emptySet<String>()
        val afterAdd = RecipeChecklistCodec.toggle(initial, "pubg_b_bal", "graphics")
        assertTrue(RecipeChecklistCodec.isChecked(afterAdd, "pubg_b_bal", "graphics"))
        assertFalse(RecipeChecklistCodec.isChecked(afterAdd, "pubg_a_bal", "graphics"))

        val afterRemove = RecipeChecklistCodec.toggle(afterAdd, "pubg_b_bal", "graphics")
        assertFalse(RecipeChecklistCodec.isChecked(afterRemove, "pubg_b_bal", "graphics"))
    }

    @Test
    fun `checkedCountForProfile counts only keys belonging to that profile`() {
        var entries = emptySet<String>()
        entries = RecipeChecklistCodec.toggle(entries, "pubg_b_bal", "graphics")
        entries = RecipeChecklistCodec.toggle(entries, "pubg_b_bal", "fps")
        entries = RecipeChecklistCodec.toggle(entries, "codm_b_bal", "graphics")

        val count = RecipeChecklistCodec.checkedCountForProfile(
            checkedEntries = entries,
            profileId = "pubg_b_bal",
            settingKeys = listOf("graphics", "fps", "shadows")
        )
        assertEquals(2, count)
    }

    @Test
    fun `clearForProfile removes only entries for target profile`() {
        var entries = emptySet<String>()
        entries = RecipeChecklistCodec.toggle(entries, "pubg_b_bal", "graphics")
        entries = RecipeChecklistCodec.toggle(entries, "codm_b_bal", "graphics")

        val cleared = RecipeChecklistCodec.clearForProfile(entries, "pubg_b_bal")
        assertFalse(RecipeChecklistCodec.isChecked(cleared, "pubg_b_bal", "graphics"))
        assertTrue(RecipeChecklistCodec.isChecked(cleared, "codm_b_bal", "graphics"))
    }

    @Test
    fun `AppLanguage parses stored codes safely`() {
        assertEquals(AppLanguage.TURKISH, AppLanguage.fromStored("tr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStored("EN"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromStored("id"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromStored("in"))
        assertEquals(AppLanguage.PORTUGUESE_BR, AppLanguage.fromStored("pt-BR"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromStored("es"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromStored("es-419"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("unknown"))
    }

    @Test
    fun `resolveLanguageCode maps Wave 2 locales and falls back catalog text to English`() {
        assertEquals("id", resolveLanguageCode(AppLanguage.SYSTEM, Locale.forLanguageTag("id-ID")))
        assertEquals("id", resolveLanguageCode(AppLanguage.SYSTEM, Locale.forLanguageTag("in-ID")))
        assertEquals("pt-BR", resolveLanguageCode(AppLanguage.SYSTEM, Locale.forLanguageTag("pt-BR")))
        assertEquals("es", resolveLanguageCode(AppLanguage.SYSTEM, Locale.forLanguageTag("es-MX")))
        assertEquals("tr", resolveLanguageCode(AppLanguage.SYSTEM, Locale.forLanguageTag("tr-TR")))
        assertEquals("en", resolveLanguageCode(AppLanguage.SYSTEM, Locale.forLanguageTag("vi-VN")))

        val sample = LocalizedText(tr = "Düşük", en = "Low")
        assertEquals("Düşük", sample.resolve("tr"))
        assertEquals("Low", sample.resolve("id"))
        assertEquals("Low", sample.resolve("pt-BR"))
        assertEquals("Low", sample.resolve("es"))
    }
}
