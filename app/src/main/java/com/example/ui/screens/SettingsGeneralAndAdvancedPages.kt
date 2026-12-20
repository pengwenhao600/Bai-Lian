package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ai.SmartRecognitionConfig
import com.example.settings.AppSettings
import com.example.settings.AppSettingsStore
import com.example.settings.AutoUpdateNetworkMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalBailianColors
import com.example.work.BatteryOptimizationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneralSettingsPage(
    settings: AppSettings,
    isRunningManualUpdate: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onTriggerManualUpdate: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val filledBg = settings.settingsIconFilledBg

    var isUnrestrictedBattery by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUnrestrictedBattery = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val lastUpdatedLabel = remember(settings.lastCourseAutoUpdateAt, strings) {
        if (settings.lastCourseAutoUpdateAt <= 0L) {
            strings.neverUpdated
        } else {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            "${strings.lastUpdatedPrefix}: ${fmt.format(Date(settings.lastCourseAutoUpdateAt))}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Auto-update courses card
        SettingsSectionCard {
            SettingsSwitchRow(
                icon = Icons.Rounded.CloudSync,
                title = strings.autoUpdateCourseTitle,
                checked = settings.autoUpdateCoursesEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(autoUpdateCoursesEnabled = checked) }
                },
                filledBg = filledBg,
                switchTag = "general_auto_update_switch"
            )

            AnimatedVisibility(visible = settings.autoUpdateCoursesEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = extended.hairlineDivider)
                    Text(
                        text = strings.autoUpdateScheduleTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppSettingsStore.AUTO_UPDATE_INTERVAL_OPTIONS.forEach { hours ->
                            val label = if (hours >= 24 && hours % 24 == 0) {
                                String.format(strings.intervalDaysFormat, hours / 24)
                            } else {
                                String.format(strings.intervalHoursFormat, hours)
                            }
                            SelectablePillChip(
                                label = label,
                                selected = settings.autoUpdateIntervalHours == hours,
                                onClick = { onUpdateSettings { it.copy(autoUpdateIntervalHours = hours) } },
                                testTag = "auto_update_interval_$hours"
                            )
                        }
                    }

                    Text(
                        text = strings.autoUpdateNetworkTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = extended.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectablePillChip(
                            label = strings.networkWifiOnly,
                            selected = settings.autoUpdateNetworkMode == AutoUpdateNetworkMode.WIFI_ONLY,
                            onClick = {
                                onUpdateSettings { it.copy(autoUpdateNetworkMode = AutoUpdateNetworkMode.WIFI_ONLY) }
                            },
                            testTag = "auto_update_wifi_only",
                            icon = Icons.Rounded.Wifi,
                            modifier = Modifier.weight(1f)
                        )
                        SelectablePillChip(
                            label = strings.networkWifiAndCellular,
                            selected = settings.autoUpdateNetworkMode == AutoUpdateNetworkMode.WIFI_AND_CELLULAR,
                            onClick = {
                                onUpdateSettings { it.copy(autoUpdateNetworkMode = AutoUpdateNetworkMode.WIFI_AND_CELLULAR) }
                            },
                            testTag = "auto_update_wifi_cellular",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            HorizontalDivider(color = extended.hairlineDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = lastUpdatedLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onTriggerManualUpdate,
                    enabled = !isRunningManualUpdate,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("general_update_now_button")
                ) {
                    if (isRunningManualUpdate) {
                        CircularProgressIndicator(
                            color = primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.updateNow, color = primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Unrestricted background battery card (zero-permission Settings Intent)
        Surface(
            onClick = { BatteryOptimizationHelper.openUnrestrictedBatterySettings(context) },
            shape = RoundedCornerShape(32.dp),
            color = extended.cardSurface,
            border = if (extended.isDark) BorderStroke(1.dp, extended.cardBorder) else null,
            shadowElevation = if (extended.isDark) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("general_unrestricted_battery_row")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsLeadingIcon(
                    icon = Icons.Rounded.BatteryChargingFull,
                    tint = if (isUnrestrictedBattery) extended.success else primary,
                    tintBg = if (isUnrestrictedBattery) extended.successSoft else primarySoft,
                    filledBg = filledBg
                )
                Text(
                    text = strings.unrestrictedBatteryTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isUnrestrictedBattery) extended.successSoft else extended.cardSubtleSurface
                ) {
                    Text(
                        text = if (isUnrestrictedBattery) strings.unrestrictedEnabled else strings.unrestrictedDefault,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUnrestrictedBattery) extended.success else extended.inkSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = extended.inkTertiary
                )
            }
        }

        // Sound effects & Haptic vibration switches
        SettingsSectionCard {
            SettingsSwitchRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = strings.appSoundEffectsTitle,
                checked = settings.soundEffectsEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(soundEffectsEnabled = checked) }
                },
                filledBg = filledBg,
                switchTag = "general_sound_switch"
            )
            HorizontalDivider(color = extended.hairlineDivider)
            SettingsSwitchRow(
                icon = Icons.Rounded.Vibration,
                title = strings.appHapticTitle,
                checked = settings.hapticFeedbackEnabled,
                onCheckedChange = { checked ->
                    onUpdateSettings { it.copy(hapticFeedbackEnabled = checked) }
                },
                filledBg = filledBg,
                switchTag = "general_haptic_switch"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
fun AdvancedSettingsPage(
    draft: SmartRecognitionConfig,
    onDraftChange: (SmartRecognitionConfig) -> Unit,
    filledBg: Boolean,
    isTestingAi: Boolean,
    aiTestFeedback: Pair<Boolean, String>?,
    onSaveSmartConfig: (SmartRecognitionConfig) -> Unit,
    onTestAiConnection: (SmartRecognitionConfig) -> Unit,
    onTestTts: (SmartRecognitionConfig) -> Unit,
    onOpenSystemTtsSettings: () -> Unit,
    onOpenCourseLibrary: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer

    var showApiKey by remember { mutableStateOf(false) }
    var showOverridesJudge by remember {
        mutableStateOf(draft.judgeBaseUrl.isNotBlank() || draft.judgeApiKey.isNotBlank())
    }
    var showOverridesStt by remember {
        mutableStateOf(draft.sttBaseUrl.isNotBlank() || draft.sttApiKey.isNotBlank())
    }
    var showOverridesTts by remember {
        mutableStateOf(draft.ttsBaseUrl.isNotBlank() || draft.ttsApiKey.isNotBlank())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsSectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsLeadingIcon(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = MaterialTheme.colorScheme.tertiary,
                    tintBg = MaterialTheme.colorScheme.tertiaryContainer,
                    filledBg = filledBg
                )
                Text(
                    text = strings.smartRecognitionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = extended.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(primarySoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "OpenAI",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            SettingsTextField(
                value = draft.baseUrl,
                onValueChange = { onDraftChange(draft.copy(baseUrl = it)) },
                label = "Base URL",
                placeholder = "https://api.openai.com/v1",
                testTag = "smart_base_url_input"
            )
            SettingsTextField(
                value = draft.apiKey,
                onValueChange = { onDraftChange(draft.copy(apiKey = it)) },
                label = "API Key",
                placeholder = "sk-...",
                isSecret = true,
                showSecret = showApiKey,
                onToggleSecret = { showApiKey = !showApiKey },
                testTag = "smart_api_key_input"
            )

            HorizontalDivider(color = extended.hairlineDivider)

            SmartModuleBlock(
                icon = Icons.Rounded.AutoAwesome,
                title = strings.aiJudgeTitle,
                checked = draft.judgeEnabled,
                onCheckedChange = { onDraftChange(draft.copy(judgeEnabled = it)) },
                switchTag = "smart_judge_switch",
                modelValue = draft.judgeModel,
                onModelChange = { onDraftChange(draft.copy(judgeModel = it)) },
                modelPlaceholder = "gpt-4o-mini",
                modelTag = "smart_judge_model_input",
                showOverrides = showOverridesJudge,
                onToggleOverrides = { showOverridesJudge = !showOverridesJudge },
                overrideBaseUrl = draft.judgeBaseUrl,
                onOverrideBaseUrlChange = { onDraftChange(draft.copy(judgeBaseUrl = it)) },
                overrideApiKey = draft.judgeApiKey,
                onOverrideApiKeyChange = { onDraftChange(draft.copy(judgeApiKey = it)) }
            )

            HorizontalDivider(color = extended.hairlineDivider)

            SmartModuleBlock(
                icon = Icons.Rounded.GraphicEq,
                title = strings.sttTitle,
                checked = draft.sttEnabled,
                onCheckedChange = { onDraftChange(draft.copy(sttEnabled = it)) },
                switchTag = "smart_stt_switch",
                modelValue = draft.sttModel,
                onModelChange = { onDraftChange(draft.copy(sttModel = it)) },
                modelPlaceholder = "whisper-1",
                modelTag = "smart_stt_model_input",
                showOverrides = showOverridesStt,
                onToggleOverrides = { showOverridesStt = !showOverridesStt },
                overrideBaseUrl = draft.sttBaseUrl,
                onOverrideBaseUrlChange = { onDraftChange(draft.copy(sttBaseUrl = it)) },
                overrideApiKey = draft.sttApiKey,
                onOverrideApiKeyChange = { onDraftChange(draft.copy(sttApiKey = it)) }
            )

            HorizontalDivider(color = extended.hairlineDivider)

            SmartModuleBlock(
                icon = Icons.Rounded.RecordVoiceOver,
                title = strings.ttsTitle,
                checked = draft.ttsEnabled,
                onCheckedChange = { onDraftChange(draft.copy(ttsEnabled = it)) },
                switchTag = "smart_tts_switch",
                modelValue = draft.ttsModel,
                onModelChange = { onDraftChange(draft.copy(ttsModel = it)) },
                modelPlaceholder = "tts-1",
                modelTag = "smart_tts_model_input",
                showOverrides = showOverridesTts,
                onToggleOverrides = { showOverridesTts = !showOverridesTts },
                overrideBaseUrl = draft.ttsBaseUrl,
                onOverrideBaseUrlChange = { onDraftChange(draft.copy(ttsBaseUrl = it)) },
                overrideApiKey = draft.ttsApiKey,
                onOverrideApiKeyChange = { onDraftChange(draft.copy(ttsApiKey = it)) },
                extraContent = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmartRecognitionConfig.AVAILABLE_VOICES.forEach { voice ->
                            val selected = draft.ttsVoice == voice
                            Surface(
                                onClick = { onDraftChange(draft.copy(ttsVoice = voice)) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) primary else extended.cardSubtleSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) primary else extended.cardBorder
                                )
                            ) {
                                Text(
                                    text = voice,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else extended.inkSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            )

            if (aiTestFeedback != null) {
                val (ok, msg) = aiTestFeedback
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (ok) extended.successSoft else extended.errorSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) extended.success else extended.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onTestAiConnection(draft) },
                    enabled = !isTestingAi,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, extended.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("smart_test_connection_button")
                ) {
                    if (isTestingAi) {
                        CircularProgressIndicator(
                            color = primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(strings.testJudge, color = extended.inkPrimary)
                    }
                }
                OutlinedButton(
                    onClick = { onTestTts(draft) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, extended.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("smart_test_tts_button")
                ) {
                    Text(strings.previewTts, color = extended.inkPrimary)
                }
            }

            Button(
                onClick = { onSaveSmartConfig(draft) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("advanced_save_smart_button")
            ) {
                Text(strings.save, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        }

        // System speech & Course library links
        SettingsSectionCard {
            SettingsNavRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = strings.localEnglishTtsTest,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg,
                onClick = { onTestTts(draft.copy(ttsEnabled = false)) },
                testTag = "settings_test_local_tts"
            )
            HorizontalDivider(color = extended.hairlineDivider)
            SettingsNavRow(
                icon = Icons.Rounded.SettingsVoice,
                title = strings.systemTtsSettings,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg,
                onClick = onOpenSystemTtsSettings,
                testTag = "settings_system_tts"
            )
            HorizontalDivider(color = extended.hairlineDivider)
            SettingsNavRow(
                icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                title = strings.courseLibrary,
                tint = primary,
                tintBg = primarySoft,
                filledBg = filledBg,
                onClick = onOpenCourseLibrary,
                testTag = "settings_course_library"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun SmartModuleBlock(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String,
    modelValue: String,
    onModelChange: (String) -> Unit,
    modelPlaceholder: String,
    modelTag: String,
    showOverrides: Boolean,
    onToggleOverrides: () -> Unit,
    overrideBaseUrl: String,
    onOverrideBaseUrlChange: (String) -> Unit,
    overrideApiKey: String,
    onOverrideApiKeyChange: (String) -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    val extended = LocalBailianColors.current
    val primary = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) primary else extended.inkTertiary,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = extended.inkPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleOverrides) {
                Icon(
                    imageVector = if (showOverrides) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = title,
                    tint = extended.inkSecondary
                )
            }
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

        AnimatedVisibility(visible = checked || showOverrides) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsTextField(
                    value = modelValue,
                    onValueChange = onModelChange,
                    label = "Model",
                    placeholder = modelPlaceholder,
                    testTag = modelTag
                )
                extraContent?.invoke()
                if (showOverrides) {
                    SettingsTextField(
                        value = overrideBaseUrl,
                        onValueChange = onOverrideBaseUrlChange,
                        label = "Override Base URL",
                        placeholder = "https://...",
                        testTag = "${modelTag}_override_url"
                    )
                    SettingsTextField(
                        value = overrideApiKey,
                        onValueChange = onOverrideApiKeyChange,
                        label = "Override API Key",
                        placeholder = "sk-...",
                        isSecret = true,
                        showSecret = false,
                        onToggleSecret = null,
                        testTag = "${modelTag}_override_key"
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    isSecret: Boolean = false,
    showSecret: Boolean = true,
    onToggleSecret: (() -> Unit)? = null
) {
    val extended = LocalBailianColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        visualTransformation = if (isSecret && !showSecret) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isSecret && onToggleSecret != null) {
            {
                IconButton(onClick = onToggleSecret) {
                    Icon(
                        imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = extended.inkSecondary
                    )
                }
            }
        } else {
            null
        },
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = extended.cardBorder,
            focusedContainerColor = extended.cardSubtleSurface,
            unfocusedContainerColor = extended.cardSubtleSurface,
            focusedTextColor = extended.inkPrimary,
            unfocusedTextColor = extended.inkPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
