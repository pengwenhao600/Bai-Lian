package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.LocalBailianColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Flowing ambient mesh background inspired by `leset0ng/hyperos-bg` (OS3 4-point drifting smoothstep
 * field + Perlin noise modulation). Adapts cleanly across Light, Dark, Pure-Black OLED, and
 * Global Monochrome themes while keeping the multi-point flow distinctly alive.
 */
@Composable
fun HyperOsAmbientBackground(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val extended = LocalBailianColors.current
    val resolvedTarget = if (extended.isMonochrome) extended.monoAccent else accentColor

    if (extended.isPureBlack) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        )
        return
    }

    val animatedAccent by animateColorAsState(
        targetValue = resolvedTarget,
        animationSpec = tween(durationMillis = 680),
        label = "ambient_accent"
    )

    val themeBg = MaterialTheme.colorScheme.background
    val themeContainer = MaterialTheme.colorScheme.primaryContainer
    val themeSecondary = MaterialTheme.colorScheme.secondaryContainer
    val themeTertiary = MaterialTheme.colorScheme.tertiaryContainer

    val color0: Color
    val color1: Color
    val color2: Color
    val color3: Color

    if (extended.isDark) {
        val baseDark = lerp(Color(0xFF0F131D), themeBg, 0.55f)
        color0 = remember(animatedAccent, baseDark, themeContainer) {
            lerp(lerp(baseDark, themeContainer, 0.55f), animatedAccent, 0.24f)
        }
        color1 = remember(animatedAccent, baseDark, themeSecondary) {
            lerp(lerp(baseDark, themeSecondary, 0.45f), animatedAccent, 0.16f)
        }
        color2 = remember(baseDark) {
            lerp(baseDark, Color(0xFF0A0D14), 0.45f)
        }
        color3 = remember(animatedAccent, baseDark, themeTertiary) {
            lerp(lerp(baseDark, themeTertiary, 0.50f), animatedAccent, 0.28f)
        }
    } else {
        val warmParchment = lerp(Color(0xFFECE9E2), themeContainer, 0.42f)
        val skyMist = lerp(Color(0xFFDDE6F5), themeSecondary, 0.45f)
        val mineralSlate = lerp(Color(0xFFCBD4E2), themeBg, 0.40f)
        val deepInkTint = lerp(Color(0xFF9AA9C0), themeTertiary, 0.35f)

        color0 = remember(animatedAccent, warmParchment) { lerp(warmParchment, animatedAccent, 0.24f) }
        color1 = remember(animatedAccent, skyMist) { lerp(skyMist, animatedAccent, 0.34f) }
        color2 = remember(animatedAccent, mineralSlate) { lerp(mineralSlate, animatedAccent, 0.22f) }
        color3 = remember(animatedAccent, deepInkTint) { lerp(deepInkTint, animatedAccent, 0.36f) }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hyperos_ambient_time")
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(HYPER_OS_AMBIENT_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }

        Box(modifier = modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                shader.setFloatUniform("uResolution", size.width, size.height)
                shader.setFloatUniform("uAnimTime", animTime)
                shader.setColorUniform("uColor0", color0.toArgb())
                shader.setColorUniform("uColor1", color1.toArgb())
                shader.setColorUniform("uColor2", color2.toArgb())
                shader.setColorUniform("uColor3", color3.toArgb())
                drawRect(brush = brush)
            }
        }
    } else {
        // Multi-point flowing Canvas fallback for Android 12 and below
        Box(modifier = modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = color2)

                val p0 = Offset(
                    x = w * (0.22f + 0.16f * sin(animTime)),
                    y = h * (0.20f + 0.14f * cos(animTime))
                )
                val p1 = Offset(
                    x = w * (0.80f + 0.14f * cos(animTime * 0.85f)),
                    y = h * (0.30f + 0.16f * sin(animTime * 0.85f))
                )
                val p2 = Offset(
                    x = w * (0.24f + 0.16f * cos(animTime * 0.92f)),
                    y = h * (0.76f + 0.14f * sin(animTime * 0.92f))
                )
                val p3 = Offset(
                    x = w * (0.78f + 0.15f * sin(animTime * 0.78f)),
                    y = h * (0.80f + 0.15f * cos(animTime * 0.78f))
                )

                val maxDim = maxOf(w, h)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(color0.copy(alpha = 0.94f), Color.Transparent),
                        center = p0,
                        radius = maxDim * 0.82f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(color1.copy(alpha = 0.88f), Color.Transparent),
                        center = p1,
                        radius = maxDim * 0.78f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(color3.copy(alpha = 0.72f), Color.Transparent),
                        center = p2,
                        radius = maxDim * 0.78f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(color0.copy(alpha = 0.76f), Color.Transparent),
                        center = p3,
                        radius = maxDim * 0.74f
                    )
                )
            }
        }
    }
}

private const val HYPER_OS_AMBIENT_AGSL = """
uniform float2 uResolution;
uniform float uAnimTime;
layout(color) uniform half4 uColor0;
layout(color) uniform half4 uColor1;
layout(color) uniform half4 uColor2;
layout(color) uniform half4 uColor3;

float hash(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.13);
    p3 += dot(p3, p3.yzx + 3.333);
    return fract((p3.x + p3.y) * p3.z);
}

float perlin(float2 x) {
    float2 i = floor(x);
    float2 f = fract(x);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float gradientNoise(float2 uv) {
    return fract(52.9829189 * fract(dot(uv, float2(0.06711056, 0.00583715))));
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uResolution, float2(1.0, 1.0));
    float driftX = sin(uAnimTime) * 0.165;
    float driftY = cos(uAnimTime) * 0.145;

    float2 p0 = float2(0.20 + driftX, 0.18 + driftY * 0.85);
    float2 p1 = float2(0.82 - driftY * 0.95, 0.28 + driftX * 0.95);
    float2 p2 = float2(0.22 - driftY * 0.80, 0.76 - driftX * 0.85);
    float2 p3 = float2(0.80 + driftX * 0.85, 0.82 - driftY * 0.90);

    float4 col = float4(uColor2.rgb, 1.0);
    float d0 = distance(uv, p0);
    float d1 = distance(uv, p1);
    float d2 = distance(uv, p2);
    float d3 = distance(uv, p3);

    col.rgb = mix(col.rgb, uColor0.rgb, smoothstep(0.95, 0.0, d0));
    col.rgb = mix(col.rgb, uColor1.rgb, smoothstep(0.90, 0.0, d1));
    col.rgb = mix(col.rgb, uColor3.rgb, smoothstep(0.86, 0.0, d2) * 0.80);
    col.rgb = mix(col.rgb, uColor0.rgb, smoothstep(0.82, 0.0, d3) * 0.64);

    // Subtle flowing Perlin light ripple
    float n = perlin(uv * 3.2 + float2(-uAnimTime * 0.45, -uAnimTime * 0.35));
    float subtleLight = smoothstep(0.0, 1.0, n) * 0.045;
    col.rgb += subtleLight;

    // Gentle vignette so center cards stand out crisply
    float vignette = smoothstep(0.32, 1.08, distance(uv, float2(0.5, 0.48)));
    col.rgb *= (1.0 - vignette * 0.09);

    // Anti-banding dither
    col.rgb += (1.0 / 255.0) * gradientNoise(fragCoord) - (0.5 / 255.0);
    return half4(clamp(col.rgb, 0.0, 1.0), 1.0);
}
"""
