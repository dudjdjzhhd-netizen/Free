package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAiRepository
import com.example.ai.ImageAspectPreset
import com.example.ai.ImageGenErrorMapper
import com.example.ai.ImageGenFailure
import com.example.data.AppPreferences
import com.example.data.AttachmentKind
import com.example.data.ChatMessage
import com.example.data.ChatPersonality
import com.example.data.ChatThread
import com.example.data.FaruRepository
import com.example.data.GiftCode
import com.example.data.MemoryCategory
import com.example.data.PersonalMemory
import com.example.data.PreferencesRepository
import com.example.data.UiState
import com.example.data.UploadedDocumentRecord
import com.example.data.UserProfile
import com.example.util.LoadedDocument
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "FaruViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val aspectPreset: ImageAspectPreset = ImageAspectPreset.SQUARE
    ) : ImageGenUiState
    data class Error(
        val message: String,
        val codeLabel: String = "Generation Error",
        val technicalDetail: String = "",
        val requiresBillingAction: Boolean = false,
        val lastPrompt: String = "",
        val aspectPreset: ImageAspectPreset = ImageAspectPreset.SQUARE
    ) : ImageGenUiState
}

data class VoiceTurn(
    val id: Long,
    val userText: String,
    val aiText: String
)

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Listening : VoiceUiState
    data object Thinking : VoiceUiState
    data object Speaking : VoiceUiState
    data object Stopped : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

