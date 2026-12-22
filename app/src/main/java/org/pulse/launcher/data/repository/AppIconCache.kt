package org.pulse.launcher.data.repository

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.pulse.launcher.data.model.AppItem
import org.pulse.launcher.data.model.IconShape

data class IconCacheStats(
    val usedKb: Int,
    val budgetKb: Int,
    val bitmapCount: Int,
    val drawableCount: Int
)

/**
 * Memory-disciplined, KB-budgeted two-tier LRU cache tuned specifically for
 * 3GB RAM devices (e.g. Unisoc T603 / Redmi A3x).
 *
 * - Primary tier caches compact, pre-clamped ImageBitmaps accounted in exact KB
 *   so memory overhead stays strictly within 6 MB on 3GB / low-RAM devices.
 * - Secondary raw Drawable tier is strictly capped (12 entries) and purged
 *   first whenever the Activity leaves foreground to avoid pinning heavy APKs.
 */
@Stable
class AppIconCache(private val context: Context) {

    companion object {
        private const val MIN_ICON_PX = 32
        private const val MAX_ICON_PX = 128
        private const val UNIFIED_LOW_RAM_PX = 80
        private const val LOW_RAM_BUDGET_KB = 2560       // 2.5 MB strict cap on <= 3GB / low-RAM
        private const val STANDARD_BUDGET_KB = 6144      // 6 MB on higher RAM
        private const val UI_HIDDEN_TRIM_KB = 384        // ~15 icons (dock + first screen) while multitasking
        private const val BACKGROUND_TRIM_KB = 192       // ~7 dock icons under background pressure

        private val GRAYSCALE_FILTER: ColorMatrixColorFilter by lazy {
            ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        }

        fun computeCacheBudgetKb(memoryClassMb: Int, isLowRamDevice: Boolean): Int {
            return if (isLowRamDevice || memoryClassMb <= 256) {
                LOW_RAM_BUDGET_KB
            } else {
                STANDARD_BUDGET_KB
            }
        }

        /**
         * Buckets common icon sizes (dock, drawer, preview, search) into one shared bitmap
         * resolution so each app is cached ONCE instead of 3-4 separate copies.
         */
        fun canonicalSizePx(requestedPx: Int): Int {
            val clamped = requestedPx.coerceIn(MIN_ICON_PX, MAX_ICON_PX)
            return if (clamped <= 96) UNIFIED_LOW_RAM_PX else MAX_ICON_PX
        }

        fun buildKey(
            packageName: String,
            activityName: String,
            pixelSize: Int,
            effectivePack: String,
            customDrawableName: String?,
            monochrome: Boolean,
            iconShape: IconShape
        ): String {
            val bucket = canonicalSizePx(pixelSize)
            val monoFlag = if (monochrome) 1 else 0
            return "$packageName/$activityName:$bucket:$effectivePack:${customDrawableName.orEmpty()}:m$monoFlag:${iconShape.name}"
        }
    }

    val budgetKb: Int = run {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memClass = am?.memoryClass ?: 192
        val lowRam = am?.isLowRamDevice ?: true
        computeCacheBudgetKb(memClass, lowRam)
    }

    private val rawDrawableLimit = if (budgetKb <= LOW_RAM_BUDGET_KB) 4 else 12
    private val drawableCache = object : LruCache<String, Drawable>(rawDrawableLimit) {}

    private data class CachedBitmap(
        val imageBitmap: ImageBitmap,
        val sizeKb: Int
    )

    private val bitmapCache = object : LruCache<String, CachedBitmap>(budgetKb) {
        override fun sizeOf(key: String, value: CachedBitmap): Int = value.sizeKb
    }

    private var iconPackManager: IconPackManager? = null

    fun setIconPackManager(manager: IconPackManager) {
        this.iconPackManager = manager
        clearCache()
    }

    fun getIconPackManager(): IconPackManager? = iconPackManager

