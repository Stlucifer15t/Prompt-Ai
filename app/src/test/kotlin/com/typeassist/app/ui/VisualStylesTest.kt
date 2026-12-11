package com.typeassist.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class VisualStylesTest {
    @Test
    fun existingPreferencesStillSelectTheirLayouts() {
        assertEquals("visual_style", VisualStyles.PREFERENCE_KEY)
        assertEquals(VisualStyle.Graphite, VisualStyles.forId("default"))
        assertEquals(VisualStyle.Soft, VisualStyles.forId("soft"))
        assertEquals(VisualStyle.Sharp, VisualStyles.forId("sharp"))
        assertEquals("sharp", VisualStyles.sanitize("Sharp"))
        assertEquals("default", VisualStyles.sanitize(null))
        assertEquals("default", VisualStyles.sanitize("missing-style"))
    }
}
