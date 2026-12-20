package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.settings.AppLanguage
import com.example.settings.AppSettings
import com.example.settings.DockStyle
import com.example.settings.ThemeColorSource
import com.example.settings.ThemeMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors

private val MonoPalettePresets = listOf(
    0xFF003B76L,
    0xFF1D4ED8L,
    0xFF0F766EL,
    0xFF15803DL,
    0xFFB45309L,
    0xFFBE123CL,
    0xFF7E22CEL,
    0xFF334155L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeSettingsPage(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val filledBg = settings.settingsIconFilledBg

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Appearance Mode (System / Light / Dark) + Pure Black Dark toggle
        SettingsSectionCard {
            SettingsCardHeader(
                icon = Icons.Rounded.SettingsBrightness,
                title = strings.themeModeTitle,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePillChip(
                    label = strings.themeModeSystem,
                    selected = settings.themeMode == ThemeMode.SYSTEM,
                    onClick = { onUpdateSettings { it.copy(themeMode = ThemeMode.SYSTEM) } },
                    testTag = "theme_mode_system",
                    icon = Icons.Rounded.SettingsBrightness,
                    modifier = Modifier.weight(1f)
                )
                SelectablePillChip(
                    label = strings.themeModeLight,
                    selected = settings.themeMode == ThemeMode.LIGHT,
                    onClick = { onUpdateSettings { it.copy(themeMode = ThemeMode.LIGHT) } },
                    testTag = "theme_mode_light",
                    icon = Icons.Rounded.LightMode,
                    modifier = Modifier.weight(1f)
                )
                SelectablePillChip(
                    label = strings.themeModeDark,
                    selected = settings.themeMode == ThemeMode.DARK,
                    onClick = { onUpdateSettings { it.copy(themeMode = ThemeMode.DARK) } },
                    testTag = "theme_mode_dark",
                    icon = Icons.Rounded.DarkMode,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = extended.hairlineDivider)

            SettingsSwitchRow(
                icon = Icons.Rounded.DarkMode,
                title = strings.pureBlackDarkTitle,
                checked = settings.pureBlackDark,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(pureBlackDark = checked) } },
                filledBg = filledBg,
                switchTag = "theme_pure_black_switch"
            )
        }

        // Theme Color Source (Monet / Default Colorful / Global Monochrome)
        SettingsSectionCard {
            SettingsCardHeader(
                icon = Icons.Rounded.Palette,
                title = strings.themeColorSourceTitle,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectableOptionRow(
                    label = strings.colorSourceMonet,
                    selected = settings.themeColorSource == ThemeColorSource.MONET,
                    onClick = { onUpdateSettings { it.copy(themeColorSource = ThemeColorSource.MONET) } },
                    testTag = "theme_color_monet"
                )
                SelectableOptionRow(
                    label = strings.colorSourceDefaultColorful,
                    selected = settings.themeColorSource == ThemeColorSource.DEFAULT_COLORFUL,
                    onClick = { onUpdateSettings { it.copy(themeColorSource = ThemeColorSource.DEFAULT_COLORFUL) } },
                    testTag = "theme_color_default"
                )
                SelectableOptionRow(
                    label = strings.colorSourceCustomMono,
                    selected = settings.themeColorSource == ThemeColorSource.CUSTOM_MONO,
                    onClick = { onUpdateSettings { it.copy(themeColorSource = ThemeColorSource.CUSTOM_MONO) } },
                    testTag = "theme_color_mono"
                )
            }

            if (settings.themeColorSource == ThemeColorSource.CUSTOM_MONO) {
                HorizontalDivider(color = extended.hairlineDivider)
                Text(
                    text = strings.customPaletteTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                // Curated presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonoPalettePresets.forEach { argb ->
                        val color = Color(argb.toInt())
                        val selected = (settings.customMonoColorArgb and 0xFFFFFFFFL) == (argb and 0xFFFFFFFFL)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) extended.inkPrimary else Color.White.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateSettings { it.copy(customMonoColorArgb = argb) }
                                }
                                .testTag("mono_swatch_${argb.toString(16)}")
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Interactive HSV Palette Picker
                HsvColorPalettePicker(
                    selectedColor = Color(settings.customMonoColorArgb.toInt()),
                    onColorChanged = { picked ->
                        val argb = (picked.toArgb().toLong() and 0xFFFFFFFFL) or 0xFF000000L
                        onUpdateSettings { it.copy(customMonoColorArgb = argb) }
                    }
                )
            }
        }

        // Bottom Bar Style + Settings Icon Background Fill
        SettingsSectionCard {
            SettingsCardHeader(
                icon = Icons.Rounded.Dock,
                title = strings.dockStyleTitle,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SelectablePillChip(
                    label = strings.dockStyleFloating,
                    selected = settings.dockStyle == DockStyle.FLOATING,
                    onClick = { onUpdateSettings { it.copy(dockStyle = DockStyle.FLOATING) } },
                    testTag = "theme_dock_floating",
                    modifier = Modifier.weight(1f)
                )
                SelectablePillChip(
                    label = strings.dockStyleFixed,
                    selected = settings.dockStyle == DockStyle.FIXED,
                    onClick = { onUpdateSettings { it.copy(dockStyle = DockStyle.FIXED) } },
                    testTag = "theme_dock_fixed",
                    modifier = Modifier.weight(1f)
                )
                SelectablePillChip(
                    label = strings.dockStyleGlass,
                    selected = settings.dockStyle == DockStyle.GLASS,
                    onClick = { onUpdateSettings { it.copy(dockStyle = DockStyle.GLASS) } },
                    testTag = "theme_dock_glass",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = extended.hairlineDivider)

            SettingsSwitchRow(
                icon = Icons.Rounded.Style,
                title = strings.settingsIconFillTitle,
                checked = settings.settingsIconFilledBg,
                onCheckedChange = { checked -> onUpdateSettings { it.copy(settingsIconFilledBg = checked) } },
                filledBg = filledBg,
                switchTag = "theme_icon_fill_switch"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun HsvColorPalettePicker(
    selectedColor: Color,
    onColorChanged: (Color) -> Unit
) {
    val extended = LocalBailianColors.current
    val initialHsv = remember {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(selectedColor.toArgb(), arr)
        arr
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }

    val hexLabel = remember(selectedColor) {
        val argb = selectedColor.toArgb() and 0xFFFFFF
        String.format("#%06X", argb)
    }

    fun emitColor(h: Float, s: Float, v: Float) {
        val intColor = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        onColorChanged(Color(intColor))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, extended.cardBorder, RoundedCornerShape(22.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        val nextSat = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val nextVal = (1f - (offset.y / size.height.coerceAtLeast(1))).coerceIn(0.15f, 1f)
                        sat = nextSat
                        value = nextVal
                        emitColor(hue, nextSat, nextVal)
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nextSat = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val nextVal = (1f - (change.position.y / size.height.coerceAtLeast(1))).coerceIn(0.15f, 1f)
                        sat = nextSat
                        value = nextVal
                        emitColor(hue, nextSat, nextVal)
                    }
                }
                .testTag("hsv_palette_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val hueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color.White, hueColor)),
                    cornerRadius = CornerRadius(22.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
                    cornerRadius = CornerRadius(22.dp.toPx())
                )
                val cx = (sat * size.width).coerceIn(0f, size.width)
                val cy = ((1f - value) * size.height).coerceIn(0f, size.height)
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = selectedColor,
                    radius = 8.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        // Hue bar + live color hex preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(selectedColor)
                    .border(1.5.dp, extended.cardBorder, CircleShape)
            )
            Slider(
                value = hue,
                onValueChange = { nextHue ->
                    hue = nextHue
                    emitColor(nextHue, sat, value)
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))),
                    activeTrackColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hsv_hue_slider")
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = extended.cardSubtleSurface
            ) {
                Text(
                    text = hexLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun LanguageSettingsPage(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsSectionCard {
            // Native language names MUST remain invariant regardless of active locale
            AppLanguage.entries.forEachIndexed { idx, lang ->
                val selected = settings.appLanguage == lang
                Surface(
                    onClick = { onUpdateSettings { it.copy(appLanguage = lang) } },
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) primarySoft.copy(alpha = 0.7f) else extended.cardSubtleSurface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) primary else extended.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lang_option_${lang.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsLeadingIcon(
                            icon = Icons.Rounded.Translate,
                            tint = if (selected) primary else extended.inkSecondary,
                            tintBg = if (selected) primary.copy(alpha = 0.14f) else extended.cardSurface,
                            filledBg = settings.settingsIconFilledBg
                        )
                        Text(
                            text = lang.nativeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) primary else extended.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                if (idx < AppLanguage.entries.lastIndex) {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
internal fun SelectableOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) primarySoft.copy(alpha = 0.7f) else extended.cardSubtleSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) primary else extended.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) primary else extended.inkPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun SelectablePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) primary else extended.cardSubtleSurface,
        border = BorderStroke(1.dp, if (selected) primary else extended.cardBorder),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) onPrimary else extended.inkSecondary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) onPrimary else extended.inkPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun SettingsSectionCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val extended = LocalBailianColors.current
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = extended.cardSurface,
        border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
        shadowElevation = if (extended.isDark) 0.dp else 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun SettingsLeadingIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    tintBg: Color,
    filledBg: Boolean
) {
    if (filledBg) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tintBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun SettingsCardHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color,
    tintBg: Color,
    filledBg: Boolean
) {
    val extended = LocalBailianColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsLeadingIcon(
            icon = icon,
            tint = tint,
            tintBg = tintBg,
            filledBg = filledBg
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = extended.inkPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun SettingsSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    filledBg: Boolean,
    switchTag: String
) {
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsLeadingIcon(
            icon = icon,
            tint = if (checked) primary else extended.inkSecondary,
            tintBg = if (checked) primarySoft else extended.cardSubtleSurface,
            filledBg = filledBg
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = extended.inkPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = primary
            ),
            modifier = Modifier.testTag(switchTag)
        )
    }
}
