package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.GiftIdUtils
import com.example.ui.components.NeonBrandTitle
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientBackground
import com.example.ui.components.ScriptAccentText
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    initialPendingGiftId: String = "",
    onSavePendingGiftId: suspend (String) -> Unit = {},
    onEnterGuestMode: suspend () -> String = { "" },
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val faruColors = LocalFaruColors.current

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGiftLogin by remember(initialPendingGiftId) { mutableStateOf(initialPendingGiftId.isNotBlank()) }
    var giftIdInput by remember(initialPendingGiftId) { mutableStateOf(initialPendingGiftId) }
    val normalizedPreview = remember(giftIdInput) { GiftIdUtils.normalize(giftIdInput) }
    val isGuestIdValid = remember(normalizedPreview) { GiftIdUtils.isValid(normalizedPreview) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Stay on login screen with Google button */ }
        )
    }

    NeonGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing rounded portrait emblem matching top-left logo card of reference image
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = NeonPink, spotColor = NeonPurple)
                    .clip(RoundedCornerShape(32.dp))
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(listOf(NeonPink, NeonPurple, NeonPink)),
                        shape = RoundedCornerShape(32.dp)
                    )
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(id = R.drawable.faru_avatar),
                    contentDescription = "FARU AI Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            NeonBrandTitle(fontSize = 36.sp)

            Spacer(modifier = Modifier.height(4.dp))

            ScriptAccentText(
                text = "Always with you...",
                fontSize = 26.sp,
                color = NeonPink.copy(alpha = 0.95f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Your private AI companion for chat, voice, images, documents, and personal memory.",
                style = MaterialTheme.typography.bodyMedium,
                color = faruColors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FeaturePill(Icons.Filled.ChatBubbleOutline, "AI Chat")
                FeaturePill(Icons.Filled.Mic, "Voice")
                FeaturePill(Icons.Filled.AutoAwesome, "Image Gen")
                FeaturePill(Icons.Filled.Description, "Doc Reader")
                FeaturePill(Icons.Filled.Psychology, "Memory")
            }

            Spacer(modifier = Modifier.height(30.dp))

            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome to VIP Access",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sign in securely with Google to sync your private chats, memories, and documents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = faruColors.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            scope.launch {
                                onSavePendingGiftId("")
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthCancelled = {
                                        isLoading = false
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    }
                                )
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF392354)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .background(
                                brush = Brush.horizontalGradient(listOf(NeonViolet, NeonPurple, NeonPink)),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Signing in...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Continue with Google",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            scope.launch {
                                onSavePendingGiftId("")
                                val assignedId = onEnterGuestMode()
                                if (assignedId.isBlank()) {
                                    isLoading = false
                                    errorMessage = "Could not start Guest ID session. Please try again."
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan.copy(alpha = 0.16f),
                            contentColor = NeonCyan,
                            disabledContainerColor = Color(0xFF28203E)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .border(
                                width = 1.25.dp,
                                brush = Brush.horizontalGradient(listOf(NeonPink, NeonCyan)),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .testTag("toggle_gift_id_login_button")
                    ) {
                        Icon(Icons.Filled.Badge, null, tint = NeonPink, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Login with Guest ID",
                            color = NeonCyan,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TextButton(
                        onClick = {
                            showGiftLogin = !showGiftLogin
                            errorMessage = null
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("toggle_invite_code_button")
                    ) {
                        Text(
                            text = if (showGiftLogin) "Hide invite code" else "Have an invite code? Unlock with Google",
                            color = NeonPink,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    AnimatedVisibility(visible = showGiftLogin) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Enter your FARU-XXXX-XXXX Guest ID. You'll verify once with Google so your guest account stays private and synced.",
                                style = MaterialTheme.typography.bodySmall,
                                color = faruColors.textMuted,
                                textAlign = TextAlign.Center
                            )
                            OutlinedTextField(
                                value = giftIdInput,
                                onValueChange = { raw ->
                                    giftIdInput = if (raw.length > 20) {
                                        GiftIdUtils.normalize(raw).take(20)
                                    } else {
                                        raw.uppercase()
                                    }
                                    errorMessage = null
                                },
                                placeholder = { Text("FARU-ABCD-2345", color = faruColors.textDim) },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            val clipText = clipboard.getText()?.text.orEmpty()
                                            if (clipText.isNotBlank()) {
                                                giftIdInput = GiftIdUtils.normalize(clipText)
                                                errorMessage = null
                                            }
                                        },
                                        modifier = Modifier.testTag("auth_gift_id_paste_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isGuestIdValid) Icons.Filled.CheckCircle else Icons.Filled.ContentPaste,
                                            contentDescription = if (isGuestIdValid) "Valid Guest ID" else "Paste Guest ID",
                                            tint = if (isGuestIdValid) NeonCyan else NeonPink
                                        )
                                    }
                                },
                                supportingText = {
                                    if (isGuestIdValid) {
                                        Text("Ready to unlock: $normalizedPreview", color = NeonCyan)
                                    } else if (giftIdInput.isNotBlank()) {
                                        Text("Format: FARU-XXXX-XXXX (or paste the share message)", color = faruColors.textDim)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.55f),
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    cursorColor = NeonCyan
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_gift_id_input")
                            )
                            Button(
                                onClick = {
                                    val normalized = GiftIdUtils.normalize(giftIdInput)
                                    if (!GiftIdUtils.isValid(normalized)) {
                                        errorMessage = "Please enter a valid Guest ID like FARU-ABCD-2345."
                                        return@Button
                                    }
                                    giftIdInput = normalized
                                    errorMessage = null
                                    isLoading = true
                                    scope.launch {
                                        onSavePendingGiftId(normalized)
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = {
                                                isLoading = false
                                                onAuthSuccess()
                                            },
                                            onAuthCancelled = {
                                                isLoading = false
                                                scope.launch { onSavePendingGiftId("") }
                                            },
                                            onAuthError = { msg ->
                                                isLoading = false
                                                errorMessage = msg
                                                scope.launch { onSavePendingGiftId("") }
                                            }
                                        )
                                    }
                                },
                                enabled = !isLoading && giftIdInput.isNotBlank(),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan.copy(alpha = 0.22f),
                                    contentColor = NeonCyan
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .border(1.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                    .testTag("auth_gift_id_unlock_button")
                            ) {
                                Icon(Icons.Filled.Badge, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unlock & Continue", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = faruColors.onlineGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Private per-account Firebase encryption",
                            style = MaterialTheme.typography.labelSmall,
                            color = faruColors.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "FARU AI • Developed by Sayem Molla",
                style = MaterialTheme.typography.labelSmall,
                color = faruColors.textDim
            )
        }
    }
}

@Composable
private fun FeaturePill(icon: ImageVector, label: String) {
    val faruColors = LocalFaruColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(faruColors.cardBg)
            .border(1.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NeonPink,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
