package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.local.DocumentNoteEntity
import com.example.ui.ScanUiState
import com.example.ui.TerminalEntry
import com.example.ui.components.MayaCircleIconButton
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaNeonPillButton
import com.example.ui.components.MayaSubscreenHeader
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.RoseError

@Composable
fun AiPromptWorkspaceScreen(
    title: String,
    subtitle: String,
    hint: String,
    quickChips: List<String>,
    toolOutput: String?,
    isLoading: Boolean,
    error: String?,
    onRunPrompt: (String) -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val clipboard = LocalClipboardManager.current
    var promptText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(title = title, subtitle = subtitle, onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            placeholder = { Text(hint, color = mayaColors.textMuted) },
                            minLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = mayaColors.cyanGlow,
                                unfocusedBorderColor = mayaColors.glassBorder,
                                focusedTextColor = mayaColors.textPrimary,
                                unfocusedTextColor = mayaColors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            MayaNeonPillButton(
                                text = "Generate",
                                icon = Icons.Filled.PlayArrow,
                                enabled = !isLoading && promptText.isNotBlank(),
                                onClick = { onRunPrompt(promptText) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Quick Templates", style = MaterialTheme.typography.labelLarge, color = mayaColors.cyanGlow)
                    quickChips.forEach { preset ->
                        MayaGlassCard(
                            onClick = {
                                promptText = preset
                                onRunPrompt(preset)
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(preset, style = MaterialTheme.typography.bodyMedium, color = mayaColors.textPrimary)
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    MayaGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = mayaColors.cyanGlow, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Generating with Maya AI...", color = mayaColors.textPrimary)
                        }
                    }
                }
            }

            if (!error.isNullOrBlank()) {
                item {
                    MayaGlassCard(borderColor = RoseError) {
                        Text(error, color = RoseError, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (!toolOutput.isNullOrBlank()) {
                item {
                    MayaGlassCard(borderColor = mayaColors.cyanGlow.copy(alpha = 0.6f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Maya Output", style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                                IconButton(onClick = { clipboard.setText(AnnotatedString(toolOutput)) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy output", tint = mayaColors.cyanGlow)
                                }
                            }
                            Text(toolOutput, style = MaterialTheme.typography.bodyMedium, color = mayaColors.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentsWorkspaceScreen(
    documents: List<DocumentNoteEntity>,
    isLoading: Boolean,
    error: String?,
    onSaveDocument: (String, String, String) -> Unit,
    onDeleteDocument: (Long) -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "Documents",
            subtitle = "AI Summarized Notes & Drafts",
            onBack = onBack,
            trailingAction = {
                MayaCircleIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "New document",
                    onClick = { showAddDialog = true }
                )
            }
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) {
                item {
                    MayaGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = mayaColors.cyanGlow)
                            Spacer(Modifier.width(10.dp))
                            Text("Summarizing & saving document...", color = mayaColors.textPrimary)
                        }
                    }
                }
            }
            if (!error.isNullOrBlank()) {
                item {
                    MayaGlassCard(borderColor = RoseError) {
                        Text(error, color = RoseError, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (documents.isEmpty()) {
                item {
                    MayaGlassCard {
                        Text(
                            "No documents yet. Tap + to draft a note or paste text for Maya to summarize and store.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaColors.textSecondary
                        )
                    }
                }
            } else {
                items(documents, key = { it.id }) { doc ->
                    MayaGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                                IconButton(onClick = { onDeleteDocument(doc.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete doc", tint = mayaColors.textMuted)
                                }
                            }
                            Text(
                                text = "Summary: ${doc.summary}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mayaColors.textPrimary
                            )
                            Text(
                                text = doc.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = mayaColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Document") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title") })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") }, minLines = 4)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && content.isNotBlank(),
                    onClick = {
                        onSaveDocument(title, content, "Note")
                        showAddDialog = false
                    }
                ) { Text("Save & Summarize") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun MyPhotosWorkspaceScreen(
    scanUiState: ScanUiState,
    onAnalyzeBitmap: (Bitmap, String, String?) -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val context = LocalContext.current
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = try {
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, _, _ ->
                        d.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val ratio = minOf(1280f / raw.width, 1280f / raw.height, 1f)
                Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt(), (raw.height * ratio).toInt(), true)
            } catch (_: Exception) {
                null
            }
            if (bmp != null) {
                previewBitmap = bmp
                onAnalyzeBitmap(bmp, "My Photos", "Describe this photo in detail and extract any visible text.")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "My Photos",
            subtitle = "Zero-Permission Photo Picker & AI Vision",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MayaGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Select any photo privately using Android Photo Picker to analyze objects, translate text, or extract notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaColors.textSecondary
                        )
                        MayaNeonPillButton(
                            text = "Select Photo",
                            icon = Icons.Filled.PhotoLibrary,
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                }
            }

            previewBitmap?.let { bmp ->
                item {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }
            }

            when (scanUiState) {
                is ScanUiState.Analyzing -> item {
                    MayaGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = mayaColors.cyanGlow)
                            Spacer(Modifier.width(10.dp))
                            Text("Analyzing photo...", color = mayaColors.textPrimary)
                        }
                    }
                }
                is ScanUiState.Success -> item {
                    MayaGlassCard(borderColor = mayaColors.cyanGlow) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(scanUiState.scan.detectedType, style = MaterialTheme.typography.titleMedium, color = mayaColors.cyanGlow)
                            Text(scanUiState.scan.aiSummary, style = MaterialTheme.typography.bodyMedium, color = mayaColors.textPrimary)
                            if (scanUiState.scan.extractedText.isNotBlank()) {
                                Text("Detected Text: ${scanUiState.scan.extractedText}", style = MaterialTheme.typography.bodySmall, color = mayaColors.textSecondary)
                            }
                        }
                    }
                }
                is ScanUiState.Error -> item {
                    MayaGlassCard(borderColor = RoseError) {
                        Text(scanUiState.message, color = RoseError)
                    }
                }
                ScanUiState.Idle -> {}
            }
        }
    }
}

@Composable
fun TerminalWorkspaceScreen(
    logs: List<TerminalEntry>,
    isLoading: Boolean,
    onExecuteCommand: (String) -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var command by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MayaSubscreenHeader(
            title = "Maya Terminal",
            subtitle = "Local Commands (/help, /memories, /rules) + AI CLI",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(mayaColors.terminalBg)
                    .border(1.dp, mayaColors.glassBorder, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs) { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "maya@android:~$ ${entry.command}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.cyanGlow
                        )
                        Text(
                            text = entry.output,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.isError) RoseError else mayaColors.terminalText
                        )
                    }
                }
                if (isLoading) {
                    item {
                        Text(
                            text = "Executing...",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.cyanGlow
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    placeholder = { Text("Type /help or any prompt...", color = mayaColors.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = mayaColors.cyanGlow,
                        unfocusedBorderColor = mayaColors.glassBorder,
                        focusedTextColor = mayaColors.textPrimary,
                        unfocusedTextColor = mayaColors.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                MayaCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Execute command",
                    onClick = {
                        if (command.isNotBlank()) {
                            onExecuteCommand(command)
                            command = ""
                        }
                    }
                )
            }
        }
    }
}
