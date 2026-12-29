package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminAccess
import com.example.data.AdminRepository
import com.example.data.AiModels
import com.example.data.AppConfig
import com.example.data.AppScreen
import com.example.data.AssistantMode
import com.example.data.ChatMessage
import com.example.data.ChatRepository
import com.example.data.Conversation
import com.example.data.ElevenLabsService
import com.example.data.UserProfile
import com.example.data.VOICE_ENGINE_ELEVENLABS
import com.google.firebase.auth.FirebaseUser
import com.example.data.GeneratedVoiceClip
import com.example.data.ImageGenUiState
import com.example.data.ImagePromptRecord
import com.example.data.LocalHistoryRepository
import com.example.data.MediaAttachment
import com.example.data.NEURAL_VOICES
import com.example.data.NeuralVoiceProfile
import com.example.data.PreferencesRepository
import com.example.data.SandipAiService
import com.example.data.SettingsData
import com.example.data.SpeakerBlock
import com.example.data.UiState
import com.example.data.VoiceDeliveryStyle
import com.example.data.VoiceGenUiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val TAG = "SandipViewModel"
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024

class SandipViewModel(
    private val currentUserId: String?,
    private val currentUserEmail: String?,
    private val historyRepository: ChatRepository?,
    private val localHistoryRepository: LocalHistoryRepository,
    private val adminRepository: AdminRepository?,
    private val preferencesRepository: PreferencesRepository,
    private val aiService: SandipAiService = SandipAiService(),
    private val elevenLabsService: ElevenLabsService = ElevenLabsService()
) : ViewModel() {

    val isAdmin: Boolean = AdminAccess.isAdmin(currentUserEmail)
    private val effectiveUserId: String = currentUserId ?: "local"

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _screenHistory = mutableListOf<AppScreen>()

    private val _activeMode = MutableStateFlow(AssistantMode.CHAT)
    val activeMode: StateFlow<AssistantMode> = _activeMode.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<MediaAttachment?>(null)
    val pendingAttachment: StateFlow<MediaAttachment?> = _pendingAttachment.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _voiceScriptBusy = MutableStateFlow(false)
    val voiceScriptBusy: StateFlow<Boolean> = _voiceScriptBusy.asStateFlow()

    private val _voiceGenState = MutableStateFlow<VoiceGenUiState>(VoiceGenUiState.Idle)
    val voiceGenState: StateFlow<VoiceGenUiState> = _voiceGenState.asStateFlow()

    private val _voiceHistory = MutableStateFlow<List<GeneratedVoiceClip>>(emptyList())
    val voiceHistory: StateFlow<List<GeneratedVoiceClip>> = _voiceHistory.asStateFlow()

    private val _previewVoiceId = MutableStateFlow<String?>(null)
    val previewVoiceId: StateFlow<String?> = _previewVoiceId.asStateFlow()

    private val _elevenLabsVoices = MutableStateFlow<List<NeuralVoiceProfile>>(emptyList())
    val elevenLabsVoices: StateFlow<List<NeuralVoiceProfile>> = _elevenLabsVoices.asStateFlow()

    private val _elevenLabsBusy = MutableStateFlow(false)
    val elevenLabsBusy: StateFlow<Boolean> = _elevenLabsBusy.asStateFlow()

    private val _elevenLabsStatus = MutableStateFlow<String?>(null)
    val elevenLabsStatus: StateFlow<String?> = _elevenLabsStatus.asStateFlow()

    private val _voiceReplyText = MutableStateFlow("")
    val voiceReplyText: StateFlow<String> = _voiceReplyText.asStateFlow()

    private val _voiceUserTranscript = MutableStateFlow("")
    val voiceUserTranscript: StateFlow<String> = _voiceUserTranscript.asStateFlow()

    private val _voiceBusy = MutableStateFlow(false)
    val voiceBusy: StateFlow<Boolean> = _voiceBusy.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var messageObserverJob: Job? = null

    val settings: StateFlow<SettingsData> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SettingsData()
        )

    val conversationsState: StateFlow<UiState<List<Conversation>>> = (
        historyRepository?.observeConversations() ?: localHistoryRepository.observeConversations()
        )
        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(firestoreError?.message ?: error.message ?: "Unable to load chat history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _isSavingAdminConfig = MutableStateFlow(false)
    val isSavingAdminConfig: StateFlow<Boolean> = _isSavingAdminConfig.asStateFlow()

    val appConfig: StateFlow<AppConfig> = if (adminRepository != null) {
        adminRepository.observeAppConfig()
            .catch { emit(AppConfig()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = AppConfig()
            )
    } else {
        MutableStateFlow(AppConfig()).asStateFlow()
    }

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = if (isAdmin && adminRepository != null) {
        adminRepository.observeAllUsers()
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(firestoreError?.message ?: error.message ?: "Unable to load users."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    } else {
        MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
    }

    val imagePromptsState: StateFlow<UiState<List<ImagePromptRecord>>> = (
        historyRepository?.observeImagePrompts() ?: localHistoryRepository.observeImagePrompts()
        )
        .map<List<ImagePromptRecord>, UiState<List<ImagePromptRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(firestoreError?.message ?: error.message ?: "Unable to load prompt history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun navigateTo(screen: AppScreen) {
        if (_currentScreen.value == screen) return
        _screenHistory.add(_currentScreen.value)
        _currentScreen.value = screen
        when (screen) {
            AppScreen.CHAT -> _activeMode.value = AssistantMode.CHAT
            AppScreen.CODING -> _activeMode.value = AssistantMode.CODING
            AppScreen.PDF_READER -> _activeMode.value = AssistantMode.PDF
            AppScreen.VOICE_CHAT -> _activeMode.value = AssistantMode.VOICE
            AppScreen.TOOLS -> _activeMode.value = AssistantMode.TOOLS
            else -> Unit
        }
    }

    fun navigateBack(): Boolean {
        if (_screenHistory.isNotEmpty()) {
            _currentScreen.value = _screenHistory.removeAt(_screenHistory.lastIndex)
            return true
        }
        if (_currentScreen.value != AppScreen.HOME) {
            _currentScreen.value = AppScreen.HOME
            return true
        }
        return false
    }

    fun startNewChat(mode: AssistantMode = AssistantMode.CHAT, targetScreen: AppScreen = AppScreen.CHAT) {
        messageObserverJob?.cancel()
        _activeConversationId.value = null
        _messages.value = emptyList()
        _streamingReply.value = null
        _chatError.value = null
        _pendingAttachment.value = null
        _activeMode.value = mode
        navigateTo(targetScreen)
    }

    fun openConversation(conversation: Conversation) {
        val mode = AssistantMode.fromRaw(conversation.mode)
        _activeMode.value = mode
        _activeConversationId.value = conversation.id
        _chatError.value = null
        _streamingReply.value = null
        _pendingAttachment.value = null
        observeMessagesFor(conversation.id)
        val screen = when (mode) {
            AssistantMode.CODING -> AppScreen.CODING
            AssistantMode.PDF -> AppScreen.PDF_READER
            else -> AppScreen.CHAT
        }
        navigateTo(screen)
    }

    private fun observeMessagesFor(conversationId: String) {
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            (historyRepository?.observeMessages(conversationId)
                ?: localHistoryRepository.observeMessages(conversationId))
                .catch { error ->
                    if (error is CancellationException) throw error
                    _chatError.value = error.message ?: "Failed to sync messages."
                }
                .collect { list ->
                    _messages.value = list
                }
        }
    }

    fun sendMessage(rawPrompt: String, modeOverride: AssistantMode? = null, openChatScreen: Boolean = false) {
        val prompt = rawPrompt.trim()
        val attachment = _pendingAttachment.value
        if (prompt.isEmpty() && attachment == null) return
        val effectivePrompt = prompt.ifEmpty { "Analyze the attached file: ${attachment?.name}" }
        val mode = modeOverride ?: _activeMode.value
        _activeMode.value = mode
        if (openChatScreen && _currentScreen.value == AppScreen.HOME) {
            navigateTo(AppScreen.CHAT)
        }

        _pendingAttachment.value = null
        _chatError.value = null
        _isGenerating.value = true
        _streamingReply.value = ""

        val currentHistory = _messages.value
        val localUserMsg = ChatMessage(
            id = "local_${System.currentTimeMillis()}",
            userId = effectiveUserId,
            role = "user",
            text = effectivePrompt,
            attachmentName = attachment?.name
        )
        _messages.value = currentHistory + localUserMsg

        viewModelScope.launch {
            try {
                val cfg = settings.value
                val shouldSave = cfg.autoSaveChats
                var convId = _activeConversationId.value
                var persistedCount = currentHistory.size.toLong()

                if (shouldSave) {
                    if (convId == null) {
                        val createRes = createConversationRecord(
                            title = effectivePrompt.take(48),
                            mode = mode,
                            firstMessage = effectivePrompt
                        )
                        createRes.onSuccess { newId ->
                            convId = newId
                            _activeConversationId.value = newId
                            observeMessagesFor(newId)
                        }.onFailure { err ->
                            Log.e(TAG, "Failed to create conversation", err)
                        }
                    }
                    convId?.let { id ->
                        persistedCount += 1
                        addMessageRecord(
                            conversationId = id,
                            role = "user",
                            text = effectivePrompt,
                            attachmentName = attachment?.name,
                            newCount = persistedCount
                        )
                    }
                }

                val modelOption = AiModels.resolve(cfg.selectedModelId)
                val fullReply = aiService.streamChatReply(
                    modelOption = modelOption,
                    mode = mode,
                    language = cfg.language,
                    history = currentHistory,
                    userPrompt = effectivePrompt,
                    attachment = attachment,
                    onChunk = { accumulated ->
                        _streamingReply.value = accumulated
                    }
                )

                _streamingReply.value = null
                if (fullReply.isBlank()) {
                    _chatError.value = "The assistant returned an empty response. Please try again."
                } else {
                    val resolvedConvId = convId
                    if (shouldSave && resolvedConvId != null) {
                        addMessageRecord(
                            conversationId = resolvedConvId,
                            role = "assistant",
                            text = fullReply,
                            newCount = persistedCount + 1
                        )
                    } else {
                        val localAiMsg = ChatMessage(
                            id = "local_ai_${System.currentTimeMillis()}",
                            userId = effectiveUserId,
                            role = "assistant",
                            text = fullReply
                        )
                        _messages.value = _messages.value + localAiMsg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _streamingReply.value = null
                _chatError.value = "Response timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "AI chat generation failed (${e.javaClass.simpleName}, cause=${e.cause?.javaClass?.name}: ${e.cause?.message})",
                    e
                )
                _streamingReply.value = null
                _chatError.value = formatUserError(e, "Failed to generate response.")
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun formatUserError(e: Exception, fallback: String): String {
        val causeMsg = e.cause?.localizedMessage?.trim().orEmpty()
        val msg = e.localizedMessage?.trim().orEmpty()
        return when {
            msg.equals("Something unexpected happened.", ignoreCase = true) && causeMsg.isNotEmpty() ->
                causeMsg
            msg.equals("Something unexpected happened.", ignoreCase = true) ->
                "Connection interrupted while generating a reply. Please try again."
            msg.isNotEmpty() -> msg
            causeMsg.isNotEmpty() -> causeMsg
            else -> fallback
        }
    }

    fun sendVoiceQuery(transcript: String, onSpeakReply: (String) -> Unit) {
        val text = transcript.trim()
        if (text.isEmpty()) return
        _voiceUserTranscript.value = text
        _voiceError.value = null
        _voiceBusy.value = true
        _voiceReplyText.value = ""

        viewModelScope.launch {
            try {
                val cfg = settings.value
                val modelOption = AiModels.resolve(cfg.selectedModelId)
                val reply = aiService.streamChatReply(
                    modelOption = modelOption,
                    mode = AssistantMode.VOICE,
                    language = cfg.language,
                    history = emptyList(),
                    userPrompt = text,
                    onChunk = { partial ->
                        _voiceReplyText.value = partial
                    }
                )
                if (reply.isNotBlank()) {
                    _voiceReplyText.value = reply
                    onSpeakReply(reply)
                    if (cfg.autoSaveChats) {
                        createConversationRecord(
                            title = "Voice: ${text.take(36)}",
                            mode = AssistantMode.VOICE,
                            firstMessage = text
                        ).onSuccess { convId ->
                            addMessageRecord(convId, "user", text, newCount = 1L)
                            addMessageRecord(convId, "assistant", reply, newCount = 2L)
                        }
                    }
                } else {
                    _voiceError.value = "No response received. Please try speaking again."
                }
            } catch (e: TimeoutCancellationException) {
                _voiceError.value = "Voice response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "Voice AI failed (${e.javaClass.simpleName}, cause=${e.cause?.javaClass?.name}: ${e.cause?.message})",
                    e
                )
                _voiceError.value = formatUserError(e, "Voice chat failed.")
            } finally {
                _voiceBusy.value = false
            }
        }
    }

    fun generateImage(prompt: String, stylePreset: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _imageGenState.value = ImageGenUiState.Error("Please enter a prompt to generate an image.")
            return
        }
        _imageGenState.value = ImageGenUiState.Loading
        viewModelScope.launch {
            try {
                val bitmap = aiService.generateImage(cleanPrompt, stylePreset)
                _imageGenState.value = ImageGenUiState.Success(bitmap, cleanPrompt)
                if (settings.value.autoSaveChats) {
                    saveImagePromptRecord(cleanPrompt, stylePreset)
                }
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenUiState.Error(
                    "Image generation timed out after 60 seconds. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "Image generation failed (${e.javaClass.simpleName}, cause=${e.cause?.javaClass?.name}: ${e.cause?.message})",
                    e
                )
                _imageGenState.value = ImageGenUiState.Error(
                    formatUserError(e, "Unable to generate image.")
                )
            }
        }
    }

    fun generateVoiceScript(topic: String, language: String, onResult: (String) -> Unit) {
        val clean = topic.trim()
        if (clean.isEmpty()) {
            _toastMessage.value = "Pehle topic ya script idea likho!"
            return
        }
        _voiceScriptBusy.value = true
        viewModelScope.launch {
            try {
                val script = aiService.generateVoiceScript(clean, language)
                if (script.isNotBlank()) {
                    onResult(script)
                } else {
                    _toastMessage.value = "Script empty aayi — dubara try karo."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice script generation failed", e)
                _toastMessage.value = formatUserError(e, "Script banana fail ho gaya.")
        } finally {
                _voiceScriptBusy.value = false
            }
        }
    }

    fun generateMultiSpeakerSpeech(
        context: Context,
        blocks: List<SpeakerBlock>,
        languageLabel: String,
        style: VoiceDeliveryStyle,
        expressiveness: Float,
        pace: Float
    ) {
        val activeBlocks = blocks.filter { it.text.trim().isNotEmpty() }
        if (activeBlocks.isEmpty()) {
            _voiceGenState.value = VoiceGenUiState.Error("Start typing here before generating.")
            return
        }
        val allVoices = _elevenLabsVoices.value + NEURAL_VOICES
        val firstVoice = allVoices.firstOrNull { it.id == activeBlocks.first().voiceId } ?: allVoices.first()
        _voiceGenState.value = VoiceGenUiState.Generating(
            if (activeBlocks.size == 1) "Generating ${firstVoice.displayName}..."
            else "Generating 1/${activeBlocks.size}..."
        )

        viewModelScope.launch {
            try {
                val apiKey = settings.value.elevenLabsApiKey.trim()
                val wavSegments = mutableListOf<ByteArray>()
                for ((index, block) in activeBlocks.withIndex()) {
                    val voice = allVoices.firstOrNull { it.id == block.voiceId } ?: allVoices.first()
                    if (activeBlocks.size > 1) {
                        _voiceGenState.value = VoiceGenUiState.Generating("Generating ${index + 1}/${activeBlocks.size} (${voice.displayName})...")
                    }
                    val wav = if (voice.engine == VOICE_ENGINE_ELEVENLABS) {
                        elevenLabsService.generateSpeechWav(
                            rawApiKey = apiKey,
                            voiceId = voice.backendVoiceId,
                            text = block.text.trim(),
                            expressiveness = expressiveness,
                            pace = pace
                        )
                    } else {
                        aiService.generateNeuralSpeech(
                            script = block.text.trim(),
                            voiceId = voice.backendVoiceId,
                            languageLabel = languageLabel,
                            styleDirection = style.promptDirection,
                            expressiveness = expressiveness,
                            pace = pace,
                            personaDirection = voice.personaDirection
                        )
                    }
                    wavSegments.add(wav)
                }

                val mergedWav = if (wavSegments.size == 1) {
                    wavSegments.first()
                } else {
                    withContext(Dispatchers.Default) {
                        mergeWavSegments(wavSegments, pauseMs = 240)
                    }
                }

                val outFile = withContext(Dispatchers.IO) {
                    val dir = java.io.File(context.cacheDir, "voice_studio").apply { mkdirs() }
                    val tag = if (activeBlocks.size == 1) firstVoice.id.lowercase() else "multi_${activeBlocks.size}spk"
                    val file = java.io.File(dir, "sandip_${tag}_${System.currentTimeMillis()}.wav")
                    file.writeBytes(mergedWav)
                    file
                }

                val distinctVoiceNames = activeBlocks.map { b ->
                    allVoices.firstOrNull { it.id == b.voiceId }?.displayName ?: b.voiceId
                }.distinct()
                val labelVoice = if (distinctVoiceNames.size == 1) distinctVoiceNames.first()
                else distinctVoiceNames.joinToString(" + ")

                val combinedScript = if (activeBlocks.size == 1) {
                    activeBlocks.first().text.trim()
                } else {
                    activeBlocks.joinToString("\n") { b ->
                        val name = allVoices.firstOrNull { it.id == b.voiceId }?.displayName ?: b.voiceId
                        "$name: ${b.text.trim()}"
                    }
                }

                val durationMs = estimateWavDurationMs(mergedWav)
                val clip = GeneratedVoiceClip(
                    id = "clip_${System.currentTimeMillis()}",
                    voiceId = firstVoice.id,
                    voiceName = labelVoice,
                    styleLabel = style.label,
                    languageLabel = languageLabel,
                    script = combinedScript,
                    wavFile = outFile,
                    durationMs = durationMs
                )
                _voiceGenState.value = VoiceGenUiState.Success(clip)
                _voiceHistory.value = listOf(clip) + _voiceHistory.value.take(19)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Neural TTS timed out", e)
                _voiceGenState.value = VoiceGenUiState.Error("Voice generation timed out. Chhota text likh kar try karo.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Neural TTS failed", e)
                _voiceGenState.value = VoiceGenUiState.Error(
                    formatUserError(e, "AI voice generate nahi ho payi. Dobara try karo.")
                )
            }
        }
    }

    private fun mergeWavSegments(segments: List<ByteArray>, pauseMs: Int): ByteArray {
        data class WavInfo(val sampleRate: Int, val channels: Int, val bitsPerSample: Int, val pcm: ByteArray)

        fun parseWav(bytes: ByteArray): WavInfo {
            if (bytes.size <= 44) return WavInfo(24000, 1, 16, ByteArray(0))
            val buf = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            val channels = buf.getShort(22).toInt().coerceIn(1, 2)
            val sampleRate = buf.getInt(24).coerceIn(8000, 48000)
            val bits = buf.getShort(34).toInt().let { if (it == 8 || it == 16) it else 16 }
            var pos = 12
            while (pos + 8 <= bytes.size) {
                val id = String(bytes, pos, 4, Charsets.US_ASCII)
                val size = buf.getInt(pos + 4).coerceAtLeast(0)
                if (id == "data") {
                    val end = (pos + 8 + size).coerceAtMost(bytes.size)
                    return WavInfo(sampleRate, channels, bits, bytes.copyOfRange(pos + 8, end))
                }
                pos += 8 + size + (size % 2)
            }
            return WavInfo(sampleRate, channels, bits, bytes.copyOfRange(44, bytes.size))
        }

        val parsed = segments.map { parseWav(it) }.filter { it.pcm.isNotEmpty() }
        if (parsed.isEmpty()) return segments.first()
        val ref = parsed.first()
        val bytesPerSample = ref.bitsPerSample / 8
        val silenceLen = (ref.sampleRate * ref.channels * bytesPerSample * pauseMs / 1000)
        val alignedSilenceLen = silenceLen - (silenceLen % (ref.channels * bytesPerSample))
        val silence = ByteArray(alignedSilenceLen.coerceAtLeast(0))

        val out = java.io.ByteArrayOutputStream()
        parsed.forEachIndexed { idx, seg ->
            if (idx > 0 && silence.isNotEmpty()) out.write(silence)
            out.write(seg.pcm)
        }
        val pcm = out.toByteArray()
        val byteRate = ref.sampleRate * ref.channels * bytesPerSample
        val blockAlign = ref.channels * bytesPerSample
        val header = java.nio.ByteBuffer.allocate(44 + pcm.size).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        header.put('R'.code.toByte()).put('I'.code.toByte()).put('F'.code.toByte()).put('F'.code.toByte())
        header.putInt(36 + pcm.size)
        header.put('W'.code.toByte()).put('A'.code.toByte()).put('V'.code.toByte()).put('E'.code.toByte())
        header.put('f'.code.toByte()).put('m'.code.toByte()).put('t'.code.toByte()).put(' '.code.toByte())
        header.putInt(16)
        header.putShort(1.toShort())
        header.putShort(ref.channels.toShort())
        header.putInt(ref.sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(ref.bitsPerSample.toShort())
        header.put('d'.code.toByte()).put('a'.code.toByte()).put('t'.code.toByte()).put('a'.code.toByte())
        header.putInt(pcm.size)
        header.put(pcm)
        return header.array()
    }

    fun previewVoice(
        context: Context,
        voice: NeuralVoiceProfile,
        languageLabel: String,
        onReady: (java.io.File) -> Unit
    ) {
        if (_previewVoiceId.value != null) return
        _previewVoiceId.value = voice.id
        viewModelScope.launch {
            try {
                val sample = if (languageLabel.contains("Hindi", ignoreCase = true) ||
                    languageLabel.contains("Hinglish", ignoreCase = true)
                ) voice.previewSampleHi else voice.previewSampleEn
                val cacheDir = java.io.File(context.cacheDir, "voice_previews").apply { mkdirs() }
                val langKey = if (sample === voice.previewSampleHi) "hi" else "en"
                val cachedFile = java.io.File(cacheDir, "preview_${voice.id.lowercase()}_$langKey.wav")
                if (cachedFile.exists() && cachedFile.length() > 100L) {
                    onReady(cachedFile)
                    return@launch
                }
                val wavBytes = if (voice.engine == VOICE_ENGINE_ELEVENLABS) {
                    elevenLabsService.generateSpeechWav(
                        rawApiKey = settings.value.elevenLabsApiKey.trim(),
                        voiceId = voice.backendVoiceId,
                        text = sample,
                        expressiveness = 0.58f,
                        pace = 1.0f
                    )
                } else {
                    aiService.generateNeuralSpeech(
                        script = sample,
                        voiceId = voice.backendVoiceId,
                        languageLabel = if (langKey == "hi") "Hinglish" else "English",
                        styleDirection = "in a natural, crisp, engaging studio voice",
                        expressiveness = 0.62f,
                        pace = 1.0f,
                        personaDirection = voice.personaDirection
                    )
                }
                withContext(Dispatchers.IO) {
                    cachedFile.writeBytes(wavBytes)
                }
                onReady(cachedFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice preview failed", e)
                _toastMessage.value = formatUserError(e, "Voice preview play nahi ho paya.")
            } finally {
                _previewVoiceId.value = null
            }
        }
    }

    fun deleteVoiceClip(clipId: String) {
        val current = _voiceHistory.value
        val target = current.firstOrNull { it.id == clipId }
        _voiceHistory.value = current.filterNot { it.id == clipId }
        if ((_voiceGenState.value as? VoiceGenUiState.Success)?.clip?.id == clipId) {
            _voiceGenState.value = VoiceGenUiState.Idle
        }
        target?.wavFile?.let { file ->
            viewModelScope.launch(Dispatchers.IO) { runCatching { file.delete() } }
        }
    }

    fun clearVoiceGenError() {
        if (_voiceGenState.value is VoiceGenUiState.Error) {
            _voiceGenState.value = VoiceGenUiState.Idle
        }
    }

    private fun estimateWavDurationMs(wavBytes: ByteArray): Int {
        if (wavBytes.size <= 44) return 0
        return runCatching {
            val buf = java.nio.ByteBuffer.wrap(wavBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            val byteRate = buf.getInt(28)
            val dataSize = wavBytes.size - 44
            if (byteRate <= 0) 0 else ((dataSize.toLong() * 1000L) / byteRate.toLong()).toInt().coerceAtLeast(1)
        }.getOrDefault(0)
    }

    fun attachUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val mimeType = resolver.getType(uri) ?: "application/octet-stream"
                    var displayName = "attachment"
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            displayName = cursor.getString(0) ?: displayName
                        }
                    }
                    val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read selected file.")
                    if (rawBytes.size > MAX_INLINE_BYTES) {
                        throw IllegalStateException("File exceeds 18MB limit. Please choose a smaller file.")
                    }
                    if (mimeType.startsWith("image/")) {
                        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                            ?: throw IllegalStateException("Could not decode image.")
                        val scaled = scaleBitmapIfNeeded(decoded, 1280)
                        val compressed = ByteArrayOutputStream().apply {
                            scaled.compress(Bitmap.CompressFormat.JPEG, 85, this)
                        }.toByteArray()
                        MediaAttachment(displayName, "image/jpeg", compressed, scaled)
                    } else {
                        MediaAttachment(displayName, mimeType, rawBytes, null)
                    }
                }
                _pendingAttachment.value = result
                _toastMessage.value = "Attached ${result.name}"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Attachment load failed", e)
                _toastMessage.value = e.localizedMessage ?: "Failed to attach file."
            }
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    fun clearAttachment() {
        _pendingAttachment.value = null
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val res = historyRepository?.deleteConversation(conversationId)
                ?: localHistoryRepository.deleteConversation(conversationId)
            res
                .onSuccess {
                    if (_activeConversationId.value == conversationId) {
                        _activeConversationId.value = null
                        _messages.value = emptyList()
                    }
                    _toastMessage.value = "Conversation deleted"
                }
                .onFailure {
                    _toastMessage.value = "Failed to delete conversation"
                }
        }
    }

    private suspend fun createConversationRecord(
        title: String,
        mode: AssistantMode,
        firstMessage: String
    ): Result<String> = historyRepository?.createConversation(title, mode, firstMessage)
        ?: localHistoryRepository.createConversation(title, mode, firstMessage)

    private suspend fun addMessageRecord(
        conversationId: String,
        role: String,
        text: String,
        attachmentName: String? = null,
        newCount: Long
    ): Result<String> = historyRepository?.addMessage(conversationId, role, text, attachmentName, newCount)
        ?: localHistoryRepository.addMessage(conversationId, role, text, attachmentName, newCount)

    private suspend fun saveImagePromptRecord(prompt: String, stylePreset: String): Result<String> =
        historyRepository?.saveImagePrompt(prompt, stylePreset)
            ?: localHistoryRepository.saveImagePrompt(prompt, stylePreset)

    fun updateModel(modelId: String) {
        viewModelScope.launch { preferencesRepository.setModelId(modelId) }
    }

    fun updateLanguage(language: String) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun updateDarkMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkMode(enabled) }
    }

    fun updateAutoSave(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSaveChats(enabled) }
    }

    fun updateNotifications(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowNotifications(enabled) }
    }

    fun saveAndTestElevenLabsKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isEmpty()) {
            _elevenLabsStatus.value = "Please paste a valid ElevenLabs API key."
            return
        }
        _elevenLabsBusy.value = true
        _elevenLabsStatus.value = "Connecting to ElevenLabs..."
        viewModelScope.launch {
            try {
                val voices = elevenLabsService.fetchVoices(clean)
                preferencesRepository.setElevenLabsApiKey(clean)
                _elevenLabsVoices.value = voices
                val msg = "Connected! ${voices.size} ElevenLabs voices ready in Voice Studio."
                _elevenLabsStatus.value = msg
                _toastMessage.value = msg
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "ElevenLabs connection failed: ${e.message}")
                val errMsg = formatUserError(e, "Failed to verify ElevenLabs API key.")
                _elevenLabsStatus.value = errMsg
                _toastMessage.value = errMsg
            } finally {
                _elevenLabsBusy.value = false
            }
        }
    }

    fun refreshElevenLabsVoices(apiKey: String) {
        val clean = apiKey.trim()
        if (clean.isEmpty() || _elevenLabsBusy.value) return
        viewModelScope.launch {
            try {
                val voices = elevenLabsService.fetchVoices(clean)
                _elevenLabsVoices.value = voices
                _elevenLabsStatus.value = "Connected! ${voices.size} ElevenLabs voices ready."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "ElevenLabs refresh failed: ${e.message}")
            }
        }
    }

    fun clearElevenLabsKey() {
        viewModelScope.launch {
            preferencesRepository.setElevenLabsApiKey("")
            _elevenLabsVoices.value = emptyList()
            _elevenLabsStatus.value = null
            _toastMessage.value = "ElevenLabs API key removed"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            val res = historyRepository?.clearAllUserData()
                ?: localHistoryRepository.clearAllData()
            res
                .onSuccess {
                    preferencesRepository.resetDefaults()
                    _activeConversationId.value = null
                    _messages.value = emptyList()
                    _imageGenState.value = ImageGenUiState.Idle
                    _voiceReplyText.value = ""
                    _voiceUserTranscript.value = ""
                    _toastMessage.value = "All history and preferences cleared"
                }
                .onFailure {
                    _toastMessage.value = "Unable to clear some data. Please try again."
                }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun syncUserProfile(user: FirebaseUser) {
        val repo = adminRepository ?: return
        viewModelScope.launch {
            repo.syncCurrentUserProfile(user)
        }
    }

    fun saveAdminConfig(
        announcement: String,
        announcementEnabled: Boolean,
        voiceStudioEnabled: Boolean,
        imageGenEnabled: Boolean,
        maintenanceMode: Boolean
    ) {
        val repo = adminRepository ?: return
        if (!isAdmin) return
        _isSavingAdminConfig.value = true
        viewModelScope.launch {
            repo.saveAppConfig(
                announcement = announcement,
                announcementEnabled = announcementEnabled,
                voiceStudioEnabled = voiceStudioEnabled,
                imageGenEnabled = imageGenEnabled,
                maintenanceMode = maintenanceMode
            ).onSuccess {
                _toastMessage.value = "Admin settings published live!"
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to publish settings."
            }
            _isSavingAdminConfig.value = false
        }
    }

    fun deleteUserProfile(userId: String) {
        val repo = adminRepository ?: return
        if (!isAdmin) return
        viewModelScope.launch {
            repo.deleteUserProfile(userId)
                .onSuccess {
                    _toastMessage.value = "User removed from directory"
                }
                .onFailure { err ->
                    _toastMessage.value = err.message ?: "Failed to remove user."
                }
        }
    }

    companion object {
        fun provideFactory(
            context: Context,
            userId: String?,
            userEmail: String?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val signedIn = !userId.isNullOrBlank()
                SandipViewModel(
                    currentUserId = userId,
                    currentUserEmail = userEmail,
                    historyRepository = if (signedIn) ChatRepository(appCtx) else null,
                    localHistoryRepository = LocalHistoryRepository(appCtx),
                    adminRepository = if (signedIn) AdminRepository(appCtx) else null,
                    preferencesRepository = PreferencesRepository(appCtx)
                )
            }
        }
    }
}
