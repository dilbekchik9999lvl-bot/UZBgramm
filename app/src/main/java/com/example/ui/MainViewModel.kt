package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAutoResponder
import com.example.data.ChatRepository
import com.example.model.AiTone
import com.example.model.BadgeType
import com.example.model.ChatBlock
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.DirectoryProfile
import com.example.model.SenderType
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ChatRepository,
    private val aiResponder: AiAutoResponder,
    val currentUserId: String,
    firebaseUser: FirebaseUser?
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(VM_TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Ma'lumotlarni yuklashda xatolik: $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId).toUiStateFlow("profil")

    val directoryState: StateFlow<UiState<List<DirectoryProfile>>> =
        repository.observeDirectory().toUiStateFlow("foydalanuvchilar")

    val chatsState: StateFlow<UiState<List<ChatThread>>> =
        repository.observeChats(currentUserId).toUiStateFlow("chatlar")

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(chatId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(VM_TAG, "Error observing messages", root)
                        emit(UiState.Error(root.localizedMessage ?: "Xabarlarni yuklashda xatolik"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeBlocksState: StateFlow<List<ChatBlock>> =
        _selectedChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeChatBlocks(chatId, currentUserId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(emptyList())
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _streamingAiText = MutableStateFlow<Map<String, String>>(emptyMap())
    val streamingAiText: StateFlow<Map<String, String>> = _streamingAiText.asStateFlow()

    private val _aiBusyChatIds = MutableStateFlow<Set<String>>(emptySet())
    val aiBusyChatIds: StateFlow<Set<String>> = _aiBusyChatIds.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val processedAutoReplyKeys = mutableSetOf<String>()
    private var awayModeWasActive = false

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                val res = repository.ensureUserBootstrapped(firebaseUser)
                res.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Profilni yaratishda xatolik"
                }
            }
        }
        observeReadReceiptsWithGhostMode()
        observeAwayAutoReplies()
    }

    private fun observeReadReceiptsWithGhostMode() {
        viewModelScope.launch {
            combine(
                _selectedChatId,
                chatsState,
                activeMessagesState,
                myProfileState
            ) { chatId, chatsUi, msgsUi, profileUi ->
                val chat = (chatsUi as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
                val msgs = (msgsUi as? UiState.Success)?.data.orEmpty()
                val profile = (profileUi as? UiState.Success)?.data
                Triple(chat, msgs, profile)
            }.collect { (chat, msgs, profile) ->
                if (chat != null && profile != null && !profile.ghostModeEnabled) {
                    val unread = msgs.filter {
                        it.senderId != currentUserId && currentUserId !in it.readByUids
                    }
                    if (unread.isNotEmpty()) {
                        repository.markMessagesAsRead(chat, currentUserId, unread)
                    }
                }
            }
        }
    }

    private fun observeAwayAutoReplies() {
        viewModelScope.launch {
            combine(myProfileState, chatsState, directoryState) { profileUi, chatsUi, dirUi ->
                val profile = (profileUi as? UiState.Success)?.data
                val chats = (chatsUi as? UiState.Success)?.data.orEmpty()
                val directory = (dirUi as? UiState.Success)?.data.orEmpty()
                Triple(profile, chats, directory)
            }.collect { (profile, chats, directory) ->
                if (profile == null) return@collect

                val autoActive = profile.aiAutoReplyEnabled && profile.awayModeEnabled
                if (!autoActive) {
                    awayModeWasActive = false
                    // Snapshot existing last messages so turning Away Mode on does not reply to old messages
                    chats.forEach { chat ->
                        processedAutoReplyKeys.add(autoReplyKey(chat))
                    }
                    return@collect
                }

                if (!awayModeWasActive) {
                    awayModeWasActive = true
                    chats.forEach { chat ->
                        processedAutoReplyKeys.add(autoReplyKey(chat))
                    }
                    return@collect
                }

                chats.forEach { chat ->
                    val chatType = chat.resolvedChatType()
                    val isIncoming = chat.lastMessageSenderId.isNotBlank() &&
                        chat.lastMessageSenderId != currentUserId &&
                        !chat.lastMessageIsAi &&
                        chat.lastMessageText.isNotBlank() &&
                        chatType != ChatType.AI_ASSISTANT
                    val key = autoReplyKey(chat)

                    if (isIncoming && processedAutoReplyKeys.add(key)) {
                        triggerAiAutoReplyForChat(chat, profile, directory)
                    }
                }
            }
        }
    }

    private fun autoReplyKey(chat: ChatThread): String =
        "${chat.id}|${chat.lastMessageSenderId}|${chat.lastMessageText}"

    private fun triggerAiAutoReplyForChat(
        chat: ChatThread,
        profile: UserProfile,
        directory: List<DirectoryProfile>
    ) {
        viewModelScope.launch {
            _aiBusyChatIds.value = _aiBusyChatIds.value + chat.id
            try {
                val blocks = repository.observeChatBlocks(chat.id, currentUserId).first()
                if (blocks.isNotEmpty()) {
                    return@launch
                }
                val messages = repository.observeMessages(chat.id, currentUserId).first()
                val latestIncoming = messages.lastOrNull {
                    it.senderId != currentUserId && it.resolvedSenderType() != SenderType.AI_AUTO
                } ?: return@launch

                val peerName = if (chat.resolvedChatType() == ChatType.DIRECT) {
                    directory.firstOrNull { it.userId == chat.peerUid }?.displayName
                        ?: chat.title.ifBlank { "Suhbatdosh" }
                } else {
                    chat.title.ifBlank { "Do'st" }
                }

                val aiReply = aiResponder.generateAwayAutoReply(
                    userProfile = profile,
                    peerName = peerName,
                    recentMessages = messages,
                    incomingMessage = latestIncoming
                )

                val sendRes = repository.sendMessage(
                    chatId = chat.id,
                    senderId = currentUserId,
                    senderType = SenderType.AI_AUTO,
                    memberUids = chat.memberUids,
                    text = aiReply
                )
                sendRes.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "AI avto-javobni saqlashda xatolik"
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI auto-reply timed out", e)
                _statusBanner.value = "AI avto-javob vaqti tugadi. Qayta urinib ko'ring."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI auto-reply failed", e)
                _statusBanner.value = e.localizedMessage ?: "AI avto-javobda xatolik yuz berdi"
            } finally {
                _aiBusyChatIds.value = _aiBusyChatIds.value - chat.id
            }
        }
    }

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun toggleGhostMode(enabled: Boolean) {
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        saveProfileSettings(
            displayName = profile.displayName,
            username = profile.username,
            bio = profile.bio,
            badgeType = profile.resolvedBadge(),
            ghostModeEnabled = enabled,
            aiAutoReplyEnabled = profile.aiAutoReplyEnabled,
            awayModeEnabled = profile.awayModeEnabled,
            aiTone = profile.resolvedTone(),
            aiPersonaPrompt = profile.aiPersonaPrompt,
            discoverable = profile.discoverable
        )
    }

    fun toggleAwayAndAi(aiEnabled: Boolean, awayEnabled: Boolean) {
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        saveProfileSettings(
            displayName = profile.displayName,
            username = profile.username,
            bio = profile.bio,
            badgeType = profile.resolvedBadge(),
            ghostModeEnabled = profile.ghostModeEnabled,
            aiAutoReplyEnabled = aiEnabled,
            awayModeEnabled = awayEnabled,
            aiTone = profile.resolvedTone(),
            aiPersonaPrompt = profile.aiPersonaPrompt,
            discoverable = profile.discoverable
        )
    }

    fun saveProfileSettings(
        displayName: String,
        username: String,
        bio: String,
        badgeType: BadgeType,
        ghostModeEnabled: Boolean,
        aiAutoReplyEnabled: Boolean,
        awayModeEnabled: Boolean,
        aiTone: AiTone,
        aiPersonaPrompt: String,
        discoverable: Boolean,
        onSaved: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val res = repository.updateProfileSettings(
                displayName = displayName,
                username = username,
                bio = bio,
                badgeType = badgeType,
                ghostModeEnabled = ghostModeEnabled,
                aiAutoReplyEnabled = aiAutoReplyEnabled,
                awayModeEnabled = awayModeEnabled,
                aiTone = aiTone,
                aiPersonaPrompt = aiPersonaPrompt,
                discoverable = discoverable
            )
            res.onSuccess {
                onSaved?.invoke()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Sozlamalarni saqlashda xatolik"
            }
        }
    }

    fun startDirectChat(peer: DirectoryProfile, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.openOrCreateDirectChat(currentUserId, peer)
            res.onSuccess { chatId ->
                _selectedChatId.value = chatId
                onReady(chatId)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Chat ochishda xatolik"
            }
        }
    }

    fun sendMessage(chat: ChatThread, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return

        viewModelScope.launch {
            val currentMsgs = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
            val res = repository.sendMessage(
                chatId = chat.id,
                senderId = currentUserId,
                senderType = SenderType.USER,
                memberUids = chat.memberUids,
                text = clean
            )
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Xabar yuborib bo'lmadi (bloklangan bo'lishi mumkin)"
                return@launch
            }

            if (chat.resolvedChatType() == ChatType.AI_ASSISTANT) {
                streamAiAssistantResponse(chat, currentMsgs, clean)
            }
        }
    }

    private fun streamAiAssistantResponse(
        chat: ChatThread,
        historyMessages: List<ChatMessage>,
        prompt: String
    ) {
        viewModelScope.launch {
            _aiBusyChatIds.value = _aiBusyChatIds.value + chat.id
            try {
                var finalAnswer = ""
                aiResponder.streamAssistantReply(historyMessages, currentUserId, prompt)
                    .collect { partial ->
                        finalAnswer = partial
                        _streamingAiText.value = _streamingAiText.value + (chat.id to partial)
                    }

                if (finalAnswer.isNotBlank()) {
                    repository.sendMessage(
                        chatId = chat.id,
                        senderId = "ai_assistant",
                        senderType = SenderType.AI_ASSISTANT,
                        memberUids = chat.memberUids,
                        text = finalAnswer
                    ).onFailure { err ->
                        _statusBanner.value = err.localizedMessage ?: "AI javobini saqlashda xatolik"
                    }
                } else {
                    _statusBanner.value = "AI yordamchi bo'sh javob qaytardi."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI Assistant streaming timed out", e)
                _statusBanner.value = "AI javobi vaqti tugadi. Qayta urinib ko'ring."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI Assistant failed", e)
                _statusBanner.value = e.localizedMessage ?: "AI xizmatida xatolik yuz berdi"
            } finally {
                _streamingAiText.value = _streamingAiText.value - chat.id
                _aiBusyChatIds.value = _aiBusyChatIds.value - chat.id
            }
        }
    }

    fun simulateDemoIncomingMessage(chat: ChatThread) {
        if (chat.resolvedChatType() != ChatType.DEMO_FRIEND) return
        viewModelScope.launch {
            _aiBusyChatIds.value = _aiBusyChatIds.value + chat.id
            try {
                val blocks = repository.observeChatBlocks(chat.id, currentUserId).first()
                if (blocks.isNotEmpty()) {
                    _statusBanner.value = "Suhbatdosh bloklangan. Avval blokdan chiqaring."
                    return@launch
                }
                val currentMsgs = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
                val text = aiResponder.generateDemoIncomingMessage(
                    peerName = "Sardor",
                    recentMessages = currentMsgs,
                    myUid = currentUserId
                )
                repository.sendMessage(
                    chatId = chat.id,
                    senderId = "demo_friend",
                    senderType = SenderType.DEMO_PEER,
                    memberUids = chat.memberUids,
                    text = text
                ).onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Demo xabar yuborishda xatolik"
                }
            } catch (e: TimeoutCancellationException) {
                _statusBanner.value = "Demo xabar yaratish vaqti tugadi."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Demo xabar yaratishda xatolik"
            } finally {
                _aiBusyChatIds.value = _aiBusyChatIds.value - chat.id
            }
        }
    }

    fun blockChatPeer(chat: ChatThread) {
        val peerUid = when (chat.resolvedChatType()) {
            ChatType.DIRECT -> chat.peerUid
            ChatType.DEMO_FRIEND -> "demo_friend"
            ChatType.AI_ASSISTANT -> return
        }
        viewModelScope.launch {
            repository.blockUserInChat(chat.id, currentUserId, peerUid, chat.memberUids)
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Bloklashda xatolik"
                }
        }
    }

    fun unblockChatPeer(chat: ChatThread) {
        viewModelScope.launch {
            repository.unblockUserInChat(chat.id, currentUserId)
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Blokdan chiqarishda xatolik"
                }
        }
    }
}
