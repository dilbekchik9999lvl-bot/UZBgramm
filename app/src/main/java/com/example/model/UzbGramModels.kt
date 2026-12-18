package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BadgeType(val labelUz: String) {
    NONE("Belgisiz"),
    CHECK("Ko'k galichka"),
    STAR("Oltin yulduz"),
    SHIELD("Zumrad qalqon"),
    BOLT("Tezkor chaqmoq"),
    SPARKLE("AI uchqun");

    companion object {
        fun fromRaw(raw: String?): BadgeType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AiTone(val labelUz: String, val promptHint: String) {
    FRIENDLY("Samimiy", "Do'stona, iliq va samimiy ohangda javob ber."),
    FORMAL("Rasmiy", "Xushmuomala, hurmatli va rasmiy uslubda javob ber."),
    BRIEF("Qisqa", "Juda qisqa, aniq va lo'nda (1-2 gap) javob ber.");

    companion object {
        fun fromRaw(raw: String?): AiTone =
            entries.firstOrNull { it.name == raw } ?: FRIENDLY
    }
}

enum class ChatType {
    DIRECT,
    AI_ASSISTANT,
    DEMO_FRIEND;

    companion object {
        fun fromRaw(raw: String?): ChatType =
            entries.firstOrNull { it.name == raw } ?: DIRECT
    }
}

enum class SenderType {
    USER,
    AI_AUTO,
    AI_ASSISTANT,
    DEMO_PEER;

    companion object {
        fun fromRaw(raw: String?): SenderType =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val badgeType: String = BadgeType.CHECK.name,
    val ghostModeEnabled: Boolean = false,
    val aiAutoReplyEnabled: Boolean = false,
    val awayModeEnabled: Boolean = false,
    val aiTone: String = AiTone.FRIENDLY.name,
    val aiPersonaPrompt: String = "",
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedBadge(): BadgeType = BadgeType.fromRaw(badgeType)
    fun resolvedTone(): AiTone = AiTone.fromRaw(aiTone)
}

@Keep
@IgnoreExtraProperties
data class DirectoryProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val badgeType: String = BadgeType.NONE.name,
    val awayModeEnabled: Boolean = false,
    val aiAutoReplyEnabled: Boolean = false,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedBadge(): BadgeType = BadgeType.fromRaw(badgeType)
}

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val chatType: String = ChatType.DIRECT.name,
    val title: String = "",
    val peerUid: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageIsAi: Boolean = false,
    val lastMessageReadByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedChatType(): ChatType = ChatType.fromRaw(chatType)
}

@Keep
@IgnoreExtraProperties
data class ChatBlock(
    @DocumentId val id: String = "",
    val blockerUid: String = "",
    val blockedUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderType: String = SenderType.USER.name,
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedSenderType(): SenderType = SenderType.fromRaw(senderType)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
