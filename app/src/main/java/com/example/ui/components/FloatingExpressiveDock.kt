package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.settings.DockStyle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ActionBlue
import com.example.ui.glass.GlassDock
import com.example.ui.glasmio.GlassBackdrop
import com.example.ui.theme.LocalBailianColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BottomTab(
    val icon: ImageVector,
    val testTag: String
) {
    HOME(Icons.Rounded.Home, "nav_tab_home"),
    MOZUI(Icons.Rounded.GraphicEq, "nav_tab_mozui"),
    MINE(Icons.Rounded.Person, "nav_tab_mine")
}

/**
 * Bottom dock with 3 destinations (Home, Speak, Me).
 * - [DockStyle.GLASS]: thin Glasmio liquid glass capsule (needs [glassBackdrop], the recorded page).
 * - [DockStyle.FLOATING] / [DockStyle.FIXED]: classic solid capsule / docked bar. Both support
 *   instant tap as well as long-press + horizontal slide scrubbing across tabs.
 */
@Composable
fun FloatingExpressiveDock(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    dockStyle: DockStyle = DockStyle.FLOATING,
    glassBackdrop: GlassBackdrop? = null,
    accentColor: Color = ActionBlue
) {
    if (dockStyle == DockStyle.GLASS && glassBackdrop != null) {
        GlassDock(
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            backdrop = glassBackdrop,
            accentColor = accentColor,
            modifier = modifier
        )
    } else {
        ClassicDock(
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            modifier = modifier,
            dockStyle = if (dockStyle == DockStyle.GLASS) DockStyle.FLOATING else dockStyle,
            accentColor = accentColor
        )
    }
}

@Composable
private fun ClassicDock(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
    dockStyle: DockStyle = DockStyle.FLOATING,
    backdrop: Backdrop = emptyBackdrop(),
    accentColor: Color = ActionBlue
) {
    val tabs = BottomTab.entries
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current

    var isScrubbing by remember { mutableStateOf(false) }
    var hoveredIndex by remember(selectedTab) { mutableStateOf(selectedTab.ordinal) }
    val thumbProgress = remember { Animatable(selectedTab.ordinal.toFloat()) }

    LaunchedEffect(selectedTab, isScrubbing) {
        if (!isScrubbing) {
            thumbProgress.animateTo(
                targetValue = selectedTab.ordinal.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "dock_pill_scale"
    )
    val dockScale by animateFloatAsState(
        targetValue = if (isScrubbing && dockStyle == DockStyle.FLOATING) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "dock_container_scale"
    )

    val labelForTab: (BottomTab) -> String = { tab ->
        when (tab) {
            BottomTab.HOME -> strings.tabHome
            BottomTab.MOZUI -> strings.tabMozui
            BottomTab.MINE -> strings.tabMine
        }
    }

    val dockContent: @Composable (Modifier) -> Unit = { containerModifier ->
        BoxWithConstraints(
            modifier = containerModifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(6.dp)
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val slotWidthDp = maxWidth / tabs.size
            val slotWidthPx = totalWidthPx / tabs.size
            val longPressTimeoutMs = viewConfig.longPressTimeoutMillis.coerceAtMost(320L)
            val touchSlop = viewConfig.touchSlop

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabs.size, selectedTab) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTime = System.currentTimeMillis()
                            val downX = down.position.x
                            var dragging = false
                            var lastZone = ((downX / slotWidthPx).toInt()).coerceIn(0, tabs.lastIndex)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    if (dragging) {
                                        val finalIdx = hoveredIndex.coerceIn(0, tabs.lastIndex)
                                        isScrubbing = false
                                        onSelectTab(tabs[finalIdx])
                                    } else {
                                        val tapIdx = ((change?.position?.x ?: downX) / slotWidthPx)
                                            .toInt()
                                            .coerceIn(0, tabs.lastIndex)
                                        onSelectTab(tabs[tapIdx])
                                    }
                                    break
                                }

                                val elapsed = System.currentTimeMillis() - downTime
                                val dx = abs(change.position.x - downX)

                                if (!dragging && (elapsed >= longPressTimeoutMs || dx > touchSlop * 1.4f)) {
                                    dragging = true
                                    isScrubbing = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }

                                if (dragging) {
                                    change.consume()
                                    val continuous = ((change.position.x - slotWidthPx * 0.5f) / slotWidthPx)
                                        .coerceIn(0f, (tabs.size - 1).toFloat())
                                    val targetIdx = continuous.roundToInt().coerceIn(0, tabs.lastIndex)
                                    if (targetIdx != lastZone) {
                                        lastZone = targetIdx
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    hoveredIndex = targetIdx
                                    scope.launch { thumbProgress.snapTo(continuous) }
                                }
                            }
                        }
                    }
            ) {
                val activeAccent by animateColorAsState(
                    targetValue = accentColor,
                    label = "dock_accent"
                )
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset((thumbProgress.value * slotWidthPx).roundToInt(), 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .scale(pillScale)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isActive = if (isScrubbing) hoveredIndex == index else selectedTab == tab
                        val tint by animateColorAsState(
                            targetValue = if (isActive) activeAccent else extended.inkSecondary,
                            label = "dock_tab_tint_${tab.name}"
                        )
                        val label = labelForTab(tab)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    contentDescription = label
                                }
                                .testTag(tab.testTag)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 13.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (dockStyle == DockStyle.FLOATING) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = extended.cardSurface,
                shadowElevation = 14.dp,
                border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
                modifier = Modifier
                    .widthIn(max = 368.dp)
                    .fillMaxWidth()
                    .scale(dockScale)
                    .solidLiquidBackdrop(
                        backdrop = backdrop,
                        shape = RoundedCornerShape(50),
                        surfaceColor = extended.cardSurface,
                        borderColor = extended.cardBorder,
                        shadowElevation = 12.dp,
                        stretchAmountDp = 2.5f
                    )
                    .testTag("expressive_floating_dock")
            ) {
                dockContent(Modifier)
            }
        }
    } else {
        Surface(
            color = extended.cardSurface,
            shadowElevation = 10.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag("expressive_fixed_dock")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = extended.hairlineDivider,
                    thickness = 0.8.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    dockContent(Modifier.widthIn(max = 520.dp))
                }
            }
        }
    }
}
