package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AiTone
import com.example.model.BadgeType
import com.example.model.ChatBlock
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.DirectoryProfile
import com.example.model.SenderType
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Avval Google hisobingiz bilan kiring.")

    private fun sanitizeUsername(raw: String, fallbackSuffix: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .take(18)
        val base = if (cleaned.length >= 3) cleaned else "uzb_${fallbackSuffix.take(6).lowercase()}"
        return base.take(24)
    }

    suspend fun ensureUserBootstrapped(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        var currentOp = OperationType.GET
        var currentPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val dirRef = db.collection("directory").document(uid)
            val existingUser = userRef.get().await()

            val displayName = (firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "UZBgram User").take(50)
            val emailPrefix = firebaseUser.email?.substringBefore("@").orEmpty()
            val username = sanitizeUsername(emailPrefix.ifBlank { displayName }, uid)

            if (!existingUser.exists()) {
                currentOp = OperationType.CREATE
                currentPath = "users/$uid"
                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to "UZBgram bilan tezkor va xavfsiz muloqot",
                    "badgeType" to BadgeType.CHECK.name,
                    "ghostModeEnabled" to false,
                    "aiAutoReplyEnabled" to false,
                    "awayModeEnabled" to false,
                    "aiTone" to AiTone.FRIENDLY.name,
                    "aiPersonaPrompt" to "",
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()
            }

            currentOp = OperationType.GET
            currentPath = "directory/$uid"
            val existingDir = dirRef.get().await()
            if (!existingDir.exists()) {
                currentOp = OperationType.CREATE
                currentPath = "directory/$uid"
                val dirPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to "UZBgram bilan tezkor va xavfsiz muloqot",
                    "badgeType" to BadgeType.CHECK.name,
                    "awayModeEnabled" to false,
                    "aiAutoReplyEnabled" to false,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                dirRef.set(dirPayload).await()
            }

            // Ensure personal UZBgram AI Assistant chat exists
            val aiChatId = "ai_$uid"
            val aiChatRef = db.collection("chats").document(aiChatId)
            currentOp = OperationType.GET
            currentPath = "chats/$aiChatId"
            if (!aiChatRef.get().await().exists()) {
                currentOp = OperationType.CREATE
                currentPath = "chats/$aiChatId"
                val welcomeAi = "Assalomu alaykum, $displayName! Men UZBgram AI yordamchisiman. Menga istalgan savolingizni yozishingiz mumkin."
                aiChatRef.set(
                    mapOf(
                        "memberUids" to listOf(uid),
                        "chatType" to ChatType.AI_ASSISTANT.name,
                        "title" to "UZBgram AI",
                        "peerUid" to "",
                        "lastMessageText" to welcomeAi,
                        "lastMessageSenderId" to "ai_assistant",
                        "lastMessageIsAi" to true,
                        "lastMessageReadByUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                currentOp = OperationType.CREATE
                currentPath = "chats/$aiChatId/messages"
                aiChatRef.collection("messages").document().set(
                    mapOf(
                        "chatId" to aiChatId,
                        "senderId" to "ai_assistant",
                        "senderType" to SenderType.AI_ASSISTANT.name,
                        "memberUids" to listOf(uid),
                        "text" to welcomeAi,
                        "readByUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure interactive Demo Friend chat exists for instant testing of Ghost Mode & AI Auto-Reply
            val demoChatId = "demo_$uid"
            val demoChatRef = db.collection("chats").document(demoChatId)
            currentOp = OperationType.GET
            currentPath = "chats/$demoChatId"
            if (!demoChatRef.get().await().exists()) {
                currentOp = OperationType.CREATE
                currentPath = "chats/$demoChatId"
                val welcomeDemo = "Salom! Men Sardorman. Arvoh rejimi va AI Avto-javobni shu yerda darhol sinab ko'rishingiz mumkin."
                demoChatRef.set(
                    mapOf(
                        "memberUids" to listOf(uid),
                        "chatType" to ChatType.DEMO_FRIEND.name,
                        "title" to "Sardor (Demo Suhbat)",
                        "peerUid" to "",
                        "lastMessageText" to welcomeDemo,
                        "lastMessageSenderId" to "demo_friend",
                        "lastMessageIsAi" to false,
                        "lastMessageReadByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                currentOp = OperationType.CREATE
                currentPath = "chats/$demoChatId/messages"
                demoChatRef.collection("messages").document().set(
                    mapOf(
                        "chatId" to demoChatId,
                        "senderId" to "demo_friend",
                        "senderType" to SenderType.DEMO_PEER.name,
                        "memberUids" to listOf(uid),
                        "text" to welcomeDemo,
                        "readByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Faqat o'z profilingizni kuzatishingiz mumkin" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeDirectory(): Flow<List<DirectoryProfile>> = flow {
        val uid = requireUserId()
        val path = "directory"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DirectoryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        val path = "chats"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMessages(chatId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeChatBlocks(chatId: String, userId: String): Flow<List<ChatBlock>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/blocks"
        emitAll(
            db.collection("chats").document(chatId).collection("blocks")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun updateProfileSettings(
        displayName: String,
        username: String,
        bio: String,
        badgeType: BadgeType,
        ghostModeEnabled: Boolean,
        aiAutoReplyEnabled: Boolean,
        awayModeEnabled: Boolean,
        aiTone: AiTone,
        aiPersonaPrompt: String,
        discoverable: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanName = displayName.trim().take(50)
            require(cleanName.isNotEmpty()) { "Ism bo'sh bo'lmasligi kerak" }
            val cleanUsername = sanitizeUsername(username, activeUid)
            require(cleanUsername.length >= 3) { "Username kamida 3 ta belgidan iborat bo'lsin" }
            val cleanBio = bio.trim().take(160)
            val cleanPrompt = aiPersonaPrompt.trim().take(240)

            db.collection("users").document(activeUid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "badgeType" to badgeType.name,
                    "ghostModeEnabled" to ghostModeEnabled,
                    "aiAutoReplyEnabled" to aiAutoReplyEnabled,
                    "awayModeEnabled" to awayModeEnabled,
                    "aiTone" to aiTone.name,
                    "aiPersonaPrompt" to cleanPrompt,
                    "discoverable" to discoverable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("directory").document(activeUid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "badgeType" to badgeType.name,
                    "awayModeEnabled" to awayModeEnabled,
                    "aiAutoReplyEnabled" to aiAutoReplyEnabled,
                    "discoverable" to discoverable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun openOrCreateDirectChat(myUid: String, peer: DirectoryProfile): Result<String> {
        val sortedMembers = listOf(myUid, peer.userId).sorted()
        val chatId = "direct_${sortedMembers[0]}_${sortedMembers[1]}"
        val path = "chats/$chatId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == myUid) { "Foydalanuvchi sessiyasi mos kelmadi" }
            require(peer.userId.isNotBlank() && peer.userId != myUid) { "Noto'g'ri suhbatdosh" }

            val chatRef = db.collection("chats").document(chatId)
            val existing = chatRef.get().await()
            if (!existing.exists()) {
                chatRef.set(
                    mapOf(
                        "memberUids" to sortedMembers,
                        "chatType" to ChatType.DIRECT.name,
                        "title" to peer.displayName.take(60),
                        "peerUid" to peer.userId,
                        "lastMessageText" to "",
                        "lastMessageSenderId" to "",
                        "lastMessageIsAi" to false,
                        "lastMessageReadByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderType: SenderType,
        memberUids: List<String>,
        text: String
    ): Result<Unit> {
        val path = "chats/$chatId/messages"
        return try {
            requireUserId()
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotEmpty()) { "Xabar matni bo'sh bo'lmasligi kerak" }
            require(chatId.isNotBlank()) { "Chat ID bo'sh" }

            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            val readBy = if (senderType == SenderType.USER || senderType == SenderType.AI_AUTO) {
                listOf(senderId)
            } else {
                emptyList()
            }

            msgRef.set(
                mapOf(
                    "chatId" to chatId,
                    "senderId" to senderId,
                    "senderType" to senderType.name,
                    "memberUids" to memberUids,
                    "text" to cleanText,
                    "readByUids" to readBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            chatRef.update(
                mapOf(
                    "lastMessageText" to cleanText.take(300),
                    "lastMessageSenderId" to senderId,
                    "lastMessageIsAi" to (senderType == SenderType.AI_AUTO || senderType == SenderType.AI_ASSISTANT),
                    "lastMessageReadByUids" to readBy,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessagesAsRead(
        chat: ChatThread,
        readerUid: String,
        unreadMessages: List<ChatMessage>
    ): Result<Unit> {
        if (unreadMessages.isEmpty()) return Result.success(Unit)
        val path = "chats/${chat.id}/messages"
        return try {
            val activeUid = requireUserId()
            check(activeUid == readerUid) { "Sessiya mos kelmadi" }

            val batch = db.batch()
            unreadMessages.forEach { msg ->
                if (msg.id.isNotBlank() && readerUid !in msg.readByUids) {
                    val updatedReaders = (msg.readByUids + readerUid).distinct().take(2)
                    val msgRef = db.collection("chats").document(chat.id)
                        .collection("messages").document(msg.id)
                    batch.update(
                        msgRef,
                        mapOf(
                            "readByUids" to updatedReaders,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            if (readerUid !in chat.lastMessageReadByUids) {
                val updatedLastReaders = (chat.lastMessageReadByUids + readerUid).distinct().take(2)
                batch.update(
                    db.collection("chats").document(chat.id),
                    mapOf(
                        "lastMessageReadByUids" to updatedLastReaders,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUserInChat(
        chatId: String,
        myUid: String,
        blockedUid: String,
        memberUids: List<String>
    ): Result<Unit> {
        val path = "chats/$chatId/blocks/$myUid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == myUid) { "Sessiya mos kelmadi" }
            db.collection("chats").document(chatId)
                .collection("blocks").document(myUid)
                .set(
                    mapOf(
                        "blockerUid" to myUid,
                        "blockedUid" to blockedUid,
                        "memberUids" to memberUids,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUserInChat(chatId: String, myUid: String): Result<Unit> {
        val path = "chats/$chatId/blocks/$myUid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == myUid) { "Sessiya mos kelmadi" }
            db.collection("chats").document(chatId)
                .collection("blocks").document(myUid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
