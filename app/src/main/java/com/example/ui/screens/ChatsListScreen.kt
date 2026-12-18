package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BadgeType
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.DirectoryProfile
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AwayAiStatusChip
import com.example.ui.components.GhostStatusChip
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.ProfileBadgeIcon
import com.example.ui.components.UserAvatar
import com.example.ui.theme.GhostViolet
import com.example.ui.theme.GhostVioletContainer
import com.example.ui.theme.NeonCobalt
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface
import com.example.ui.theme.NeonSurfaceElevated
import com.example.ui.theme.NeonViolet
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val FOLDER_TABS = listOf("Barchasi", "Shaxsiy", "AI & Demo", "O'qilmagan")

@Composable
fun ChatsListScreen(
    myUid: String,
    profileUiState: UiState<UserProfile?>,
    chatsUiState: UiState<List<ChatThread>>,
    directoryUiState: UiState<List<DirectoryProfile>>,
    aiBusyChatIds: Set<String>,
    showDrawerButton: Boolean,
    onOpenDrawer: () -> Unit,
    onToggleGhostMode: (Boolean) -> Unit,
    onToggleAwayAi: (Boolean, Boolean) -> Unit,
    onChatClick: (String) -> Unit,
    onUserSelected: (DirectoryProfile) -> Unit,
    onNewChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileUiState as? UiState.Success)?.data
    val directory = (directoryUiState as? UiState.Success)?.data.orEmpty()
    var searchExpanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Telegram-style Neon Top Bar
            Surface(
                color = NeonSurface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showDrawerButton) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("drawer_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Menyu",
                                    tint = Color.White
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            if (profile != null && profile.resolvedBadge() != BadgeType.NONE) {
                                Spacer(modifier = Modifier.width(6.dp))
                                ProfileBadgeIcon(
                                    badgeType = profile.resolvedBadge(),
                                    size = 18.dp
                                )
                            }
                        }

                        if (profile != null) {
                            IconButton(
                                onClick = { onToggleGhostMode(!profile.ghostModeEnabled) },
                                modifier = Modifier.testTag("topbar_ghost_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = stringResource(R.string.ghost_mode_title),
                                    tint = if (profile.ghostModeEnabled) GhostViolet else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) query = ""
                            },
                            modifier = Modifier.testTag("topbar_search_button")
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Qidirish",
                                tint = if (searchExpanded) NeonCyan else Color.White
                            )
                        }
                    }

                    AnimatedVisibility(visible = searchExpanded) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("@nick yoki chat bo'yicha qidirish...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Tozalash")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = NeonOutline,
                                focusedContainerColor = NeonSurfaceElevated,
                                unfocusedContainerColor = NeonSurfaceElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("search_chats_input")
                        )
                    }

                    if (profile != null && !searchExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GhostStatusChip(
                                enabled = profile.ghostModeEnabled,
                                onClick = { onToggleGhostMode(!profile.ghostModeEnabled) },
                                modifier = Modifier.testTag("quick_ghost_toggle")
                            )
                            AwayAiStatusChip(
                                aiEnabled = profile.aiAutoReplyEnabled,
                                awayEnabled = profile.awayModeEnabled,
                                onClick = {
                                    val nextActive = !(profile.aiAutoReplyEnabled && profile.awayModeEnabled)
                                    onToggleAwayAi(nextActive, nextActive)
                                },
                                modifier = Modifier.testTag("quick_ai_away_toggle")
                            )
                        }
                    }

                    // Telegram-style Folder Tabs
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = NeonSurface,
                        contentColor = NeonCyan,
                        indicator = { tabPositions ->
                            if (selectedTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    height = 3.dp,
                                    color = NeonCyan
                                )
                            }
                        },
                        divider = {
                            HorizontalDivider(color = NeonOutline.copy(alpha = 0.35f))
                        }
                    ) {
                        FOLDER_TABS.forEachIndexed { idx, label ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selectedTab == idx) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = profile?.ghostModeEnabled == true) {
                InfoBannerCard(
                    text = stringResource(R.string.ghost_mode_active_banner),
                    icon = Icons.Rounded.VisibilityOff,
                    containerColor = GhostVioletContainer,
                    contentColor = GhostViolet,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            when (chatsUiState) {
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
                            text = chatsUiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val cleanQ = query.trim().lowercase().removePrefix("@")
                    val filteredChats = remember(chatsUiState.data, directory, cleanQ, selectedTab, myUid) {
                        chatsUiState.data
                            .filter { chat ->
                                when (selectedTab) {
                                    1 -> chat.resolvedChatType() == ChatType.DIRECT
                                    2 -> chat.resolvedChatType() != ChatType.DIRECT
                                    3 -> chat.lastMessageSenderId.isNotBlank() &&
                                        chat.lastMessageSenderId != myUid &&
                                        myUid !in chat.lastMessageReadByUids
                                    else -> true
                                }
                            }
                            .filter { chat ->
                                if (cleanQ.isEmpty()) return@filter true
                                val peer = directory.firstOrNull { it.userId == chat.peerUid }
                                val title = peer?.displayName ?: chat.title
                                val username = peer?.username.orEmpty()
                                title.lowercase().contains(cleanQ) ||
                                    username.lowercase().contains(cleanQ) ||
                                    chat.lastMessageText.lowercase().contains(cleanQ)
                            }
                    }

                    // Global @nickname matches inside UZBgram
                    val matchingUsers = remember(directory, cleanQ, myUid) {
                        if (cleanQ.isEmpty()) emptyList()
                        else directory
                            .filter { it.userId != myUid }
                            .filter {
                                it.username.lowercase().contains(cleanQ) ||
                                    it.displayName.lowercase().contains(cleanQ)
                            }
                    }

                    if (filteredChats.isEmpty() && matchingUsers.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ai_assistant),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, NeonCyan.copy(alpha = 0.6f), CircleShape)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.empty_chats_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.empty_chats_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp, top = 4.dp)
                        ) {
                            if (matchingUsers.isNotEmpty()) {
                                item(key = "global_nick_header") {
                                    Text(
                                        text = "UZBgram @nick bo'yicha topilganlar",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                                items(matchingUsers, key = { "nick_${it.userId}" }) { user ->
                                    GlobalNickMatchRow(
                                        user = user,
                                        onClick = { onUserSelected(user) }
                                    )
                                }
                                if (filteredChats.isNotEmpty()) {
                                    item(key = "chats_divider") {
                                        HorizontalDivider(
                                            color = NeonOutline.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            items(filteredChats, key = { it.id }) { chat ->
                                val peer = directory.firstOrNull { it.userId == chat.peerUid }
                                ChatThreadRow(
                                    myUid = myUid,
                                    chat = chat,
                                    peer = peer,
                                    isAiTyping = chat.id in aiBusyChatIds,
                                    onClick = { onChatClick(chat.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onNewChatClick,
            containerColor = NeonCobalt,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(NeonCyan, NeonViolet)),
                    shape = CircleShape
                )
                .testTag("new_chat_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Yangi chat"
            )
        }
    }
}

@Composable
private fun GlobalNickMatchRow(
    user: DirectoryProfile,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            name = user.displayName,
            chatType = ChatType.DIRECT,
            isAway = user.awayModeEnabled,
            size = 44.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                if (user.resolvedBadge() != BadgeType.NONE) {
                    Spacer(modifier = Modifier.width(4.dp))
                    ProfileBadgeIcon(badgeType = user.resolvedBadge(), size = 15.dp)
                }
            }
            Text(
                text = "@${user.username}",
                style = MaterialTheme.typography.bodySmall,
                color = NeonCyan
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChatBubbleOutline,
            contentDescription = "Yozish",
            tint = NeonCyan,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ChatThreadRow(
    myUid: String,
    chat: ChatThread,
    peer: DirectoryProfile?,
    isAiTyping: Boolean,
    onClick: () -> Unit
) {
    val chatType = chat.resolvedChatType()
    val displayTitle = when (chatType) {
        ChatType.DIRECT -> peer?.displayName ?: chat.title.ifBlank { "Suhbatdosh" }
        ChatType.AI_ASSISTANT, ChatType.DEMO_FRIEND -> chat.title
    }
    val badge = when (chatType) {
        ChatType.DIRECT -> peer?.resolvedBadge() ?: BadgeType.NONE
        ChatType.AI_ASSISTANT -> BadgeType.SPARKLE
        ChatType.DEMO_FRIEND -> BadgeType.CHECK
    }
    val isAway = peer?.awayModeEnabled == true
    val isOutgoing = chat.lastMessageSenderId == myUid
    val isUnreadIncoming = chat.lastMessageSenderId.isNotBlank() &&
        !isOutgoing &&
        myUid !in chat.lastMessageReadByUids
    val peerHasRead = if (chatType == ChatType.DIRECT) {
        chat.peerUid.isNotBlank() && chat.peerUid in chat.lastMessageReadByUids
    } else {
        true
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("chat_item_${chat.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = displayTitle,
                chatType = chatType,
                isAway = isAway,
                size = 54.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (badge != BadgeType.NONE) {
                            Spacer(modifier = Modifier.width(5.dp))
                            ProfileBadgeIcon(badgeType = badge, size = 16.dp)
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOutgoing && chat.lastMessageText.isNotBlank()) {
                            Icon(
                                imageVector = if (peerHasRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                contentDescription = if (peerHasRead) "O'qildi" else "Yuborildi",
                                tint = if (peerHasRead) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = formatChatTime(chat.updatedAt ?: chat.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnreadIncoming) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (chat.lastMessageIsAi) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = when {
                                isAiTyping -> "AI javob yozmoqda..."
                                chat.lastMessageText.isNotBlank() -> chat.lastMessageText
                                else -> "Suhbatni boshlang..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isAiTyping) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isUnreadIncoming) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(NeonCobalt, NeonCyan)))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "1+",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            color = NeonOutline.copy(alpha = 0.2f),
            modifier = Modifier.padding(start = 82.dp, end = 16.dp)
        )
    }
}

private fun formatChatTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}
