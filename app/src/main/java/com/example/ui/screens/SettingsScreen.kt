package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.VoiceStylePreset
import com.example.data.AppPreferences
import com.example.data.SupportedLanguages
import com.example.ui.components.FaruAvatar
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple

@Composable
fun SettingsScreen(
    displayName: String,
    email: String,
    isGuestMode: Boolean = false,
    guestId: String = "",
    preferences: AppPreferences,
    onUpdateDisplayName: (String) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onOpenGiftAccess: () -> Unit = {},
    onOpenVoiceCollection: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onLogout: () -> Unit
) {
    val colors = LocalFaruColors.current
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Settings, null, tint = NeonPink, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // User profile card
        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FaruAvatar(size = 58.dp, showRing = true)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        displayName.ifBlank { "Friend" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (email.isNotBlank()) {
                        Text(
                            email,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Text(
                        text = if (isGuestMode) {
                            "Guest ID: ${guestId.ifBlank { "Local" }} • Local Mode"
                        } else {
                            "Google Account • Synced"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGuestMode) com.example.ui.theme.NeonCyan else colors.onlineGreen
                    )
                }
                IconButton(
                    onClick = { showEditNameDialog = true },
                    modifier = Modifier.testTag("settings_edit_name_button")
                ) {
                    Icon(Icons.Filled.Edit, "Edit display name", tint = NeonPink)
                }
            }
        }

        Text(
            "Appearance & Assistant",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textMuted,
            modifier = Modifier.padding(top = 4.dp)
        )

        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsToggleRow(
                    icon = Icons.Filled.DarkMode,
                    title = "VIP Dark Neon Theme",
                    subtitle = if (preferences.isDarkTheme) "Enabled" else "Soft Lavender Light",
                    checked = preferences.isDarkTheme,
                    onCheckedChange = onSetDarkTheme,
                    testTag = "settings_dark_theme_switch"
                )
                SettingsToggleRow(
                    icon = Icons.Filled.VolumeUp,
                    title = "Auto-Speak Voice Replies",
                    subtitle = "Read voice assistant responses aloud",
                    checked = preferences.autoSpeakResponses,
                    onCheckedChange = onSetAutoSpeak,
                    testTag = "settings_autospeak_switch"
                )
                SettingsActionRow(
                    icon = Icons.Filled.Language,
                    title = "Assistant Language",
                    subtitle = preferences.preferredLanguage,
                    onClick = { showLanguageDialog = true },
                    testTag = "settings_language_row"
                )
                val activeVoice = remember(preferences.selectedVoiceStyleId) {
                    VoiceStylePreset.fromId(preferences.selectedVoiceStyleId)
                }
                SettingsActionRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = "Female Voice Collection",
                    subtitle = "${activeVoice.emoji} ${activeVoice.displayName}",
                    onClick = onOpenVoiceCollection,
                    testTag = "settings_voice_collection_row"
                )
                SettingsActionRow(
                    icon = Icons.Filled.Badge,
                    title = "Guest ID Access",
                    subtitle = "Create, share, or redeem a Guest ID",
                    onClick = onOpenGiftAccess,
                    testTag = "settings_gift_access_row"
                )
            }
        }

        Text(
            "Account & Security",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textMuted,
            modifier = Modifier.padding(top = 4.dp)
        )

        NeonGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isGuestMode) Icons.Filled.Badge else Icons.Filled.Security,
                        contentDescription = null,
                        tint = if (isGuestMode) com.example.ui.theme.NeonCyan else colors.onlineGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGuestMode) "Guest Session (Local)" else "Protected by Google Sign-In",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (isGuestMode) {
                        "You're signed in with Guest ID ${guestId.ifBlank { "local" }}. AI Chat, Voice, Image Generator, and Document Reader work right away. Sign in with Google to save chats, memories, and cloud Guest IDs permanently."
                    } else {
                        "Passwords and sign-in security are managed directly by your Google account. Your chats, memories, and documents are isolated privately under your user ID."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                if (isGuestMode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onSignInWithGoogle,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_upgrade_google_button")
                    ) {
                        Text("Sign in with Google to Sync", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = { showLogoutConfirm = true },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                contentColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("settings_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Log Out", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "FARU AI v1.0\nDeveloped with care by Sayem Molla",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showEditNameDialog) {
        var nameDraft by remember(displayName) { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = colors.cardBg,
            title = { Text("Update Profile Name", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(80) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameDraft.isNotBlank(),
                    onClick = {
                        onUpdateDisplayName(nameDraft)
                        showEditNameDialog = false
                    }
                ) { Text("Save", color = NeonPink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel", color = colors.textMuted) }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = colors.cardBg,
            title = { Text("Choose Language", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    SupportedLanguages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.preferredLanguage == lang,
                                onClick = {
                                    onSetLanguage(lang)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = NeonPink)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lang, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = NeonPurple)
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = colors.cardBg,
            title = { Text("Log Out of FARU AI?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "Your chats and personal memories stay safely synced in your account when you return.",
                    color = colors.textMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    onLogout()
                }) { Text("Log Out", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel", color = colors.textMuted) }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalFaruColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = NeonPurple, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonPink
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalFaruColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = NeonPink, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = colors.textMuted)
    }
}
