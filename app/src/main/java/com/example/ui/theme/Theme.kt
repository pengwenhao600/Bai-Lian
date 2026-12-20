package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.settings.ThemeColorSource
import com.example.settings.ThemeMode

@Immutable
data class BailianExtendedColors(
    val isDark: Boolean = false,
    val isPureBlack: Boolean = false,
    val isMonochrome: Boolean = false,
    val monoAccent: Color = ActionBlue,
    val cardSurface: Color = CardWhite,
    val cardSubtleSurface: Color = CardSubtleSurface,
    val cardBorder: Color = HairlineDivider,
    val inkPrimary: Color = InkPrimary,
    val inkSecondary: Color = InkSecondary,
    val inkTertiary: Color = InkTertiary,
    val hairlineDivider: Color = HairlineDivider,
    val success: Color = SuccessGreen,
    val successSoft: Color = SuccessGreenSoft,
    val error: Color = ErrorRed,
    val errorSoft: Color = ErrorRedSoft,
    val warning: Color = BookmarkGold,
    val warningSoft: Color = BookmarkGoldSoft,
    val reviewedSurface: Color = Color(0xFFE7E9EF),
    val reviewedBorder: Color = Color(0xFFD0D4DF),
    val reviewedBadgeBg: Color = Color(0xFFD9DCE5),
    val reviewedInk: Color = Color(0xFF646C7E),
    val reviewedSubInk: Color = Color(0xFF7D8596)
)

val LocalBailianColors = staticCompositionLocalOf { BailianExtendedColors() }

private val BailianFallbackLightColorScheme = lightColorScheme(
    primary = ActionBlue,
    onPrimary = Color.White,
    primaryContainer = ActionBlueSoft,
    onPrimaryContainer = ActionBluePressed,
    secondary = AccentTeal,
    onSecondary = Color.White,
    secondaryContainer = AccentTealSoft,
    onSecondaryContainer = AccentTeal,
    tertiary = AccentDeepBlue,
    onTertiary = Color.White,
    tertiaryContainer = GeminiVioletSoft,
    onTertiaryContainer = ActionBluePressed,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = CardSubtleSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = Color(0xFFF3F5FA),
    surfaceContainer = Color(0xFFECEFF7),
    surfaceContainerHigh = Color(0xFFE5E9F3),
    inverseSurface = Color(0xFF1B212E),
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFA8C7FF),
    outline = HairlineDivider,
    outlineVariant = PaperBackgroundTint,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedSoft,
    onErrorContainer = ErrorRed
)

private val BailianFallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AC2FF),
    onPrimary = Color(0xFF002D5E),
    primaryContainer = Color(0xFF123B6D),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF8CD0DC),
    onSecondary = Color(0xFF063640),
    secondaryContainer = Color(0xFF1A4B56),
    onSecondaryContainer = Color(0xFFD9EEF2),
    tertiary = Color(0xFFB4C5EE),
    onTertiary = Color(0xFF1B2F58),
    tertiaryContainer = Color(0xFF283A63),
    onTertiaryContainer = Color(0xFFE1EAFF),
    background = DarkPaperBackground,
    onBackground = DarkInkPrimary,
    surface = DarkCardSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkCardSubtleSurface,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF0D1016),
    surfaceContainerLow = DarkCardSurface,
    surfaceContainer = DarkCardSubtleSurface,
    surfaceContainerHigh = Color(0xFF2C3344),
    inverseSurface = CardWhite,
    inverseOnSurface = InkPrimary,
    inversePrimary = ActionBlue,
    outline = DarkHairlineDivider,
    outlineVariant = Color(0xFF222736),
    error = DarkErrorRed,
    onError = Color(0xFF470B18),
    errorContainer = DarkErrorRedSoft,
    onErrorContainer = Color(0xFFFFD9DF)
)

