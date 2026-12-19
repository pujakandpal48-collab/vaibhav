package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Flashcard
import com.example.data.QuizResult
import com.example.data.StudyLog
import com.example.data.StudyTask
import com.example.data.UserProfile
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandPurple
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    profile: UserProfile,
    studyLogs: List<StudyLog>,
    tasks: List<StudyTask>,
    quizResults: List<QuizResult>,
    flashcards: List<Flashcard>,
    onLogStudy: (subject: String, minutes: Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showLogDialog by remember { mutableStateOf(false) }

    val totalStudyMinutes = remember(studyLogs, profile.totalStudyMinutes) {
        maxOf(profile.totalStudyMinutes, studyLogs.sumOf { it.minutes })
    }
    val completedTasks = remember(tasks) { tasks.count { it.completed } }
    val avgQuizScore = remember(quizResults) {
        if (quizResults.isEmpty()) 0 else quizResults.map { it.score }.average().toInt()
    }
    val masteredCards = remember(flashcards) { flashcards.count { it.mastered } }

    val last7Days = remember(studyLogs) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance()
        (6 downTo 0).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -offset)
            val key = fmt.format(c.time)
            val label = dayFmt.format(c.time)
            val mins = studyLogs.filter { it.dateKey == key }.sumOf { it.minutes }
            label to mins
        }
    }

    val subjectMinutes = remember(studyLogs) {
        studyLogs.groupBy { it.subject }
            .mapValues { (_, logs) -> logs.sumOf { it.minutes } }
            .toList()
            .sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Progress & Analytics", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { showLogDialog = true }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log Time")
                }
            }
        }

        // KPI Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Icons.Rounded.Timer, "${totalStudyMinutes}m", "Study Time", BrandBlue, Modifier.weight(1f))
                StatCard(Icons.Rounded.CheckCircle, "$completedTasks", "Tasks Done", AccentEmerald, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Icons.Rounded.Quiz, if (quizResults.isEmpty()) "—" else "$avgQuizScore%", "Avg Quiz", BrandPurple, Modifier.weight(1f))
                StatCard(Icons.Rounded.Style, "$masteredCards/${flashcards.size}", "Cards Mastered", AccentAmber, Modifier.weight(1f))
            }
        }

        // Weekly Activity Bar Chart (Custom Compose Canvas)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Weekly Study Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Minutes logged over the past 7 days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    val maxMins = maxOf(profile.dailyStudyGoalMinutes, last7Days.maxOfOrNull { it.second } ?: 60, 1)
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        val barCount = last7Days.size
                        val slotW = size.width / barCount
                        val barW = slotW * 0.54f
                        last7Days.forEachIndexed { idx, (_, mins) ->
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            val h = (mins.toFloat() / maxMins) * size.height
                            if (h > 0f) {
                                drawRoundRect(
                                    color = if (mins >= profile.dailyStudyGoalMinutes) AccentEmerald else BrandBlue,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        last7Days.forEach { (label, mins) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${mins}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Subject-Wise Progress
        item {
            SectionHeader(title = "Subject-Wise Time")
            Spacer(Modifier.height(8.dp))
            if (subjectMinutes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Complete a quiz, finish a planner task, or tap 'Log Time' to see your subject breakdown.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val maxSubj = subjectMinutes.maxOf { it.second }.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    subjectMinutes.forEach { (subj, mins) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(subj, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("$mins min", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { mins.toFloat() / maxSubj },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(7.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Learning Goals
        item {
            SectionHeader(title = "Active Learning Goals")
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                profile.learningGoals.forEach { g ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(g, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var subject by remember { mutableStateOf(profile.subjects.firstOrNull() ?: "Mathematics") }
        var mins by remember { mutableIntStateOf(30) }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log Study Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60, 90).forEach { m ->
                            FilterChip(selected = mins == m, onClick = { mins = m }, label = { Text("${m}m") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onLogStudy(subject, mins); showLogDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
