package com.example.settings

import android.content.Context

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ThemeColorSource {
    MONET,
    DEFAULT_COLORFUL,
    CUSTOM_MONO
}

enum class DockStyle {
    FLOATING,
    FIXED,
    GLASS
}

enum class AppLanguage(val tag: String, val nativeLabel: String) {
    ZH_CN("zh-CN", "简体中文"),
    EN("en", "English")
}

enum class AutoUpdateNetworkMode {
    WIFI_ONLY,
    WIFI_AND_CELLULAR
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pureBlackDark: Boolean = false,
    val themeColorSource: ThemeColorSource = ThemeColorSource.MONET,
    val customMonoColorArgb: Long = 0xFF003B76L,
    val dockStyle: DockStyle = DockStyle.GLASS,
    val settingsIconFilledBg: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.ZH_CN,
    val autoUpdateCoursesEnabled: Boolean = false,
    val autoUpdateIntervalHours: Int = 24,
    val autoUpdateNetworkMode: AutoUpdateNetworkMode = AutoUpdateNetworkMode.WIFI_ONLY,
    val soundEffectsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val lastCourseAutoUpdateAt: Long = 0L
)

class AppSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name).orEmpty())
        }.getOrDefault(ThemeMode.SYSTEM)

        val colorSource = runCatching {
            ThemeColorSource.valueOf(prefs.getString(KEY_COLOR_SOURCE, ThemeColorSource.MONET.name).orEmpty())
        }.getOrDefault(ThemeColorSource.MONET)

        val dockStyle = runCatching {
            DockStyle.valueOf(prefs.getString(KEY_DOCK_STYLE, DockStyle.GLASS.name).orEmpty())
        }.getOrDefault(DockStyle.GLASS)

        val language = runCatching {
            AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, AppLanguage.ZH_CN.name).orEmpty())
        }.getOrDefault(AppLanguage.ZH_CN)

        val networkMode = runCatching {
            AutoUpdateNetworkMode.valueOf(
                prefs.getString(KEY_AUTO_UPDATE_NETWORK, AutoUpdateNetworkMode.WIFI_ONLY.name).orEmpty()
            )
        }.getOrDefault(AutoUpdateNetworkMode.WIFI_ONLY)

        return AppSettings(
            themeMode = themeMode,
            pureBlackDark = prefs.getBoolean(KEY_PURE_BLACK_DARK, false),
            themeColorSource = colorSource,
            customMonoColorArgb = prefs.getLong(KEY_CUSTOM_MONO_ARGB, 0xFF003B76L),
            dockStyle = dockStyle,
            settingsIconFilledBg = prefs.getBoolean(KEY_SETTINGS_ICON_FILLED, true),
            appLanguage = language,
            autoUpdateCoursesEnabled = prefs.getBoolean(KEY_AUTO_UPDATE_ENABLED, false),
            autoUpdateIntervalHours = prefs.getInt(KEY_AUTO_UPDATE_HOURS, 24).coerceIn(6, 168),
            autoUpdateNetworkMode = networkMode,
            soundEffectsEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            lastCourseAutoUpdateAt = prefs.getLong(KEY_LAST_AUTO_UPDATE_AT, 0L)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putBoolean(KEY_PURE_BLACK_DARK, settings.pureBlackDark)
            .putString(KEY_COLOR_SOURCE, settings.themeColorSource.name)
            .putLong(KEY_CUSTOM_MONO_ARGB, settings.customMonoColorArgb)
            .putString(KEY_DOCK_STYLE, settings.dockStyle.name)
            .putBoolean(KEY_SETTINGS_ICON_FILLED, settings.settingsIconFilledBg)
            .putString(KEY_LANGUAGE, settings.appLanguage.name)
            .putBoolean(KEY_AUTO_UPDATE_ENABLED, settings.autoUpdateCoursesEnabled)
            .putInt(KEY_AUTO_UPDATE_HOURS, settings.autoUpdateIntervalHours)
            .putString(KEY_AUTO_UPDATE_NETWORK, settings.autoUpdateNetworkMode.name)
            .putBoolean(KEY_SOUND_ENABLED, settings.soundEffectsEnabled)
            .putBoolean(KEY_HAPTIC_ENABLED, settings.hapticFeedbackEnabled)
            .putLong(KEY_LAST_AUTO_UPDATE_AT, settings.lastCourseAutoUpdateAt)
            .apply()
    }

    fun updateLastAutoUpdateAt(timestampMillis: Long) {
        prefs.edit().putLong(KEY_LAST_AUTO_UPDATE_AT, timestampMillis).apply()
    }

    companion object {
        private const val PREFS_NAME = "bailian_app_preferences"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PURE_BLACK_DARK = "pure_black_dark"
        private const val KEY_COLOR_SOURCE = "theme_color_source"
        private const val KEY_CUSTOM_MONO_ARGB = "custom_mono_argb"
        private const val KEY_DOCK_STYLE = "dock_style"
        private const val KEY_SETTINGS_ICON_FILLED = "settings_icon_filled_bg"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_AUTO_UPDATE_ENABLED = "auto_update_enabled"
        private const val KEY_AUTO_UPDATE_HOURS = "auto_update_hours"
        private const val KEY_AUTO_UPDATE_NETWORK = "auto_update_network"
        private const val KEY_SOUND_ENABLED = "sound_effects_enabled"
        private const val KEY_HAPTIC_ENABLED = "haptic_feedback_enabled"
        private const val KEY_LAST_AUTO_UPDATE_AT = "last_auto_update_at"

        val AUTO_UPDATE_INTERVAL_OPTIONS = listOf(6, 12, 24, 72, 168)
    }
}
