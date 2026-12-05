package com.mhmdwaelanwr.keyviora

import org.junit.Assert.*
import org.junit.Test

class ControlPresetTest {
    @Test fun everyPresetHasThreeGesturesAndSixValidQuickActions() {
        assertEquals(5, ControlPresets.all.size)
        val supported = TouchActionCatalog.actions.map { it.key }.toSet()
        for (preset in ControlPresets.all) {
            assertEquals(3, preset.gestures.size)
            assertEquals(6, preset.quick.size)
            assertTrue((preset.gestures + preset.quick).all { it in supported })
            assertTrue("Every preset has a menu gesture", "MENU" in preset.gestures)
            assertFalse("No preset hides the only floating control", "HIDE" in preset.gestures)
        }
    }

    @Test fun everydayPreservesExistingDefaults() {
        val preset = ControlPresets.all.first()
        assertEquals(listOf("MENU", "SCREENSHOT", "LOCK"), preset.gestures)
        assertEquals(TouchPrefs.quickDefaults.toList(), preset.quick)
    }

    @Test fun singleTapIsInstantOnlyWhenDoubleTapIsExplicitlyDisabled() {
        assertTrue(ControlPresets.instantSingle("NONE"))
        assertFalse(ControlPresets.instantSingle("SCREENSHOT"))
        assertFalse(ControlPresets.instantSingle(null))
        assertFalse(ControlPresets.instantSingle("invalid"))
    }
}
