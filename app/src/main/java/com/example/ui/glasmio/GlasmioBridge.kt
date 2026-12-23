package com.example.ui.glasmio

import com.example.ui.components.LocalDockStyle
import com.example.settings.DockStyle
import com.example.ui.components.SolidLiquidCircleButton
import androidx.compose.material3.Surface

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalBailianColors
import io.github.neoruaa.glasmio.core.*
import io.github.neoruaa.glasmio.glass.*
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop

/**
 * Single entry point to the Glasmio library (https://github.com/NEORUAA/Glasmio).
 *
 * Every Glasmio API used by the app lives in this file and in [GlassDock] so that the rest of the
 * code base only deals with the small, app-specific helpers below.
 */
typealias GlassBackdrop = Backdrop

/**
 * A recorded page layer. [record] must be applied to the content that glass should refract
 * (the background / page); [backdrop] is handed to the glass controls sitting above it.
 * Glass controls must never be placed inside the layer they sample (feedback loop).
 */
class GlassRecorder(val backdrop: GlassBackdrop, val record: Modifier)

@Composable
fun rememberGlassRecorder(): GlassRecorder {
    val layer = rememberLayerBackdrop()
    return GlassRecorder(
        backdrop = layer,
        record = Modifier.glassBackdropSource(layer).trackBackdropPosition(layer)
    )
}

/**
 * Installs the Glasmio theme + backdrop for glass controls only. The app's own Material theme is
 * restored for the content slot, so text styles and colours inside glass controls stay unchanged.
 */
@Composable
internal fun GlasmioScope(
    backdrop: GlassBackdrop,
    content: @Composable () -> Unit
) {
    val isDark = LocalBailianColors.current.isDark
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes
    GlasmioTheme(isDark = isDark) {
        MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = shapes) {
            GlasmioBackdropProvider(backdrop) { content() }
        }
    }
}

/**
 * [background] is recorded; [content] is drawn above it and receives the backdrop that its glass
 * controls (see [GlassCircleButton], [GlassPillButton]) should sample.
 */
@Composable
fun GlassStage(
    modifier: Modifier = Modifier,
    background: @Composable () -> Unit,
    content: @Composable BoxScope.(GlassBackdrop) -> Unit
) {
    val recorder = rememberGlassRecorder()
    Box(modifier = modifier) {
        Box(modifier = Modifier.matchParentSize().then(recorder.record)) {
            background()
        }
        content(recorder.backdrop)
    }
}

/** Thin "Regular Small" navigation glass, the same material iOS uses for toolbar buttons. */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 46.dp,
    content: @Composable () -> Unit
) {
    if (LocalDockStyle.current != DockStyle.GLASS) {
        SolidLiquidCircleButton(onClick = onClick, contentDescription = contentDescription,
            testTag = testTag, modifier = modifier, surfaceColor = LocalBailianColors.current.cardSurface) { content() }
        return
    }
    GlasmioScope(backdrop) {
        GlassSurface(
            modifier = modifier
                .size(buttonSize)
                .semantics { this.contentDescription = contentDescription }
                .testTag(testTag),
            shape = CircleShape,
            material = NavigationGlassMaterial.RegularSmall,
            onClick = onClick
        ) {
            Box(modifier = Modifier.align(Alignment.Center)) { content() }
        }
    }
}

@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 18.dp,
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (LocalDockStyle.current != DockStyle.GLASS) {
        Surface(onClick = onClick, shape = RoundedCornerShape(50), color = LocalBailianColors.current.cardSurface,
            shadowElevation = 2.dp,
            modifier = modifier.height(46.dp).let { if (testTag != null) it.testTag(testTag) else it }) {
            Row(Modifier.padding(horizontal = horizontalPadding), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
        return
    }
    GlasmioScope(backdrop) {
        GlassSurface(
            modifier = modifier
                .height(46.dp)
                .let { if (testTag != null) it.testTag(testTag) else it },
            shape = RoundedCornerShape(50),
            material = NavigationGlassMaterial.RegularSmall,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = horizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                content = content
            )
        }
    }
}
