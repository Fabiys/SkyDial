package com.chronocraft.clockwidget.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockStyleConfigTest {

    @Test
    fun allThirtySixClockStylesHaveValidDefaults() {
        assertEquals(36, ClockStyle.entries.size)
        ClockStyle.entries.forEach { style ->
            val cfg = style.defaultConfig()
            assertEquals(style, cfg.style)
            assertTrue("Alpha out of bounds for $style", cfg.backgroundAlpha in 0f..1f)
            assertTrue("Scale out of bounds for $style", cfg.scale in 0.75f..1.25f)
            assertTrue("Title must not be blank for $style", style.titleRu.isNotBlank())
        }
    }

    @Test
    fun allCategoriesAreRepresented() {
        val usedCategories = ClockStyle.entries.map { it.category }.toSet()
        assertTrue(ClockCategory.DIGITAL in usedCategories)
        assertTrue(ClockCategory.ANALOG in usedCategories)
        assertTrue(ClockCategory.RETRO in usedCategories)
        assertTrue(ClockCategory.NEON in usedCategories)
        assertTrue(ClockCategory.TYPOGRAPHY in usedCategories)
    }

    @Test
    fun colorPresetsArePopulated() {
        assertTrue(ClockColorPresets.all.size >= 10)
        assertTrue(ClockColorPresets.all.any { it.useDynamic })
    }
}
