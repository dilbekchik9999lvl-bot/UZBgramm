package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BadgeType
import com.example.model.ChatType
import com.example.model.UserProfile
import com.example.ui.theme.BadgeBlue
import com.example.ui.theme.BadgeBolt
import com.example.ui.theme.BadgeEmerald
import com.example.ui.theme.BadgeGold
import com.example.ui.theme.BadgeSparkle
import com.example.ui.theme.GhostViolet
import com.example.ui.theme.GhostVioletContainer
import com.example.ui.theme.NeonCobalt
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface
import com.example.ui.theme.NeonSurfaceElevated
import com.example.ui.theme.NeonViolet

fun badgeVisual(badgeType: BadgeType): Pair<ImageVector?, Color> = when (badgeType) {
    BadgeType.NONE -> null to Color.Transparent
    BadgeType.CHECK -> Icons.Rounded.Verified to BadgeBlue
    BadgeType.STAR -> Icons.Rounded.Star to BadgeGold
    BadgeType.SHIELD -> Icons.Rounded.Shield to BadgeEmerald
    BadgeType.BOLT -> Icons.Rounded.Bolt to BadgeBolt
    BadgeType.SPARKLE -> Icons.Rounded.AutoAwesome to BadgeSparkle
}

@Composable
fun ProfileBadgeIcon(
    badgeType: BadgeType,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    val (icon, tint) = badgeVisual(badgeType)
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = badgeType.labelUz,
            tint = tint,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun UserAvatar(
    name: String,
    chatType: ChatType = ChatType.DIRECT,
    isAway: Boolean = false,
    size: Dp = 48.dp
) {
    val gradient = when (chatType) {
        ChatType.AI_ASSISTANT -> Brush.linearGradient(listOf(NeonCobalt, NeonCyan))
        ChatType.DEMO_FRIEND -> Brush.linearGradient(listOf(NeonEmerald, NeonCyan))
        ChatType.DIRECT -> {
            val hash = name.hashCode()
            when (kotlin.math.abs(hash) % 4) {
                0 -> Brush.linearGradient(listOf(NeonCobalt, NeonCyan))
                1 -> Brush.linearGradient(listOf(NeonViolet, NeonCobalt))
                2 -> Brush.linearGradient(listOf(Color(0xFF059669), NeonEmerald))
                else -> Brush.linearGradient(listOf(Color(0xFF7C3AED), NeonCyan))
            }
        }
    }

    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(gradient)
                .border(1.dp, NeonCyan.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (chatType == ChatType.AI_ASSISTANT) {
                Icon(
                    imageVector = Icons.Rounded.SmartToy,
                    contentDescription = "AI Yordamchi",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                val initials = name.trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { "U" }
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (chatType != ChatType.AI_ASSISTANT) {
            val dotColor = if (isAway) BadgeGold else NeonEmerald
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(NeonSurface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun GhostStatusChip(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (enabled) GhostVioletContainer else NeonSurfaceElevated
    val fg = if (enabled) GhostViolet else MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (enabled) GhostViolet.copy(alpha = 0.65f) else NeonOutline.copy(alpha = 0.5f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, borderColor, RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (enabled) "Arvoh: Yoqilgan" else "Arvoh: O'chiq",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AwayAiStatusChip(
    aiEnabled: Boolean,
    awayEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = aiEnabled && awayEnabled
    val bg = if (active) MaterialTheme.colorScheme.tertiaryContainer else NeonSurfaceElevated
    val fg = if (active) NeonEmerald else MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (active) NeonEmerald.copy(alpha = 0.65f) else NeonOutline.copy(alpha = 0.5f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, borderColor, RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (active) "AI Avto: Faol" else "AI Avto: Kutishda",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeBadgePicker(
    selected: BadgeType,
    onSelect: (BadgeType) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BadgeType.entries.forEach { badge ->
            val isSelected = badge == selected
            val (icon, tint) = badgeVisual(badge)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else NeonSurfaceElevated,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.dp,
                        color = if (isSelected) NeonCyan else NeonOutline.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(role = Role.RadioButton) { onSelect(badge) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = badge.labelUz,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun InfoBannerCard(
    text: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, contentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun TelegramNeonDrawerContent(
    profile: UserProfile?,
    selectedRoute: String,
    onNavigateRoute: (String) -> Unit,
    onOpenAiChat: () -> Unit,
    onToggleGhostMode: (Boolean) -> Unit,
    onToggleAwayAi: (Boolean, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = NeonSurface,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
        ) {
            // Neon Telegram Drawer Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0A1A3A), Color(0xFF1A0F3B))
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Column {
                    UserAvatar(
                        name = profile?.displayName ?: "UZBgram",
                        chatType = ChatType.DIRECT,
                        isAway = profile?.awayModeEnabled == true,
                        size = 62.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile?.displayName ?: "Yuklanmoqda...",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (profile != null && profile.resolvedBadge() != BadgeType.NONE) {
                            Spacer(modifier = Modifier.width(6.dp))
                            ProfileBadgeIcon(badgeType = profile.resolvedBadge(), size = 18.dp)
                        }
                    }
                    if (profile != null) {
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val itemColors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = NeonCyan,
                selectedTextColor = NeonCyan,
                unselectedContainerColor = Color.Transparent,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurface
            )

            NavigationDrawerItem(
                label = { Text("Barcha chatlar") },
                icon = { Icon(Icons.Rounded.ChatBubble, contentDescription = null) },
                selected = selectedRoute == "chats",
                onClick = { onNavigateRoute("chats") },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("@Nick orqali qidirish") },
                icon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                selected = selectedRoute == "contacts",
                onClick = { onNavigateRoute("contacts") },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("UZBgram AI Yordamchi") },
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                selected = false,
                onClick = onOpenAiChat,
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Profil va Galichka sozlamalari") },
                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                selected = selectedRoute == "settings",
                onClick = { onNavigateRoute("settings") },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            HorizontalDivider(
                color = NeonOutline.copy(alpha = 0.4f),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            if (profile != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = GhostViolet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Arvoh rejimi",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = profile.ghostModeEnabled,
                        onCheckedChange = onToggleGhostMode
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = NeonEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "AI Avto-javob (Band)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    val active = profile.aiAutoReplyEnabled && profile.awayModeEnabled
                    Switch(
                        checked = active,
                        onCheckedChange = { onToggleAwayAi(it, it) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            HorizontalDivider(color = NeonOutline.copy(alpha = 0.4f))

            NavigationDrawerItem(
                label = { Text("Hisobdan chiqish") },
                icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                selected = false,
                onClick = onSignOut,
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
