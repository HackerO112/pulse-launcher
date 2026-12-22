package org.pulse.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pulse.launcher.ui.theme.LocalPulseColors
import org.pulse.launcher.ui.theme.PulseTokens

@Composable
fun MonochromeDivider(
    modifier: Modifier = Modifier,
    color: Color = LocalPulseColors.current.divider
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}
