package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BadgeType
import com.example.model.ChatType
import com.example.model.UserProfile
import com.example.ui.components.FreeBadgePicker
import com.example.ui.components.ProfileBadgeIcon
import com.example.ui.components.UserAvatar
import com.example.ui.theme.NeonBg
import com.example.ui.theme.NeonCobalt
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface
import com.example.ui.theme.NeonSurfaceElevated
import com.example.ui.theme.NeonViolet

@Composable
fun ProfileOnboardingScreen(
    profile: UserProfile,
    onCompleteSetup: (
        displayName: String,
        username: String,
        bio: String,
        badgeType: BadgeType
    ) -> Unit,
    onSkip: () -> Unit
) {
    var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var username by remember(profile.userId) { mutableStateOf(profile.username) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var badgeType by remember(profile.userId) { mutableStateOf(profile.resolvedBadge()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NeonBg, Color(0xFF0A1328), NeonBg)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profilingizni sozlang",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    TextButton(onClick = onSkip) {
                        Text("O'tkazib yuborish", color = NeonCyan)
                    }
                }
                Text(
                    text = "Telegram'dagi kabi ism, @nick va bepul neon galichkangizni tanlang.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Live Neon Profile Card
                Surface(
                    color = NeonSurface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(listOf(NeonCyan, NeonViolet)),
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            name = displayName.ifBlank { profile.displayName },
                            chatType = ChatType.DIRECT,
                            isAway = false,
                            size = 64.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName.ifBlank { "Ismingiz" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                if (badgeType != BadgeType.NONE) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    ProfileBadgeIcon(badgeType = badgeType, size = 20.dp)
                                }
                            }
                            Text(
                                text = "@${username.ifBlank { "username" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 50) displayName = it },
                    label = { Text("Ism va familiya") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = NeonOutline,
                        focusedContainerColor = NeonSurfaceElevated,
                        unfocusedContainerColor = NeonSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        val cleaned = it.lowercase().replace(Regex("[^a-z0-9_]"), "")
                        if (cleaned.length <= 24) username = cleaned
                    },
                    label = { Text("Username (nick)") },
                    prefix = { Text("@", color = NeonCyan) },
                    supportingText = {
                        Text("Boshqalar sizni shu @nick orqali topishi mumkin (kamida 3 ta belgi)")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = NeonOutline,
                        focusedContainerColor = NeonSurfaceElevated,
                        unfocusedContainerColor = NeonSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_username_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 160) bio = it },
                    label = { Text("Bio (ixtiyoriy)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = NeonOutline,
                        focusedContainerColor = NeonSurfaceElevated,
                        unfocusedContainerColor = NeonSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_bio_input")
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Bepul galichka tanlang",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                FreeBadgePicker(
                    selected = badgeType,
                    onSelect = { badgeType = it }
                )

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val cleanName = displayName.trim()
                    val cleanUser = username.trim()
                    when {
                        cleanName.isEmpty() -> validationError = "Iltimos, ismingizni kiriting"
                        cleanUser.length < 3 -> validationError = "Nick kamida 3 ta belgidan iborat bo'lsin"
                        else -> {
                            validationError = null
                            onCompleteSetup(cleanName, cleanUser, bio.trim(), badgeType)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCobalt,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(NeonCobalt, NeonCyan)))
                    .testTag("onboarding_continue_button")
            ) {
                Text(
                    text = "UZBgramni boshlash",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