    private fun buildBitmapKey(
        packageName: String,
        activityName: String,
        pixelSize: Int,
        customDrawableName: String?,
        customPackPackage: String?,
        monochrome: Boolean,
        iconShape: IconShape
    ): String {
        val effectivePack = customPackPackage ?: iconPackManager?.getCurrentPackPackage().orEmpty()
        return buildKey(
            packageName = packageName,
            activityName = activityName,
            pixelSize = pixelSize,
            effectivePack = effectivePack,
            customDrawableName = customDrawableName,
            monochrome = monochrome,
            iconShape = iconShape
        )
    }

    private fun buildShapePath(iconShape: IconShape, sizePx: Float): Path? {
        return when (iconShape) {
            IconShape.FREEFORM -> null
            IconShape.CIRCLE -> Path().apply {
                addOval(0f, 0f, sizePx, sizePx, Path.Direction.CW)
            }
            IconShape.SQUIRCLE -> Path().apply {
                val r = sizePx * 0.35f
                addRoundRect(0f, 0f, sizePx, sizePx, r, r, Path.Direction.CW)
            }
            IconShape.ROUNDED_SQUARE -> Path().apply {
                val r = sizePx * 0.25f
                addRoundRect(0f, 0f, sizePx, sizePx, r, r, Path.Direction.CW)
            }
            IconShape.TEARDROP -> Path().apply {
                val r = sizePx * 0.5f
                val c = sizePx * 0.085f
                val radii = floatArrayOf(r, r, r, r, r, r, c, c)
                addRoundRect(0f, 0f, sizePx, sizePx, radii, Path.Direction.CW)
            }
            IconShape.HEXAGON -> Path().apply {
                moveTo(sizePx * 0.5f, 0f)
                lineTo(sizePx, sizePx * 0.25f)
                lineTo(sizePx, sizePx * 0.75f)
                lineTo(sizePx * 0.5f, sizePx)
                lineTo(0f, sizePx * 0.75f)
                lineTo(0f, sizePx * 0.25f)
                close()
            }
            IconShape.OCTAGON -> Path().apply {
                val c = sizePx * 0.2929f
                moveTo(c, 0f)
                lineTo(sizePx - c, 0f)
                lineTo(sizePx, c)
                lineTo(sizePx, sizePx - c)
                lineTo(sizePx - c, sizePx)
                lineTo(c, sizePx)
                lineTo(0f, sizePx - c)
                lineTo(0f, c)
                close()
            }
            IconShape.DIAMOND -> Path().apply {
                moveTo(sizePx * 0.5f, 0f)
                lineTo(sizePx, sizePx * 0.5f)
                lineTo(sizePx * 0.5f, sizePx)
                lineTo(0f, sizePx * 0.5f)
                close()
            }
        }
    }

    fun evictPackage(packageName: String) {
        val prefix = "$packageName/"
        synchronized(bitmapCache) {
            val keys = bitmapCache.snapshot().keys.filter { it.startsWith(prefix) }
            keys.forEach { bitmapCache.remove(it) }
        }
        synchronized(drawableCache) {
            val keys = drawableCache.snapshot().keys.filter { it.startsWith(prefix) }
            keys.forEach { drawableCache.remove(it) }
        }
    }

    /**
     * Instant O(1) lookup without triggering I/O or Binder calls.
     */
    fun peekBitmap(
        packageName: String,
        activityName: String = "",
        pixelSize: Int,
        customDrawableName: String? = null,
        customPackPackage: String? = null,
        monochrome: Boolean = false,
        iconShape: IconShape = IconShape.FREEFORM
    ): ImageBitmap? {
        val key = buildBitmapKey(
            packageName = packageName,
            activityName = activityName,
            pixelSize = pixelSize,
            customDrawableName = customDrawableName,
            customPackPackage = customPackPackage,
            monochrome = monochrome,
            iconShape = iconShape
        )
        synchronized(bitmapCache) {
            return bitmapCache.get(key)?.imageBitmap
        }
    }

