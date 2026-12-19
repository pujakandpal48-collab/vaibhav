package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.core.CurriculumData
import com.example.data.GeneratedQuiz
import com.example.data.QuizResult
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.viewmodel.QuizGenState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizzesTabContent(
    profile: UserProfile,
    quizGenState: QuizGenState,
    quizResults: List<QuizResult>,
    onGenerateQuiz: (subject: String, chapter: String, difficulty: String, count: Int, langCode: String) -> Unit,
    onResetQuiz: () -> Unit,
    onRecordQuizResult: (title: String, subject: String, chapter: String, difficulty: String, score: Int, total: Int, durationSec: Int) -> Unit,
    onReport: (String, String?, String) -> Unit
) {
    val subjects = remember(profile.subjects, profile.studentClass, profile.stream) {
        profile.subjects.ifEmpty { CurriculumData.subjectsFor(profile.studentClass, profile.stream.orEmpty()).take(4) }
    }
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull() ?: "Science") }
    var chapter by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("Medium") }
    var questionCount by remember { mutableIntStateOf(5) }
    var useTimer by remember { mutableStateOf(true) }
    var showReport by remember { mutableStateOf(false) }

    when (quizGenState) {
        is QuizGenState.Ready -> {
            ActiveQuizRunner(
                quiz = quizGenState.quiz,
                timerEnabled = useTimer,
                onFinish = { scorePct, elapsedSec ->
                    onRecordQuizResult(
                        quizGenState.quiz.title,
                        quizGenState.quiz.subject,
                        quizGenState.quiz.chapter,
                        quizGenState.quiz.difficulty,
                        scorePct,
                        quizGenState.quiz.questions.size,
                        elapsedSec
                    )
                },
                onExit = onResetQuiz,
                onReport = { showReport = true }
            )
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Quiz, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("AI Practice Quiz Builder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Practice Class ${profile.studentClass} MCQs with instant explanations — never affects school grades.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text("Subject", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(subjects) { subj ->
                                    FilterChip(selected = selectedSubject == subj, onClick = { selectedSubject = subj }, label = { Text(subj) })
                                }
                            }

                            OutlinedTextField(
                                value = chapter,
                                onValueChange = { chapter = it },
                                label = { Text("Chapter / Topic (optional)") },
                                placeholder = { Text("e.g., Force & Laws of Motion") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Difficulty & Questions", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Easy", "Medium", "Hard").forEach { d ->
                                    FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                                }
                                listOf(3, 5, 8).forEach { c ->
                                    FilterChip(selected = questionCount == c, onClick = { questionCount = c }, label = { Text("$c Qs") })
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Enable Countdown Timer", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = useTimer, onCheckedChange = { useTimer = it })
                            }

                            if (quizGenState is QuizGenState.Error) {
                                Text(quizGenState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }

                            Button(
                                onClick = {
                                    onGenerateQuiz(selectedSubject, chapter.trim(), difficulty, questionCount, profile.tutorLanguage)
                                },
                                enabled = quizGenState !is QuizGenState.Loading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_quiz_button")
                            ) {
                                if (quizGenState is QuizGenState.Loading) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Generating Quiz…")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Start Practice Quiz")
                                }
                            }
                        }
                    }
                }

                item { SectionHeader(title = "Previous Quiz History") }

                if (quizResults.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Quiz,
                            title = "No quiz attempts yet",
                            subtitle = "Start your first AI practice quiz above to track accuracy and explanations here."
                        )
                    }
                } else {
                    items(quizResults, key = { it.id }) { res ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.quizTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${res.subject} • ${res.difficulty} • ${res.totalQuestions} Qs • ${res.durationSeconds}s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${res.score}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.score >= 70) AccentEmerald else if (res.score >= 45) AccentAmber else AccentCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReport) {
        ReportContentDialog(
            targetType = "Quiz",
            onSubmit = { reason -> onReport("Quiz", null, reason) },
            onDismiss = { showReport = false }
        )
    }
}

@Composable
private fun ActiveQuizRunner(
    quiz: GeneratedQuiz,
    timerEnabled: Boolean,
    onFinish: (scorePct: Int, elapsedSeconds: Int) -> Unit,
    onExit: () -> Unit,
    onReport: () -> Unit
) {
    val total = quiz.questions.size
    val totalTime = (total * 45).coerceAtLeast(60)
    var secondsLeft by remember { mutableIntStateOf(totalTime) }
    var submitted by remember { mutableStateOf(false) }
    var savedResult by remember { mutableStateOf(false) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }

    LaunchedEffect(submitted, timerEnabled) {
        if (!submitted && timerEnabled) {
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft -= 1
            }
            if (secondsLeft == 0) submitted = true
        }
    }

    val correctCount = remember(submitted, selectedAnswers.toMap()) {
        quiz.questions.indices.count { i -> selectedAnswers[i] == quiz.questions[i].correctIndex }
    }
    val scorePct = if (total == 0) 0 else ((correctCount * 100f) / total).toInt()

    LaunchedEffect(submitted) {
        if (submitted && !savedResult) {
            savedResult = true
            onFinish(scorePct, (totalTime - secondsLeft).coerceAtLeast(5))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("AI Practice Quiz • ${quiz.difficulty}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (timerEnabled && !submitted) {
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        IconButton(onClick = onReport) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Report quiz")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { selectedAnswers.size.toFloat() / total.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }

        if (submitted) {
            item {
                Surface(
                    color = if (scorePct >= 70) AccentEmerald.copy(alpha = 0.14f) else AccentAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = if (scorePct >= 70) AccentEmerald else AccentAmber, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("You scored $correctCount / $total ($scorePct%)", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Saved to your quiz history. Review the explanations below!", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        items(quiz.questions.indices.toList()) { qIdx ->
            val q = quiz.questions[qIdx]
            val chosen = selectedAnswers[qIdx]
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Q${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    q.options.forEachIndexed { oIdx, opt ->
                        val isChosen = chosen == oIdx
                        val isCorrect = oIdx == q.correctIndex
                        val bg = when {
                            submitted && isCorrect -> AccentEmerald.copy(alpha = 0.18f)
                            submitted && isChosen && !isCorrect -> AccentCoral.copy(alpha = 0.18f)
                            isChosen -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                        val borderColor = when {
                            submitted && isCorrect -> AccentEmerald
                            submitted && isChosen && !isCorrect -> AccentCoral
                            isChosen -> MaterialTheme.colorScheme.primary
                            else -> Color.Transparent
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !submitted) { selectedAnswers[qIdx] = oIdx }
                                .border(1.5.dp, borderColor, RoundedCornerShape(12.dp)),
                            color = bg
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                    }
                    if (submitted && q.explanation.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Explanation: ${q.explanation}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onExit, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(50.dp)) {
                    Text(if (submitted) "Done" else "Exit")
                }
                if (!submitted) {
                    Button(
                        onClick = { submitted = true },
                        enabled = selectedAnswers.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Submit Quiz")
                    }
                }
            }
        }
    }
}
