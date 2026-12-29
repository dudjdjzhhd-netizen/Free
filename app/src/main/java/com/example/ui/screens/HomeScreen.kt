package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GiftCode
import com.example.ui.components.FaruAvatar
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.ScriptAccentText
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonSkyBlue
import com.example.ui.theme.NeonViolet

@Composable
fun HomeScreen(
    displayName: String,
    memoryCount: Int,
    chatCount: Int,
    activeGiftPass: GiftCode? = null,
    isGuestMode: Boolean = false,
    guestId: String = "",
    onNavigate: (String) -> Unit
) {
    val faruColors = LocalFaruColors.current
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "Friend" }
    var showTipsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 112.dp)
    ) {
        // Header Row matching reference dashboard
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FaruAvatar(
                size = 50.dp,
                showRing = true,
                modifier = Modifier
                    .clickable { onNavigate("settings") }
                    .testTag("home_avatar_button")
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Hello, $firstName",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.WavingHand,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Welcome back to FARU AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = faruColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = NeonPink,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            IconButton(
                onClick = { showTipsDialog = true },
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(faruColors.cardBg)
                        .border(1.dp, NeonPurple.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Assistant Tips & Status",
                        tint = NeonMagenta,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Hero Banner: "Dream Big... I'm here for you" with smoothly blended portrait
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = NeonPink, spotColor = NeonPurple)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF4C1D95), Color(0xFF7E22CE), Color(0xFFA21CAF))
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(NeonPink, NeonPurple, Color(0xFFF0ABFC))),
                    shape = RoundedCornerShape(22.dp)
                )
                .clickable { onNavigate("chat") }
                .testTag("home_hero_banner")
        ) {
            // Right portrait blended seamlessly into banner
            Image(
                painter = painterResource(id = R.drawable.faru_splash_hero),
                contentDescription = "FARU AI companion banner",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
            )
            // Soft left-to-right gradient mask so portrait merges cleanly behind cursive text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF4A148C),
                                0.42f to Color(0xFF6B21A8).copy(alpha = 0.94f),
                                0.65f to Color(0xFF86198F).copy(alpha = 0.25f),
                                1.0f to Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                ScriptAccentText(
                    text = "Dream Big...",
                    fontSize = 31.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ScriptAccentText(
                        text = "I'm here for you",
                        fontSize = 21.sp,
                        color = Color(0xFFFCE7F3)
                    )
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = NeonPink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 2x3 Feature Grid matching reference image exactly
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardFeatureCard(
                title = "AI Chat",
                subtitle = "Chat with Gemini",
                icon = Icons.Filled.Chat,
                iconTint = NeonSkyBlue,
                borderAccent = NeonBlue,
                testTag = "card_ai_chat",
                onClick = { onNavigate("chat") },
                modifier = Modifier.weight(1f)
            )
            DashboardFeatureCard(
                title = "Voice Assistant",
                subtitle = "Talk & Listen",
                icon = Icons.Filled.Mic,
                iconTint = NeonCyan,
                borderAccent = NeonSkyBlue,
                testTag = "card_voice_assistant",
                onClick = { onNavigate("voice") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardFeatureCard(
                title = "Image Generator",
                subtitle = "Create Images",
                icon = Icons.Filled.Image,
                iconTint = NeonMagenta,
                borderAccent = NeonPurple,
                testTag = "card_image_generator",
                onClick = { onNavigate("image_gen") },
                modifier = Modifier.weight(1f)
            )
            DashboardFeatureCard(
                title = "Document Reader",
                subtitle = "Read & Summarize",
                icon = Icons.Filled.Description,
                iconTint = NeonRose,
                borderAccent = NeonPink,
                testTag = "card_document_reader",
                onClick = { onNavigate("docs") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardFeatureCard(
                title = "Personal Memory",
                subtitle = if (memoryCount > 0) "$memoryCount Saved" else "Save & Recall",
                icon = Icons.Filled.Psychology,
                iconTint = Color(0xFFC084FC),
                borderAccent = NeonViolet,
                testTag = "card_personal_memory",
                onClick = { onNavigate("memory") },
                modifier = Modifier.weight(1f)
            )
            DashboardFeatureCard(
                title = "Chat History",
                subtitle = if (chatCount > 0) "$chatCount Chats" else "View Past Chats",
                icon = Icons.Filled.History,
                iconTint = Color(0xFF60A5FA),
                borderAccent = NeonBlue,
                testTag = "card_chat_history",
                onClick = { onNavigate("history") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Guest ID Access Card
        NeonGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_gift_id"),
            shape = RoundedCornerShape(18.dp),
            borderColors = listOf(NeonPink.copy(alpha = 0.85f), NeonCyan.copy(alpha = 0.7f)),
            onClick = { onNavigate("gift_access") }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeonPink.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = "Guest ID Access",
                        tint = NeonPink,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            activeGiftPass != null -> "Guest ID Pass Active"
                            isGuestMode -> "Guest ID Active • Local Mode"
                            else -> "Guest ID Access"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (activeGiftPass != null || isGuestMode) NeonCyan else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            activeGiftPass != null -> "${activeGiftPass.id} • Invited by ${activeGiftPass.creatorName}"
                            isGuestMode && guestId.isNotBlank() -> "$guestId • Tap to view or sync with Google"
                            else -> "Create, share, or redeem a Guest ID"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = faruColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Filled.ChevronRight, null, tint = faruColors.textMuted)
            }
        }
    }

    if (showTipsDialog) {
        AlertDialog(
            onDismissRequest = { showTipsDialog = false },
            containerColor = faruColors.cardBg,
            title = {
                Text(
                    "FARU AI Assistant Status",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• AI Chat & Document Reader are powered by Gemini with automatic failover.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = faruColors.textMuted
                    )
                    Text(
                        "• Personal Memory recalls $memoryCount saved facts inside every chat and voice session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = faruColors.textMuted
                    )
                    Text(
                        text = if (isGuestMode) {
                            "• You have $chatCount local guest conversation(s). Sign in with Google in Settings to sync across devices."
                        } else {
                            "• You have $chatCount saved conversation(s) synced privately to your Google account."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = faruColors.textMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTipsDialog = false }) {
                    Text("Got it", color = NeonPink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun DashboardFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    borderAccent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val faruColors = LocalFaruColors.current
    NeonGlassCard(
        modifier = modifier
            .height(126.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        borderColors = listOf(borderAccent.copy(alpha = 0.85f), NeonPurple.copy(alpha = 0.55f)),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = faruColors.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