    /**
     * Bounded, low-contention cache warmup (designed for Unisoc T603 in-order Cortex-A55 cores).
     * Pre-bakes shape mask & monochrome desaturation once on IO so UI draws pure textured quads.
     */
    suspend fun preloadIcons(
        apps: List<AppItem>,
        pixelSize: Int,
        monochrome: Boolean = true,
        globalShape: IconShape = IconShape.CIRCLE,
        maxCount: Int = 64
    ) = withContext(Dispatchers.IO) {
        val targetList = if (apps.size > maxCount) apps.take(maxCount) else apps
        val coroutineContext = currentCoroutineContext()
        try {
            for (app in targetList) {
                coroutineContext.ensureActive()
                val shape = app.customShape ?: globalShape
                if (peekBitmap(
                        packageName = app.packageName,
                        activityName = app.activityName,
                        pixelSize = pixelSize,
                        customDrawableName = app.customIconDrawableName,
                        customPackPackage = app.customIconPackPackage,
                        monochrome = monochrome,
                        iconShape = shape
                    ) == null
                ) {
                    getBitmap(
                        packageName = app.packageName,
                        activityName = app.activityName,
                        pixelSize = pixelSize,
                        customDrawableName = app.customIconDrawableName,
                        customPackPackage = app.customIconPackPackage,
                        monochrome = monochrome,
                        iconShape = shape
                    )
                }
            }
        } finally {
            synchronized(drawableCache) { drawableCache.evictAll() }
        }
    }

    /**
     * Returns pre-rendered, pre-masked, optionally pre-desaturated ImageBitmap sized
     * strictly to clamped display bounds. Eliminates per-frame clip paths and color matrices.
     */
    fun getBitmap(
        packageName: String,
        activityName: String = "",
        pixelSize: Int,
        customDrawableName: String? = null,
        customPackPackage: String? = null,
        monochrome: Boolean = false,
        iconShape: IconShape = IconShape.FREEFORM
    ): ImageBitmap? {
        val clampedPx = canonicalSizePx(pixelSize)
        val key = buildBitmapKey(
            packageName = packageName,
            activityName = activityName,
            pixelSize = clampedPx,
            customDrawableName = customDrawableName,
            customPackPackage = customPackPackage,
            monochrome = monochrome,
            iconShape = iconShape
        )
        synchronized(bitmapCache) {
            val cached = bitmapCache.get(key)
            if (cached != null) return cached.imageBitmap
        }

        val drawable = getIcon(packageName, activityName, customDrawableName, customPackPackage) ?: return null
        return try {
            val sizeF = clampedPx.toFloat()
            val rawBmp = (drawable as? BitmapDrawable)?.bitmap
            val canUseRawDirectly = rawBmp != null &&
                !rawBmp.isRecycled &&
                rawBmp.config != Bitmap.Config.HARDWARE &&
                rawBmp.width > 0 &&
                rawBmp.height > 0

            val finalBitmap = if (!monochrome &&
                iconShape == IconShape.FREEFORM &&
                canUseRawDirectly &&
                rawBmp.width <= clampedPx &&
                rawBmp.height <= clampedPx &&
                rawBmp.config == Bitmap.Config.ARGB_8888 &&
                !rawBmp.isMutable
            ) {
                rawBmp
            } else {
                var tempSource: Bitmap? = null
                val sourceForShader: Bitmap = if (canUseRawDirectly) {
                    rawBmp
                } else {
                    Bitmap.createBitmap(clampedPx, clampedPx, Bitmap.Config.ARGB_8888).also {
                        tempSource = it
                        val srcCanvas = AndroidCanvas(it)
                        drawable.setBounds(0, 0, clampedPx, clampedPx)
                        drawable.draw(srcCanvas)
                    }
                }

                val output = Bitmap.createBitmap(clampedPx, clampedPx, Bitmap.Config.ARGB_8888)
                val outCanvas = AndroidCanvas(output)
                val shader = BitmapShader(sourceForShader, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                if (sourceForShader.width != clampedPx || sourceForShader.height != clampedPx) {
                    val scaleMatrix = Matrix().apply {
                        setScale(sizeF / sourceForShader.width.toFloat(), sizeF / sourceForShader.height.toFloat())
                    }
                    shader.setLocalMatrix(scaleMatrix)
                }

                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    this.shader = shader
                    if (monochrome) {
                        colorFilter = GRAYSCALE_FILTER
                    }
                }

                val path = buildShapePath(iconShape, sizeF)
                if (path != null) {
                    outCanvas.drawPath(path, paint)
                } else {
                    outCanvas.drawRect(0f, 0f, sizeF, sizeF, paint)
                }

                paint.shader = null
                tempSource?.recycle()
                output
            }

            finalBitmap.prepareToDraw()
            val sizeKb = (finalBitmap.allocationByteCount / 1024).coerceAtLeast(1)
            val imageBitmap = finalBitmap.asImageBitmap()
            synchronized(bitmapCache) {
                bitmapCache.put(key, CachedBitmap(imageBitmap, sizeKb))
            }
            imageBitmap
        } catch (_: Throwable) {
            null
        }
    }

