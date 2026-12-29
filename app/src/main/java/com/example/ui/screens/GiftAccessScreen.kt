package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GiftCode
import com.example.data.GiftIdUtils
import com.example.data.UiState
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet

@Composable
fun GiftAccessScreen(
    activeGiftPass: GiftCode?,
    createdGiftCodesState: UiState<List<GiftCode>>,
    isBusy: Boolean,
    errorMessage: String?,
    isGuestMode: Boolean = false,
    guestId: String = "",
    onBack: () -> Unit,
    onCreateGiftCode: (String, String) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteGiftCode: (String) -> Unit,
    onRedeemGiftCode: (String) -> Unit,
    onClearError: () -> Unit,
    onSignInWithGoogle: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = LocalFaruColors.current

    var redeemInput by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val normalizedRedeem = remember(redeemInput) { GiftIdUtils.normalize(redeemInput) }
    val isRedeemValid = remember(normalizedRedeem) { GiftIdUtils.isValid(normalizedRedeem) }

    LaunchedEffect(activeGiftPass?.id) {
        if (!activeGiftPass?.id.isNullOrBlank() && normalizedRedeem == activeGiftPass?.id) {
            redeemInput = ""
        }
    }

    val createdList = (createdGiftCodesState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.navBarBg.copy(alpha = 0.92f))
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("gift_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Icon(Icons.Filled.Badge, null, tint = NeonPink, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Guest ID Access",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (!isGuestMode) {
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("gift_create_top_button")
                ) {
                    Icon(Icons.Filled.Add, "Create Guest ID", tint = NeonCyan)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            if (isGuestMode) {
                item(key = "local_guest_session_card") {
                    NeonGlassCard(
                        borderColors = listOf(NeonPink, NeonCyan, NeonPurple),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Guest Login Active",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonCyan
                                )
                            }
                            Text(
                                text = guestId.ifBlank { "LOCAL-GUEST" },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "You're using FARU AI in local Guest Mode. Copy your Guest ID or sign in with Google to create, redeem, and sync cloud Guest IDs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (guestId.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(guestId))
                                            Toast.makeText(context, "Guest ID copied!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("local_guest_copy_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy ID", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onSignInWithGoogle,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("local_guest_google_signin_button")
                                ) {
                                    Text("Sign in with Google", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            } else {
            // Active Gift Pass card if this account redeemed a Gift ID
            if (activeGiftPass != null) {
                item(key = "active_gift_pass") {
                    NeonGlassCard(
                        borderColors = listOf(NeonPink, NeonCyan, NeonPurple),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Active Guest ID Pass",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonCyan
                                )
                            }
                            Text(
                                text = activeGiftPass.id,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "Invited by ${activeGiftPass.creatorName.ifBlank { "a friend" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonPink
                            )
                            if (activeGiftPass.welcomeMessage.isNotBlank()) {
                                Text(
                                    text = "“${activeGiftPass.welcomeMessage}”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Redeem a Gift ID card
            item(key = "redeem_card") {
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Key, null, tint = NeonPink, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Redeem a Guest ID",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Enter a unique FARU-XXXX-XXXX Guest ID to link it securely to your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        OutlinedTextField(
                            value = redeemInput,
                            onValueChange = { raw ->
                                redeemInput = if (raw.length > 20) {
                                    GiftIdUtils.normalize(raw).take(20)
                                } else {
                                    raw.uppercase()
                                }
                                onClearError()
                            },
                            placeholder = { Text("FARU-ABCD-2345", color = colors.textDim) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val clipText = clipboard.getText()?.text.orEmpty()
                                        if (clipText.isNotBlank()) {
                                            redeemInput = GiftIdUtils.normalize(clipText)
                                            onClearError()
                                        }
                                    },
                                    modifier = Modifier.testTag("gift_redeem_paste_button")
                                ) {
                                    Icon(
                                        imageVector = if (isRedeemValid) Icons.Filled.CheckCircle else Icons.Filled.ContentPaste,
                                        contentDescription = if (isRedeemValid) "Valid Guest ID" else "Paste Guest ID",
                                        tint = if (isRedeemValid) NeonCyan else NeonPink
                                    )
                                }
                            },
                            supportingText = {
                                if (isRedeemValid) {
                                    Text("Ready to unlock: $normalizedRedeem", color = NeonCyan)
                                } else if (redeemInput.isNotBlank()) {
                                    Text("Format: FARU-XXXX-XXXX (or paste the share message)", color = colors.textDim)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonPink,
                                unfocusedBorderColor = NeonPurple.copy(alpha = 0.5f),
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = NeonPink
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gift_redeem_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                val normalized = GiftIdUtils.normalize(redeemInput)
                                onRedeemGiftCode(normalized)
                            },
                            enabled = !isBusy && redeemInput.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF392354)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(NeonViolet, NeonPurple, NeonPink)),
                                    RoundedCornerShape(16.dp)
                                )
                                .testTag("gift_redeem_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unlocking...")
                            } else {
                                Text("Unlock Guest ID", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Create Guest ID section header
            item(key = "created_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Guest IDs You Created (${createdList.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("gift_new_button")
                    ) {
                        Icon(Icons.Filled.Add, null, tint = NeonPink, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create", color = NeonPink)
                    }
                }
            }

            when (createdGiftCodesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NeonPink)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = createdGiftCodesState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    if (createdList.isEmpty()) {
                        item {
                            NeonGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Badge, null, tint = NeonPurple, modifier = Modifier.size(32.dp))
                                    Text(
                                        text = "No Guest IDs created yet",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Generate a personal Guest ID to share access with a friend or guest.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(createdList, key = { it.id }) { gift ->
                            CreatedGiftCodeCard(
                                gift = gift,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(gift.id))
                                    Toast.makeText(context, "Copied ${gift.id}", Toast.LENGTH_SHORT).show()
                                },
                                onShare = {
                                    val shareBody = buildString {
                                        append("You've received a FARU AI Guest ID!\n\n")
                                        append("Guest ID: ${gift.id}\n")
                                        if (gift.welcomeMessage.isNotBlank()) {
                                            append("\n\"${gift.welcomeMessage}\"\n")
                                        }
                                        append("\nOpen FARU AI and tap 'Login with Guest ID' to unlock it.")
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Guest ID"))
                                },
                                onToggleActive = { onToggleActive(gift.id, !gift.active) },
                                onDelete = { pendingDeleteId = gift.id }
                            )
                        }
                    }
                }
            }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }

    if (showCreateDialog) {
        CreateGiftCodeDialog(
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { recipient, message ->
                showCreateDialog = false
                onCreateGiftCode(recipient, message)
            }
        )
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = colors.cardBg,
            title = { Text("Delete Guest ID?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "Guest ID $idToDelete will be permanently removed.",
                    color = colors.textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteId = null
                        onDeleteGiftCode(idToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Cancel", color = colors.textMuted)
                }
            }
        )
    }
}

@Composable
private fun CreatedGiftCodeCard(
    gift: GiftCode,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalFaruColors.current
    val isRedeemed = gift.redeemedByUid.isNotBlank()
    val statusLabel = when {
        isRedeemed -> "Redeemed by ${gift.redeemedByName.ifBlank { "a user" }}"
        !gift.active -> "Revoked"
        else -> "Ready to share"
    }
    val statusColor = when {
        isRedeemed -> NeonCyan
        !gift.active -> MaterialTheme.colorScheme.error
        else -> NeonPink
    }

    NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        borderColors = listOf(statusColor.copy(alpha = 0.65f), NeonPurple.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = gift.id,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.16f))
                        .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1
                    )
                }
            }

            if (gift.recipientName.isNotBlank()) {
                Text(
                    text = "For: ${gift.recipientName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (gift.welcomeMessage.isNotBlank()) {
                Text(
                    text = gift.welcomeMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCopy) {
                    Icon(Icons.Filled.ContentCopy, "Copy Guest ID", tint = NeonPink)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, "Share Guest ID", tint = NeonCyan)
                }
                if (!isRedeemed) {
                    IconButton(onClick = onToggleActive) {
                        Icon(
                            imageVector = if (gift.active) Icons.Filled.Block else Icons.Filled.CheckCircle,
                            contentDescription = if (gift.active) "Revoke Guest ID" else "Reactivate Guest ID",
                            tint = if (gift.active) colors.textMuted else NeonCyan
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, "Delete Guest ID", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CreateGiftCodeDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    val colors = LocalFaruColors.current
    var recipient by remember { mutableStateOf("") }
    var welcomeMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBg,
        title = {
            Text(
                "Create a Guest ID",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "A unique FARU-XXXX-XXXX code will be generated securely. Share it with one guest to unlock their pass.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { if (it.length <= 80) recipient = it },
                    label = { Text("Recipient Name (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPink,
                        unfocusedBorderColor = NeonPurple.copy(alpha = 0.5f),
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_create_recipient_input")
                )
                OutlinedTextField(
                    value = welcomeMsg,
                    onValueChange = { if (it.length <= 300) welcomeMsg = it },
                    label = { Text("Welcome Message (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonPink,
                        unfocusedBorderColor = NeonPurple.copy(alpha = 0.5f),
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_create_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(recipient, welcomeMsg) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                modifier = Modifier.testTag("gift_create_confirm_button")
            ) {
                Text("Generate ID")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textMuted)
            }
        }
    )
}
