package org.pulse.launcher

import org.junit.Assert.assertEquals
import org.junit.Test
import org.pulse.launcher.data.repository.IconPackManager

class IconPackManagerTest {

    @Test
    fun testDefaultConstants() {
        assertEquals("", IconPackManager.ICON_PACK_SYSTEM)
        assertEquals("pulse.monochrome", IconPackManager.ICON_PACK_MONOCHROME)
    }

    @Test
    fun testComponentKeyCleaning() {
        val raw = "ComponentInfo{com.google.android.youtube/com.google.android.youtube.HomeActivity}"
        var clean = raw.trim()
        if (clean.startsWith("ComponentInfo{") && clean.endsWith("}")) {
            clean = clean.substring("ComponentInfo{".length, clean.length - 1)
        }
        assertEquals("com.google.android.youtube/com.google.android.youtube.HomeActivity", clean)
    }
}
