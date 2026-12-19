package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurriculumData
import com.example.data.ContentReport
import com.example.data.StudyNote
import com.example.data.UserProfile
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    students: List<UserProfile>,
    notes: List<StudyNote>,
    reports: List<ContentReport>,
    onPublishNote: (
        title: String,
        subject: String,
        chapter: String,
        topic: String?,
        studentClass: Int,
        board: String,
        noteType: String,
        content: String,
        pdfUrl: String?
    ) -> Unit,
    onDeleteNote: (String) -> Unit,
    onUpdateReportStatus: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    if (!isAdmin) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Access Denied", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Only authorized administrators can access the Admin Dashboard.")
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBack) { Text("Go Back") }
        }
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    var showAddNote by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Admin Dashboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { showAddNote = true }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("Note")
            }
        }

        SecondaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Notes (${notes.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Students (${students.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Reports (${reports.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> items(notes, key = { it.id }) { note ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Class ${note.studentClass} • ${note.subject} • ${note.chapter}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note")
                            }
                        }
                    }
                }
                1 -> items(students, key = { it.id }) { st ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(st.fullName.ifBlank { "Student" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${st.email} • Class ${st.studentClass} (${st.board})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                2 -> items(reports, key = { it.id }) { rep ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(rep.targetType, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                                Text(
                                    rep.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rep.status == "Resolved") AccentEmerald else AccentAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onUpdateReportStatus(rep.id, "Reviewed") }) { Text("Mark Reviewed") }
                                Button(onClick = { onUpdateReportStatus(rep.id, "Resolved") }) { Text("Resolve") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddNote) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Science") }
        var chapter by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var studentClass by remember { mutableIntStateOf(10) }
        var board by remember { mutableStateOf("CBSE") }
        var noteType by remember { mutableStateOf("Notes") }
        var content by remember { mutableStateOf("") }
        var pdfUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddNote = false },
            title = { Text("Publish Official Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true)
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter *") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic (optional)") }, singleLine = true)
                    Text("Class: $studentClass", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(5, 6, 7, 8, 9, 10, 11, 12).forEach { c ->
                            FilterChip(selected = studentClass == c, onClick = { studentClass = c }, label = { Text("$c") })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CurriculumData.boards.forEach { b ->
                            FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Notes", "Revision", "Important Questions", "PDF Material").forEach { t ->
                            FilterChip(selected = noteType == t, onClick = { noteType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Verified Content *") }, minLines = 3, maxLines = 5)
                    OutlinedTextField(value = pdfUrl, onValueChange = { pdfUrl = it }, label = { Text("PDF URL (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPublishNote(title, subject, chapter, topic.ifBlank { null }, studentClass, board, noteType, content, pdfUrl.ifBlank { null })
                        showAddNote = false
                    },
                    enabled = title.isNotBlank() && chapter.isNotBlank() && content.isNotBlank()
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAddNote = false }) { Text("Cancel") } }
        )
    }
}
