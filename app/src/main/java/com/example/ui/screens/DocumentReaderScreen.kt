package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.data.UploadedDocumentRecord
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.LocalFaruColors
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.util.LoadedDocument
import com.example.util.loadDocumentFromUri
import kotlinx.coroutines.launch

@Composable
fun DocumentReaderScreen(
    activeDoc: LoadedDocument?,
    summaryState: UiState<String>?,
    qaHistory: List<Pair<String, String>>,
    isAnswering: Boolean,
    savedDocsState: UiState<List<UploadedDocumentRecord>>,
    onBack: () -> Unit,
    onLoadDocument: (LoadedDocument) -> Unit,
    onOpenSavedDoc: (UploadedDocumentRecord) -> Unit,
    onDeleteSavedDoc: (String) -> Unit,
    onSummarize: () -> Unit,
    onAskQuestion: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalFaruColors.current
    var question by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                loadDocumentFromUri(context, uri).onSuccess { loaded ->
                    onLoadDocument(loaded)
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Could not open document", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val savedDocs = (savedDocsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("docs_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Document Reader",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NeonGlowButton(
                    text = "Upload PDF or TXT",
                    icon = Icons.Filled.UploadFile,
                    onClick = { picker.launch(arrayOf("application/pdf", "text/plain")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_document_button")
                )
            }

            if (activeDoc != null) {
                item {
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Description, null, tint = NeonRose, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        activeDoc.fileName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${activeDoc.fileType} Document",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonPink
                                    )
                                }
                            }
                            Text(
                                text = activeDoc.extractedText.take(650) + if (activeDoc.extractedText.length > 650) "..." else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            NeonGlowButton(
                                text = if (summaryState is UiState.Loading) "Summarizing..." else "AI Summarize",
                                icon = Icons.Filled.AutoAwesome,
                                enabled = summaryState !is UiState.Loading,
                                onClick = onSummarize,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("summarize_doc_button")
                            )
                        }
                    }
                }

                when (summaryState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = NeonPink)
                        }
                    }
                    is UiState.Success -> item {
                        NeonGlassCard(
                            borderColors = listOf(NeonPink, NeonPurple),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    "AI Summary",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NeonPink
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    summaryState.data,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    is UiState.Error -> item {
                        Text(
                            summaryState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    null -> {}
                }

                if (qaHistory.isNotEmpty()) {
                    items(qaHistory) { (q, a) ->
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Q: $q", style = MaterialTheme.typography.labelLarge, color = NeonPurple)
                                Text("A: $a", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            if (savedDocs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Recent Documents",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textMuted
                    )
                }
                items(savedDocs, key = { it.id }) { doc ->
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        onClick = { onOpenSavedDoc(doc) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Description, null, tint = NeonRose, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    doc.fileName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (doc.summary.isNotBlank()) "${doc.fileType} • Summarized" else doc.fileType,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                            IconButton(onClick = { onDeleteSavedDoc(doc.id) }) {
                                Icon(Icons.Filled.DeleteOutline, "Delete document", tint = colors.textMuted)
                            }
                        }
                    }
                }
            }
        }

        if (activeDoc != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.navBarBg.copy(alpha = 0.94f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = question,
                    onValueChange = { question = it },
                    placeholder = { Text("Ask a question about this doc...", color = colors.textDim) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.assistantBubble,
                        unfocusedContainerColor = colors.assistantBubble,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = NeonPink
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .testTag("doc_question_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (question.isNotBlank() && !isAnswering) Brush.linearGradient(listOf(NeonViolet, NeonPurple, NeonPink))
                            else Brush.linearGradient(listOf(Color(0xFF392354), Color(0xFF392354)))
                        )
                        .clickable(enabled = question.isNotBlank() && !isAnswering) {
                            val q = question
                            question = ""
                            onAskQuestion(q)
                        }
                        .testTag("doc_ask_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAnswering) {
                        CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, "Ask question", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
