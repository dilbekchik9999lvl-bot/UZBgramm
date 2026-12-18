package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BadgeType
import com.example.model.ChatType
import com.example.model.DirectoryProfile
import com.example.model.UiState
import com.example.ui.components.ProfileBadgeIcon
import com.example.ui.components.UserAvatar
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface
import com.example.ui.theme.NeonSurfaceElevated

@Composable
fun DiscoverScreen(
    myUid: String,
    directoryUiState: UiState<List<DirectoryProfile>>,
    showDrawerButton: Boolean,
    onOpenDrawer: () -> Unit,
    onUserSelected: (DirectoryProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = NeonSurface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showDrawerButton) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Menyu",
                                tint = Color.White
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "@Nick orqali qidirish",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "UZBgram foydalanuvchilarini nicki bo'yicha toping",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("@username yoki ismni kiriting...") },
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
                        .testTag("search_users_input")
                )
            }
        }

        when (directoryUiState) {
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
                        text = directoryUiState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            is UiState.Success -> {
                val peers = remember(directoryUiState.data, myUid, query) {
                    val q = query.trim().lowercase().removePrefix("@")
                    directoryUiState.data
                        .filter { it.userId != myUid }
                        .filter {
                            q.isEmpty() ||
                                it.displayName.lowercase().contains(q) ||
                                it.username.lowercase().contains(q)
                        }
                }

                if (peers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonSearch,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Foydalanuvchi topilmadi",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Boshqa UZBgram foydalanuvchilari kirgach, ularning @nicki shu yerda chiqadi. Qidiruv UZBgram ichidagi hisoblarni topadi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(peers, key = { it.userId }) { peer ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = NeonSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, NeonOutline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                    .clickable { onUserSelected(peer) }
                                    .testTag("user_card_${peer.userId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        name = peer.displayName,
                                        chatType = ChatType.DIRECT,
                                        isAway = peer.awayModeEnabled,
                                        size = 48.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = peer.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (peer.resolvedBadge() != BadgeType.NONE) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                ProfileBadgeIcon(badgeType = peer.resolvedBadge(), size = 16.dp)
                                            }
                                        }
                                        Text(
                                            text = "@${peer.username}" + if (peer.awayModeEnabled && peer.aiAutoReplyEnabled) " • AI Avto faol" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NeonCyan
                                        )
                                        if (peer.bio.isNotBlank()) {
                                            Text(
                                                text = peer.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (peer.awayModeEnabled && peer.aiAutoReplyEnabled) Icons.Rounded.AutoAwesome else Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Chat boshlash",
                                        tint = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
