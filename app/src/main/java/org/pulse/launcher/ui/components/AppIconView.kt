package org.pulse.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.pulse.launcher.data.model.IconShape
import org.pulse.launcher.data.repository.AppIconCache
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.PulseTokens
import java.util.Locale
import kotlin.math.roundToInt

val HexagonShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w, h * 0.25f)
    lineTo(w, h * 0.75f)
    lineTo(w * 0.5f, h)
    lineTo(0f, h * 0.75f)
    lineTo(0f, h * 0.25f)
    close()
}

val OctagonShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = w * 0.2929f
    moveTo(c, 0f)
    lineTo(w - c, 0f)
    lineTo(w, c)
    lineTo(w, h - c)
    lineTo(w - c, h)
    lineTo(c, h)
    lineTo(0f, h - c)
    lineTo(0f, c)
    close()
}

val DiamondShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w, h * 0.5f)
    lineTo(w * 0.5f, h)
    lineTo(0f, h * 0.5f)
    close()
}

fun getIconShapeClip(iconShape: IconShape, size: Dp): Shape {
    return when (iconShape) {
        IconShape.CIRCLE -> CircleShape
        IconShape.SQUIRCLE -> RoundedCornerShape(size * 0.35f)
        IconShape.ROUNDED_SQUARE -> RoundedCornerShape(PulseTokens.Radius.card)
        IconShape.TEARDROP -> RoundedCornerShape(
            topStart = size * 0.5f,
            topEnd = size * 0.5f,
            bottomEnd = size * 0.5f,
            bottomStart = PulseTokens.Space.xxs
        )
        IconShape.HEXAGON -> HexagonShape
        IconShape.OCTAGON -> OctagonShape
        IconShape.DIAMOND -> DiamondShape
        IconShape.FREEFORM -> RectangleShape
    }
}

/**
 * Pure skippable Composable taking primitive icon attributes directly so Compose
 * never recomposes grid items when unrelated LauncherSettings change.
 */
@Composable
fun AppIconView(
    packageName: String,
    label: String,
    iconCache: AppIconCache,
    modifier: Modifier = Modifier,
    activityName: String = "",
    size: Dp = 48.dp,
    monochrome: Boolean = true,
    iconShape: IconShape = IconShape.CIRCLE,
    customDrawableName: String? = null,
    customPackPackage: String? = null
) {
    val colors = LocalPulseColors.current
    val density = LocalDensity.current
    val pixelSize = with(density) { size.roundToPx() }.coerceIn(32, 128)
    val shape = remember(iconShape, size) { getIconShapeClip(iconShape, size) }
    val activePackKey = customPackPackage ?: iconCache.getIconPackManager()?.getCurrentPackPackage().orEmpty()

    var cachedBitmap by remember(
        packageName,
        activityName,
        pixelSize,
        customDrawableName,
        activePackKey,
        monochrome,
        iconShape
    ) {
        mutableStateOf(
            iconCache.peekBitmap(
                packageName = packageName,
                activityName = activityName,
                pixelSize = pixelSize,
                customDrawableName = customDrawableName,
                customPackPackage = activePackKey,
                monochrome = monochrome,
                iconShape = iconShape
            )
        )
    }

    if (cachedBitmap == null && customDrawableName?.startsWith("glyph:") != true) {
        LaunchedEffect(
            packageName,
            activityName,
            pixelSize,
            customDrawableName,
            activePackKey,
            monochrome,
            iconShape
        ) {
            val loaded = withContext(Dispatchers.IO) {
                iconCache.getBitmap(
                    packageName = packageName,
                    activityName = activityName,
                    pixelSize = pixelSize,
                    customDrawableName = customDrawableName,
                    customPackPackage = customPackPackage,
                    monochrome = monochrome,
                    iconShape = iconShape
                )
            }
            if (loaded != null) {
                cachedBitmap = loaded
            }
        }
    }

    if (customDrawableName?.startsWith("glyph:") == true) {
        val glyphText = customDrawableName.removePrefix("glyph:")
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(colors.elevated)
                .border(1.dp, colors.divider, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = glyphText,
                color = colors.textPrimary,
                fontSize = if (size >= 48.dp) PulseTokens.Type.title else PulseTokens.Type.body,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        }
        return
    }

    val bmp = cachedBitmap
    if (bmp != null) {
        // Pre-masked & pre-desaturated in AppIconCache: pure textured quad blit (zero clip path, zero color matrix)
        Canvas(modifier = modifier.size(size)) {
            drawImage(
                image = bmp,
                dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
            )
        }
    } else {
        val initial = remember(label) {
            label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.divider, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial.uppercase(Locale.ROOT),
                color = colors.textPrimary,
                fontSize = if (size >= 48.dp) PulseTokens.Type.title else PulseTokens.Type.body,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
