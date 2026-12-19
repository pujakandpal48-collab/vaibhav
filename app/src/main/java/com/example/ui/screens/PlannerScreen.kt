package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.CurriculumData
import com.example.data.FirestoreRepository
import com.example.data.StudyTask
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerScreen(
    profile: UserProfile,
    tasks: List<StudyTask>,
    onAddTask: (
        title: String,
        description: String?,
        subject: String,
        dueDate: String,
        dueTime: String?,
        priority: String,
        taskType: String,
        durationMinutes: Int,
        reminderEnabled: Boolean
    ) -> Unit,
    onToggleComplete: (StudyTask) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var viewMode by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val todayKey = remember { FirestoreRepository.todayKey() }
    val filteredTasks = remember(tasks, viewMode, todayKey) {
        when (viewMode) {
            "Today" -> tasks.filter { it.dueDate == todayKey }
            "Homework" -> tasks.filter { it.taskType == "Homework" }
            "Exam Prep" -> tasks.filter { it.taskType == "Exam Prep" }
            else -> tasks
        }
    }
    val completedCount = tasks.count { it.completed }
    val progress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("planner_add_task_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add study task")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Study Planner & Timetable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("$completedCount of ${tasks.size} tasks completed", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(7.dp))
                        )
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Today", "Homework", "Exam Prep").forEach { mode ->
                        FilterChip(selected = viewMode == mode, onClick = { viewMode = mode }, label = { Text(mode) })
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EventNote,
                        title = "No tasks scheduled",
                        subtitle = "Plan daily study blocks, homework deadlines, and exam preparation plans.",
                        actionLabel = "Add Study Task",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    val priorityColor = when (task.priority) {
                        "High" -> AccentCoral
                        "Low" -> AccentEmerald
                        else -> AccentAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleComplete(task) }) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (task.completed) "Mark incomplete" else "Mark completed",
                                    tint = if (task.completed) AccentEmerald else MaterialTheme.colorScheme.outline
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else null
                                )
                                Text(
                                    text = "${task.subject} • ${task.taskType} • ${task.dueDate}${if (!task.dueTime.isNullOrBlank()) " ${task.dueTime}" else ""} • ${task.durationMinutes}m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                    Surface(color = priorityColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            task.priority,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = priorityColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (task.reminderEnabled) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog) {
        val defaultSubjects = profile.subjects.ifEmpty { CurriculumData.subjectsFor(profile.studentClass, profile.stream.orEmpty()).take(4) }
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf(defaultSubjects.firstOrNull() ?: "Mathematics") }
        var dueDate by remember { mutableStateOf(todayKey) }
        var priority by remember { mutableStateOf("Medium") }
        var taskType by remember { mutableStateOf("Study") }
        var duration by remember { mutableIntStateOf(30) }
        var reminder by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Study Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title *") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Notes (optional)") }, maxLines = 2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Study", "Homework", "Exam Prep", "Revision").forEach { t ->
                            FilterChip(selected = taskType == t, onClick = { taskType = t }, label = { Text(t) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Low", "Medium", "High").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60).forEach { m ->
                            FilterChip(selected = duration == m, onClick = { duration = m }, label = { Text("${m}m") })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Study reminder", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = reminder, onCheckedChange = { reminder = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTask(title, description.ifBlank { null }, subject, dueDate, null, priority, taskType, duration, reminder)
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
