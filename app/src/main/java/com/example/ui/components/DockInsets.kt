package com.example.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.settings.DockStyle

/** The bottom bar style currently chosen in Settings > Theme. Provided once in MainActivity. */
val LocalDockStyle = compositionLocalOf { DockStyle.FLOATING }

/** 66dp bar + 14dp padding above and below the floating capsule. */
private val FloatingDockFootprint = 94.dp

/**
 * Space that a screen must keep empty at the bottom.
 * Only the fixed (docked) bar needs it. Floating and glass capsules hover over the content,
 * so the content is allowed to run behind them.
 */
@Composable
fun dockReservedPadding(fixedBarSpace: Dp): Dp =
    if (LocalDockStyle.current == DockStyle.FIXED) fixedBarSpace else 0.dp

/**
 * Extra padding at the END of scrolling content, so the last item can still be scrolled above
 * the floating / glass capsule.
 */
@Composable
fun dockScrollEndPadding(): Dp =
    when (LocalDockStyle.current) {
        DockStyle.FIXED -> 0.dp
        else -> FloatingDockFootprint + 8.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }
