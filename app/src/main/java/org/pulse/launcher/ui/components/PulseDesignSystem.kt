package org.pulse.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.PulseTokens

enum class PulseButtonVariant {
    PRIMARY,
    SECONDARY,
    DESTRUCTIVE
}

/**
 * Tactile action button with explicit affordance, >=44x44dp touch target,
 * Default / Pressed / Disabled / Loading (skeleton) states.
 */
@Composable
fun PulseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PulseButtonVariant = PulseButtonVariant.SECONDARY,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val colors = LocalPulseColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(PulseTokens.Radius.button)

    val bg = when {
        !enabled -> PulseTokens.ColorPalette.disabledSurface
        variant == PulseButtonVariant.PRIMARY -> if (isPressed) colors.accent else colors.textPrimary
        variant == PulseButtonVariant.DESTRUCTIVE -> if (isPressed) colors.error.copy(alpha = 0.25f) else colors.errorContainer
        else -> if (isPressed) colors.elevated else colors.surface
    }
    val fg = when {
        !enabled -> PulseTokens.ColorPalette.disabledContent
        variant == PulseButtonVariant.PRIMARY -> colors.overlayBackground
        variant == PulseButtonVariant.DESTRUCTIVE -> colors.error
        else -> colors.textPrimary
    }
    val border = when {
        !enabled -> colors.divider.copy(alpha = 0.45f)
        variant == PulseButtonVariant.PRIMARY -> colors.textPrimary
        variant == PulseButtonVariant.DESTRUCTIVE -> colors.error.copy(alpha = 0.65f)
        else -> if (isPressed) colors.textPrimary else colors.divider
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
            .graphicsLayer {
                val scale = if (isPressed && enabled && !loading) 0.97f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.sm),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            // Skeleton placeholder inside button instead of spinning progress indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(PulseTokens.Space.xxs))
                        .background(fg.copy(alpha = 0.28f))
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = text,
                    color = fg,
                    fontSize = PulseTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Icon button guaranteed to satisfy >= 44 x 44 dp tap target and clear affordance border.
 */
@Composable
fun PulseIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    shape: Shape = RoundedCornerShape(PulseTokens.Radius.control)
) {
    val colors = LocalPulseColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveBg = when {
        !enabled -> PulseTokens.ColorPalette.disabledSurface
        isPressed -> colors.textPrimary.copy(alpha = 0.14f)
        else -> colors.elevated
    }
    val effectiveTint = when {
        !enabled -> PulseTokens.ColorPalette.disabledContent
        tint != null -> tint
        else -> colors.textPrimary
    }
    val borderColor = when {
        !enabled -> colors.divider.copy(alpha = 0.4f)
        isPressed -> colors.textPrimary
        else -> colors.divider
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
            .size(PulseTokens.TapTarget.min)
            .graphicsLayer {
                val s = if (isPressed && enabled) 0.94f else 1f
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(effectiveBg)
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = effectiveTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Accessible Selection/Filter Chip (>= 44dp height, 12dp radius, Default/Selected/Pressed/Disabled).
 */
@Composable
fun PulseChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = LocalPulseColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(PulseTokens.Radius.chip)

    val bg = when {
        !enabled -> PulseTokens.ColorPalette.disabledSurface
        selected -> if (isPressed) colors.accent else colors.textPrimary
        isPressed -> colors.elevated
        else -> colors.surface
    }
    val fg = when {
        !enabled -> PulseTokens.ColorPalette.disabledContent
        selected -> colors.overlayBackground
        else -> colors.textPrimary
    }
    val border = when {
        !enabled -> colors.divider.copy(alpha = 0.4f)
        selected || isPressed -> colors.textPrimary
        else -> colors.divider
    }

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = PulseTokens.TapTarget.minWidth, minHeight = PulseTokens.TapTarget.minHeight)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        } else if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            color = fg,
            fontSize = PulseTokens.Type.caption,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Equal-width Segmented Control with >= 44dp touch height and 12dp token corners.
 */
@Composable
fun <T> PulseSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPulseColors.current
    val outerShape = RoundedCornerShape(PulseTokens.Radius.control)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(outerShape)
            .background(colors.overlayBackground)
            .border(1.dp, colors.divider, outerShape)
            .padding(PulseTokens.Space.xxs),
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xxs)
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            val innerShape = RoundedCornerShape(PulseTokens.Radius.control)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                    .clip(innerShape)
                    .background(if (isSelected) colors.textPrimary else colors.surface)
                    .clickable(role = Role.Tab) { onOptionSelected(option) }
                    .padding(horizontal = PulseTokens.Space.xs, vertical = PulseTokens.Space.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    color = if (isSelected) colors.overlayBackground else colors.textSecondary,
                    fontSize = PulseTokens.Type.caption,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Tactile Stepper control with 44x44dp [-] and [+] buttons and explicit disabled boundary state.
 */
@Composable
fun PulseStepper(
    title: String,
    subtitle: String,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPulseColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = PulseTokens.Space.sm)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.caption
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
        ) {
            PulseIconButton(
                icon = Icons.Outlined.Remove,
                contentDescription = "Decrease $title",
                onClick = onDecrement,
                enabled = canDecrement
            )

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 52.dp, minHeight = PulseTokens.TapTarget.minHeight)
                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                    .background(colors.overlayBackground)
                    .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control))
                    .padding(horizontal = PulseTokens.Space.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = valueText,
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )
            }

            PulseIconButton(
                icon = Icons.Outlined.Add,
                contentDescription = "Increase $title",
                onClick = onIncrement,
                enabled = canIncrement
            )
        }
    }
}

