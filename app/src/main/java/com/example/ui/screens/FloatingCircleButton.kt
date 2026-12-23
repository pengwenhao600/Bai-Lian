package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.components.SolidLiquidCircleButton
import com.example.ui.glasmio.GlassBackdrop
import com.example.ui.glasmio.GlassCircleButton
import com.example.ui.theme.LocalBailianColors

/**
 * Round toolbar button. With a [backdrop] it is thin Glasmio liquid glass refracting the page
 * behind it; without one (a page that does not record its background) it falls back to the
 * solid surface.
 */
@Composable
internal fun FloatingCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
    backdrop: GlassBackdrop? = null,
    surfaceColor: Color = LocalBailianColors.current.cardSurface,
    content: @Composable () -> Unit
) {
    if (backdrop != null) {
        GlassCircleButton(
            onClick = onClick,
            contentDescription = contentDescription,
            testTag = testTag,
            backdrop = backdrop,
            modifier = modifier,
            content = content
        )
    } else {
        SolidLiquidCircleButton(
            onClick = onClick,
            contentDescription = contentDescription,
            testTag = testTag,
            modifier = modifier,
            surfaceColor = surfaceColor
        ) {
            content()
        }
    }
}
