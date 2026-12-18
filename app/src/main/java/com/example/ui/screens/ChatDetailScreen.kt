package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BadgeType
import com.example.model.ChatBlock
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.DirectoryProfile
import com.example.model.SenderType
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.ProfileBadgeIcon
import com.example.ui.components.UserAvatar
import com.example.ui.theme.GhostViolet
import com.example.ui.theme.GhostVioletContainer
import com.example.ui.theme.NeonBg
import com.example.ui.theme.NeonCobalt
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface
import com.example.ui.theme.NeonSurfaceElevated
import com.example.ui.theme.NeonViolet
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ChatDetailScreen(
    myUid: String,
    chat: ChatThread?,
    myProfile: UserProfile?,
    peerProfile: DirectoryProfile?,
    messagesUiState: UiState<List<ChatMessage>>,
    blocks: List<ChatBlock>,
    streamingAiText: String?,
    isAiBusy: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSimulateIncoming: () -> Unit,
    onBlockPeer: () -> Unit,
    onUnblockPeer: () -> Unit,
    onToggleGhostMode: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    if (chat == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        return
    }

    val chatType = chat.resolvedChatType()
    val blockedByMe = blocks.any { it.blockerUid == myUid }
    val blockedByPeer = blocks.any { it.blockerUid != myUid }
    val isBlocked = blockedByMe || blockedByPeer

    val peerTitle = when (chatType) {
        ChatType.DIRECT -> if (blockedByPeer) "Foydalanuvchi" else (peerProfile?.displayName ?: chat.title.ifBlank { "Suhbatdosh" })
        ChatType.AI_ASSISTANT, ChatType.DEMO_FRIEND -> chat.title
    }
    val peerBadge = when (chatType) {
        ChatType.DIRECT -> if (blockedByPeer) BadgeType.NONE else (peerProfile?.resolvedBadge() ?: BadgeType.NONE)
        ChatType.AI_ASSISTANT -> BadgeType.SPARKLE
        ChatType.DEMO_FRIEND -> BadgeType.CHECK
    }
    val peerSubtitle = when {
        blockedByMe -> "Siz bloklagansiz"
        blockedByPeer -> "Siz bloklangansiz"
        isAiBusy -> "AI javob tayyorlamoqda..."
        chatType == ChatType.AI_ASSISTANT -> "Gemini AI yordamchisi"
        chatType == ChatType.DEMO_FRIEND -> "Arvoh va AI Avto-javob sinovi"
        peerProfile?.awayModeEnabled == true && peerProfile.aiAutoReplyEnabled -> "Oflayn • AI Avto-javob yoqilgan"
        peerProfile?.awayModeEnabled == true -> "Yaqinda onlayn edi"
        else -> if (peerProfile != null) "@${peerProfile.username} • onlayn" else "onlayn"
    }

    var inputText by remember(chat.id) { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val messages = (messagesUiState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, streamingAiText) {
        val targetIndex = messages.size + if (streamingAiText != null) 1 else 0
        if (targetIndex > 0) {
            listState.animateScrollToItem(targetIndex - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeonBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCobalt.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.25f),
                        radius = size.width * 0.7f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.75f),
                        radius = size.width * 0.65f
                    )
                )
            }
            .imePadding()
    ) {
        // Neon Telegram Top Bar
        Surface(
            color = NeonSurface,
            tonalElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White
                    )
                }

                UserAvatar(
                    name = peerTitle,
                    chatType = chatType,
                    isAway = peerProfile?.awayModeEnabled == true,
                    size = 40.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = peerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (peerBadge != BadgeType.NONE) {
                            Spacer(modifier = Modifier.width(4.dp))
                            ProfileBadgeIcon(badgeType = peerBadge, size = 16.dp)
                        }
                    }
                    Text(
                        text = peerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAiBusy) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("chat_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Chat menyusi",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        val ghostOn = myProfile?.ghostModeEnabled == true
                        DropdownMenuItem(
                            text = {
                                Text(if (ghostOn) "Arvoh rejimini o'chirish" else "Arvoh rejimini yoqish")
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleGhostMode(!ghostOn)
                            }
                        )
                        if (chatType != ChatType.AI_ASSISTANT) {
                            if (blockedByMe) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.unblock_user)) },
                                    leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onUnblockPeer()
                                    }
                                )
                            } else if (!blockedByPeer) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.block_user)) },
                                    leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onBlockPeer()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = myProfile?.ghostModeEnabled == true) {
            InfoBannerCard(
                text = stringResource(R.string.ghost_mode_active_banner),
                icon = Icons.Rounded.VisibilityOff,
                containerColor = GhostVioletContainer,
                contentColor = GhostViolet,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        if (chatType == ChatType.DEMO_FRIEND && !isBlocked) {
            Surface(
                color = NeonSurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (myProfile?.aiAutoReplyEnabled == true && myProfile.awayModeEnabled) {
                            "AI Avto-javob faol: kiruvchi xabarga AI javob beradi"
                        } else {
                            "Kiruvchi xabar olib, Arvoh yoki AI rejimini sinang"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onSimulateIncoming,
                        enabled = !isAiBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("simulate_incoming_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkChatUnread,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yangi xabar", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (messagesUiState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = messagesUiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            MessageBubble(
                                message = msg,
                                isMine = msg.senderId == myUid,
                                peerUid = chat.peerUid,
                                chatType = chatType
                            )
                        }
                        if (streamingAiText != null) {
                            item(key = "streaming_ai_preview") {
                                MessageBubble(
                                    message = ChatMessage(
                                        id = "streaming_ai_preview",
                                        senderId = "ai_assistant",
                                        senderType = SenderType.AI_ASSISTANT.name,
                                        text = streamingAiText
                                    ),
                                    isMine = false,
                                    peerUid = "",
                                    chatType = chatType,
                                    isStreaming = true
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isBlocked) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (blockedByMe) {
                            stringResource(R.string.blocked_by_you)
                        } else {
                            stringResource(R.string.blocked_by_peer)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (blockedByMe) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onUnblockPeer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCobalt,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("unblock_user_button")
                        ) {
                            Text(stringResource(R.string.unblock_user))
                        }
                    }
                }
            }
        } else {
            Surface(
                color = NeonSurface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text(stringResource(R.string.message_input_hint)) },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan.copy(alpha = 0.7f),
                            unfocusedBorderColor = NeonOutline.copy(alpha = 0.5f),
                            focusedContainerColor = NeonSurfaceElevated,
                            unfocusedContainerColor = NeonSurfaceElevated
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    val canSend = inputText.isNotBlank()
                    IconButton(
                        onClick = {
                            val toSend = inputText
                            inputText = ""
                            onSendMessage(toSend)
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                brush = if (canSend) {
                                    Brush.linearGradient(listOf(NeonCobalt, NeonCyan))
                                } else {
                                    Brush.linearGradient(listOf(NeonSurfaceElevated, NeonSurfaceElevated))
                                }
                            )
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.send_message),
                            tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    peerUid: String,
    chatType: ChatType,
    isStreaming: Boolean = false
) {
    val senderType = message.resolvedSenderType()
    val isAiAuto = senderType == SenderType.AI_AUTO
    val isAiAssistant = senderType == SenderType.AI_ASSISTANT
    val isPeerRead = when (chatType) {
        ChatType.DIRECT -> peerUid.isNotBlank() && peerUid in message.readByUids
        ChatType.AI_ASSISTANT -> true
        ChatType.DEMO_FRIEND -> true
    }
    val isUnreadIncoming = !isMine && message.readByUids.isEmpty()

    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )

    val backgroundBrush = when {
        isMine && isAiAuto -> Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0D9488)))
        isMine -> Brush.linearGradient(listOf(NeonCobalt, Color(0xFF5B21B6)))
        else -> Brush.linearGradient(listOf(NeonSurfaceElevated, NeonSurfaceElevated))
    }

    val borderColor = when {
        isMine && isAiAuto -> NeonEmerald.copy(alpha = 0.55f)
        isMine -> NeonCyan.copy(alpha = 0.45f)
        else -> NeonOutline.copy(alpha = 0.6f)
    }

    val metaColor = Color.White.copy(alpha = 0.72f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(backgroundBrush)
                .border(1.dp, borderColor, bubbleShape)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (isAiAuto || isAiAssistant) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (isAiAuto) NeonEmerald else NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAiAuto) stringResource(R.string.ai_auto_badge) else "UZBgram AI",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAiAuto) NeonEmerald else NeonCyan
                        )
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isUnreadIncoming) {
                        Text(
                            text = "O'qilgani yashirin • ",
                            style = MaterialTheme.typography.labelSmall,
                            color = GhostViolet
                        )
                    }
                    Text(
                        text = if (isStreaming) "yozmoqda..." else formatMessageTime(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                    if (isMine) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isPeerRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                            contentDescription = if (isPeerRead) "O'qildi" else "Yuborildi",
                            tint = if (isPeerRead) NeonCyan else metaColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMessageTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "..."
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(timestamp.toDate())
}
