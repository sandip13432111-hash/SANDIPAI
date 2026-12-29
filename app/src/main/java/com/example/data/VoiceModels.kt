package com.example.data

import androidx.compose.ui.graphics.Color
import java.io.File

const val VOICE_ENGINE_GEMINI = "gemini"
const val VOICE_ENGINE_ELEVENLABS = "elevenlabs"

data class NeuralVoiceProfile(
    val id: String,
    val displayName: String,
    val gender: String,
    val primaryTag: String,
    val useCase: String,
    val description: String,
    val previewSampleEn: String,
    val previewSampleHi: String,
    val accentHex: Long,
    val accentEndHex: Long,
    val backendVoiceId: String = id,
    val personaDirection: String? = null,
    val engine: String = VOICE_ENGINE_GEMINI
) {
    val accentColor: Color get() = Color(accentHex)
    val accentEndColor: Color get() = Color(accentEndHex)
}

data class VoiceDeliveryStyle(
    val id: String,
    val label: String,
    val promptDirection: String
)

data class VoiceLangPreset(
    val label: String,
    val code: String
)

data class VoiceScriptSample(
    val label: String,
    val languageLabel: String,
    val text: String
)

data class SpeakerBlock(
    val id: String,
    val voiceId: String,
    val text: String
)

data class GeneratedVoiceClip(
    val id: String,
    val voiceId: String,
    val voiceName: String,
    val styleLabel: String,
    val languageLabel: String,
    val script: String,
    val wavFile: File,
    val durationMs: Int,
    val createdAtMs: Long = System.currentTimeMillis()
)

sealed interface VoiceGenUiState {
    data object Idle : VoiceGenUiState
    data class Generating(val label: String = "Generating...") : VoiceGenUiState
    data class Success(val clip: GeneratedVoiceClip) : VoiceGenUiState
    data class Error(val message: String) : VoiceGenUiState
}

val NEURAL_VOICES: List<NeuralVoiceProfile> = listOf(
    NeuralVoiceProfile(
        id = "bunty_style",
        displayName = "Bunty Style",
        gender = "Male",
        primaryTag = "Desi Viral Reel",
        useCase = "Reels & Funny",
        description = "Bunty-inspired upbeat Indian male reel preset (built-in neural voice) for Hinglish hooks, comedy & viral shorts.",
        previewSampleEn = "Hey bro! Ready to drop a viral reel today? Type your script and let's go!",
        previewSampleHi = "Arre bhai! Aaj ek dhamakedaar reel banate hain — bas apni script likho aur suno iska kamaal!",
        accentHex = 0xFFFF9F43,
        accentEndHex = 0xFFEE5253,
        backendVoiceId = "Puck",
        personaDirection = "in a lively, playful, warm young Indian male creator tone with crisp Hindi and Hinglish pronunciation, subtle smiling warmth, catchy pauses, and energetic viral-reel storytelling vibe"
    ),
    NeuralVoiceProfile(
        id = "Kore",
        displayName = "Kore",
        gender = "Female",
        primaryTag = "Firm & Studio",
        useCase = "Narration",
        description = "Crisp, balanced, confident studio voice ideal for explainers and audiobooks.",
        previewSampleEn = "Hi, I'm Kore. Ready to turn your script into clear, natural studio audio.",
        previewSampleHi = "Namaste, main Kore hoon. Apni script likho aur turant natural studio voice banao!",
        accentHex = 0xFF00E5FF,
        accentEndHex = 0xFF2563EB
    ),
    NeuralVoiceProfile(
        id = "Puck",
        displayName = "Puck",
        gender = "Male",
        primaryTag = "Upbeat & Viral",
        useCase = "Reels & YouTube",
        description = "Energetic, expressive male voice built for short-form reels, hooks, and tech reviews.",
        previewSampleEn = "Hey! I'm Puck. Let's bring your videos and reels to life with real energy.",
        previewSampleHi = "Hey dosto! Main Puck hoon. Chalo aapke reels aur videos ko next level le chalte hain!",
        accentHex = 0xFF8B5CF6,
        accentEndHex = 0xFFEC4899
    ),
    NeuralVoiceProfile(
        id = "Charon",
        displayName = "Charon",
        gender = "Male",
        primaryTag = "Deep & Informative",
        useCase = "Documentary",
        description = "Calm, grounded, authoritative narrator suited for news, history, and storytelling.",
        previewSampleEn = "I am Charon. Every great story deserves a voice that commands attention.",
        previewSampleHi = "Main Charon hoon. Har shandar kahani ko ek damdaar aur gehri awaaz ki zaroorat hoti hai.",
        accentHex = 0xFF38BDF8,
        accentEndHex = 0xFF1E3A8A
    ),
    NeuralVoiceProfile(
        id = "Fenrir",
        displayName = "Fenrir",
        gender = "Male",
        primaryTag = "Bold & Excitable",
        useCase = "Trailers & Ads",
        description = "Dynamic, punchy tone with dramatic impact for gaming intros, ads, and announcements.",
        previewSampleEn = "I'm Fenrir! Buckle up, because this story is about to get unforgettable.",
        previewSampleHi = "Main Fenrir hoon! Taiyaar ho jao, kyunki ye kahani bilkul dhamakedaar hone wali hai!",
        accentHex = 0xFFF59E0B,
        accentEndHex = 0xFFEF4444
    ),
    NeuralVoiceProfile(
        id = "Aoede",
        displayName = "Aoede",
        gender = "Female",
        primaryTag = "Breezy & Warm",
        useCase = "Podcast",
        description = "Warm, smooth, conversational female voice great for podcasts, lifestyle, and promos.",
        previewSampleEn = "Hello, I'm Aoede. Let's keep things warm, smooth, and effortlessly natural.",
        previewSampleHi = "Hello, main Aoede hoon. Chalo baatein karein ekdum pyaari aur natural awaaz mein.",
        accentHex = 0xFFF43F5E,
        accentEndHex = 0xFF8B5CF6
    ),
    NeuralVoiceProfile(
        id = "Zephyr",
        displayName = "Zephyr",
        gender = "Female",
        primaryTag = "Bright & Clear",
        useCase = "Tutorials",
        description = "Friendly, sparkling female voice ideal for tutorials, apps, and product walkthroughs.",
        previewSampleEn = "Hey there, I'm Zephyr! I make tutorials and messages feel bright and welcoming.",
        previewSampleHi = "Hi dosto, main Zephyr hoon! Aaj kuch naya aur mazedar seekhte hain.",
        accentHex = 0xFF10B981,
        accentEndHex = 0xFF06B6D4
    ),
    NeuralVoiceProfile(
        id = "Orus",
        displayName = "Orus",
        gender = "Male",
        primaryTag = "Firm & Classic",
        useCase = "Audiobooks",
        description = "Composed, mature, cinematic male voice for brand videos, audiobooks, and keynotes.",
        previewSampleEn = "I am Orus. Clear pacing and quiet confidence for your most important scripts.",
        previewSampleHi = "Main Orus hoon. Aapki har zaroori baat ko bharosemand aur saaf awaaz dene ke liye.",
        accentHex = 0xFF6366F1,
        accentEndHex = 0xFF0EA5E9
    ),
    NeuralVoiceProfile(
        id = "Leda",
        displayName = "Leda",
        gender = "Female",
        primaryTag = "Youthful & Soft",
        useCase = "Stories",
        description = "Gentle, expressive, youthful tone made for creative stories, poetry, and greetings.",
        previewSampleEn = "Hi, I'm Leda. Let's turn your words into something gentle and memorable.",
        previewSampleHi = "Namaste, main Leda hoon. Chalo aapke shabdon ko ek khoobsurat awaaz dete hain.",
        accentHex = 0xFFEC4899,
        accentEndHex = 0xFFF59E0B
    )
)

