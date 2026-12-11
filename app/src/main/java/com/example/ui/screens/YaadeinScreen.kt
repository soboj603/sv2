package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.automation.AutomationProposal
import com.example.automation.MayaAutomationEngine
import com.example.data.local.LearnedTaskEntity
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryEntity
import com.example.data.local.TaskHistoryEntity
import com.example.ui.components.MayaCircleIconButton
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaNeonPillButton
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.MintGlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun YaadeinScreen(
    memories: List<MemoryEntity>,
    learnedTasks: List<LearnedTaskEntity>,
    taskHistory: List<TaskHistoryEntity>,
    searchQuery: String,
    autoMemoryEnabled: Boolean,
    isTaskRunning: Boolean,
    taskOutput: String?,
    onSearchChange: (String) -> Unit,
    onToggleAutoMemory: (Boolean) -> Unit,
    onSaveMemory: (category: String, title: String, content: String, tags: String, editId: Long?) -> Unit,
    onTogglePin: (MemoryEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onAddLearnedTask: (title: String, desc: String, trigger: String, prompt: String, category: String) -> Unit,
    onRunTask: (LearnedTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearTaskHistory: () -> Unit,
    onTriggerAutomation: (AutomationProposal) -> Unit,
    onDismissTaskOutput: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Yaadein • AI Memory",
                        style = MaterialTheme.typography.headlineLarge,
                        color = mayaColors.textPrimary
                    )
                    Text(
                        text = "${memories.size} saved memories • ${learnedTasks.size} learned tasks",
                        style = MaterialTheme.typography.bodySmall,
                        color = mayaColors.cyanGlow
                    )
                }

                MayaCircleIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Add memory or workflow",
                    onClick = {
                        if (selectedTab == 1) showAddTaskDialog = true
                        else showAddMemoryDialog = true
                    },
                    testTag = "yaadein_add_button"
                )
            }

            // Auto-Memory Toggle Card
            MayaGlassCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Automatic Memory Learning",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mayaColors.textPrimary
                        )
                        Text(
                            text = "Only verified user facts & instructions are saved",
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.textSecondary
                        )
                    }
                    Switch(
                        checked = autoMemoryEnabled,
                        onCheckedChange = onToggleAutoMemory,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = mayaColors.onAccent,
                            checkedTrackColor = mayaColors.cyanGlow
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3 Section Tabs: Memories | Learned Tasks | History
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Memories", "Learned Tasks", "History").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) mayaColors.cyanGlow else mayaColors.glassFill)
                            .border(1.dp, if (active) mayaColors.cyanGlow else mayaColors.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) mayaColors.onAccent else mayaColors.textSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text("Search saved memories...", color = mayaColors.textMuted)
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = mayaColors.cyanGlow)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = mayaColors.cyanGlow,
                        unfocusedBorderColor = mayaColors.glassBorder,
                        focusedTextColor = mayaColors.textPrimary,
                        unfocusedTextColor = mayaColors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("yaadein_search_input")
                )
                Spacer(Modifier.height(10.dp))
            }

            if (isTaskRunning) {
                MayaGlassCard(borderColor = mayaColors.cyanGlow) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = mayaColors.cyanGlow, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Running learned workflow...", color = mayaColors.textPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("yaadein_list"),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (memories.isEmpty()) {
                            item {
                                MayaGlassCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = mayaColors.cyanGlow)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "No memories stored yet. Tap + to add personal info, preferences, or instructions.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mayaColors.textSecondary
                                        )
                                    }
                                }
                            }
                        } else {
                            items(memories, key = { it.id }) { mem ->
                                MayaGlassCard(contentPadding = PaddingValues(14.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = mem.category.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = mayaColors.cyanGlow
                                                )
                                                Text(
                                                    text = mem.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = mayaColors.textPrimary
                                                )
                                            }
                                            Row {
                                                IconButton(onClick = { onTogglePin(mem) }) {
                                                    Icon(
                                                        imageVector = if (mem.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = "Pin memory",
                                                        tint = if (mem.isPinned) mayaColors.cyanGlow else mayaColors.textMuted,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                IconButton(onClick = { editingMemory = mem }) {
                                                    Icon(
                                                        Icons.Filled.Edit,
                                                        contentDescription = "Edit memory",
                                                        tint = mayaColors.textSecondary,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                                    Icon(
                                                        Icons.Filled.Delete,
                                                        contentDescription = "Delete memory",
                                                        tint = mayaColors.textMuted,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = mem.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mayaColors.textSecondary
                                        )
                                        if (mem.tags.isNotBlank()) {
                                            Text(
                                                text = "#${mem.tags.replace(",", " #")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mayaColors.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        items(learnedTasks, key = { it.id }) { task ->
                            MayaGlassCard(contentPadding = PaddingValues(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mayaColors.cyanGlow
                                            )
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = mayaColors.textPrimary
                                            )
                                        }
                                        IconButton(onClick = { onDeleteTask(task.id) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete workflow", tint = mayaColors.textMuted)
                                        }
                                    }
                                    Text(
                                        text = task.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mayaColors.textSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Runs: ${task.runCount} • Trigger: ${task.triggerPhrase}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaColors.textMuted,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        MayaNeonPillButton(
                                            text = "Run",
                                            icon = Icons.Filled.PlayArrow,
                                            enabled = !isTaskRunning,
                                            onClick = { onRunTask(task) },
                                            testTag = "run_task_${task.id}"
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Supported System & App Actions",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mayaColors.cyanGlow,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(MayaAutomationEngine.quickSupportedActions, key = { it.id }) { action ->
                            MayaGlassCard(contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(action.title, style = MaterialTheme.typography.titleSmall, color = mayaColors.textPrimary)
                                        Text(action.subtitle, style = MaterialTheme.typography.bodySmall, color = mayaColors.textSecondary)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    MayaNeonPillButton(
                                        text = "Launch",
                                        onClick = { onTriggerAutomation(action.proposal) },
                                        testTag = "automation_action_${action.id}"
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (taskHistory.isEmpty()) {
                            item {
                                MayaGlassCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.History, contentDescription = null, tint = mayaColors.cyanGlow)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "No workflows executed yet. Run any learned task to see real history here.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mayaColors.textSecondary
                                        )
                                    }
                                }
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = onClearTaskHistory) {
                                        Text("Clear History", color = mayaColors.cyanGlow)
                                    }
                                }
                            }
                            items(taskHistory, key = { it.id }) { entry ->
                                val timeText = remember(entry.executedAt) {
                                    SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(entry.executedAt))
                                }
                                MayaGlassCard(contentPadding = PaddingValues(14.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = entry.taskTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = mayaColors.textPrimary
                                            )
                                            Text(
                                                text = entry.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.status == "SUCCESS") MintGlow else Color(0xFFFF6384)
                                            )
                                        }
                                        Text(
                                            text = entry.outputSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mayaColors.textSecondary
                                        )
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaColors.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMemoryDialog || editingMemory != null) {
        MemoryEditorDialog(
            initial = editingMemory,
            onDismiss = {
                showAddMemoryDialog = false
                editingMemory = null
            },
            onSave = { cat, title, content, tags ->
                onSaveMemory(cat, title, content, tags, editingMemory?.id)
                showAddMemoryDialog = false
                editingMemory = null
            }
        )
    }

    if (showAddTaskDialog) {
        AddLearnedTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, desc, trigger, prompt, category ->
                onAddLearnedTask(title, desc, trigger, prompt, category)
                showAddTaskDialog = false
            }
        )
    }

    if (taskOutput != null) {
        AlertDialog(
            onDismissRequest = onDismissTaskOutput,
            title = { Text("Workflow Output") },
            text = { Text(taskOutput) },
            confirmButton = {
                TextButton(onClick = onDismissTaskOutput) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemoryEditorDialog(
    initial: MemoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf(initial?.category ?: MemoryCategory.PERSONAL.name) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var tags by remember { mutableStateOf(initial?.tags ?: "") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Save New Memory" else "Edit Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        MemoryCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label) },
                                onClick = {
                                    category = cat.name
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Memory Details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && content.isNotBlank(),
                onClick = { onSave(category, title, content, tags) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddLearnedTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Workflow") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Teach Maya a New Workflow") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Workflow Name") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger Phrase") })
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("AI Instruction Prompt") }, minLines = 2)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && prompt.isNotBlank(),
                onClick = { onSave(title, desc, trigger, prompt, category) }
            ) {
                Text("Save Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
