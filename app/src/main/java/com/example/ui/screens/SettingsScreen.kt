package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.signOut
import com.example.model.AiTone
import com.example.model.BadgeType
import com.example.model.ChatType
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.FreeBadgePicker
import com.example.ui.components.ProfileBadgeIcon
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GhostViolet
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface

@Composable
fun SettingsScreen(
    profileUiState: UiState<UserProfile?>,
    showDrawerButton: Boolean,
    onOpenDrawer: () -> Unit,
    onSaveProfile: (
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
        onSaved: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    when (profileUiState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profileUiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is UiState.Success -> {
            val profile = profileUiState.data
            if (profile == null) {
                Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return
            }

            var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
            var username by remember(profile.userId) { mutableStateOf(profile.username) }
            var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
            var selectedBadge by remember(profile.userId) { mutableStateOf(profile.resolvedBadge()) }
            var ghostMode by remember(profile.userId) { mutableStateOf(profile.ghostModeEnabled) }
            var aiAutoReply by remember(profile.userId) { mutableStateOf(profile.aiAutoReplyEnabled) }
            var awayMode by remember(profile.userId) { mutableStateOf(profile.awayModeEnabled) }
            var aiTone by remember(profile.userId) { mutableStateOf(profile.resolvedTone()) }
            var aiPrompt by remember(profile.userId) { mutableStateOf(profile.aiPersonaPrompt) }
            var discoverable by remember(profile.userId) { mutableStateOf(profile.discoverable) }
            var savedNotice by remember { mutableStateOf(false) }

            LaunchedEffect(profile) {
                ghostMode = profile.ghostModeEnabled
                aiAutoReply = profile.aiAutoReplyEnabled
                awayMode = profile.awayModeEnabled
            }

            Column(modifier = modifier.fillMaxSize()) {
                Surface(color = NeonSurface, tonalElevation = 2.dp) {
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
                                    modifier = Modifier.testTag("settings_drawer_button")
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
                            Text(
                                text = stringResource(R.string.nav_settings),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider(color = NeonOutline.copy(alpha = 0.35f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Live Profile Preview Card
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NeonOutline.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                name = displayName.ifBlank { profile.displayName },
                                chatType = ChatType.DIRECT,
                                isAway = awayMode,
                                size = 60.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName.ifBlank { profile.displayName },
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    if (selectedBadge != BadgeType.NONE) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ProfileBadgeIcon(badgeType = selectedBadge, size = 20.dp)
                                    }
                                }
                                Text(
                                    text = "@${username.ifBlank { profile.username }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (awayMode) "Holat: Ilovada emas (Band)" else "Holat: Onlayn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Free Profile Badge ("Galichka") Picker — zero subscriptions!
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.badge_section_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.badge_section_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FreeBadgePicker(
                                selected = selectedBadge,
                                onSelect = { selectedBadge = it }
                            )
                        }
                    }

                    // Ghost Mode & AI Automation Section
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Maxfiylik va AI Avtomatlashtirish",
                                style = MaterialTheme.typography.titleMedium
                            )

                            SettingSwitchRow(
                                icon = Icons.Rounded.VisibilityOff,
                                iconTint = GhostViolet,
                                title = stringResource(R.string.ghost_mode_title),
                                subtitle = stringResource(R.string.ghost_mode_desc),
                                checked = ghostMode,
                                onCheckedChange = { ghostMode = it },
                                testTag = "settings_ghost_switch"
                            )

                            SettingSwitchRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = CyanAccent,
                                title = stringResource(R.string.ai_auto_title),
                                subtitle = stringResource(R.string.ai_auto_desc),
                                checked = aiAutoReply,
                                onCheckedChange = { aiAutoReply = it },
                                testTag = "settings_ai_auto_switch"
                            )

                            SettingSwitchRow(
                                icon = Icons.Rounded.DarkMode,
                                iconTint = MaterialTheme.colorScheme.tertiary,
                                title = stringResource(R.string.away_mode_title),
                                subtitle = stringResource(R.string.away_mode_desc),
                                checked = awayMode,
                                onCheckedChange = { awayMode = it },
                                testTag = "settings_away_switch"
                            )

                            if (aiAutoReply) {
                                Text(
                                    text = "AI javob ohangi",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AiTone.entries.forEach { tone ->
                                        FilterChip(
                                            selected = tone == aiTone,
                                            onClick = { aiTone = tone },
                                            label = { Text(tone.labelUz) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = aiPrompt,
                                    onValueChange = { if (it.length <= 240) aiPrompt = it },
                                    label = { Text("AI uchun qo'shimcha ko'rsatma (ixtiyoriy)") },
                                    placeholder = { Text("Masalan: Hozir darsdaman, kechqurun javob beraman deb yoz") },
                                    minLines = 2,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Profile Info Section
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Profil ma'lumotlari",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { if (it.length <= 50) displayName = it },
                                label = { Text("Ism") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_name_input")
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { if (it.length <= 24) username = it },
                                label = { Text("Username (@siz)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_username_input")
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { if (it.length <= 160) bio = it },
                                label = { Text("Bio") },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_bio_input")
                            )
                            SettingSwitchRow(
                                icon = Icons.Rounded.Public,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = "Qidiruvda ko'rinish",
                                subtitle = "Boshqa foydalanuvchilar sizni topib yozishi mumkin",
                                checked = discoverable,
                                onCheckedChange = { discoverable = it },
                                testTag = "settings_discoverable_switch"
                            )
                        }
                    }

                    if (savedNotice) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sozlamalar saqlandi!",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    Button(
                        onClick = {
                            savedNotice = false
                            onSaveProfile(
                                displayName,
                                username,
                                bio,
                                selectedBadge,
                                ghostMode,
                                aiAutoReply,
                                awayMode,
                                aiTone,
                                aiPrompt,
                                discoverable
                            ) {
                                savedNotice = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text(
                            text = stringResource(R.string.save_profile),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.sign_out))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
