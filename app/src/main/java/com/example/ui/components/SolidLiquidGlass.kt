package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.example.ui.theme.LocalBailianColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Spring physics controller modeled after `Kyant0/AndroidLiquidGlass` (`InteractiveHighlight.kt`
 * and `LiquidButton.kt`). Drives tactile press expansion and directional `tanh` drag stretch
 * while keeping surfaces completely solid & opaque.
 */
class SolidLiquidPhysics(private val scope: CoroutineScope) {
    private val pressSpec = spring(dampingRatio = 0.52f, stiffness = 340f, visibilityThreshold = 0.001f)
    private val posSpec = spring(dampingRatio = 0.55f, stiffness = 320f, visibilityThreshold = Offset.VisibilityThreshold)

    private val pressAnim = Animatable(0f, 0.001f)
    private val posAnim = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private var startPos = Offset.Zero

    val pressProgress: Float get() = pressAnim.value
    val dragOffset: Offset get() = posAnim.value - startPos

    val gestureModifier: Modifier = Modifier.pointerInput(scope) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            startPos = down.position
            scope.launch {
                launch { pressAnim.animateTo(1f, pressSpec) }
                launch { posAnim.snapTo(startPos) }
            }
            var released = false
            while (!released) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    released = true
                } else {
                    scope.launch { posAnim.snapTo(change.position) }
                }
            }
            scope.launch {
                launch { pressAnim.animateTo(0f, pressSpec) }
                launch { posAnim.animateTo(startPos, posSpec) }
            }
        }
    }
}

@Composable
fun Modifier.solidLiquidBackdrop(
    backdrop: Backdrop = emptyBackdrop(),
    shape: Shape,
    surfaceColor: Color = LocalBailianColors.current.cardSurface,
    borderColor: Color = LocalBailianColors.current.hairlineDivider.copy(alpha = 0.8f),
    shadowElevation: Dp = 6.dp,
    physics: SolidLiquidPhysics? = null,
    stretchAmountDp: Float = 3.5f
): Modifier {
    val activePhysics = physics
    val extended = LocalBailianColors.current
    val highlightOverlay = if (extended.isDark) Color.White else Color(0xFF0F172A)
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = { /* Intentionally empty: opaque solid finish, no glass translucency */ },
        highlight = null,
        shadow = {
            Shadow(
                radius = shadowElevation * 2.2f,
                offset = DpOffset(0.dp, shadowElevation * 0.45f),
                color = if (extended.isDark) Color(0x36000000) else Color(0x1E0F172A)
            )
        },
        layerBlock = if (activePhysics != null) {
            {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val progress = activePhysics.pressProgress
                val baseScale = lerp(1f, 1f + (stretchAmountDp * density) / h, progress)

                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val initialDerivative = 0.045f
                val offset = activePhysics.dragOffset
                translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

                val maxDragScale = (stretchAmountDp * density) / h
                val angle = atan2(offset.y, offset.x)
                val maxDim = size.maxDimension.coerceAtLeast(1f)
                scaleX = baseScale + maxDragScale * abs(cos(angle) * offset.x / maxDim) * (w / h).fastCoerceAtMost(1f)
                scaleY = baseScale + maxDragScale * abs(sin(angle) * offset.y / maxDim) * (h / w).fastCoerceAtMost(1f)
            }
        } else {
            null
        },
        onDrawSurface = {
            drawRect(color = surfaceColor)
            if (borderColor.alpha > 0f) {
                val progress = activePhysics?.pressProgress ?: 0f
                if (progress > 0.01f) {
                    drawRect(color = highlightOverlay.copy(alpha = 0.05f * progress))
                }
            }
        }
    )
}

@Composable
fun SolidLiquidCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = emptyBackdrop(),
    surfaceColor: Color = LocalBailianColors.current.cardSurface,
    buttonSize: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val physics = remember(scope) { SolidLiquidPhysics(scope) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .solidLiquidBackdrop(
                backdrop = backdrop,
                shape = CircleShape,
                surfaceColor = surfaceColor,
                shadowElevation = 5.dp,
                physics = physics,
                stretchAmountDp = 4f
            )
            .then(physics.gestureModifier)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        content = content
    )
}

@Composable
fun SolidLiquidPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = emptyBackdrop(),
    surfaceColor: Color = LocalBailianColors.current.cardSurface,
    horizontalPadding: Dp = 16.dp,
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val physics = remember(scope) { SolidLiquidPhysics(scope) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(48.dp)
            .solidLiquidBackdrop(
                backdrop = backdrop,
                shape = RoundedCornerShape(50),
                surfaceColor = surfaceColor,
                shadowElevation = 5.dp,
                physics = physics,
                stretchAmountDp = 3.5f
            )
            .then(physics.gestureModifier)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding)
            .let { if (testTag != null) it.testTag(testTag) else it },
        content = content
    )
}

@Composable
fun SolidLiquidSurface(
    modifier: Modifier = Modifier,
    backdrop: Backdrop = emptyBackdrop(),
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color = LocalBailianColors.current.cardSurface,
    shadowElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val createdPhysics = remember(scope) { SolidLiquidPhysics(scope) }
    val physics = if (onClick != null) createdPhysics else null

    Box(
        modifier = modifier
            .solidLiquidBackdrop(
                backdrop = backdrop,
                shape = shape,
                surfaceColor = surfaceColor,
                shadowElevation = shadowElevation,
                physics = physics,
                stretchAmountDp = 2.5f
            )
            .let { base ->
                if (physics != null && onClick != null) {
                    base
                        .then(physics.gestureModifier)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick
                        )
                } else {
                    base
                }
            }
            .let { if (testTag != null) it.testTag(testTag) else it },
        content = content
    )
}
