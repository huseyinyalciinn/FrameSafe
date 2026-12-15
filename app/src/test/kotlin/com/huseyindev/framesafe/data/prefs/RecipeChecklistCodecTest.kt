package com.huseyindev.framesafe.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("unknown"))
    }
}
