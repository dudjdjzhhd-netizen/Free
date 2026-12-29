package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatThread
import com.example.data.UiState
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HistoryScreen(
    chatsState: UiState<List<ChatThread>>,
    onOpenChat: (String) -> Unit,
    onNewChat: () -> Unit,
    onRenameChat: (String, String) -> Unit,
    onDeleteChat: (String) -> Unit
) {
    val colors = LocalFaruColors.current
    var searchQuery by remember { mutableStateOf("") }
    var chatToRename by remember { mutableStateOf<ChatThread?>(null) }
    var chatToDelete by remember { mutableStateOf<ChatThread?>(null) }

    val allChats = (chatsState as? UiState.Success)?.data.orEmpty()
    val filteredChats = remember(allChats, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allChats
        else allChats.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.lastMessagePreview.contains(q, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.History, null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Chat History",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search previous chats...", color = colors.textDim) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = NeonPink) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonPink,
                    unfocusedBorderColor = NeonPurple.copy(alpha = 0.5f),
                    focusedContainerColor = colors.cardBg,
                    unfocusedContainerColor = colors.cardBg,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            when (chatsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = NeonPink) }

                is UiState.Error -> Text(
                    chatsState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )

                is UiState.Success -> {
                    if (filteredChats.isEmpty()) {
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.ChatBubbleOutline, null, tint = NeonCyan, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    if (searchQuery.isBlank()) "No conversations yet" else "No matching chats",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Tap the button below to start a new chat with FARU AI.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 170.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredChats, key = { it.id }) { thread ->
                                val dateStr = remember(thread.updatedAt, thread.createdAt) {
                                    val ts = thread.updatedAt ?: thread.createdAt ?: Timestamp.now()
                                    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(ts.toDate())
                                }
                                NeonGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    onClick = { onOpenChat(thread.id) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                thread.title.ifBlank { "Conversation" },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                thread.lastMessagePreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                "$dateStr • ${thread.messageCount} msgs",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonPurple
                                            )
                                        }
                                        IconButton(onClick = { chatToRename = thread }) {
                                            Icon(Icons.Filled.Edit, "Rename chat", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { chatToDelete = thread }) {
                                            Icon(Icons.Filled.DeleteOutline, "Delete chat", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onNewChat,
            containerColor = NeonPurple,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("history_new_chat_fab")
        ) {
            Icon(Icons.Filled.AddComment, contentDescription = "New Chat")
        }
    }

    chatToRename?.let { thread ->
        var newTitle by remember(thread.id) { mutableStateOf(thread.title) }
        AlertDialog(
            onDismissRequest = { chatToRename = null },
            containerColor = colors.cardBg,
            title = { Text("Rename Conversation", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it.take(120) },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newTitle.isNotBlank(),
                    onClick = {
                        onRenameChat(thread.id, newTitle)
                        chatToRename = null
                    }
                ) { Text("Save", color = NeonPink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { chatToRename = null }) { Text("Cancel", color = colors.textMuted) }
            }
        )
    }

    chatToDelete?.let { thread ->
        AlertDialog(
            onDismissRequest = { chatToDelete = null },
            containerColor = colors.cardBg,
            title = { Text("Delete Conversation?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("\"${thread.title}\" and all its messages will be deleted permanently.", color = colors.textMuted) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteChat(thread.id)
                    chatToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { chatToDelete = null }) { Text("Cancel", color = colors.textMuted) }
            }
        )
    }
}
