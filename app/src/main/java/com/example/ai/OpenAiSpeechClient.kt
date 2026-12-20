package com.example.ai

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface OpenAiSttResult {
    data class Success(val text: String) : OpenAiSttResult
    data class Error(val message: String) : OpenAiSttResult
}

sealed interface OpenAiTtsResult {
    data class Success(val audioFile: File) : OpenAiTtsResult
    data class Error(val message: String) : OpenAiTtsResult
}

/**
 * OpenAI-compatible Audio API client supporting:
 * - Speech-to-Text (`POST /v1/audio/transcriptions`)
 * - Text-to-Speech (`POST /v1/audio/speech`)
 */
class OpenAiSpeechClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val audioMediaType = "audio/mp4".toMediaType()

    private fun resolveEndpoint(rawBaseUrl: String, suffix: String): String? {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return null
        }
        return when {
            trimmed.endsWith(suffix) -> trimmed
            trimmed.endsWith("/v1") || Regex("/v\\d+$").containsMatchIn(trimmed) -> "$trimmed$suffix"
            else -> "$trimmed/v1$suffix"
        }
    }

    suspend fun transcribeAudio(
        config: SmartRecognitionConfig,
        audioFile: File,
        language: String = "en"
    ): OpenAiSttResult = withContext(Dispatchers.IO) {
        val endpoint = resolveEndpoint(config.resolvedSttBaseUrl(), "/audio/transcriptions")
            ?: return@withContext OpenAiSttResult.Error("STT Base URL 无效")
        val apiKey = config.resolvedSttApiKey()
        val model = config.sttModel.trim()
        if (apiKey.isEmpty() || model.isEmpty()) {
            return@withContext OpenAiSttResult.Error("请填写 STT API Key 与模型")
        }
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return@withContext OpenAiSttResult.Error("未录制到有效音频")
        }

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", audioFile.name, audioFile.asRequestBody(audioMediaType))
            .addFormDataPart("model", model)
            .addFormDataPart("language", language)
            .build()

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .post(multipart)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = extractErrorMessage(body)
                    return@withContext OpenAiSttResult.Error(
                        "STT 请求失败（HTTP ${response.code}）${if (hint.isNotBlank()) "：$hint" else ""}"
                    )
                }
                val text = runCatching { JSONObject(body).optString("text").trim() }
                    .getOrElse { body.trim() }
                if (text.isBlank()) {
                    OpenAiSttResult.Error("未识别出语音内容")
                } else {
                    OpenAiSttResult.Success(text)
                }
            }
        } catch (e: Exception) {
            OpenAiSttResult.Error("STT 连接失败：${e.localizedMessage ?: "网络异常"}")
        }
    }

    suspend fun synthesizeSpeech(
        config: SmartRecognitionConfig,
        text: String,
        slow: Boolean,
        cacheDir: File
    ): OpenAiTtsResult = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return@withContext OpenAiTtsResult.Error("文本为空")
        }
        val endpoint = resolveEndpoint(config.resolvedTtsBaseUrl(), "/audio/speech")
            ?: return@withContext OpenAiTtsResult.Error("TTS Base URL 无效")
        val apiKey = config.resolvedTtsApiKey()
        val model = config.ttsModel.trim()
        val voice = config.ttsVoice.trim().ifEmpty { SmartRecognitionConfig.DEFAULT_TTS_VOICE }
        if (apiKey.isEmpty() || model.isEmpty()) {
            return@withContext OpenAiTtsResult.Error("请填写 TTS API Key 与模型")
        }

        val speed = if (slow) 0.78 else 1.0
        val cacheFolder = File(cacheDir, "openai_tts").apply { mkdirs() }
        val key = sha256("$endpoint|$model|$voice|$speed|$cleaned")
        val cachedFile = File(cacheFolder, "$key.mp3")
        if (cachedFile.exists() && cachedFile.length() > 128L) {
            return@withContext OpenAiTtsResult.Success(cachedFile)
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("input", cleaned)
            put("voice", voice)
            put("speed", speed)
            put("response_format", "mp3")
        }

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val rawErr = response.body?.string().orEmpty()
                    val hint = extractErrorMessage(rawErr)
                    return@withContext OpenAiTtsResult.Error(
                        "TTS 请求失败（HTTP ${response.code}）${if (hint.isNotBlank()) "：$hint" else ""}"
                    )
                }
                val bytes = response.body?.bytes()
                if (bytes == null || bytes.isEmpty()) {
                    return@withContext OpenAiTtsResult.Error("TTS 返回音频为空")
                }
                cachedFile.writeBytes(bytes)
                OpenAiTtsResult.Success(cachedFile)
            }
        } catch (e: Exception) {
            OpenAiTtsResult.Error("TTS 连接失败：${e.localizedMessage ?: "网络异常"}")
        }
    }

    private fun extractErrorMessage(rawBody: String): String = runCatching {
        JSONObject(rawBody).optJSONObject("error")?.optString("message")?.take(90).orEmpty()
    }.getOrDefault("")

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}

class VoiceAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun playFile(
        file: File,
        onComplete: () -> Unit,
        onError: () -> Unit
    ) {
        stop()
        runCatching {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError()
                    true
                }
                prepare()
                start()
                mediaPlayer = this
            }
        }.onFailure {
            stop()
            onError()
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}

class VoiceAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    fun startRecording(): File? {
        stopRecording(discard = true)
        val outFile = File(context.cacheDir, "stt_rec_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(16_000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            currentFile = outFile
            outFile
        }.getOrElse {
            runCatching { outFile.delete() }
            recorder = null
            currentFile = null
            null
        }
    }

    fun stopRecording(discard: Boolean = false): File? {
        val file = currentFile
        val mr = recorder
        recorder = null
        currentFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        if (discard) {
            runCatching { file?.delete() }
            return null
        }
        return file
    }
}
