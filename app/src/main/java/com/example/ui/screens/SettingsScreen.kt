package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.SmartRecognitionConfig
import com.example.settings.AppSettings
import com.example.ui.components.HyperOsAmbientBackground
import com.example.ui.glasmio.GlassStage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors

private enum class SettingsSubPage {
    HUB,
    THEME,
    LANGUAGE,
    GENERAL,
    ADVANCED,
    ABOUT
}

/**
 * Modular full-page Settings hub with 3 categories:
 * - General (Theme, Language)
 * - Preferences (General Settings, Advanced Settings)
 * - Other (About)
 */
@Composable
fun SettingsScreen(
    initialConfig: SmartRecognitionConfig,
    appSettings: AppSettings,
    isRunningManualUpdate: Boolean,
    isTestingAi: Boolean,
    aiTestFeedback: Pair<Boolean, String>?,
    onBack: () -> Unit,
    onUpdateAppSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTriggerManualCourseUpdate: () -> Unit,
    onSaveSmartConfig: (SmartRecognitionConfig) -> Unit,
    onTestAiConnection: (SmartRecognitionConfig) -> Unit,
    onTestTts: (SmartRecognitionConfig) -> Unit,
    onOpenSystemTtsSettings: () -> Unit,
    onOpenCourseLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activePage by remember { mutableStateOf(SettingsSubPage.HUB) }
    var smartDraft by remember(initialConfig) { mutableStateOf(initialConfig) }

    val handleBack: () -> Unit = {
        if (activePage == SettingsSubPage.HUB) onBack() else activePage = SettingsSubPage.HUB
    }
    BackHandler(onBack = handleBack)

    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer

    val topTitle = when (activePage) {
        SettingsSubPage.HUB -> strings.settingsTitle
        SettingsSubPage.THEME -> strings.themeTitle
        SettingsSubPage.LANGUAGE -> strings.languageTitle
        SettingsSubPage.GENERAL -> strings.generalSettingsTitle
        SettingsSubPage.ADVANCED -> strings.advancedSettingsTitle
        SettingsSubPage.ABOUT -> strings.aboutTitle
    }

    GlassStage(
        modifier = modifier.fillMaxSize(),
        background = {
            HyperOsAmbientBackground(
                accentColor = if (extended.isMonochrome) extended.monoAccent else primary,
                modifier = Modifier.fillMaxSize()
            )
        }
    ) { glassBackdrop ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with circular back button matching About & rest of app
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FloatingCircleButton(
                    onClick = handleBack,
                    contentDescription = strings.back,
                    testTag = "settings_back_button",
                    backdrop = glassBackdrop,
                    surfaceColor = extended.cardSurface
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = extended.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = topTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp)
                )
                if (activePage == SettingsSubPage.ADVANCED) {
                    Button(
                        onClick = { onSaveSmartConfig(smartDraft) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_save_smart_button")
                    ) {
                        Text(
                            text = strings.save,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = activePage,
                transitionSpec = {
                    val forward = targetState != SettingsSubPage.HUB
                    if (forward) {
                        slideInHorizontally(tween(240)) { it } togetherWith
                            slideOutHorizontally(tween(240)) { -it }
                    } else {
                        slideInHorizontally(tween(240)) { -it } togetherWith
                            slideOutHorizontally(tween(240)) { it }
                    }
                },
                label = "settings_subpage_slide",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) { page ->
                when (page) {
                    SettingsSubPage.HUB -> {
                        SettingsHubContent(
                            settings = appSettings,
                            smartActiveCount = initialConfig.activeModuleCount,
                            onNavigate = { activePage = it }
                        )
                    }
                    SettingsSubPage.THEME -> {
                        ThemeSettingsPage(
                            settings = appSettings,
                            onUpdateSettings = onUpdateAppSettings,
                            onBack = { activePage = SettingsSubPage.HUB }
                        )
                    }
                    SettingsSubPage.LANGUAGE -> {
                        LanguageSettingsPage(
                            settings = appSettings,
                            onUpdateSettings = onUpdateAppSettings,
                            onBack = { activePage = SettingsSubPage.HUB }
                        )
                    }
                    SettingsSubPage.GENERAL -> {
                        GeneralSettingsPage(
                            settings = appSettings,
                            isRunningManualUpdate = isRunningManualUpdate,
                            onUpdateSettings = onUpdateAppSettings,
                            onTriggerManualUpdate = onTriggerManualCourseUpdate,
                            onBack = { activePage = SettingsSubPage.HUB }
                        )
                    }
                    SettingsSubPage.ADVANCED -> {
                        AdvancedSettingsPage(
                            draft = smartDraft,
                            onDraftChange = { smartDraft = it },
                            filledBg = appSettings.settingsIconFilledBg,
                            isTestingAi = isTestingAi,
                            aiTestFeedback = aiTestFeedback,
                            onSaveSmartConfig = onSaveSmartConfig,
                            onTestAiConnection = onTestAiConnection,
                            onTestTts = onTestTts,
                            onOpenSystemTtsSettings = onOpenSystemTtsSettings,
                            onOpenCourseLibrary = onOpenCourseLibrary,
                            onBack = { activePage = SettingsSubPage.HUB }
                        )
                    }
                    SettingsSubPage.ABOUT -> {
                        AboutSettingsPage(
                            filledBg = appSettings.settingsIconFilledBg,
                            onBack = { activePage = SettingsSubPage.HUB }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHubContent(
    settings: AppSettings,
    smartActiveCount: Int,
    onNavigate: (SettingsSubPage) -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val filledBg = settings.settingsIconFilledBg

    val badgeValue = if (smartActiveCount > 0) {
        "$smartActiveCount${strings.configuredModulesSuffix}"
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Category 1: General (Theme, Language)
        SettingsGroupLabel(strings.sectionGeneralCategory)
        SettingsSectionCard {
            SettingsNavRow(
                icon = Icons.Rounded.Palette,
                title = strings.themeTitle,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg,
                onClick = { onNavigate(SettingsSubPage.THEME) },
                testTag = "settings_hub_theme"
            )
            HorizontalDivider(color = extended.hairlineDivider)
            SettingsNavRow(
                icon = Icons.Rounded.Translate,
                title = strings.languageTitle,
                valueText = settings.appLanguage.nativeLabel,
                tint = if (extended.isMonochrome) primary else extended.success,
                tintBg = if (extended.isMonochrome) primarySoft else extended.successSoft,
                filledBg = filledBg,
                onClick = { onNavigate(SettingsSubPage.LANGUAGE) },
                testTag = "settings_hub_language"
            )
        }

        // Category 2: Preferences (General Settings, Advanced Settings)
        SettingsGroupLabel(strings.sectionSettingsCategory)
        SettingsSectionCard {
            SettingsNavRow(
                icon = Icons.Rounded.Tune,
                title = strings.generalSettingsTitle,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg,
                onClick = { onNavigate(SettingsSubPage.GENERAL) },
                testTag = "settings_hub_general"
            )
            HorizontalDivider(color = extended.hairlineDivider)
            SettingsNavRow(
                icon = Icons.Rounded.AutoAwesome,
                title = strings.advancedSettingsTitle,
                valueText = badgeValue,
                tint = MaterialTheme.colorScheme.tertiary,
                tintBg = MaterialTheme.colorScheme.tertiaryContainer,
                filledBg = filledBg,
                onClick = { onNavigate(SettingsSubPage.ADVANCED) },
                testTag = "settings_hub_advanced"
            )
        }

        // Category 3: Other (About)
        SettingsGroupLabel(strings.sectionOtherCategory)
        SettingsSectionCard {
            SettingsNavRow(
                icon = Icons.Rounded.Info,
                title = strings.aboutTitle,
                tint = extended.inkPrimary,
                tintBg = extended.cardSubtleSurface,
                filledBg = filledBg,
                onClick = { onNavigate(SettingsSubPage.ABOUT) },
                testTag = "settings_hub_about"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    val extended = LocalBailianColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = extended.inkSecondary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
    )
}

@Composable
internal fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    tintBg: Color,
    filledBg: Boolean,
    onClick: () -> Unit,
    testTag: String,
    valueText: String? = null
) {
    val extended = LocalBailianColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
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
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (!valueText.isNullOrBlank()) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = extended.inkSecondary,
                fontWeight = FontWeight.Medium
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = extended.inkTertiary
        )
    }
}
