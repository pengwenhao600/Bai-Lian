package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalBailianColors

/**
 * Gemini-inspired splash screen with a genuine left-right glass-wiping cloth exit transition:
 * sweeps left-to-right, right-to-left, and left-to-right across the frosted glass overlay
 * using DstOut blending + soft glass sheen to clear the screen cleanly into the home deck.
 */
@Composable
fun SplashScreen(
    isWipingOut: Boolean = false,
    onWipeFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val reveal = remember { Animatable(0f) }
    val wipeProgress = remember { Animatable(0f) }
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current

    LaunchedEffect(Unit) {
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(isWipingOut) {
        if (isWipingOut) {
            wipeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 780,
                    easing = CubicBezierEasing(0.36f, 0.0f, 0.22f, 1.0f)
                )
            )
            onWipeFinished()
        }
    }

    val scale = 0.90f + 0.10f * reveal.value
    val alpha = reveal.value
    val wipe = wipeProgress.value

    val bgBrush = if (extended.isPureBlack) {
        Brush.verticalGradient(listOf(Color.Black, Color(0xFF0A0C12)))
    } else {
        Brush.radialGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.background
            ),
            radius = 980f
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                if (wipe > 0f) {
                    val w = size.width
                    val h = size.height

                    // Continuous horizontal S-curve glass-wipe trajectory (Left->Right, Right->Left, Left->Right)
                    val fullPath = Path().apply {
                        moveTo(-w * 0.25f, h * 0.19f)
                        lineTo(w * 1.18f, h * 0.25f)
                        cubicTo(
                            w * 1.28f, h * 0.33f,
                            w * 1.28f, h * 0.45f,
                            w * 1.15f, h * 0.52f
                        )
                        lineTo(-w * 0.18f, h * 0.56f)
                        cubicTo(
                            -w * 0.28f, h * 0.64f,
                            -w * 0.28f, h * 0.76f,
                            -w * 0.15f, h * 0.83f
                        )
                        lineTo(w * 1.25f, h * 0.87f)
                    }

                    val measure = PathMeasure()
                    measure.setPath(fullPath, false)
                    val totalLen = measure.length
                    val segmentPath = Path()
                    val stopDistance = totalLen * wipe.coerceIn(0f, 1f)
                    measure.getSegment(0f, stopDistance, segmentPath, startWithMoveTo = true)

                    // Base swath clears horizontally with wide rounded cloth radius
                    val clothWidth = (h * 0.43f) + (if (wipe > 0.84f) ((wipe - 0.84f) / 0.16f) * h * 0.45f else 0f)

                    // Outer soft feather halo
                    drawPath(
                        path = segmentPath,
                        color = Color.Black.copy(alpha = 0.45f),
                        style = Stroke(
                            width = clothWidth * 1.16f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        ),
                        blendMode = BlendMode.DstOut
                    )

                    // Core crystal-clear wipe stroke
                    drawPath(
                        path = segmentPath,
                        color = Color.Black,
                        style = Stroke(
                            width = clothWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        ),
                        blendMode = BlendMode.DstOut
                    )

                    // Guarantee 100% full clear at completion tail
                    if (wipe > 0.90f) {
                        val finishFade = ((wipe - 0.90f) / 0.10f).coerceIn(0f, 1f)
                        drawRect(
                            color = Color.Black.copy(alpha = finishFade),
                            blendMode = BlendMode.DstOut
                        )
                    }

                    // Specular cloth-head highlight streak on glass
                    if (wipe < 0.96f) {
                        val headPos = measure.getPosition(stopDistance)
                        val sheenRadius = (clothWidth * 0.56f).coerceAtLeast(60f)
                        val sheenAlpha = ((1f - wipe) * 0.45f).coerceIn(0f, 0.38f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = sheenAlpha),
                                    Color.Transparent
                                ),
                                center = headPos,
                                radius = sheenRadius
                            ),
                            center = headPos,
                            radius = sheenRadius
                        )
                    }
                }
            }
            .background(bgBrush)
            .testTag("splash_screen")
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.secondary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
        ) {
            Surface(
                shape = RoundedCornerShape(38.dp),
                color = extended.cardSurface,
                shadowElevation = 14.dp,
                modifier = Modifier.size(112.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(54.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension / 2f
                        val inner = r * 0.24f
                        val starPath = Path().apply {
                            moveTo(cx, cy - r)
                            quadraticTo(cx + inner * 0.45f, cy - inner * 0.45f, cx + r, cy)
                            quadraticTo(cx + inner * 0.45f, cy + inner * 0.45f, cx, cy + r)
                            quadraticTo(cx - inner * 0.45f, cy + inner * 0.45f, cx - r, cy)
                            quadraticTo(cx - inner * 0.45f, cy - inner * 0.45f, cx, cy - r)
                            close()
                        }
                        drawPath(
                            path = starPath,
                            brush = Brush.linearGradient(
                                colors = listOf(primaryColor, tertiaryColor, secondaryColor),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = strings.appName,
                fontFamily = EditorialSerifFamily,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = extended.inkPrimary,
                letterSpacing = 2.sp
            )
        }
    }
}
