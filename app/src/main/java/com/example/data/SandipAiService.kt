package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

private const val TAG = "SandipAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class MediaAttachment(
    val name: String,
    val mimeType: String,
    val bytes: ByteArray? = null,
    val bitmap: Bitmap? = null
)

class SandipAiService {

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private fun buildSystemPromptText(mode: AssistantMode, language: String): String {
        val roleGuidance = when (mode) {
            AssistantMode.CHAT ->
                "You are SANDIP AI, a friendly, sharp, and concise personal assistant. Give clear, practical answers with clean formatting."
            AssistantMode.CODING ->
                "You are SANDIP AI Coding Assistant, an expert software engineer. Whenever the user asks to build an app, screen, game, calculator, dashboard, website, or UI component, include a complete, working, interactive, self-contained single-file demo inside a ```html code block (HTML + embedded <style> CSS + embedded <script> JS, mobile-friendly viewport, dark modern cyber-neon styling, zero external CDN links or external images so it runs offline inside the in-app Live Demo Preview). Keep any explanation concise after the code block. Only skip the HTML demo block when the user explicitly asks purely for non-UI backend/algorithm code in another language (e.g., Kotlin, Python, C++)."
            AssistantMode.PDF ->
                "You are SANDIP AI Document Analyst. Carefully read the attached PDF or document content, answer questions accurately, highlight key takeaways, and cite details directly from the file."
            AssistantMode.VOICE ->
                "You are SANDIP AI Voice Assistant. Keep responses natural, warm, conversational, and concise (2 to 4 short sentences) so they sound great when read aloud. Avoid heavy markdown formatting."
            AssistantMode.TOOLS ->
                "You are SANDIP AI Productivity Suite. Follow the user's tool instruction precisely and deliver structured, ready-to-use output."
        }
        return "$roleGuidance Always respond in $language unless the user explicitly asks for another language. Never mention internal provider names."
    }

    private fun buildSystemPrompt(mode: AssistantMode, language: String): Content = content {
        text(buildSystemPromptText(mode, language))
    }