/**
 * Expandable Accordion container with clear >= 48dp header affordance and summary caption.
 */
@Composable
fun PulseAccordion(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = LocalPulseColors.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val shape = RoundedCornerShape(PulseTokens.Radius.card)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = PulseTokens.TapTarget.minHeight)
                .clickable { expanded = !expanded }
                .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = PulseTokens.Space.sm)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = PulseTokens.Type.title,
                    fontWeight = PulseTokens.Type.titleWeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
                Text(
                    text = summary,
                    color = colors.textSecondary,
                    fontSize = PulseTokens.Type.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(PulseTokens.TapTarget.min)
                    .clip(RoundedCornerShape(PulseTokens.Radius.control))
                    .background(colors.elevated)
                    .border(1.dp, colors.divider, RoundedCornerShape(PulseTokens.Radius.control)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = PulseTokens.Space.md,
                        end = PulseTokens.Space.md,
                        bottom = PulseTokens.Space.md
                    ),
                verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
            ) {
                MonochromeDivider()
                Spacer(modifier = Modifier.height(PulseTokens.Space.xxs))
                content()
            }
        }
    }
}

/**
 * Snap-flinging Horizontal Carousel built with spacing scale gaps and 12dp geometry.
 */
@Composable
fun PulseCarousel(
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit
) {
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LazyRow(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm),
        contentPadding = PaddingValues(horizontal = PulseTokens.Space.xxs),
        content = content
    )
}

/**
 * High-contrast Floating Action Button (FAB) with >= 56dp size and optional extended label.
 */
@Composable
fun PulseFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val colors = LocalPulseColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = RoundedCornerShape(PulseTokens.Radius.card)

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
            .graphicsLayer {
                val scale = if (isPressed) 0.95f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (isPressed) colors.accent else colors.textPrimary)
            .border(1.dp, colors.textPrimary, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.overlayBackground,
            modifier = Modifier.size(22.dp)
        )
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = colors.overlayBackground,
                fontSize = PulseTokens.Type.body,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/**
 * Zero-spinner Skeleton Loading Rows for low-power Unisoc T603 rendering.
 */