private fun buildMonochromeColorScheme(
    seed: Color,
    isDark: Boolean,
    pureBlackDark: Boolean
): ColorScheme {
    val tunedLightPrimary = if (seed.luminance() > 0.56f) {
        lerp(seed, Color.Black, 0.34f)
    } else {
        seed
    }
    val tunedDarkPrimary = if (seed.luminance() < 0.25f) {
        lerp(seed, Color.White, 0.45f)
    } else {
        lerp(seed, Color.White, 0.22f)
    }

    return if (isDark) {
        val bg = if (pureBlackDark) Color.Black else lerp(Color(0xFF101218), seed, 0.08f)
        val surf = if (pureBlackDark) Color(0xFF111318) else lerp(Color(0xFF1A1E28), seed, 0.10f)
        val subtle = if (pureBlackDark) Color(0xFF191C24) else lerp(Color(0xFF232836), seed, 0.12f)
        val container = lerp(Color(0xFF151923), seed, 0.40f)
        val onContainer = lerp(seed, Color.White, 0.80f)
        darkColorScheme(
            primary = tunedDarkPrimary,
            onPrimary = if (tunedDarkPrimary.luminance() > 0.45f) Color(0xFF0E1117) else Color.White,
            primaryContainer = container,
            onPrimaryContainer = onContainer,
            secondary = lerp(tunedDarkPrimary, Color(0xFFCBD5E1), 0.28f),
            onSecondary = Color(0xFF0E1117),
            secondaryContainer = lerp(container, surf, 0.30f),
            onSecondaryContainer = onContainer,
            tertiary = lerp(tunedDarkPrimary, Color.White, 0.18f),
            onTertiary = Color(0xFF0E1117),
            tertiaryContainer = container,
            onTertiaryContainer = onContainer,
            background = bg,
            onBackground = DarkInkPrimary,
            surface = surf,
            onSurface = DarkInkPrimary,
            surfaceVariant = subtle,
            onSurfaceVariant = DarkInkSecondary,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surf,
            surfaceContainer = subtle,
            surfaceContainerHigh = lerp(subtle, seed, 0.12f),
            outline = if (pureBlackDark) PureBlackDivider else DarkHairlineDivider,
            outlineVariant = if (pureBlackDark) Color(0xFF1C2029) else DarkHairlineDivider,
            error = DarkErrorRed,
            onError = Color(0xFF470B18),
            errorContainer = DarkErrorRedSoft,
            onErrorContainer = Color(0xFFFFD9DF)
        )
    } else {
        val bg = lerp(Color(0xFFF5F6FA), seed, 0.05f)
        val surf = lerp(Color.White, seed, 0.015f)
        val subtle = lerp(Color(0xFFF3F5FA), seed, 0.07f)
        val container = lerp(Color.White, seed, 0.16f)
        val onContainer = lerp(seed, Color.Black, 0.48f)
        lightColorScheme(
            primary = tunedLightPrimary,
            onPrimary = if (tunedLightPrimary.luminance() > 0.62f) InkPrimary else Color.White,
            primaryContainer = container,
            onPrimaryContainer = onContainer,
            secondary = lerp(tunedLightPrimary, Color(0xFF475569), 0.22f),
            onSecondary = Color.White,
            secondaryContainer = lerp(container, Color.White, 0.25f),
            onSecondaryContainer = onContainer,
            tertiary = lerp(tunedLightPrimary, Color.Black, 0.18f),
            onTertiary = Color.White,
            tertiaryContainer = container,
            onTertiaryContainer = onContainer,
            background = bg,
            onBackground = InkPrimary,
            surface = surf,
            onSurface = InkPrimary,
            surfaceVariant = subtle,
            onSurfaceVariant = InkSecondary,
            surfaceContainerLowest = surf,
            surfaceContainerLow = bg,
            surfaceContainer = lerp(bg, seed, 0.06f),
            surfaceContainerHigh = lerp(bg, seed, 0.10f),
            outline = lerp(HairlineDivider, seed, 0.12f),
            outlineVariant = HairlineDivider,
            error = ErrorRed,
            onError = Color.White,
            errorContainer = ErrorRedSoft,
            onErrorContainer = ErrorRed
        )
    }
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(28.dp),
    large = RoundedCornerShape(36.dp),
    extraLarge = RoundedCornerShape(44.dp)
)

