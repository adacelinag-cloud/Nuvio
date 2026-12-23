package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatConversation
import com.example.data.ChatMessage
import com.example.data.NuvioAiService
import com.example.data.NuvioRepository
import com.example.data.PromptTemplate
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val VM_TAG = "NuvioViewModel"

enum class NuvioTab {
    CHATS,
    PROMPTS,
    PROFILE
}

enum class NuvioScreen {
    HOME,
    CHAT_DETAIL,
    HISTORY,
    PROMPTS,
    PROFILE
}

data class NuvioUiState(
    val activeTab: NuvioTab = NuvioTab.CHATS,
    val activeScreen: NuvioScreen = NuvioScreen.HOME,
    val activeConversationId: String? = null,
    val activeConversationTitle: String = "Nuevo chat",
    val isTemporaryChat: Boolean = false,
    val temporaryMessages: List<ChatMessage> = emptyList(),
    val composerText: String = "",
    val selectedAttachment: Bitmap? = null,
    val isGenerating: Boolean = false,
    val streamingText: String = "",
    val pendingUserMessage: String? = null,
    val aiError: String? = null,
    val snackbarMessage: String? = null,
    val historySearchQuery: String = "",
    val promptsSearchQuery: String = "",
    val selectedPromptCategory: String = "Todas",
    val dataError: String? = null
)