@Composable
fun PulseSkeletonRows(
    modifier: Modifier = Modifier,
    rowCount: Int = 5
) {
    val colors = LocalPulseColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
    ) {
        repeat(rowCount) { index ->
            val shape = RoundedCornerShape(PulseTokens.Radius.card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.surface)
                    .border(1.dp, colors.divider.copy(alpha = 0.5f), shape)
                    .padding(PulseTokens.Space.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.elevated)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (index % 2 == 0) 0.58f else 0.72f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(PulseTokens.Space.xxs))
                            .background(colors.elevated)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(PulseTokens.Space.xxs))
                            .background(colors.elevated.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

/**
 * Zero-spinner Skeleton App Grid placeholders for Drawer cold load.
 */
@Composable
fun PulseSkeletonGrid(
    modifier: Modifier = Modifier,
    columns: Int = 4,
    rows: Int = 3
) {
    val colors = LocalPulseColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PulseTokens.Space.sm, vertical = PulseTokens.Space.xs),
        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.md)
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
            ) {
                repeat(columns) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(1.dp, colors.divider.copy(alpha = 0.4f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(PulseTokens.Space.xxs))
                                .background(colors.surface)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standard Empty State: Empty Icon + Single Line Message + Actionable CTA Button.
 */
@Composable
fun PulseEmptyState(
    message: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox
) {
    val colors = LocalPulseColors.current
    val shape = RoundedCornerShape(PulseTokens.Radius.card)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
            .padding(PulseTokens.Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.md)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.elevated)
                .border(1.dp, colors.divider, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = message,
            color = colors.textSecondary,
            fontSize = PulseTokens.Type.body,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        PulseButton(
            text = ctaLabel,
            variant = PulseButtonVariant.PRIMARY,
            onClick = onCtaClick
        )
    }
}

/**
 * Standard Error State: Error Icon + Failure Description + Retry/Recovery CTA.
 */
@Composable
fun PulseErrorState(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPulseColors.current
    val shape = RoundedCornerShape(PulseTokens.Radius.card)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.errorContainer)
            .border(1.dp, colors.error.copy(alpha = 0.6f), shape)
            .padding(PulseTokens.Space.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Error",
                tint = colors.error,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = message,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                modifier = Modifier.weight(1f)
            )
        }
        PulseButton(
            text = retryLabel,
            variant = PulseButtonVariant.DESTRUCTIVE,
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Standardized Monochrome Modal Dialog with 20sp weight-500 title and >=44dp actions.
 */
@Composable
fun PulseModalDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String = "Cancel",
    onDismiss: () -> Unit,
    confirmVariant: PulseButtonVariant = PulseButtonVariant.PRIMARY
) {
    val colors = LocalPulseColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(PulseTokens.Radius.card),
        title = {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.title,
                fontWeight = PulseTokens.Type.titleWeight
            )
        },
        text = {
            Text(
                text = message,
                color = colors.textSecondary,
                fontSize = PulseTokens.Type.body
            )
        },
        confirmButton = {
            PulseButton(
                text = confirmLabel,
                variant = confirmVariant,
                onClick = onConfirm
            )
        },
        dismissButton = {
            PulseButton(
                text = dismissLabel,
                variant = PulseButtonVariant.SECONDARY,
                onClick = onDismiss
            )
        }
    )
}

/**
 * Tokenized Monochrome Snackbar Host with 12dp card geometry and >=44dp action CTA.
 */
@Composable
fun PulseSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val colors = LocalPulseColors.current
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data: SnackbarData ->
        val shape = RoundedCornerShape(PulseTokens.Radius.card)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.xs)
                .clip(shape)
                .background(colors.elevated)
                .border(1.dp, colors.textPrimary.copy(alpha = 0.35f), shape)
                .padding(horizontal = PulseTokens.Space.md, vertical = PulseTokens.Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.Space.sm)
        ) {
            Text(
                text = data.visuals.message,
                color = colors.textPrimary,
                fontSize = PulseTokens.Type.body,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            data.visuals.actionLabel?.let { actionLabel ->
                PulseButton(
                    text = actionLabel,
                    variant = PulseButtonVariant.PRIMARY,
                    onClick = { data.performAction() }
                )
            }
        }
    }
}
