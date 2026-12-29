package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatPersonality
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet

@Composable
fun PersonalitySelectorStrip(
    selectedPersonality: ChatPersonality,
    customPrompt: String,
    onSelectPersonality: (ChatPersonality) -> Unit,
    onEditCustomMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFaruColors.current
    val listState = rememberLazyListState()

    LaunchedEffect(selectedPersonality) {
        val index = ChatPersonality.entries.indexOf(selectedPersonality)
        if (index >= 0) {
            listState.animateScrollToItem(index.coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.navBarBg.copy(alpha = 0.85f))
            .padding(top = 8.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Personality Mode",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textMuted
            )
            if (selectedPersonality == ChatPersonality.CUSTOM) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NeonPink.copy(alpha = 0.16f))
                        .border(1.dp, NeonPink.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .clickable(onClick = onEditCustomMode)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("edit_custom_personality_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Edit, "Edit custom instructions", tint = NeonPink, modifier = Modifier.size(12.dp))
                    Text(
                        text = if (customPrompt.isBlank()) "Set Prompt" else "Edit Prompt",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonPink
                    )
                }
            } else {
                Text(
                    text = "${selectedPersonality.emoji} ${selectedPersonality.displayName}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = NeonPink
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ChatPersonality.entries, key = { it.id }) { personality ->
                val isSelected = personality == selectedPersonality
                PersonalityCard(
                    personality = personality,
                    isSelected = isSelected,
                    onClick = {
                        onSelectPersonality(personality)
                        if (personality == ChatPersonality.CUSTOM && customPrompt.isBlank()) {
                            onEditCustomMode()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PersonalityCard(
    personality: ChatPersonality,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalFaruColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "personality_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) Color(0xFF2B1347) else colors.cardBg,
        animationSpec = tween(220),
        label = "personality_bg"
    )
    val borderBrush = if (isSelected) {
        Brush.linearGradient(listOf(NeonPink, NeonPurple, NeonViolet))
    } else {
        Brush.linearGradient(listOf(NeonPurple.copy(alpha = 0.35f), NeonPurple.copy(alpha = 0.25f)))
    }
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .scale(scale)
            .width(126.dp)
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag("personality_card_${personality.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = personality.emoji,
                    fontSize = 16.sp
                )
                Text(
                    text = personality.displayName,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = personality.shortDesc,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = if (isSelected) NeonPink.copy(alpha = 0.9f) else colors.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CustomPersonalityDialog(
    initialPrompt: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = LocalFaruColors.current
    var text by remember(initialPrompt) { mutableStateOf(initialPrompt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBg,
        title = {
            Text(
                text = "✨ Custom Mode",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe how FARU AI should speak, its tone, style, or vibe. Saved privately to your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 500) text = it },
                    placeholder = {
                        Text(
                            "e.g. Speak like a calm late-night radio host who loves astronomy and warm metaphors...",
                            color = colors.textDim,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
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
                        .testTag("custom_personality_input")
                )
                Text(
                    text = "${text.length} / 500",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textDim,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonPink,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("save_custom_personality_button")
            ) {
                Text("Save Mode")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textMuted)
            }
        }
    )
}

@Composable
fun SpeakingEqualizerBars(
    modifier: Modifier = Modifier,
    barColor: Color = NeonCyan
) {
    val infinite = rememberInfiniteTransition(label = "tts_eq")
    val bar1 by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14f * frac).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}
