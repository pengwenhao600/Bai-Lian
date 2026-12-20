package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.components.SolidLiquidCircleButton
import com.example.ui.theme.LocalBailianColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop

@Composable
internal fun FloatingCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = emptyBackdrop(),
    surfaceColor: Color = LocalBailianColors.current.cardSurface,
    content: @Composable () -> Unit
) {
    SolidLiquidCircleButton(
        onClick = onClick,
        contentDescription = contentDescription,
        testTag = testTag,
        modifier = modifier,
        backdrop = backdrop,
        surfaceColor = surfaceColor
    ) {
        content()
    }
}