val VOICE_DELIVERY_STYLES: List<VoiceDeliveryStyle> = listOf(
    VoiceDeliveryStyle("natural", "Natural", "in a natural, realistic human studio voice"),
    VoiceDeliveryStyle("narrator", "Narrator", "like a calm, cinematic documentary narrator with smooth pacing"),
    VoiceDeliveryStyle("excited", "Excited", "with upbeat energy, excitement, and punchy reel-style enthusiasm"),
    VoiceDeliveryStyle("warm", "Warm", "warmly, softly, and conversationally like a close friend on a podcast"),
    VoiceDeliveryStyle("dramatic", "Dramatic", "dramatically with rich emotion and impactful pauses like a movie trailer"),
    VoiceDeliveryStyle("news", "Anchor", "clearly and authoritatively like a professional broadcast news anchor"),
    VoiceDeliveryStyle("whisper", "Soft Whisper", "in a gentle, hushed, intimate whisper")
)

val VOICE_LANG_PRESETS: List<VoiceLangPreset> = listOf(
    VoiceLangPreset("Hindi", "hi-IN"),
    VoiceLangPreset("Hinglish", "hi-IN"),
    VoiceLangPreset("English", "en-US"),
    VoiceLangPreset("English IN", "en-IN"),
    VoiceLangPreset("Spanish", "es-ES"),
    VoiceLangPreset("French", "fr-FR"),
    VoiceLangPreset("German", "de-DE"),
    VoiceLangPreset("Japanese", "ja-JP")
)

val VOICE_SCRIPT_SAMPLES: List<VoiceScriptSample> = listOf(
    VoiceScriptSample(
        label = "Hindi Reel Hook",
        languageLabel = "Hinglish",
        text = "Ruko ek second! Kya aapko pata hai ki ab aap apni video ke liye studio jaisi realistic AI voice bilkul free bana sakte ho? Apni script likho, voice actor chuno, aur ek tap mein audio download karo!"
    ),
    VoiceScriptSample(
        label = "Cinematic Story",
        languageLabel = "Hindi",
        text = "Raat ke do baje the, aur poora shehar gehri neend mein tha. Lekin ek khidki par roshni abhi bhi jal rahi thi, jahan ek nayi kahani shuru hone wali thi."
    ),
    VoiceScriptSample(
        label = "YouTube Intro",
        languageLabel = "English",
        text = "Welcome back, creators! Today we are exploring three game-changing tools that will instantly level up your storytelling, sound design, and editing workflow."
    )
)