@Composable
fun BailianTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    pureBlackDark: Boolean = false,
    colorSource: ThemeColorSource = ThemeColorSource.MONET,
    customMonoColor: Color = ActionBlue,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val effectivePureBlack = isDark && pureBlackDark
    val context = LocalContext.current

    val baseScheme: ColorScheme = when (colorSource) {
        ThemeColorSource.MONET -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) BailianFallbackDarkColorScheme else BailianFallbackLightColorScheme
            }
        }
        ThemeColorSource.DEFAULT_COLORFUL -> {
            if (isDark) BailianFallbackDarkColorScheme else BailianFallbackLightColorScheme
        }
        ThemeColorSource.CUSTOM_MONO -> {
            buildMonochromeColorScheme(
                seed = customMonoColor,
                isDark = isDark,
                pureBlackDark = effectivePureBlack
            )
        }
    }

    val finalScheme = if (effectivePureBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = PureBlackCardSurface,
            surfaceVariant = PureBlackSubtleSurface,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = PureBlackCardSurface,
            surfaceContainer = PureBlackSubtleSurface,
            surfaceContainerHigh = Color(0xFF20242E),
            outline = PureBlackDivider,
            outlineVariant = Color(0xFF1A1D26)
        )
    } else {
        baseScheme
    }

    val isMono = colorSource == ThemeColorSource.CUSTOM_MONO
    val extendedColors = if (isDark) {
        BailianExtendedColors(
            isDark = true,
            isPureBlack = effectivePureBlack,
            isMonochrome = isMono,
            monoAccent = finalScheme.primary,
            cardSurface = if (effectivePureBlack) PureBlackCardSurface else finalScheme.surface,
            cardSubtleSurface = if (effectivePureBlack) PureBlackSubtleSurface else finalScheme.surfaceContainer,
            cardBorder = if (effectivePureBlack) PureBlackDivider else DarkHairlineDivider,
            inkPrimary = DarkInkPrimary,
            inkSecondary = DarkInkSecondary,
            inkTertiary = DarkInkTertiary,
            hairlineDivider = if (effectivePureBlack) PureBlackDivider else DarkHairlineDivider,
            success = if (isMono) finalScheme.primary else DarkSuccessGreen,
            successSoft = if (isMono) finalScheme.primaryContainer else DarkSuccessGreenSoft,
            error = DarkErrorRed,
            errorSoft = DarkErrorRedSoft,
            warning = if (isMono) finalScheme.secondary else DarkBookmarkGold,
            warningSoft = if (isMono) finalScheme.secondaryContainer else DarkBookmarkGoldSoft,
            reviewedSurface = if (effectivePureBlack) Color(0xFF14161D) else Color(0xFF1E232E),
            reviewedBorder = if (effectivePureBlack) Color(0xFF252935) else Color(0xFF313847),
            reviewedBadgeBg = if (effectivePureBlack) Color(0xFF202430) else Color(0xFF2A3140),
            reviewedInk = Color(0xFF9AA3B5),
            reviewedSubInk = Color(0xFF7B8497)
        )
    } else {
        BailianExtendedColors(
            isDark = false,
            isPureBlack = false,
            isMonochrome = isMono,
            monoAccent = finalScheme.primary,
            cardSurface = CardWhite,
            cardSubtleSurface = if (isMono) finalScheme.surfaceVariant else CardSubtleSurface,
            cardBorder = if (isMono) finalScheme.outline else HairlineDivider,
            inkPrimary = InkPrimary,
            inkSecondary = InkSecondary,
            inkTertiary = InkTertiary,
            hairlineDivider = if (isMono) finalScheme.outlineVariant else HairlineDivider,
            success = if (isMono) finalScheme.primary else SuccessGreen,
            successSoft = if (isMono) finalScheme.primaryContainer else SuccessGreenSoft,
            error = ErrorRed,
            errorSoft = ErrorRedSoft,
            warning = if (isMono) finalScheme.secondary else BookmarkGold,
            warningSoft = if (isMono) finalScheme.secondaryContainer else BookmarkGoldSoft,
            reviewedSurface = Color(0xFFE7E9EF),
            reviewedBorder = Color(0xFFD0D4DF),
            reviewedBadgeBg = Color(0xFFD9DCE5),
            reviewedInk = Color(0xFF646C7E),
            reviewedSubInk = Color(0xFF7D8596)
        )
    }

    CompositionLocalProvider(LocalBailianColors provides extendedColors) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
