package com.example.ai

import android.content.Context

data class AiJudgeConfig(
    val enabled: Boolean = false,
    val baseUrl: String = DEFAULT_BASE_URL,
    val apiKey: String = "",
    val model: String = DEFAULT_MODEL
) {
    val isConfigured: Boolean
        get() = enabled &&
            baseUrl.trim().isNotEmpty() &&
            apiKey.trim().isNotEmpty() &&
            model.trim().isNotEmpty()

    companion object {
        const val DEFAULT_BASE_URL = "https://api.openai.com/v1"
        const val DEFAULT_MODEL = "gpt-4o-mini"
    }
}

data class SmartRecognitionConfig(
    val baseUrl: String = AiJudgeConfig.DEFAULT_BASE_URL,
    val apiKey: String = "",
    val judgeEnabled: Boolean = false,
    val judgeModel: String = AiJudgeConfig.DEFAULT_MODEL,
    val judgeBaseUrl: String = "",
    val judgeApiKey: String = "",
    val sttEnabled: Boolean = false,
    val sttModel: String = DEFAULT_STT_MODEL,
    val sttBaseUrl: String = "",
    val sttApiKey: String = "",
    val ttsEnabled: Boolean = false,
    val ttsModel: String = DEFAULT_TTS_MODEL,
    val ttsVoice: String = DEFAULT_TTS_VOICE,
    val ttsBaseUrl: String = "",
    val ttsApiKey: String = ""
) {
    fun resolvedJudgeBaseUrl(): String = judgeBaseUrl.trim().ifEmpty { baseUrl.trim() }
    fun resolvedJudgeApiKey(): String = judgeApiKey.trim().ifEmpty { apiKey.trim() }

    fun resolvedSttBaseUrl(): String = sttBaseUrl.trim().ifEmpty { baseUrl.trim() }
    fun resolvedSttApiKey(): String = sttApiKey.trim().ifEmpty { apiKey.trim() }

    fun resolvedTtsBaseUrl(): String = ttsBaseUrl.trim().ifEmpty { baseUrl.trim() }
    fun resolvedTtsApiKey(): String = ttsApiKey.trim().ifEmpty { apiKey.trim() }

    val isJudgeConfigured: Boolean
        get() = judgeEnabled &&
            resolvedJudgeBaseUrl().isNotEmpty() &&
            resolvedJudgeApiKey().isNotEmpty() &&
            judgeModel.trim().isNotEmpty()

    val isSttConfigured: Boolean
        get() = sttEnabled &&
            resolvedSttBaseUrl().isNotEmpty() &&
            resolvedSttApiKey().isNotEmpty() &&
            sttModel.trim().isNotEmpty()

    val isTtsConfigured: Boolean
        get() = ttsEnabled &&
            resolvedTtsBaseUrl().isNotEmpty() &&
            resolvedTtsApiKey().isNotEmpty() &&
            ttsModel.trim().isNotEmpty()

    val activeModuleCount: Int
        get() = listOf(isJudgeConfigured, isSttConfigured, isTtsConfigured).count { it }

    fun toAiJudgeConfig(): AiJudgeConfig = AiJudgeConfig(
        enabled = judgeEnabled,
        baseUrl = resolvedJudgeBaseUrl(),
        apiKey = resolvedJudgeApiKey(),
        model = judgeModel.trim().ifEmpty { AiJudgeConfig.DEFAULT_MODEL }
    )

    companion object {
        const val DEFAULT_STT_MODEL = "whisper-1"
        const val DEFAULT_TTS_MODEL = "tts-1"
        const val DEFAULT_TTS_VOICE = "alloy"
        val AVAILABLE_VOICES = listOf("alloy", "nova", "shimmer", "echo", "onyx", "fable")
    }
}

class AiJudgeSettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(SMART_PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyPrefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSmartConfig(): SmartRecognitionConfig {
        val hasSmart = prefs.contains(KEY_BASE_URL) ||
            prefs.contains(KEY_API_KEY) ||
            prefs.contains(KEY_JUDGE_ENABLED) ||
            prefs.contains(KEY_STT_ENABLED) ||
            prefs.contains(KEY_TTS_ENABLED)
        if (!hasSmart && legacyPrefs.contains(KEY_BASE_URL)) {
            return SmartRecognitionConfig(
                baseUrl = legacyPrefs.getString(KEY_BASE_URL, AiJudgeConfig.DEFAULT_BASE_URL)
                    .orEmpty().ifBlank { AiJudgeConfig.DEFAULT_BASE_URL },
                apiKey = legacyPrefs.getString(KEY_API_KEY, "").orEmpty(),
                judgeEnabled = legacyPrefs.getBoolean(KEY_ENABLED, false),
                judgeModel = legacyPrefs.getString(KEY_MODEL, AiJudgeConfig.DEFAULT_MODEL)
                    .orEmpty().ifBlank { AiJudgeConfig.DEFAULT_MODEL }
            )
        }
        return SmartRecognitionConfig(
            baseUrl = prefs.getString(KEY_BASE_URL, AiJudgeConfig.DEFAULT_BASE_URL)
                .orEmpty().ifBlank { AiJudgeConfig.DEFAULT_BASE_URL },
            apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
            judgeEnabled = prefs.getBoolean(KEY_JUDGE_ENABLED, false),
            judgeModel = prefs.getString(KEY_JUDGE_MODEL, AiJudgeConfig.DEFAULT_MODEL)
                .orEmpty().ifBlank { AiJudgeConfig.DEFAULT_MODEL },
            judgeBaseUrl = prefs.getString(KEY_JUDGE_BASE_URL, "").orEmpty(),
            judgeApiKey = prefs.getString(KEY_JUDGE_API_KEY, "").orEmpty(),
            sttEnabled = prefs.getBoolean(KEY_STT_ENABLED, false),
            sttModel = prefs.getString(KEY_STT_MODEL, SmartRecognitionConfig.DEFAULT_STT_MODEL)
                .orEmpty().ifBlank { SmartRecognitionConfig.DEFAULT_STT_MODEL },
            sttBaseUrl = prefs.getString(KEY_STT_BASE_URL, "").orEmpty(),
            sttApiKey = prefs.getString(KEY_STT_API_KEY, "").orEmpty(),
            ttsEnabled = prefs.getBoolean(KEY_TTS_ENABLED, false),
            ttsModel = prefs.getString(KEY_TTS_MODEL, SmartRecognitionConfig.DEFAULT_TTS_MODEL)
                .orEmpty().ifBlank { SmartRecognitionConfig.DEFAULT_TTS_MODEL },
            ttsVoice = prefs.getString(KEY_TTS_VOICE, SmartRecognitionConfig.DEFAULT_TTS_VOICE)
                .orEmpty().ifBlank { SmartRecognitionConfig.DEFAULT_TTS_VOICE },
            ttsBaseUrl = prefs.getString(KEY_TTS_BASE_URL, "").orEmpty(),
            ttsApiKey = prefs.getString(KEY_TTS_API_KEY, "").orEmpty()
        )
    }

    fun saveSmartConfig(config: SmartRecognitionConfig) {
        prefs.edit()
            .putString(KEY_BASE_URL, config.baseUrl.trim())
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putBoolean(KEY_JUDGE_ENABLED, config.judgeEnabled)
            .putString(KEY_JUDGE_MODEL, config.judgeModel.trim())
            .putString(KEY_JUDGE_BASE_URL, config.judgeBaseUrl.trim())
            .putString(KEY_JUDGE_API_KEY, config.judgeApiKey.trim())
            .putBoolean(KEY_STT_ENABLED, config.sttEnabled)
            .putString(KEY_STT_MODEL, config.sttModel.trim())
            .putString(KEY_STT_BASE_URL, config.sttBaseUrl.trim())
            .putString(KEY_STT_API_KEY, config.sttApiKey.trim())
            .putBoolean(KEY_TTS_ENABLED, config.ttsEnabled)
            .putString(KEY_TTS_MODEL, config.ttsModel.trim())
            .putString(KEY_TTS_VOICE, config.ttsVoice.trim())
            .putString(KEY_TTS_BASE_URL, config.ttsBaseUrl.trim())
            .putString(KEY_TTS_API_KEY, config.ttsApiKey.trim())
            .apply()
    }

    fun load(): AiJudgeConfig = loadSmartConfig().toAiJudgeConfig()

    fun save(config: AiJudgeConfig) {
        val current = loadSmartConfig()
        saveSmartConfig(
            current.copy(
                baseUrl = config.baseUrl,
                apiKey = config.apiKey,
                judgeEnabled = config.enabled,
                judgeModel = config.model
            )
        )
    }

    private companion object {
        const val LEGACY_PREFS_NAME = "bailian_ai_judge_prefs"
        const val SMART_PREFS_NAME = "bailian_smart_recognition_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_BASE_URL = "base_url"
        const val KEY_API_KEY = "api_key"
        const val KEY_MODEL = "model"

        const val KEY_JUDGE_ENABLED = "judge_enabled"
        const val KEY_JUDGE_MODEL = "judge_model"
        const val KEY_JUDGE_BASE_URL = "judge_base_url"
        const val KEY_JUDGE_API_KEY = "judge_api_key"

        const val KEY_STT_ENABLED = "stt_enabled"
        const val KEY_STT_MODEL = "stt_model"
        const val KEY_STT_BASE_URL = "stt_base_url"
        const val KEY_STT_API_KEY = "stt_api_key"

        const val KEY_TTS_ENABLED = "tts_enabled"
        const val KEY_TTS_MODEL = "tts_model"
        const val KEY_TTS_VOICE = "tts_voice"
        const val KEY_TTS_BASE_URL = "tts_base_url"
        const val KEY_TTS_API_KEY = "tts_api_key"
    }
}
