package org.pulse.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.repository.AppIconCache

class AppIconCacheTest {

    @Test
    fun testLowRam3GbDeviceCapsBitmapCacheTo2_5Mb() {
        assertEquals(2560, AppIconCache.computeCacheBudgetKb(memoryClassMb = 192, isLowRamDevice = true))
        assertEquals(2560, AppIconCache.computeCacheBudgetKb(memoryClassMb = 256, isLowRamDevice = false))
    }

    @Test
    fun testHighRamDevicePermits6MbCache() {
        assertEquals(6144, AppIconCache.computeCacheBudgetKb(memoryClassMb = 512, isLowRamDevice = false))
    }

    @Test
    fun testPreBakedKeySeparatesMonochromeAndShapeAndUnifiesSizeBucket() {
        val circleMono = AppIconCache.buildKey("com.test", "Main", 84, "", null, monochrome = true, iconShape = IconShape.CIRCLE)
        val circleDock = AppIconCache.buildKey("com.test", "Main", 77, "", null, monochrome = true, iconShape = IconShape.CIRCLE)
        val circlePreview = AppIconCache.buildKey("com.test", "Main", 49, "", null, monochrome = true, iconShape = IconShape.CIRCLE)
        val circleColor = AppIconCache.buildKey("com.test", "Main", 84, "", null, monochrome = false, iconShape = IconShape.CIRCLE)
        val octagonMono = AppIconCache.buildKey("com.test", "Main", 84, "", null, monochrome = true, iconShape = IconShape.OCTAGON)

        // Dock, Drawer, and Preview all share ONE cached bitmap per app
        assertEquals(circleMono, circleDock)
        assertEquals(circleMono, circlePreview)
        assertNotEquals(circleMono, circleColor)
        assertNotEquals(circleMono, octagonMono)
        assertEquals(80, AppIconCache.canonicalSizePx(49))
        assertEquals(128, AppIconCache.canonicalSizePx(160))
    }
}
