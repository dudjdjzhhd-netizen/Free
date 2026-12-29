package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ai.ImageAspectPreset
import com.example.ui.ImageGenUiState
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.util.saveBitmapToGallery
import com.example.util.shareBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ImageGeneratorScreen(
    uiState: ImageGenUiState,
    onBack: () -> Unit,
    onGenerate: (String, ImageAspectPreset) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = LocalFaruColors.current

    var prompt by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(ImageAspectPreset.SQUARE) }
    val isGenerating = uiState is ImageGenUiState.Loading

    val quickIdeas = remember {
        listOf(
            "Glowing neon butterfly over purple night sky",
            "চাঁদনী রাতে বেগুনি আকাশে উজ্জ্বল প্রজাপতি",
            "Futuristic crystal heart floating in violet nebula",
            "Romantic moonlit garden with pink fireflies",
            "Cozy cyberpunk cafe at midnight rain"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("image_gen_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Image Generator",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Describe your image") },
            placeholder = { Text("e.g., A dreamy glowing rose under purple aurora...") },
            trailingIcon = {
                if (prompt.isNotEmpty() && !isGenerating) {
                    IconButton(
                        onClick = { prompt = "" },
                        modifier = Modifier.testTag("image_prompt_clear_button")
                    ) {
                        Icon(Icons.Filled.Clear, "Clear prompt", tint = colors.textMuted)
                    }
                }
            },
            minLines = 3,
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonPink,
                unfocusedBorderColor = NeonPurple.copy(alpha = 0.55f),
                focusedLabelColor = NeonPink,
                unfocusedLabelColor = colors.textMuted,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = NeonPink,
                focusedContainerColor = colors.cardBg,
                unfocusedContainerColor = colors.cardBg
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("image_prompt_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Aspect ratio selector
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ratio:",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted
            )
            ImageAspectPreset.entries.forEach { preset ->
                FilterChip(
                    selected = selectedPreset == preset,
                    enabled = !isGenerating,
                    onClick = { selectedPreset = preset },
                    label = { Text(preset.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonPurple.copy(alpha = 0.35f),
                        selectedLabelColor = Color.White,
                        labelColor = colors.textMuted
                    ),
                    modifier = Modifier.testTag("aspect_${preset.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickIdeas.forEach { idea ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.cardBg)
                        .border(1.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable(enabled = !isGenerating) { prompt = idea }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = idea,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        NeonGlowButton(
            text = if (isGenerating) "Creating..." else "Generate Image",
            icon = Icons.Filled.AutoAwesome,
            enabled = !isGenerating && prompt.isNotBlank(),
            onClick = { onGenerate(prompt, selectedPreset) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("generate_image_button")
        )

        Spacer(modifier = Modifier.height(20.dp))

        when (uiState) {
            is ImageGenUiState.Idle -> {
                NeonGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = NeonMagenta,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Your generated artwork will appear here",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is ImageGenUiState.Loading -> {
                var elapsedSec by remember { mutableIntStateOf(0) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1000L)
                        elapsedSec++
                    }
                }
                NeonGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = NeonPink, strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Generating image... ${elapsedSec}s",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "High-detail Gemini synthesis (may take 30–60s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            }

            is ImageGenUiState.Success -> {
                val renderedRatio = remember(uiState.bitmap, uiState.aspectPreset) {
                    val bmp = uiState.bitmap
                    if (bmp.width > 0 && bmp.height > 0) {
                        (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.45f, 2.2f)
                    } else {
                        when (uiState.aspectPreset) {
                            ImageAspectPreset.PORTRAIT -> 9f / 16f
                            ImageAspectPreset.LANDSCAPE -> 16f / 9f
                            ImageAspectPreset.SQUARE -> 1f
                        }
                    }
                }
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Image(
                            bitmap = uiState.bitmap.asImageBitmap(),
                            contentDescription = uiState.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(renderedRatio)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageActionPill(
                                icon = Icons.Filled.Download,
                                label = "Save",
                                testTag = "save_image_button",
                                modifier = Modifier.weight(1f)
                            ) {
                                scope.launch {
                                    saveBitmapToGallery(context, uiState.bitmap).onSuccess { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Save failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            ImageActionPill(
                                icon = Icons.Filled.Share,
                                label = "Share",
                                testTag = "share_image_button",
                                modifier = Modifier.weight(1f)
                            ) {
                                scope.launch {
                                    shareBitmap(context, uiState.bitmap, uiState.prompt).onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Share failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            ImageActionPill(
                                icon = Icons.Filled.Refresh,
                                label = "Redo",
                                testTag = "regenerate_image_button",
                                modifier = Modifier.weight(1f)
                            ) {
                                onGenerate(uiState.prompt, selectedPreset)
                            }
                        }
                    }
                }
            }

            is ImageGenUiState.Error -> {
                var showTechnicalDetails by remember(uiState.technicalDetail) { mutableStateOf(false) }
                NeonGlassCard(
                    borderColors = listOf(MaterialTheme.colorScheme.error, NeonPink),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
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
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Generation error",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Generation Failed",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = uiState.codeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.requiresBillingAction) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NeonPurple.copy(alpha = 0.14f))
                                    .border(1.dp, NeonPurple.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Account Owner Action Required",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonPink
                                )
                                Text(
                                    text = "1. Open Firebase Console → project gen-lang-client-0189606971.\n2. Upgrade from Spark to Blaze (pay-as-you-go) billing.\n3. Open Google Cloud Console → Billing & Quotas to verify active credits and AI Logic image quota.\n4. Return here and tap Retry Generation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("gen-lang-client-0189606971"))
                                        Toast.makeText(context, "Project ID copied", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("copy_firebase_project_id_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, tint = NeonPink, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Project ID", color = NeonPink, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (uiState.technicalDetail.isNotBlank()) {
                            TextButton(
                                onClick = { showTechnicalDetails = !showTechnicalDetails },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_image_error_details_button")
                            ) {
                                Text(
                                    text = if (showTechnicalDetails) "Hide backend details" else "Show backend details",
                                    color = NeonPink,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            AnimatedVisibility(visible = showTechnicalDetails) {
                                Text(
                                    text = uiState.technicalDetail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.assistantBubble)
                                        .padding(10.dp)
                                )
                            }
                        }
                        val retryPrompt = uiState.lastPrompt.ifBlank { prompt }
                        val retryPreset = if (uiState.lastPrompt.isNotBlank()) uiState.aspectPreset else selectedPreset
                        if (retryPrompt.isNotBlank()) {
                            var cooldownSec by remember(uiState.codeLabel, uiState.technicalDetail) {
                                mutableIntStateOf(if (uiState.codeLabel.contains("429")) 3 else 0)
                            }
                            LaunchedEffect(uiState.codeLabel, uiState.technicalDetail) {
                                while (cooldownSec > 0) {
                                    delay(1000L)
                                    cooldownSec--
                                }
                            }
                            Button(
                                onClick = { onGenerate(retryPrompt, retryPreset) },
                                enabled = !isGenerating && cooldownSec == 0,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("retry_image_button")
                            ) {
                                Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (cooldownSec > 0) "Retry in ${cooldownSec}s" else "Retry Generation",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalFaruColors.current
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.assistantBubble)
            .border(1.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = NeonPink, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