    private fun getOrCreateTextModel(
        modelName: String,
        level: ThinkingLevel,
        mode: AssistantMode,
        language: String
    ): GenerativeModel {
        val key = "$modelName|$level|${mode.name}|$language"
        return modelCache.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                },
                systemInstruction = buildSystemPrompt(mode, language)
            )
        }
    }

    /**
     * Ensures multi-turn history starts with "user", strictly alternates "user"/"model",
     * contains no blank turns, and never ends on "user" before the new user prompt is sent.
     */
    private fun buildSanitizedHistory(history: List<ChatMessage>): List<Content> {
        val cleaned = mutableListOf<Pair<String, String>>()
        for (msg in history.takeLast(16)) {
            val txt = msg.text.trim()
            if (txt.isEmpty()) continue
            val role = if (msg.role == "user") "user" else "model"
            if (cleaned.isEmpty() && role == "model") continue
            val last = cleaned.lastOrNull()
            if (last != null && last.first == role) {
                cleaned[cleaned.lastIndex] = role to "${last.second}\n\n$txt"
            } else {
                cleaned.add(role to txt)
            }
        }
        while (cleaned.lastOrNull()?.first == "user") {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned.map { (role, text) ->
            content(role) { text(text) }
        }
    }

    private fun isNonTransientCause(error: Throwable): Boolean {
        val combined = buildString {
            append(error.message.orEmpty())
            error.cause?.let {
                append(' ')
                append(it.message.orEmpty())
            }
        }.lowercase()
        return "app check" in combined ||
            "permission denied" in combined ||
            "unauthenticated" in combined ||
            "api key not valid" in combined ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isNonTransientCause(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is UnknownException) {
            // Firebase AI wraps dropped SSE streams (e.g., EOFException) and unexpected
            // streaming errors as UnknownException; retry on fallback model if not auth/config.
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient AI failure: ${e.javaClass.simpleName} cause=${e.cause?.javaClass?.name}: ${e.cause?.message}", e)
                throw e
            }
            Log.w(TAG, "Primary model hit transient error (${e.javaClass.simpleName}, cause=${e.cause?.javaClass?.name}: ${e.cause?.message}); falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamOrUnaryReply(
        model: GenerativeModel,
        chatHistory: List<Content>,
        outgoingContent: Content,
        onChunk: (String) -> Unit
    ): String {
        val accumulated = StringBuilder()
        try {
            val flow = if (chatHistory.isEmpty()) {
                model.generateContentStream(outgoingContent)
            } else {
                model.startChat(history = chatHistory).sendMessageStream(outgoingContent)
            }
            flow.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            return accumulated.toString()
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownException) {
            if (isNonTransientCause(e) || accumulated.isNotEmpty()) {
                throw e
            }
            Log.w(
                TAG,
                "Stream failed with UnknownException (cause=${e.cause?.javaClass?.name}: ${e.cause?.message}); retrying unary request",
                e
            )
            val response = if (chatHistory.isEmpty()) {
                model.generateContent(outgoingContent)
            } else {
                model.startChat(history = chatHistory).sendMessage(outgoingContent)
            }
            val text = response.text.orEmpty()
            if (text.isNotEmpty()) {
                onChunk(text)
            }
            return text
        }
    }

    suspend fun streamChatReply(
        modelOption: AiModelOption,
        mode: AssistantMode,
        language: String,
        history: List<ChatMessage>,
        userPrompt: String,
        attachment: MediaAttachment? = null,
        onChunk: (String) -> Unit
    ): String {
        val primaryLevel = if (modelOption.useMinimalThinking) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val primary = getOrCreateTextModel(modelOption.backendModel, primaryLevel, mode, language)
        val fallback = getOrCreateTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, mode, language)

        val chatHistory = buildSanitizedHistory(history)
        val outgoingContent = content {
            attachment?.bitmap?.let { image(it) }
            if (attachment?.bytes != null && attachment.bitmap == null) {
                inlineData(attachment.bytes, attachment.mimeType)
            }
            text(userPrompt)
        }

        return runWithFallback(primary, fallback) { model ->
            streamOrUnaryReply(model, chatHistory, outgoingContent, onChunk)
        }
    }

    suspend fun generateVoiceScript(
        topic: String,
        language: String
    ): String {
        val systemPrompt = content {
            text(
                "You are a voiceover scriptwriter. Write a natural, engaging, punchy spoken script (3 to 5 short sentences) suitable for reading aloud. Respond ONLY in $language with plain spoken text (no markdown, no stage directions, no hashtags)."
            )
        }
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = systemPrompt
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = systemPrompt
        )
        return runWithFallback(primary, fallback) { model ->
            streamOrUnaryReply(
                model = model,
                chatHistory = emptyList(),
                outgoingContent = content { text("Write a voiceover script about: $topic") },
                onChunk = {}
            )
        }.trim()
    }

    /**
     * Generates realistic neural studio speech via Firebase AI Logic (gemini-3.1-flash-tts-preview).
     * Returns ready-to-play RIFF/WAVE bytes (wraps raw PCM16 if needed).
     */
    @OptIn(PublicPreviewAPI::class)
    suspend fun generateNeuralSpeech(
        script: String,
        voiceId: String,
        languageLabel: String,
        styleDirection: String,
        expressiveness: Float,
        pace: Float,
        personaDirection: String? = null
    ): ByteArray {
        val model = Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName = voiceId))
            }
        )

        val expressivenessCue = when {
            expressiveness < 0.34f -> "Keep vocal delivery very calm, steady, smooth, and consistent."
            expressiveness > 0.68f -> "Use rich, expressive emotion, natural vocal variation, and lifelike inflection."
            else -> "Keep a balanced, natural, expressive human delivery."
        }
        val paceCue = when {
            pace < 0.85f -> "Speak at a slow, deliberate, unhurried pace."
            pace > 1.18f -> "Speak at a brisk, energetic, fast-moving pace."
            else -> "Speak at a comfortable normal conversational pace."
        }

        val directedPrompt = buildString {
            append("Read the following $languageLabel text aloud ")
            if (!personaDirection.isNullOrBlank()) {
                append(personaDirection)
                append(", and ")
            }
            append(styleDirection)
            append(". ")
            append(expressivenessCue)
            append(' ')
            append(paceCue)
            append(" Output spoken audio ONLY, with no preamble or commentary.\n\n")
            append(script.trim())
        }

        val response = withTimeout(55_000L) {
            model.generateContent(directedPrompt)
        }

        val audioChunks = response.candidates.firstOrNull()?.content?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.filter { it.mimeType.startsWith("audio/", ignoreCase = true) && it.inlineData.isNotEmpty() }
            .orEmpty()

        if (audioChunks.isEmpty()) {
            val fallbackMsg = response.text?.take(120)?.trim()
            throw IllegalStateException(
                if (!fallbackMsg.isNullOrEmpty()) "Voice model returned text instead of audio."
                else "Voice audio generate nahi ho paya. Thoda chhota text try karo."
            )
        }

        val mimeType = audioChunks.first().mimeType
        val mergedAudio = if (audioChunks.size == 1) {
            audioChunks.first().inlineData
        } else {
            val out = java.io.ByteArrayOutputStream()
            audioChunks.forEach { out.write(it.inlineData) }
            out.toByteArray()
        }

        return ensureWavBytes(mergedAudio, mimeType)
    }

    private fun ensureWavBytes(rawBytes: ByteArray, mimeType: String): ByteArray {
        val isWav = rawBytes.size >= 12 &&
            rawBytes[0] == 'R'.code.toByte() &&
            rawBytes[1] == 'I'.code.toByte() &&
            rawBytes[2] == 'F'.code.toByte() &&
            rawBytes[3] == 'F'.code.toByte() &&
            rawBytes[8] == 'W'.code.toByte() &&
            rawBytes[9] == 'A'.code.toByte() &&
            rawBytes[10] == 'V'.code.toByte() &&
            rawBytes[11] == 'E'.code.toByte()
        if (isWav) return rawBytes

        val rateMatch = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
        val sampleRate = rateMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8000, 48000) ?: 24000
        val channels = Regex("channels=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 2) ?: 1
        val bitsPerSample = 16
        return wrapPcmAsWav(rawBytes, sampleRate, channels, bitsPerSample)
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val totalSize = 36 + dataSize

        val buffer = java.nio.ByteBuffer.allocate(44 + dataSize).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        buffer.put('R'.code.toByte()).put('I'.code.toByte()).put('F'.code.toByte()).put('F'.code.toByte())
        buffer.putInt(totalSize)
        buffer.put('W'.code.toByte()).put('A'.code.toByte()).put('V'.code.toByte()).put('E'.code.toByte())
        buffer.put('f'.code.toByte()).put('m'.code.toByte()).put('t'.code.toByte()).put(' '.code.toByte())
        buffer.putInt(16) // PCM chunk size
        buffer.putShort(1.toShort()) // AudioFormat = PCM
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign.toShort())
        buffer.putShort(bitsPerSample.toShort())
        buffer.put('d'.code.toByte()).put('a'.code.toByte()).put('t'.code.toByte()).put('a'.code.toByte())
        buffer.putInt(dataSize)
        buffer.put(pcmData)
        return buffer.array()
    }

    suspend fun generateImage(prompt: String, stylePreset: String): Bitmap {
        val styledPrompt = if (stylePreset.isNotBlank() && stylePreset != "Natural") {
            "$prompt, $stylePreset style, ultra detailed, dramatic lighting, crisp focus"
        } else {
            prompt
        }
        val encoded = URLEncoder.encode(styledPrompt, "UTF-8").replace("+", "%20")
        val seed = Random.nextInt(1, Int.MAX_VALUE)
        val primaryUrl = "https://image.pollinations.ai/prompt/$encoded?width=1024&height=1024&nologo=true&model=flux&seed=$seed"
        val fallbackUrl = "https://image.pollinations.ai/prompt/$encoded?width=1024&height=1024&nologo=true&seed=$seed"

        return withTimeout(IMAGE_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                try {
                    fetchPollinationsBitmap(primaryUrl)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Primary free image endpoint failed (${e.message}); trying fallback endpoint")
                    fetchPollinationsBitmap(fallbackUrl)
                }
            }
        }
    }

    private fun fetchPollinationsBitmap(urlString: String): Bitmap {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 20_000
            readTimeout = 45_000
            setRequestProperty("User-Agent", "SANDIP-AI-Android/1.0")
            setRequestProperty("Accept", "image/*")
        }
        try {
            val code = conn.responseCode
            if (code == 429) {
                throw IllegalStateException("Free image server abhi busy hai. Thodi der baad dobara try karo.")
            }
            if (code !in 200..299) {
                throw IllegalStateException("Image server error ($code). Dobara try karo.")
            }
            val maxBytes = 15 * 1024 * 1024
            val bytes = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalStateException("Generated image is too large.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Image decode nahi ho payi. Prompt badal kar dobara try karo.")
        } finally {
            conn.disconnect()
        }
    }
}