data class PendingChatSpeech(
    val messageId: String,
    val exactText: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class FaruViewModel(
    private val repository: FaruRepository?,
    private val aiRepository: GeminiAiRepository,
    private val preferencesRepository: PreferencesRepository,
    private val currentUserId: String,
    private val firebaseUser: FirebaseUser?,
    val isGuestMode: Boolean = false,
    val guestId: String = ""
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.userPreferencesFlow(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppPreferences())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Local in-memory backing state used exclusively in Guest ID Mode (never touches Firestore)
    private val _localProfile = MutableStateFlow<UserProfile?>(
        if (isGuestMode) UserProfile(userId = currentUserId, displayName = "Guest") else null
    )
    private val _localChats = MutableStateFlow<List<ChatThread>>(emptyList())
    private val _localMessagesByChat = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _localMemories = MutableStateFlow<List<PersonalMemory>>(emptyList())
    private val _localDocuments = MutableStateFlow<List<UploadedDocumentRecord>>(emptyList())

    val profileState: StateFlow<UiState<UserProfile?>> = if (repository != null) {
        repository.observeProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error -> unwrapFirestoreError("observeProfile", error)?.let { emit(UiState.Error(it)) } ?: throw error }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        _localProfile
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(_localProfile.value))
    }

    val chatsState: StateFlow<UiState<List<ChatThread>>> = if (repository != null) {
        repository.observeChats(currentUserId)
            .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
            .catch { error -> unwrapFirestoreError("observeChats", error)?.let { emit(UiState.Error(it)) } ?: throw error }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        _localChats
            .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    }

    val memoriesState: StateFlow<UiState<List<PersonalMemory>>> = if (repository != null) {
        repository.observeMemories(currentUserId)
            .map<List<PersonalMemory>, UiState<List<PersonalMemory>>> { UiState.Success(it) }
            .catch { error -> unwrapFirestoreError("observeMemories", error)?.let { emit(UiState.Error(it)) } ?: throw error }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        _localMemories
            .map<List<PersonalMemory>, UiState<List<PersonalMemory>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    }

    val documentsState: StateFlow<UiState<List<UploadedDocumentRecord>>> = if (repository != null) {
        repository.observeDocuments(currentUserId)
            .map<List<UploadedDocumentRecord>, UiState<List<UploadedDocumentRecord>>> { UiState.Success(it) }
            .catch { error -> unwrapFirestoreError("observeDocuments", error)?.let { emit(UiState.Error(it)) } ?: throw error }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        _localDocuments
            .map<List<UploadedDocumentRecord>, UiState<List<UploadedDocumentRecord>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    }

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else if (repository != null) {
                repository.observeMessages(currentUserId, chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error -> unwrapFirestoreError("observeMessages", error)?.let { emit(UiState.Error(it)) } ?: throw error }
            } else {
                _localMessagesByChat.map<Map<String, List<ChatMessage>>, UiState<List<ChatMessage>>> { map ->
                    UiState.Success(map[chatId].orEmpty())
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    // Streaming AI Chat state
    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // Chat personality & independent voice ON/OFF state (synced per-user in Firestore)
    private val _selectedPersonality = MutableStateFlow(ChatPersonality.FRIENDLY)
    val selectedPersonality: StateFlow<ChatPersonality> = _selectedPersonality.asStateFlow()

    private val _customPersonalityPrompt = MutableStateFlow("")
    val customPersonalityPrompt: StateFlow<String> = _customPersonalityPrompt.asStateFlow()

    private val _voiceEnabled = MutableStateFlow(false)
    val voiceEnabled: StateFlow<Boolean> = _voiceEnabled.asStateFlow()

    private val _lastChatReplyToSpeak = MutableStateFlow<PendingChatSpeech?>(null)
    val lastChatReplyToSpeak: StateFlow<PendingChatSpeech?> = _lastChatReplyToSpeak.asStateFlow()

    // Image Generator state
    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    // Voice Assistant state
    private val _voiceUiState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceUiState: StateFlow<VoiceUiState> = _voiceUiState.asStateFlow()

    private val _voiceTurns = MutableStateFlow<List<VoiceTurn>>(emptyList())
    val voiceTurns: StateFlow<List<VoiceTurn>> = _voiceTurns.asStateFlow()

    private val _lastVoiceReply = MutableStateFlow<String?>(null)
    val lastVoiceReply: StateFlow<String?> = _lastVoiceReply.asStateFlow()

    private var voiceRequestJob: Job? = null
    private var voiceRequestGeneration: Long = 0L
    private var isVoiceProcessing: Boolean = false

    // Document Reader state
    private val _activeLoadedDoc = MutableStateFlow<LoadedDocument?>(null)
    val activeLoadedDoc: StateFlow<LoadedDocument?> = _activeLoadedDoc.asStateFlow()

    private val _activeSavedDocId = MutableStateFlow<String?>(null)
    val activeSavedDocId: StateFlow<String?> = _activeSavedDocId.asStateFlow()

    private val _docSummaryState = MutableStateFlow<UiState<String>?>(null)
    val docSummaryState: StateFlow<UiState<String>?> = _docSummaryState.asStateFlow()

    private val _docQaHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val docQaHistory: StateFlow<List<Pair<String, String>>> = _docQaHistory.asStateFlow()

    private val _isDocAnswering = MutableStateFlow(false)
    val isDocAnswering: StateFlow<Boolean> = _isDocAnswering.asStateFlow()

    // Gift ID System state
    val createdGiftCodesState: StateFlow<UiState<List<GiftCode>>> = if (repository != null) {
        repository.observeCreatedGiftCodes(currentUserId)
            .map<List<GiftCode>, UiState<List<GiftCode>>> { UiState.Success(it) }
            .catch { error -> unwrapFirestoreError("observeCreatedGiftCodes", error)?.let { emit(UiState.Error(it)) } ?: throw error }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
    } else {
        MutableStateFlow<UiState<List<GiftCode>>>(UiState.Success(emptyList())).asStateFlow()
    }

    val activeGiftPass: StateFlow<GiftCode?> = if (repository != null) {
        profileState
            .flatMapLatest { state ->
                val giftId = (state as? UiState.Success)?.data?.activeGiftId.orEmpty()
                if (giftId.isBlank()) flowOf(null)
                else repository.observeGiftCode(currentUserId, giftId)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
    } else {
        MutableStateFlow<GiftCode?>(null).asStateFlow()
    }

    private val _isGiftActionBusy = MutableStateFlow(false)
    val isGiftActionBusy: StateFlow<Boolean> = _isGiftActionBusy.asStateFlow()

    private val _giftError = MutableStateFlow<String?>(null)
    val giftError: StateFlow<String?> = _giftError.asStateFlow()

    private val _lastRedeemedGift = MutableStateFlow<GiftCode?>(null)
    val lastRedeemedGift: StateFlow<GiftCode?> = _lastRedeemedGift.asStateFlow()

    init {
        if (repository != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(
                    userId = currentUserId,
                    displayName = firebaseUser?.displayName ?: "Friend",
                    email = firebaseUser?.email,
                    photoUrl = firebaseUser?.photoUrl?.toString(),
                    preferredLanguage = preferences.value.preferredLanguage
                )
                val pendingGiftId = preferencesRepository.pendingGiftIdFlow.first()
                if (pendingGiftId.isNotBlank()) {
                    preferencesRepository.setPendingGiftId("")
                    redeemGiftCode(pendingGiftId, showErrorSnackbar = true)
                }
            }
            viewModelScope.launch {
                profileState.collect { state ->
                    val profile = (state as? UiState.Success)?.data ?: return@collect
                    _selectedPersonality.value = ChatPersonality.fromId(profile.selectedPersonality)
                    _customPersonalityPrompt.value = profile.customPersonalityPrompt
                    _voiceEnabled.value = profile.voiceEnabled
                }
            }
        } else {
            viewModelScope.launch {
                val guest = preferencesRepository.guestSessionFlow.first()
                _localProfile.value = UserProfile(
                    userId = currentUserId,
                    displayName = guest.displayName,
                    preferredLanguage = preferences.value.preferredLanguage,
                    selectedPersonality = guest.selectedPersonalityId,
                    customPersonalityPrompt = guest.customPersonalityPrompt,
                    voiceEnabled = guest.voiceEnabled,
                    activeGiftId = guestId
                )
                _selectedPersonality.value = ChatPersonality.fromId(guest.selectedPersonalityId)
                _customPersonalityPrompt.value = guest.customPersonalityPrompt
                _voiceEnabled.value = guest.voiceEnabled
                if (guestId.isNotBlank()) {
                    _statusMessage.value = "Login Successful! Guest ID: $guestId"
                } else {
                    _statusMessage.value = "Guest Login Successful!"
                }
            }
        }
    }

    private fun unwrapFirestoreError(op: String, error: Throwable): String? {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return null
        val root = fsError ?: error
        Log.w(TAG, "Error in $op", root)
        return root.message ?: "Unable to sync data right now."
    }

    private fun currentDisplayName(): String {
        val profileName = (profileState.value as? UiState.Success)?.data?.displayName
        return profileName?.takeIf { it.isNotBlank() }
            ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
            ?: "Friend"
    }

    private fun currentLanguage(): String {
        val profileLang = (profileState.value as? UiState.Success)?.data?.preferredLanguage
        return profileLang?.takeIf { it.isNotBlank() } ?: preferences.value.preferredLanguage
    }

    private fun currentMemories(): List<PersonalMemory> =
        (memoriesState.value as? UiState.Success)?.data.orEmpty()

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun consumeLastChatReplyToSpeak() {
        _lastChatReplyToSpeak.value = null
    }

    fun selectPersonality(personality: ChatPersonality) {
        _selectedPersonality.value = personality
        viewModelScope.launch {
            if (repository != null) {
                repository.updateChatPersonality(currentUserId, personality)
                    .onFailure {
                        _statusMessage.value = it.message ?: "Could not save personality."
                    }
            } else {
                preferencesRepository.setGuestPersonality(personality.id)
                _localProfile.value = _localProfile.value?.copy(selectedPersonality = personality.id)
            }
        }
    }

    fun saveCustomPersonality(prompt: String) {
        val cleaned = prompt.trim().take(500)
        _customPersonalityPrompt.value = cleaned
        _selectedPersonality.value = ChatPersonality.CUSTOM
        viewModelScope.launch {
            if (repository != null) {
                repository.updateChatPersonality(
                    userId = currentUserId,
                    personality = ChatPersonality.CUSTOM,
                    customPrompt = cleaned
                ).onSuccess {
                    _statusMessage.value = "Custom Mode saved ✨"
                }.onFailure {
                    _statusMessage.value = it.message ?: "Could not save custom mode."
                }
            } else {
                preferencesRepository.setGuestPersonality(ChatPersonality.CUSTOM.id, cleaned)
                _localProfile.value = _localProfile.value?.copy(
                    selectedPersonality = ChatPersonality.CUSTOM.id,
                    customPersonalityPrompt = cleaned
                )
                _statusMessage.value = "Custom Mode saved ✨"
            }
        }
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _voiceEnabled.value = enabled
        viewModelScope.launch {
            if (repository != null) {
                repository.updateVoiceEnabled(currentUserId, enabled)
                    .onFailure {
                        _statusMessage.value = it.message ?: "Could not save voice preference."
                    }
            } else {
                preferencesRepository.setGuestVoiceEnabled(enabled)
                _localProfile.value = _localProfile.value?.copy(voiceEnabled = enabled)
            }
        }
    }

    fun clearActiveChat() {
        val chatId = _activeChatId.value ?: return
        _chatError.value = null
        _streamingReply.value = null
        _lastChatReplyToSpeak.value = null
        if (repository == null) {
            _localMessagesByChat.value = _localMessagesByChat.value + (chatId to emptyList())
            _localChats.value = _localChats.value.map {
                if (it.id == chatId) it.copy(lastMessagePreview = "", messageCount = 0L, updatedAt = Timestamp.now()) else it
            }
            _statusMessage.value = "Conversation cleared."
            return
        }
        viewModelScope.launch {
            repository.clearChatMessages(currentUserId, chatId)
                .onSuccess {
                    _statusMessage.value = "Conversation cleared."
                }
                .onFailure {
                    _statusMessage.value = it.message ?: "Could not clear conversation."
                }
        }
    }

    // --- Chats ---

    fun selectChat(chatId: String?) {
        _activeChatId.value = chatId
        _chatError.value = null
        _streamingReply.value = null
    }

    fun startNewChat(onReady: (String) -> Unit = {}) {
        if (repository == null) {
            val id = "guest_chat_${UUID.randomUUID().toString().take(8)}"
            val now = Timestamp.now()
            val thread = ChatThread(id = id, title = "New Conversation", createdAt = now, updatedAt = now)
            _localChats.value = listOf(thread) + _localChats.value
            _localMessagesByChat.value = _localMessagesByChat.value + (id to emptyList())
            _activeChatId.value = id
            _chatError.value = null
            _streamingReply.value = null
            onReady(id)
            return
        }
        viewModelScope.launch {
            val result = repository.createChat(currentUserId, "New Conversation")
            result.onSuccess { id ->
                _activeChatId.value = id
                _chatError.value = null
                _streamingReply.value = null
                onReady(id)
            }.onFailure {
                _statusMessage.value = it.message ?: "Could not create a new chat."
            }
        }
    }

    fun renameChat(chatId: String, title: String) {
        if (repository == null) {
            val cleaned = title.trim().take(120).ifBlank { return }
            _localChats.value = _localChats.value.map {
                if (it.id == chatId) it.copy(title = cleaned, updatedAt = Timestamp.now()) else it
            }
            _statusMessage.value = "Chat renamed."
            return
        }
        viewModelScope.launch {
            val result = repository.renameChat(currentUserId, chatId, title)
            result.onSuccess {
                _statusMessage.value = "Chat renamed."
            }.onFailure {
                _statusMessage.value = it.message ?: "Failed to rename chat."
            }
        }
    }

    fun deleteChat(chatId: String) {
        if (repository == null) {
            _localChats.value = _localChats.value.filterNot { it.id == chatId }
            _localMessagesByChat.value = _localMessagesByChat.value - chatId
            if (_activeChatId.value == chatId) _activeChatId.value = null
            _statusMessage.value = "Conversation deleted."
            return
        }
        viewModelScope.launch {
            val result = repository.deleteChat(currentUserId, chatId)
            result.onSuccess {
                if (_activeChatId.value == chatId) {
                    _activeChatId.value = null
                }
                _statusMessage.value = "Conversation deleted."
            }.onFailure {
                _statusMessage.value = it.message ?: "Failed to delete chat."
            }
        }
    }

    fun sendChatMessage(
        prompt: String,
        attachedImage: Bitmap? = null,
        attachedImageLabel: String? = null,
        attachedDoc: LoadedDocument? = null
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() && attachedImage == null && attachedDoc == null) return
        if (_isChatSending.value) return

        viewModelScope.launch {
            _isChatSending.value = true
            _chatError.value = null
            _streamingReply.value = ""

            try {
                var chatId = _activeChatId.value
                if (chatId.isNullOrBlank()) {
                    val defaultTitle = trimmed.ifBlank { attachedDoc?.fileName ?: "Visual Chat" }.take(42)
                    if (repository != null) {
                        val created = repository.createChat(currentUserId, defaultTitle)
                        chatId = created.getOrThrow()
                    } else {
                        val newId = "guest_chat_${UUID.randomUUID().toString().take(8)}"
                        val now = Timestamp.now()
                        _localChats.value = listOf(
                            ChatThread(id = newId, title = defaultTitle, createdAt = now, updatedAt = now)
                        ) + _localChats.value
                        _localMessagesByChat.value = _localMessagesByChat.value + (newId to emptyList())
                        chatId = newId
                    }
                    _activeChatId.value = chatId
                }

                val existingHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()
                val attachmentKind = when {
                    attachedImage != null -> AttachmentKind.IMAGE
                    attachedDoc != null -> AttachmentKind.DOCUMENT
                    else -> AttachmentKind.NONE
                }
                val attachmentLabel = when {
                    attachedImage != null -> attachedImageLabel ?: "Image attached"
                    attachedDoc != null -> attachedDoc.fileName
                    else -> null
                }
                val userContent = trimmed.ifBlank {
                    if (attachedImage != null) "Analyze this image." else "Summarize ${attachedDoc?.fileName}."
                }

                if (repository != null) {
                    val userSave = repository.addMessage(
                        userId = currentUserId,
                        chatId = chatId,
                        role = "user",
                        content = userContent,
                        attachmentLabel = attachmentLabel,
                        attachmentKind = attachmentKind,
                        updateChatTitleIfFirst = true
                    )
                    if (userSave.isFailure) {
                        _chatError.value = userSave.exceptionOrNull()?.message ?: "Failed to save message."
                        _streamingReply.value = null
                        _isChatSending.value = false
                        return@launch
                    }
                } else {
                    appendLocalMessage(
                        chatId = chatId,
                        role = "user",
                        content = userContent,
                        attachmentLabel = attachmentLabel.orEmpty(),
                        attachmentKind = attachmentKind.raw
                    )
                }

                var finalReply = ""
                aiRepository.streamChatReply(
                    historyMessages = existingHistory,
                    userPrompt = trimmed,
                    userName = currentDisplayName(),
                    preferredLanguage = currentLanguage(),
                    memories = currentMemories(),
                    attachedImage = attachedImage,
                    attachedDocumentBytes = attachedDoc?.rawBytes,
                    attachedDocumentMime = attachedDoc?.mimeType,
                    attachedDocumentText = if (attachedDoc?.rawBytes == null) attachedDoc?.extractedText else null,
                    personality = _selectedPersonality.value,
                    customPersonalityPrompt = _customPersonalityPrompt.value
                ).collect { accumulated ->
                    finalReply = accumulated
                    _streamingReply.value = accumulated
                }

                if (finalReply.isNotBlank()) {
                    val savedId = if (repository != null) {
                        repository.addMessage(
                            userId = currentUserId,
                            chatId = chatId,
                            role = "assistant",
                            content = finalReply
                        ).getOrNull().orEmpty()
                    } else {
                        appendLocalMessage(chatId = chatId, role = "assistant", content = finalReply)
                    }
                    if (_voiceEnabled.value) {
                        _lastChatReplyToSpeak.value = PendingChatSpeech(
                            messageId = savedId,
                            exactText = finalReply
                        )
                    }
                } else {
                    _chatError.value = "FARU AI returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat response timed out", e)
                _chatError.value = "Response timed out. Please check your connection and retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatError.value = e.localizedMessage ?: "AI request failed. Please try again."
            } finally {
                _streamingReply.value = null
                _isChatSending.value = false
            }
        }
    }

    fun regenerateLastResponse() {
        val currentMsgs = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val lastUser = currentMsgs.lastOrNull { it.role == "user" } ?: return
        val lastAssistant = currentMsgs.lastOrNull()?.takeIf { it.role == "assistant" }
        val chatId = _activeChatId.value ?: return
        if (_isChatSending.value) return

        viewModelScope.launch {
            _isChatSending.value = true
            _chatError.value = null
            _streamingReply.value = ""
            try {
                val historyWithoutLast = if (lastAssistant != null) {
                    currentMsgs.dropLast(2)
                } else {
                    currentMsgs.dropLast(1)
                }
                var finalReply = ""
                aiRepository.streamChatReply(
                    historyMessages = historyWithoutLast,
                    userPrompt = lastUser.content,
                    userName = currentDisplayName(),
                    preferredLanguage = currentLanguage(),
                    memories = currentMemories(),
                    personality = _selectedPersonality.value,
                    customPersonalityPrompt = _customPersonalityPrompt.value
                ).collect { accumulated ->
                    finalReply = accumulated
                    _streamingReply.value = accumulated
                }
                if (finalReply.isNotBlank()) {
                    val savedId = if (repository != null) {
                        if (lastAssistant != null && lastAssistant.id.isNotBlank()) {
                            repository.deleteMessage(currentUserId, chatId, lastAssistant.id)
                        }
                        repository.addMessage(
                            userId = currentUserId,
                            chatId = chatId,
                            role = "assistant",
                            content = finalReply
                        ).getOrNull().orEmpty()
                    } else {
                        if (lastAssistant != null && lastAssistant.id.isNotBlank()) {
                            val currentList = _localMessagesByChat.value[chatId].orEmpty()
                            _localMessagesByChat.value = _localMessagesByChat.value +
                                (chatId to currentList.filterNot { it.id == lastAssistant.id })
                        }
                        appendLocalMessage(chatId = chatId, role = "assistant", content = finalReply)
                    }
                    if (_voiceEnabled.value) {
                        _lastChatReplyToSpeak.value = PendingChatSpeech(
                            messageId = savedId,
                            exactText = finalReply
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _chatError.value = "Regeneration timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate failed", e)
                _chatError.value = e.localizedMessage ?: "Could not regenerate response."
            } finally {
                _streamingReply.value = null
                _isChatSending.value = false
            }
        }
    }

    // --- Image Generator ---

    fun generateImage(prompt: String, preset: ImageAspectPreset) {
        if (_imageGenState.value is ImageGenUiState.Loading) return
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) {
            _imageGenState.value = ImageGenUiState.Error(
                message = "Please enter a prompt in English or Bangla to generate an image.",
                codeLabel = "Empty Prompt",
                lastPrompt = "",
                aspectPreset = preset
            )
            return
        }
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            try {
                val bitmap = aiRepository.generateImage(trimmed, preset)
                _imageGenState.value = ImageGenUiState.Success(bitmap, trimmed, preset)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    Log.e(TAG, "Image generation timed out", e)
                    val failure = ImageGenErrorMapper.map(e)
                    _imageGenState.value = ImageGenUiState.Error(
                        message = failure.userMessage,
                        codeLabel = failure.codeLabel,
                        technicalDetail = failure.technicalDetail,
                        requiresBillingAction = failure.requiresBillingAction,
                        lastPrompt = trimmed,
                        aspectPreset = preset
                    )
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                val failure: ImageGenFailure = ImageGenErrorMapper.map(e)
                _imageGenState.value = ImageGenUiState.Error(
                    message = failure.userMessage,
                    codeLabel = failure.codeLabel,
                    technicalDetail = failure.technicalDetail,
                    requiresBillingAction = failure.requiresBillingAction,
                    lastPrompt = trimmed,
                    aspectPreset = preset
                )
            }
        }
    }

    // --- Voice Assistant ---

    fun setVoiceUiState(state: VoiceUiState) {
        _voiceUiState.value = state
    }

    fun consumeLastVoiceReply() {
        _lastVoiceReply.value = null
    }

    fun cancelActiveVoiceRequest(nextState: VoiceUiState = VoiceUiState.Stopped) {
        voiceRequestGeneration += 1L
        voiceRequestJob?.cancel()
        voiceRequestJob = null
        isVoiceProcessing = false
        _lastVoiceReply.value = null
        _voiceUiState.value = nextState
    }

    fun processVoiceInput(spokenText: String) {
        val trimmed = spokenText.trim()
        if (trimmed.isEmpty()) {
            _voiceUiState.value = VoiceUiState.Idle
            return
        }
        // Prevent duplicate concurrent API requests
        if (isVoiceProcessing) {
            return
        }
        val requestGen = ++voiceRequestGeneration
        isVoiceProcessing = true
        voiceRequestJob?.cancel()
        voiceRequestJob = viewModelScope.launch {
            _voiceUiState.value = VoiceUiState.Thinking
            try {
                val historyPairs = _voiceTurns.value.map { it.userText to it.aiText }
                val reply = aiRepository.generateVoiceReply(
                    spokenInput = trimmed,
                    recentTurns = historyPairs,
                    userName = currentDisplayName(),
                    preferredLanguage = currentLanguage(),
                    memories = currentMemories(),
                    personality = _selectedPersonality.value,
                    customPersonalityPrompt = _customPersonalityPrompt.value
                )
                if (requestGen != voiceRequestGeneration) return@launch
                val newTurn = VoiceTurn(System.currentTimeMillis(), trimmed, reply)
                _voiceTurns.value = (_voiceTurns.value + newTurn).takeLast(30)
                _lastVoiceReply.value = reply
                if (preferences.value.autoSpeakResponses) {
                    _voiceUiState.value = VoiceUiState.Speaking
                } else {
                    _voiceUiState.value = VoiceUiState.Idle
                }
            } catch (e: TimeoutCancellationException) {
                if (requestGen == voiceRequestGeneration) {
                    _voiceUiState.value = VoiceUiState.Error("Voice response timed out. Resuming listener...")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI error", e)
                if (requestGen == voiceRequestGeneration) {
                    _voiceUiState.value = VoiceUiState.Error(
                        e.localizedMessage ?: "Network issue — couldn't reach FARU AI."
                    )
                }
            } finally {
                if (requestGen == voiceRequestGeneration) {
                    isVoiceProcessing = false
                    voiceRequestJob = null
                }
            }
        }
    }

    fun clearVoiceHistory() {
        _voiceTurns.value = emptyList()
        cancelActiveVoiceRequest(VoiceUiState.Idle)
    }

    // --- Document Reader ---

    fun loadDocument(doc: LoadedDocument) {
        _activeLoadedDoc.value = doc
        _activeSavedDocId.value = null
        _docSummaryState.value = null
        _docQaHistory.value = emptyList()

        if (repository == null) {
            val localId = "guest_doc_${UUID.randomUUID().toString().take(8)}"
            val now = Timestamp.now()
            val rec = UploadedDocumentRecord(
                id = localId,
                fileName = doc.fileName,
                fileType = doc.fileType,
                extractedText = doc.extractedText,
                createdAt = now,
                updatedAt = now
            )
            _localDocuments.value = listOf(rec) + _localDocuments.value
            _activeSavedDocId.value = localId
            return
        }
        viewModelScope.launch {
            val saved = repository.saveDocumentRecord(
                userId = currentUserId,
                fileName = doc.fileName,
                fileType = doc.fileType,
                extractedText = doc.extractedText
            )
            saved.onSuccess { id ->
                _activeSavedDocId.value = id
            }
        }
    }

    fun openSavedDocument(record: UploadedDocumentRecord) {
        _activeLoadedDoc.value = LoadedDocument(
            fileName = record.fileName,
            fileType = record.fileType,
            extractedText = record.extractedText,
            rawBytes = null,
            mimeType = if (record.fileType.equals("PDF", ignoreCase = true)) "application/pdf" else "text/plain"
        )
        _activeSavedDocId.value = record.id
        _docSummaryState.value = if (record.summary.isNotBlank()) UiState.Success(record.summary) else null
        _docQaHistory.value = emptyList()
    }

    fun summarizeActiveDocument() {
        val doc = _activeLoadedDoc.value ?: return
        viewModelScope.launch {
            _docSummaryState.value = UiState.Loading
            try {
                val summary = aiRepository.summarizeDocument(
                    fileName = doc.fileName,
                    fileType = doc.fileType,
                    extractedText = doc.extractedText,
                    pdfBytes = doc.rawBytes,
                    preferredLanguage = currentLanguage()
                )
                _docSummaryState.value = UiState.Success(summary)
                _activeSavedDocId.value?.let { id ->
                    if (repository != null) {
                        repository.updateDocumentSummary(currentUserId, id, summary)
                    } else {
                        _localDocuments.value = _localDocuments.value.map {
                            if (it.id == id) it.copy(summary = summary, updatedAt = Timestamp.now()) else it
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _docSummaryState.value = UiState.Error("Summarization timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Summarize doc failed", e)
                _docSummaryState.value = UiState.Error(e.localizedMessage ?: "Failed to summarize document.")
            }
        }
    }

    fun askAboutActiveDocument(question: String) {
        val doc = _activeLoadedDoc.value ?: return
        val q = question.trim()
        if (q.isEmpty() || _isDocAnswering.value) return
        viewModelScope.launch {
            _isDocAnswering.value = true
            try {
                val answer = aiRepository.askAboutDocument(
                    fileName = doc.fileName,
                    fileType = doc.fileType,
                    extractedText = doc.extractedText,
                    pdfBytes = doc.rawBytes,
                    question = q,
                    preferredLanguage = currentLanguage()
                )
                _docQaHistory.value = _docQaHistory.value + (q to answer)
            } catch (e: TimeoutCancellationException) {
                _docQaHistory.value = _docQaHistory.value + (q to "Request timed out. Please try asking again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Doc Q&A failed", e)
                _docQaHistory.value = _docQaHistory.value + (q to "Error: ${e.localizedMessage ?: "Could not answer question."}")
            } finally {
                _isDocAnswering.value = false
            }
        }
    }

    fun deleteSavedDocument(documentId: String) {
        if (repository == null) {
            _localDocuments.value = _localDocuments.value.filterNot { it.id == documentId }
            if (_activeSavedDocId.value == documentId) {
                _activeSavedDocId.value = null
                _activeLoadedDoc.value = null
                _docSummaryState.value = null
                _docQaHistory.value = emptyList()
            }
            _statusMessage.value = "Document removed."
            return
        }
        viewModelScope.launch {
            repository.deleteDocumentRecord(currentUserId, documentId).onSuccess {
                if (_activeSavedDocId.value == documentId) {
                    _activeSavedDocId.value = null
                    _activeLoadedDoc.value = null
                    _docSummaryState.value = null
                    _docQaHistory.value = emptyList()
                }
                _statusMessage.value = "Document removed."
            }.onFailure {
                _statusMessage.value = it.message ?: "Could not remove document."
            }
        }
    }

    // --- Personal Memory ---

    fun addMemory(title: String, content: String, category: MemoryCategory) {
        if (repository == null) {
            val now = Timestamp.now()
            val mem = PersonalMemory(
                id = "guest_mem_${UUID.randomUUID().toString().take(8)}",
                title = title.trim().take(80),
                content = content.trim().take(500),
                category = category.label,
                createdAt = now,
                updatedAt = now
            )
            _localMemories.value = listOf(mem) + _localMemories.value
            _statusMessage.value = "Memory saved locally for this guest session."
            return
        }
        viewModelScope.launch {
            repository.addMemory(currentUserId, title, content, category)
                .onSuccess { _statusMessage.value = "Memory saved privately." }
                .onFailure { _statusMessage.value = it.message ?: "Failed to save memory." }
        }
    }

    fun deleteMemory(memoryId: String) {
        if (repository == null) {
            _localMemories.value = _localMemories.value.filterNot { it.id == memoryId }
            _statusMessage.value = "Memory deleted."
            return
        }
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
                .onSuccess { _statusMessage.value = "Memory deleted." }
                .onFailure { _statusMessage.value = it.message ?: "Failed to delete memory." }
        }
    }

    // --- Settings & Preferences ---

    fun updateProfileName(displayName: String) {
        viewModelScope.launch {
            if (repository != null) {
                repository.updateProfile(currentUserId, displayName, currentLanguage())
                    .onSuccess { _statusMessage.value = "Profile updated." }
                    .onFailure { _statusMessage.value = it.message ?: "Failed to update profile." }
            } else {
                val cleaned = displayName.trim().take(80).ifBlank { "Guest" }
                preferencesRepository.setGuestDisplayName(cleaned)
                _localProfile.value = _localProfile.value?.copy(displayName = cleaned)
                _statusMessage.value = "Guest name updated."
            }
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferencesRepository.setPreferredLanguage(language)
            if (repository != null) {
                repository.updateProfile(currentUserId, currentDisplayName(), language)
            } else {
                _localProfile.value = _localProfile.value?.copy(preferredLanguage = language)
            }
            _statusMessage.value = "Language set to $language."
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(enabled)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSpeak(enabled)
        }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch {
            preferencesRepository.setTtsSpeechRate(rate, currentUserId)
        }
    }

    fun setTtsSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            preferencesRepository.setTtsSpeechPitch(pitch, currentUserId)
        }
    }

    fun setTtsVolume(volume: Float) {
        viewModelScope.launch {
            preferencesRepository.setTtsVolume(volume, currentUserId)
        }
    }

    fun selectVoiceProfile(styleId: String, engineVoiceName: String = "") {
        viewModelScope.launch {
            preferencesRepository.setSelectedVoiceProfile(
                styleId = styleId,
                engineVoiceName = engineVoiceName,
                userKey = currentUserId
            )
        }
    }

    fun resetVoiceToDefault() {
        viewModelScope.launch {
            preferencesRepository.resetVoiceToDefault(currentUserId)
        }
    }

    // --- Gift ID System ---

    fun clearGiftError() {
        _giftError.value = null
    }

    fun consumeRedeemedGift() {
        _lastRedeemedGift.value = null
    }

    fun createGiftCode(recipientName: String, welcomeMessage: String, onCreated: (GiftCode) -> Unit = {}) {
        if (repository == null) {
            _giftError.value = "Sign in with Google to create shareable cloud Guest IDs."
            return
        }
        if (_isGiftActionBusy.value) return
        viewModelScope.launch {
            _isGiftActionBusy.value = true
            _giftError.value = null
            repository.createGiftCode(
                userId = currentUserId,
                creatorName = currentDisplayName(),
                recipientName = recipientName,
                welcomeMessage = welcomeMessage
            ).onSuccess { code ->
                _statusMessage.value = "Guest ID ${code.id} created!"
                onCreated(code)
            }.onFailure { err ->
                _giftError.value = err.message ?: "Failed to create Guest ID."
            }
            _isGiftActionBusy.value = false
        }
    }

    fun toggleGiftCodeActive(giftId: String, active: Boolean) {
        if (repository == null) {
            _giftError.value = "Sign in with Google to manage cloud Guest IDs."
            return
        }
        viewModelScope.launch {
            repository.setGiftCodeActive(currentUserId, giftId, active)
                .onSuccess {
                    _statusMessage.value = if (active) "Guest ID reactivated." else "Guest ID revoked."
                }
                .onFailure { err ->
                    _giftError.value = err.message ?: "Could not update Guest ID."
                }
        }
    }

    fun deleteGiftCode(giftId: String) {
        if (repository == null) {
            _giftError.value = "Sign in with Google to manage cloud Guest IDs."
            return
        }
        viewModelScope.launch {
            repository.deleteGiftCode(currentUserId, giftId)
                .onSuccess { _statusMessage.value = "Guest ID deleted." }
                .onFailure { err -> _giftError.value = err.message ?: "Could not delete Guest ID." }
        }
    }

    fun redeemGiftCode(
        rawGiftId: String,
        showErrorSnackbar: Boolean = false,
        onSuccess: (GiftCode) -> Unit = {}
    ) {
        if (repository == null) {
            _giftError.value = "Sign in with Google to redeem an invite Guest ID."
            return
        }
        if (_isGiftActionBusy.value) return
        viewModelScope.launch {
            _isGiftActionBusy.value = true
            _giftError.value = null
            repository.redeemGiftCode(
                userId = currentUserId,
                redeemerName = currentDisplayName(),
                rawGiftId = rawGiftId
            ).onSuccess { gift ->
                _lastRedeemedGift.value = gift
                _statusMessage.value = "Guest ID unlocked! Welcome."
                onSuccess(gift)
            }.onFailure { err ->
                val msg = err.message ?: "Could not redeem Guest ID."
                _giftError.value = msg
                if (showErrorSnackbar) {
                    _statusMessage.value = msg
                }
            }
            _isGiftActionBusy.value = false
        }
    }

    private fun appendLocalMessage(
        chatId: String,
        role: String,
        content: String,
        attachmentLabel: String = "",
        attachmentKind: String = "none"
    ): String {
        val now = Timestamp.now()
        val msgId = "guest_msg_${UUID.randomUUID().toString().take(8)}"
        val message = ChatMessage(
            id = msgId,
            role = role,
            content = content,
            attachmentLabel = attachmentLabel,
            attachmentKind = attachmentKind,
            createdAt = now,
            updatedAt = now
        )
        val updatedMessages = _localMessagesByChat.value[chatId].orEmpty() + message
        _localMessagesByChat.value = _localMessagesByChat.value + (chatId to updatedMessages)
        _localChats.value = _localChats.value.map { thread ->
            if (thread.id == chatId) {
                val shouldUpdateTitle = thread.messageCount == 0L && role == "user" && thread.title == "New Conversation"
                thread.copy(
                    title = if (shouldUpdateTitle) content.take(42).ifBlank { thread.title } else thread.title,
                    lastMessagePreview = content.take(120),
                    messageCount = updatedMessages.size.toLong(),
                    updatedAt = now
                )
            } else {
                thread
            }
        }
        return msgId
    }
}
