package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

const val ELEVENLABS_API_KEYS_URL = "https://elevenlabs.io/app/settings/api-keys"

class ElevenLabsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val accentPalette = listOf(
        0xFF00E5FFL to 0xFF6366F1L,
        0xFFFF9F43L to 0xFFEE5253L,
        0xFF8B5CF6L to 0xFFEC4899L,
        0xFF10B981L to 0xFF06B6D4L,
        0xFFF43F5EL to 0xFF8B5CF6L,
        0xFFF59E0BL to 0xFFEF4444L
    )

    suspend fun fetchVoices(rawApiKey: String): List<NeuralVoiceProfile> = withContext(Dispatchers.IO) {
        val apiKey = rawApiKey.trim()
        require(apiKey.isNotEmpty()) { "Please enter your ElevenLabs API key first." }

        val request = Request.Builder()
            .url("https://api.elevenlabs.io/v1/voices")
            .header("xi-api-key", apiKey)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(formatHttpError(response.code, body))
            }
            val root = JSONObject(body)
            val arr = root.optJSONArray("voices") ?: return@withContext emptyList()
            val result = mutableListOf<NeuralVoiceProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val voiceId = obj.optString("voice_id").trim()
                val name = obj.optString("name").trim()
                if (voiceId.isEmpty() || name.isEmpty()) continue

                val category = obj.optString("category", "ElevenLabs").replaceFirstChar { it.uppercase() }
                val labels = obj.optJSONObject("labels")
                val rawGender = labels?.optString("gender", "").orEmpty().trim()
                val gender = when {
                    rawGender.equals("female", ignoreCase = true) -> "Female"
                    rawGender.equals("male", ignoreCase = true) -> "Male"
                    else -> "All"
                }
                val accentLabel = labels?.optString("accent", "").orEmpty().trim()
                val useCaseLabel = labels?.optString("use_case", "").orEmpty().trim()
                    .ifBlank { category }
                    .replace("_", " ")
                    .replaceFirstChar { it.uppercase() }
                val primaryTag = buildString {
                    append("ElevenLabs")
                    if (accentLabel.isNotEmpty()) append(" • ").append(accentLabel.replaceFirstChar { it.uppercase() })
                }
                val desc = obj.optString("description").trim()
                    .ifBlank { "Live ElevenLabs voice ($category) loaded from your API key." }
                val (startHex, endHex) = accentPalette[i % accentPalette.size]

                result.add(
                    NeuralVoiceProfile(
                        id = "el_$voiceId",
                        displayName = name,
                        gender = gender,
                        primaryTag = primaryTag,
                        useCase = useCaseLabel,
                        description = desc,
                        previewSampleEn = "Hi! This is $name speaking directly from ElevenLabs.",
                        previewSampleHi = "Namaste! Main $name hoon, ElevenLabs se aapki script bol raha hoon.",
                        accentHex = startHex,
                        accentEndHex = endHex,
                        backendVoiceId = voiceId,
                        engine = VOICE_ENGINE_ELEVENLABS
                    )
                )
            }
            result
        }
    }

    suspend fun generateSpeechWav(
        rawApiKey: String,
        voiceId: String,
        text: String,
        expressiveness: Float,
        pace: Float
    ): ByteArray = withContext(Dispatchers.IO) {
        val apiKey = rawApiKey.trim()
        require(apiKey.isNotEmpty()) { "Please add your ElevenLabs API key in Settings first." }
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Script text cannot be empty." }

        val stability = (1f - expressiveness).coerceIn(0.15f, 0.9f)
        val styleAmount = expressiveness.coerceIn(0.0f, 1.0f)
        val speed = pace.coerceIn(0.7f, 1.2f)

        val payload = JSONObject().apply {
            put("text", cleanText)
            put("model_id", "eleven_multilingual_v2")
            put(
                "voice_settings",
                JSONObject().apply {
                    put("stability", stability)
                    put("similarity_boost", 0.78)
                    put("style", styleAmount)
                    put("use_speaker_boost", true)
                    put("speed", speed)
                }
            )
        }

        val request = Request.Builder()
            .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId?output_format=pcm_24000")
            .header("xi-api-key", apiKey)
            .header("Content-Type", "application/json")
            .header("Accept", "application/octet-stream")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IllegalStateException(formatHttpError(response.code, errBody))
            }
            val bytes = response.body?.bytes()
                ?: throw IllegalStateException("ElevenLabs returned empty audio.")
            if (bytes.size < 100) {
                throw IllegalStateException("ElevenLabs returned invalid audio data.")
            }
            if (isWavBytes(bytes)) bytes else wrapPcmAsWav(bytes, sampleRate = 24000, channels = 1, bitsPerSample = 16)
        }
    }

    private fun isWavBytes(bytes: ByteArray): Boolean =
        bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()

    private fun wrapPcmAsWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val out = ByteBuffer.allocate(44 + pcm.size).order(ByteOrder.LITTLE_ENDIAN)
        out.put('R'.code.toByte()).put('I'.code.toByte()).put('F'.code.toByte()).put('F'.code.toByte())
        out.putInt(36 + pcm.size)
        out.put('W'.code.toByte()).put('A'.code.toByte()).put('V'.code.toByte()).put('E'.code.toByte())
        out.put('f'.code.toByte()).put('m'.code.toByte()).put('t'.code.toByte()).put(' '.code.toByte())
        out.putInt(16)
        out.putShort(1.toShort())
        out.putShort(channels.toShort())
        out.putInt(sampleRate)
        out.putInt(byteRate)
        out.putShort(blockAlign.toShort())
        out.putShort(bitsPerSample.toShort())
        out.put('d'.code.toByte()).put('a'.code.toByte()).put('t'.code.toByte()).put('a'.code.toByte())
        out.putInt(pcm.size)
        out.put(pcm)
        return out.array()
    }

    private fun formatHttpError(code: Int, body: String): String {
        val detail = runCatching {
            val root = JSONObject(body)
            val d = root.opt("detail")
            when (d) {
                is JSONObject -> d.optString("message").ifBlank { d.optString("status") }
                is String -> d
                else -> ""
            }
        }.getOrDefault("").trim()

        return when (code) {
            401 -> "Invalid ElevenLabs API key. Please check and paste a valid key from elevenlabs.io."
            402 -> "ElevenLabs credits exhausted on this API key."
            404 -> "Selected ElevenLabs voice was not found on your account."
            429 -> "ElevenLabs rate limit hit. Please wait a moment and try again."
            else -> detail.ifBlank { "ElevenLabs request failed (HTTP $code)." }
        }
    }
}