class NuvioViewModel(
    private val userId: String,
    private val repository: NuvioRepository,
    private val aiService: NuvioAiService = NuvioAiService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(NuvioUiState())
    val uiState: StateFlow<NuvioUiState> = _uiState.asStateFlow()

    private val _activeConversationIdFlow = MutableStateFlow<String?>(null)
    private var generationJob: Job? = null

    val profile: StateFlow<UserProfile?> = repository.observeProfile()
        .catch { error ->
            handleFlowFailure("profile", error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val conversations: StateFlow<List<ChatConversation>> = repository.observeConversations()
        .catch { error ->
            handleFlowFailure("conversaciones", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val prompts: StateFlow<List<PromptTemplate>> = repository.observePrompts()
        .catch { error ->
            handleFlowFailure("indicaciones", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    @Suppress("OPT_IN_USAGE")
    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationIdFlow
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeMessages(convId)
                    .map { it }
                    .catch { error ->
                        handleFlowFailure("mensajes", error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized()
                .onFailure { err ->
                    _uiState.update {
                        it.copy(dataError = err.localizedMessage ?: "No se pudo inicializar tu perfil.")
                    }
                }
        }
    }

    private fun handleFlowFailure(label: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.e(VM_TAG, "Error observing $label", root)
        _uiState.update {
            it.copy(dataError = root.localizedMessage ?: "No se pudieron cargar tus $label.")
        }
    }

    // --- Navigation ---

    fun selectTab(tab: NuvioTab) {
        val targetScreen = when (tab) {
            NuvioTab.CHATS -> NuvioScreen.HOME
            NuvioTab.PROMPTS -> NuvioScreen.PROMPTS
            NuvioTab.PROFILE -> NuvioScreen.PROFILE
        }
        _uiState.update {
            it.copy(
                activeTab = tab,
                activeScreen = targetScreen,
                aiError = null
            )
        }
    }

    fun openHistory() {
        _uiState.update {
            it.copy(
                activeTab = NuvioTab.CHATS,
                activeScreen = NuvioScreen.HISTORY,
                aiError = null
            )
        }
    }

    fun startNewChat(prefillPrompt: String = "") {
        stopGenerating()
        val currentProfile = profile.value
        val tempMode = currentProfile?.let { !it.saveHistory || it.privacyMode == "Temporal" } ?: false
        _activeConversationIdFlow.value = null
        _uiState.update {
            it.copy(
                activeTab = NuvioTab.CHATS,
                activeScreen = NuvioScreen.CHAT_DETAIL,
                activeConversationId = null,
                activeConversationTitle = "Nuevo chat",
                isTemporaryChat = tempMode,
                temporaryMessages = emptyList(),
                composerText = prefillPrompt,
                selectedAttachment = null,
                aiError = null,
                pendingUserMessage = null,
                streamingText = ""
            )
        }
    }

    fun openConversation(conversation: ChatConversation) {
        stopGenerating()
        _activeConversationIdFlow.value = conversation.id
        _uiState.update {
            it.copy(
                activeTab = NuvioTab.CHATS,
                activeScreen = NuvioScreen.CHAT_DETAIL,
                activeConversationId = conversation.id,
                activeConversationTitle = conversation.title,
                isTemporaryChat = false,
                temporaryMessages = emptyList(),
                aiError = null,
                pendingUserMessage = null,
                streamingText = "",
                selectedAttachment = null
            )
        }
    }

    fun navigateBack(): Boolean {
        return when (_uiState.value.activeScreen) {
            NuvioScreen.CHAT_DETAIL, NuvioScreen.HISTORY -> {
                _uiState.update {
                    it.copy(
                        activeTab = NuvioTab.CHATS,
                        activeScreen = NuvioScreen.HOME,
                        aiError = null
                    )
                }
                true
            }
            NuvioScreen.PROMPTS, NuvioScreen.PROFILE -> {
                _uiState.update {
                    it.copy(
                        activeTab = NuvioTab.CHATS,
                        activeScreen = NuvioScreen.HOME
                    )
                }
                true
            }
            NuvioScreen.HOME -> false
        }
    }

    // --- Composer & Inputs ---

    fun updateComposerText(value: String) {
        _uiState.update { it.copy(composerText = value) }
    }

    fun setAttachment(bitmap: Bitmap?) {
        _uiState.update { it.copy(selectedAttachment = bitmap) }
    }

    fun updateHistorySearch(query: String) {
        _uiState.update { it.copy(historySearchQuery = query) }
    }

    fun updatePromptsSearch(query: String) {
        _uiState.update { it.copy(promptsSearchQuery = query) }
    }

    fun selectPromptCategory(category: String) {
        _uiState.update { it.copy(selectedPromptCategory = category) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearDataError() {
        _uiState.update { it.copy(dataError = null) }
    }

    fun clearAiError() {
        _uiState.update { it.copy(aiError = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // --- AI Chat ---

    fun sendMessage(overrideText: String? = null) {
        val state = _uiState.value
        if (state.isGenerating) return

        val textToSend = (overrideText ?: state.composerText).trim()
        val attachment = state.selectedAttachment
        if (textToSend.isEmpty() && attachment == null) return

        val displayUserText = textToSend.ifEmpty { "Analiza esta imagen." }
        val currentProfile = profile.value
        val modelTier = currentProfile?.modelTier ?: "Nuvio Rápido"
        val language = currentProfile?.language ?: "Español"
        val tone = currentProfile?.responseTone ?: "Natural"
        val saveToCloud = currentProfile?.let { it.saveHistory && it.privacyMode != "Temporal" } ?: true

        val existingHistory = if (state.activeScreen == NuvioScreen.CHAT_DETAIL) {
            if (state.isTemporaryChat || !saveToCloud) state.temporaryMessages else activeMessages.value
        } else {
            emptyList()
        }

        val currentConvId = if (state.activeScreen == NuvioScreen.CHAT_DETAIL) {
            state.activeConversationId
        } else {
            null
        }

        val titleSuggestion = displayUserText.replace(Regex("\\s+"), " ").take(48)
        val tempMode = !saveToCloud || (state.activeScreen == NuvioScreen.CHAT_DETAIL && state.isTemporaryChat)

        _uiState.update {
            it.copy(
                activeTab = NuvioTab.CHATS,
                activeScreen = NuvioScreen.CHAT_DETAIL,
                activeConversationTitle = if (currentConvId == null && it.activeConversationTitle == "Nuevo chat" || state.activeScreen != NuvioScreen.CHAT_DETAIL) {
                    titleSuggestion
                } else it.activeConversationTitle,
                isTemporaryChat = tempMode,
                composerText = "",
                selectedAttachment = null,
                isGenerating = true,
                streamingText = "",
                pendingUserMessage = displayUserText,
                aiError = null
            )
        }

        generationJob = viewModelScope.launch {
            var resolvedConvId = currentConvId
            try {
                if (!tempMode) {
                    if (resolvedConvId == null) {
                        val createRes = repository.createConversation(
                            title = titleSuggestion,
                            firstMessagePreview = displayUserText
                        )
                        if (createRes.isSuccess) {
                            resolvedConvId = createRes.getOrNull()
                            _activeConversationIdFlow.value = resolvedConvId
                            _uiState.update {
                                it.copy(
                                    activeConversationId = resolvedConvId,
                                    activeConversationTitle = titleSuggestion
                                )
                            }
                        } else {
                            Log.w(VM_TAG, "Failed to persist conversation; continuing temporarily")
                        }
                    }
                    if (resolvedConvId != null) {
                        repository.appendMessage(
                            conversationId = resolvedConvId,
                            role = "user",
                            text = displayUserText,
                            modelLabel = ""
                        )
                    }
                } else {
                    val userMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        role = "user",
                        text = displayUserText,
                        modelLabel = ""
                    )
                    _uiState.update {
                        it.copy(
                            temporaryMessages = it.temporaryMessages + userMsg,
                            pendingUserMessage = null
                        )
                    }
                }

                // Clear pending bubble once persisted into messages stream (avoid double display if already streamed)
                val finalTextBuilder = StringBuilder()
                aiService.streamReply(
                    historyMessages = existingHistory,
                    userText = displayUserText,
                    attachment = attachment,
                    modelTier = modelTier,
                    language = language,
                    tone = tone
                ).collect { fullSoFar ->
                    finalTextBuilder.setLength(0)
                    finalTextBuilder.append(fullSoFar)
                    _uiState.update {
                        it.copy(streamingText = fullSoFar)
                    }
                }

                val finalReply = finalTextBuilder.toString().trim()
                if (finalReply.isNotEmpty()) {
                    if (!tempMode && resolvedConvId != null) {
                        repository.appendMessage(
                            conversationId = resolvedConvId,
                            role = "model",
                            text = finalReply,
                            modelLabel = modelTier
                        )
                    } else {
                        val aiMsg = ChatMessage(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            role = "model",
                            text = finalReply,
                            modelLabel = modelTier
                        )
                        _uiState.update {
                            it.copy(temporaryMessages = it.temporaryMessages + aiMsg)
                        }
                    }
                }

                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        streamingText = "",
                        pendingUserMessage = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI generation timed out", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        streamingText = "",
                        pendingUserMessage = null,
                        aiError = "La respuesta tardó demasiado. Intenta de nuevo."
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        streamingText = "",
                        pendingUserMessage = null
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI generation failed", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        streamingText = "",
                        pendingUserMessage = null,
                        aiError = e.localizedMessage ?: "No se pudo conectar con Nuvio. Verifica tu conexión."
                    )
                }
            }
        }
    }

    fun stopGenerating() {
        generationJob?.cancel()
        generationJob = null
        _uiState.update {
            it.copy(
                isGenerating = false,
                streamingText = "",
                pendingUserMessage = null
            )
        }
    }

    // --- Conversation Actions ---

    fun togglePin(conversation: ChatConversation) {
        viewModelScope.launch {
            repository.togglePinConversation(conversation.id, !conversation.pinned)
                .onSuccess {
                    showMessage(if (!conversation.pinned) "Chat fijado" else "Chat desfijado")
                }
                .onFailure {
                    showMessage("No se pudo actualizar el chat.")
                }
        }
    }

    fun deleteConversation(conversation: ChatConversation) {
        viewModelScope.launch {
            repository.deleteConversation(conversation.id)
                .onSuccess {
                    if (_uiState.value.activeConversationId == conversation.id) {
                        _activeConversationIdFlow.value = null
                        _uiState.update {
                            it.copy(
                                activeConversationId = null,
                                activeScreen = NuvioScreen.HOME
                            )
                        }
                    }
                    showMessage("Chat eliminado")
                }
                .onFailure {
                    showMessage("No se pudo eliminar el chat.")
                }
        }
    }

    // --- Prompts Actions ---

    fun usePrompt(prompt: PromptTemplate) {
        viewModelScope.launch {
            repository.incrementPromptUsage(prompt.id)
        }
        startNewChat(prefillPrompt = "${prompt.content}\n")
    }

    fun createPrompt(title: String, content: String, category: String) {
        if (title.isBlank() || content.isBlank()) {
            showMessage("Completa el título y la indicación.")
            return
        }
        viewModelScope.launch {
            repository.createPrompt(title, content, category)
                .onSuccess {
                    showMessage("Indicación guardada")
                }
                .onFailure {
                    showMessage("No se pudo guardar la indicación.")
                }
        }
    }

    fun deletePrompt(prompt: PromptTemplate) {
        viewModelScope.launch {
            repository.deletePrompt(prompt.id)
                .onSuccess {
                    showMessage("Indicación eliminada")
                }
                .onFailure {
                    showMessage("No se pudo eliminar la indicación.")
                }
        }
    }

    // --- Profile & Preferences ---

    fun updateProfile(displayName: String, handle: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(displayName = displayName, handle = handle)
                .onSuccess { showMessage("Perfil actualizado") }
                .onFailure { showMessage("No se pudo actualizar tu perfil.") }
        }
    }

    fun updateLanguage(language: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(language = language)
                .onFailure { showMessage("No se pudo cambiar el idioma.") }
        }
    }

    fun updateModelTier(tier: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(modelTier = tier)
                .onSuccess { showMessage("Modelo: $tier") }
                .onFailure { showMessage("No se pudo cambiar el modelo.") }
        }
    }

    fun updateResponseTone(tone: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(responseTone = tone)
                .onFailure { showMessage("No se pudo cambiar el tono.") }
        }
    }

    fun updateSaveHistory(save: Boolean) {
        viewModelScope.launch {
            repository.updateProfilePreferences(saveHistory = save)
                .onFailure { showMessage("No se pudo guardar la preferencia.") }
        }
    }

    fun updatePrivacyMode(mode: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(privacyMode = mode)
                .onFailure { showMessage("No se pudo cambiar la privacidad.") }
        }
    }

    fun buildExportText(): String {
        val convs = conversations.value
        if (convs.isEmpty()) return "Nuvio — No hay chats guardados todavía."
        val sb = StringBuilder("Resumen de chats guardados en Nuvio:\n\n")
        convs.forEachIndexed { idx, conv ->
            sb.append("${idx + 1}. ${conv.title}\n")
            if (conv.lastMessagePreview.isNotBlank()) {
                sb.append("   ${conv.lastMessagePreview}\n")
            }
            sb.append("\n")
        }
        return sb.toString()
    }
}
