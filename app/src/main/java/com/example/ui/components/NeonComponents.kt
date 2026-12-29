package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DancingScriptFontFamily
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet

@Composable
fun NeonGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val faruColors = LocalFaruColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(faruColors.backgroundTop, faruColors.backgroundBottom)
                )
            )
            .drawBehind {
                if (faruColors.isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonPurple.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(size.width * 0.15f, size.height * 0.12f),
                            radius = size.width * 0.85f
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.width * 0.85f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonPink.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.55f),
                            radius = size.width * 0.75f
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.55f),
                        radius = size.width * 0.75f
                    )
                }
            },
        content = content
    )
}

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColors: List<Color> = listOf(NeonPurple.copy(alpha = 0.85f), NeonPink.copy(alpha = 0.65f)),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val faruColors = LocalFaruColors.current
    val baseModifier = modifier
        .shadow(
            elevation = if (faruColors.isDark) 10.dp else 4.dp,
            shape = shape,
            ambientColor = NeonPurple.copy(alpha = 0.35f),
            spotColor = NeonPink.copy(alpha = 0.3f)
        )
        .clip(shape)
        .background(faruColors.cardBg.copy(alpha = if (faruColors.isDark) 0.9f else 0.98f))
        .border(
            width = 1.25.dp,
            brush = Brush.linearGradient(borderColors),
            shape = shape
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Box(modifier = baseModifier, content = content)
}

@Composable
fun NeonBrandTitle(
    fontSize: TextUnit = 32.sp,
    showHeart: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = "FARU ",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = fontSize,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "AI",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = fontSize,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                brush = Brush.linearGradient(listOf(NeonPink, NeonPurple))
            )
        )
        if (showHeart) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size((fontSize.value * 0.95f).dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NeonPink, Color(0xFFFF6BB5)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Heart emblem",
                    tint = Color.White,
                    modifier = Modifier.size((fontSize.value * 0.56f).dp)
                )
            }
        }
    }
}

@Composable
fun FaruAvatar(
    size: Dp = 44.dp,
    showRing: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .let {
                if (showRing) {
                    it
                        .shadow(8.dp, CircleShape, ambientColor = NeonPink, spotColor = NeonPurple)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(NeonPink, NeonPurple)),
                            shape = CircleShape
                        )
                        .padding(2.dp)
                } else it
            }
            .clip(CircleShape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.faru_avatar),
            contentDescription = "FARU AI Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun TypingIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(550, delayMillis = index * 160, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$index"
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(NeonPurple.copy(alpha = alpha), NeonPink.copy(alpha = alpha))
                        )
                    )
            )
        }
    }
}

@Composable
fun NeonGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(NeonViolet, NeonPurple, NeonPink))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF3E2C59), Color(0xFF4A315B)))
    }
    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = NeonPink,
                spotColor = NeonPurple
            )
            .clip(RoundedCornerShape(18.dp))
            .background(gradient)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun NeonBottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val faruColors = LocalFaruColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(28.dp),
            color = faruColors.navBarBg.copy(alpha = 0.96f),
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        NeonPurple.copy(alpha = 0.55f),
                        NeonPink.copy(alpha = 0.7f),
                        NeonPurple.copy(alpha = 0.55f)
                    )
                )
            ),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "Home",
                    selected = currentRoute == "home",
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    testTag = "nav_home_button",
                    onClick = { onNavigate("home") },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = "History",
                    selected = currentRoute == "history",
                    selectedIcon = Icons.Filled.History,
                    unselectedIcon = Icons.Outlined.History,
                    testTag = "nav_history_button",
                    onClick = { onNavigate("history") },
                    modifier = Modifier.weight(1f)
                )
                // Center spacer reserved for raised glowing Voice Mic orb
                Spacer(modifier = Modifier.width(68.dp))
                BottomNavItem(
                    label = "Memory",
                    selected = currentRoute == "memory",
                    selectedIcon = Icons.Filled.Psychology,
                    unselectedIcon = Icons.Outlined.Psychology,
                    testTag = "nav_memory_button",
                    onClick = { onNavigate("memory") },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = "Settings",
                    selected = currentRoute == "settings",
                    selectedIcon = Icons.Filled.Settings,
                    unselectedIcon = Icons.Outlined.Settings,
                    testTag = "nav_settings_button",
                    onClick = { onNavigate("settings") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Raised center glowing Voice Mic button matching reference image
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(64.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    ambientColor = NeonPink,
                    spotColor = NeonPurple
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(NeonViolet, NeonPurple, NeonPink))
                )
                .border(
                    width = 2.5.dp,
                    brush = Brush.linearGradient(listOf(Color(0xFFF5D0FE), NeonPink)),
                    shape = CircleShape
                )
                .clickable { onNavigate("voice") }
                .testTag("nav_voice_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Voice Assistant",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val faruColors = LocalFaruColors.current
    val tint = if (selected) NeonPink else faruColors.textMuted
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun ScriptAccentText(
    text: String,
    fontSize: TextUnit = 24.sp,
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = DancingScriptFontFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            lineHeight = (fontSize.value * 1.18f).sp
        ),
        color = color,
        modifier = modifier
    )
}

@Composable
fun SparkleBadge(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(NeonPurple.copy(alpha = 0.22f))
            .border(1.dp, NeonPink.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = NeonPink,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
    }
}
