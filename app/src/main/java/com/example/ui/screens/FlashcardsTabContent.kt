package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.CurriculumData
import com.example.data.Flashcard
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlashcardsTabContent(
    profile: UserProfile,
    flashcards: List<Flashcard>,
    isGeneratingCards: Boolean,
    onAddFlashcard: (subject: String, q: String, a: String, type: String) -> Unit,
    onGenerateAiFlashcards: (subject: String, topic: String, langCode: String) -> Unit,
    onToggleMastered: (Flashcard) -> Unit,
    onDeleteFlashcard: (String) -> Unit
) {
    val subjects = remember(profile.subjects, profile.studentClass, profile.stream) {
        (listOf("All") + profile.subjects.ifEmpty {
            CurriculumData.subjectsFor(profile.studentClass, profile.stream.orEmpty()).take(4)
        }).distinct()
    }
    var selectedSubject by remember { mutableStateOf("All") }
    var revisionMode by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAiGenDialog by remember { mutableStateOf(false) }

    val filtered = remember(flashcards, selectedSubject) {
        if (selectedSubject == "All") flashcards
        else flashcards.filter { it.subject.equals(selectedSubject, true) }
    }

    if (revisionMode && filtered.isNotEmpty()) {
        RevisionModeDeck(
            cards = filtered,
            onToggleMastered = onToggleMastered,
            onExit = { revisionMode = false }
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Card")
                    }
                    OutlinedButton(
                        onClick = { showAiGenDialog = true },
                        enabled = !isGeneratingCards,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        if (isGeneratingCards) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Cards")
                        }
                    }
                }
            }

            if (filtered.isNotEmpty()) {
                item {
                    val masteredCount = filtered.count { it.mastered }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { revisionMode = true },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Flip, null, tint = BrandBlue)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start Revision Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("$masteredCount of ${filtered.size} cards mastered", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Flip", style = MaterialTheme.typography.labelLarge, color = BrandBlue)
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjects) { subj ->
                        FilterChip(selected = selectedSubject == subj, onClick = { selectedSubject = subj }, label = { Text(subj) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Style,
                        title = "No flashcards yet",
                        subtitle = "Create custom Q&A, Definition, or Formula cards — or let AI generate 5 cards for any chapter.",
                        actionLabel = "Generate 5 AI Cards",
                        onAction = { showAiGenDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { card ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = BrandPurple.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${card.subject} • ${card.cardType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandPurple,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onToggleMastered(card) }) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Toggle mastered",
                                        tint = if (card.mastered) AccentEmerald else MaterialTheme.colorScheme.outline
                                    )
                                }
                                IconButton(onClick = { onDeleteFlashcard(card.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete card")
                                }
                            }
                            Text(card.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(card.answer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var subject by remember { mutableStateOf(subjects.drop(1).firstOrNull() ?: "Science") }
        var cardType by remember { mutableStateOf("Q&A") }
        var question by remember { mutableStateOf("") }
        var answer by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Q&A", "Definition", "Formula").forEach { t ->
                            FilterChip(selected = cardType == t, onClick = { cardType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Front (Question / Term)") }, minLines = 2)
                    OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("Back (Answer / Formula)") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddFlashcard(subject, question, answer, cardType)
                        showAddDialog = false
                    },
                    enabled = question.isNotBlank() && answer.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAiGenDialog) {
        var subject by remember { mutableStateOf(subjects.drop(1).firstOrNull() ?: "Science") }
        var topic by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAiGenDialog = false },
            title = { Text("Generate 5 AI Flashcards") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic / Chapter") }, placeholder = { Text("e.g., Algebra Formulas") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onGenerateAiFlashcards(subject, topic.ifBlank { "$subject Key Concepts" }, profile.tutorLanguage)
                        showAiGenDialog = false
                    }
                ) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showAiGenDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun RevisionModeDeck(
    cards: List<Flashcard>,
    onToggleMastered: (Flashcard) -> Unit,
    onExit: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val card = cards[index.coerceIn(0, cards.lastIndex)]

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Card ${index + 1} of ${cards.size}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onExit) { Text("Done") }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(28.dp))
                .clickable { flipped = !flipped },
            shape = RoundedCornerShape(28.dp),
            color = if (flipped) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
            shadowElevation = 6.dp
        ) {
            AnimatedContent(targetState = flipped, label = "card_flip") { showBack ->
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (showBack) "ANSWER" else "${card.subject.uppercase()} • ${card.cardType.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (showBack) card.answer else card.question,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Text("Tap card to flip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onToggleMastered(card) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (card.mastered) "Mastered!" else "Mark as Mastered")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(
                    onClick = { if (index > 0) { index -= 1; flipped = false } },
                    enabled = index > 0,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Prev")
                }
                OutlinedButton(
                    onClick = { if (index < cards.lastIndex) { index += 1; flipped = false } },
                    enabled = index < cards.lastIndex,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Next")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