    fun getIcon(
        packageName: String,
        activityName: String = "",
        customDrawableName: String? = null,
        customPackPackage: String? = null
    ): Drawable? {
        val effectivePack = customPackPackage ?: iconPackManager?.getCurrentPackPackage().orEmpty()
        val cacheKey = "$packageName/$activityName:$effectivePack:${customDrawableName.orEmpty()}"
        synchronized(drawableCache) {
            val cached = drawableCache.get(cacheKey)
            if (cached != null) return cached
        }

        // 1. Custom icon explicitly chosen for this app
        if (!customDrawableName.isNullOrBlank()) {
            val customDrawable = iconPackManager?.getDrawableByName(
                packPackage = effectivePack,
                drawableName = customDrawableName
            )
            if (customDrawable != null) {
                synchronized(drawableCache) { drawableCache.put(cacheKey, customDrawable) }
                return customDrawable
            }
        }

        // 2. Active icon pack (e.g. Lawnicons)
        val iconPackDrawable = iconPackManager?.getIcon(packageName, activityName)
        if (iconPackDrawable != null) {
            synchronized(drawableCache) { drawableCache.put(cacheKey, iconPackDrawable) }
            return iconPackDrawable
        }

        // 3. System icon fallback
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val drawable = pm.getApplicationIcon(appInfo)
            synchronized(drawableCache) { drawableCache.put(cacheKey, drawable) }
            drawable
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Aggressive tiered Android 14-16 memory trim strategy for ultra-low RAM footprint:
     * - UI hidden (level >= 20): Drop raw drawables immediately and shrink bitmap cache to ~384 KB
     *   (dock + first drawer row) so multitasking apps keep maximum free RAM.
     * - Background pressure (level >= 40): Trim bitmap cache to ~192 KB (dock icons only).
     */
    fun trimOnMemoryLevel(level: Int) {
        synchronized(drawableCache) { drawableCache.evictAll() }
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                synchronized(bitmapCache) { bitmapCache.trimToSize(BACKGROUND_TRIM_KB) }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                synchronized(bitmapCache) { bitmapCache.trimToSize(UI_HIDDEN_TRIM_KB) }
            }
        }
    }

    fun getStats(): IconCacheStats {
        synchronized(bitmapCache) {
            return IconCacheStats(
                usedKb = bitmapCache.size(),
                budgetKb = budgetKb,
                bitmapCount = bitmapCache.snapshot().size,
                drawableCount = drawableCache.size()
            )
        }
    }

    fun clearCache() {
        synchronized(bitmapCache) { bitmapCache.evictAll() }
        synchronized(drawableCache) { drawableCache.evictAll() }
    }

    fun trimToSize(maxSizeKb: Int) {
        synchronized(drawableCache) { drawableCache.evictAll() }
        synchronized(bitmapCache) { bitmapCache.trimToSize(maxSizeKb.coerceAtLeast(128)) }
    }
}
