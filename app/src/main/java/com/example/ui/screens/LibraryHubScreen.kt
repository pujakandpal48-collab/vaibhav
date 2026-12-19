package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppTranslations
import com.example.core.CurriculumData
import com.example.data.Flashcard
import com.example.data.NoteBookmark
import com.example.data.QuizResult
import com.example.data.StudyNote
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandPurple
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.QuizGenState

@Composable
fun LibraryHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    profile: UserProfile,
    notes: List<StudyNote>,
    bookmarks: List<NoteBookmark>,
    studyGuideState: AiTaskState,
    quizGenState: QuizGenState,
    quizResults: List<QuizResult>,
    flashcards: List<Flashcard>,
    isGeneratingCards: Boolean,
    onToggleBookmark: (String, Boolean) -> Unit,
    onMarkNoteViewed: (String) -> Unit,
    onGenerateStudyGuide: (subject: String, chapter: String, langCode: String) -> Unit,
    onClearStudyGuide: () -> Unit,
    onGenerateQuiz: (subject: String, chapter: String, difficulty: String, count: Int, langCode: String) -> Unit,
    onResetQuiz: () -> Unit,
    onRecordQuizResult: (title: String, subject: String, chapter: String, difficulty: String, score: Int, total: Int, durationSec: Int) -> Unit,
    onAddFlashcard: (subject: String, q: String, a: String, type: String) -> Unit,
    onGenerateAiFlashcards: (subject: String, topic: String, langCode: String) -> Unit,
    onToggleCardMastered: (Flashcard) -> Unit,
    onDeleteFlashcard: (String) -> Unit,
    onReport: (targetType: String, targetId: String?, reason: String) -> Unit
) {
    val strings = remember(profile.appLanguage) { AppTranslations.stringsFor(profile.appLanguage) }
    val tabs = listOf(strings.notesLibrary.substringBefore(" "), "Quizzes", "Flashcards")

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedTab.coerceIn(0, 2)) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { onSelectTab(idx) },
                    text = { Text(title, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("library_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> NotesTabContent(
                profile = profile,
                notes = notes,
                bookmarks = bookmarks,
                studyGuideState = studyGuideState,
                onToggleBookmark = onToggleBookmark,
                onMarkNoteViewed = onMarkNoteViewed,
                onGenerateStudyGuide = onGenerateStudyGuide,
                onClearStudyGuide = onClearStudyGuide,
                onReport = onReport
            )
            1 -> QuizzesTabContent(
                profile = profile,
                quizGenState = quizGenState,
                quizResults = quizResults,
                onGenerateQuiz = onGenerateQuiz,
                onResetQuiz = onResetQuiz,
                onRecordQuizResult = onRecordQuizResult,
                onReport = onReport
            )
            else -> FlashcardsTabContent(
                profile = profile,
                flashcards = flashcards,
                isGeneratingCards = isGeneratingCards,
                onAddFlashcard = onAddFlashcard,
                onGenerateAiFlashcards = onGenerateAiFlashcards,
                onToggleMastered = onToggleCardMastered,
                onDeleteFlashcard = onDeleteFlashcard
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotesTabContent(
    profile: UserProfile,
    notes: List<StudyNote>,
    bookmarks: List<NoteBookmark>,
    studyGuideState: AiTaskState,
    onToggleBookmark: (String, Boolean) -> Unit,
    onMarkNoteViewed: (String) -> Unit,
    onGenerateStudyGuide: (String, String, String) -> Unit,
    onClearStudyGuide: () -> Unit,
    onReport: (String, String?, String) -> Unit
) {
    val subjects = remember(profile.subjects, profile.studentClass, profile.stream) {
        (listOf("All") + profile.subjects.ifEmpty {
            CurriculumData.subjectsFor(profile.studentClass, profile.stream.orEmpty()).take(5)
        }).distinct()
    }
    var search by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var showGuideBuilder by remember { mutableStateOf(false) }
    var guideSubject by remember { mutableStateOf(subjects.drop(1).firstOrNull() ?: "Science") }
    var guideChapter by remember { mutableStateOf("") }
    var openedNote by remember { mutableStateOf<StudyNote?>(null) }
    var reportNoteId by remember { mutableStateOf<String?>(null) }

    val bookmarkedIds = remember(bookmarks) {
        bookmarks.filter { it.bookmarked }.map { it.noteId }.toSet()
    }

    val filteredNotes = remember(notes, search, selectedSubject, onlyBookmarked, bookmarkedIds) {
        val q = search.trim().lowercase()
        notes.filter { note ->
            val matchesSubject = selectedSubject == "All" || note.subject.equals(selectedSubject, true)
            val matchesBookmark = !onlyBookmarked || note.id in bookmarkedIds
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.chapter.lowercase().contains(q) ||
                (note.topic.orEmpty().lowercase().contains(q))
            matchesSubject && matchesBookmark && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().height(126.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_notes_library_1797661223458),
                        contentDescription = "Notes library",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(listOf(Color(0xDD101840), Color(0x66101840)))
                        )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Class ${profile.studentClass} Study Library",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Verified notes from educators & instant AI revision guides",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // AI Study Guide Launcher
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showGuideBuilder = true },
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = BrandPurple, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Create AI Study Guide", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Generate revision notes for any chapter in ${profile.tutorLanguage}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Open", style = MaterialTheme.typography.labelLarge, color = BrandPurple)
                }
            }
        }

        // Search & Filters
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search chapters, topics, notes…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = onlyBookmarked,
                        onClick = { onlyBookmarked = !onlyBookmarked },
                        leadingIcon = { Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Saved") }
                    )
                }
                items(subjects) { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj) }
                    )
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = if (onlyBookmarked) "No saved notes yet" else "No verified notes published yet",
                    subtitle = if (onlyBookmarked) "Tap the bookmark icon on any official note to save it here."
                    else "We only display educator-verified notes here. Admins can publish official notes in the Admin Dashboard, or you can generate a clearly labeled AI Study Guide above.",
                    actionLabel = "Generate AI Guide",
                    onAction = { showGuideBuilder = true }
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                val isSaved = note.id in bookmarkedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            openedNote = note
                            onMarkNoteViewed(note.id)
                        },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${note.subject} • Cl ${note.studentClass}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (note.verified) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified note", tint = AccentEmerald, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onToggleBookmark(note.id, isSaved) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Bookmark note",
                                    tint = if (isSaved) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${note.chapter} • ${note.noteType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!note.pdfUrl.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PictureAsPdf, null, tint = BrandPurple, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF material attached", style = MaterialTheme.typography.labelSmall, color = BrandPurple)
                            }
                        }
                    }
                }
            }
        }
    }

    // Note Reader Sheet
    openedNote?.let { note ->
        ModalBottomSheet(
            onDismissRequest = { openedNote = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(note.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${note.subject} • ${note.chapter} • Class ${note.studentClass}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { reportNoteId = note.id }) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Report note")
                    }
                    IconButton(onClick = { openedNote = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(note.content, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    // AI Study Guide Sheet
    if (showGuideBuilder) {
        ModalBottomSheet(
            onDismissRequest = { showGuideBuilder = false; onClearStudyGuide() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("AI-Generated Study Guide", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showGuideBuilder = false; onClearStudyGuide() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Text(
                    "Generated dynamically by EduGenius AI for revision — always double-check key exam dates/formulas with your textbook.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjects.drop(1).ifEmpty { listOf("Science", "Mathematics", "English") }) { subj ->
                        FilterChip(selected = guideSubject == subj, onClick = { guideSubject = subj }, label = { Text(subj) })
                    }
                }
                OutlinedTextField(
                    value = guideChapter,
                    onValueChange = { guideChapter = it },
                    label = { Text("Chapter or Topic (e.g., Quadratic Equations)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onGenerateStudyGuide(
                            guideSubject,
                            guideChapter.ifBlank { "$guideSubject Revision" },
                            profile.tutorLanguage
                        )
                    },
                    enabled = studyGuideState !is AiTaskState.Loading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (studyGuideState is AiTaskState.Loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Revision Notes")
                    }
                }
                when (studyGuideState) {
                    is AiTaskState.Streaming -> Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(studyGuideState.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                    is AiTaskState.Error -> Text(studyGuideState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    else -> {}
                }
            }
        }
    }

    reportNoteId?.let { id ->
        ReportContentDialog(
            targetType = "Note",
            onSubmit = { reason -> onReport("Note", id, reason) },
            onDismiss = { reportNoteId = null }
        )
    }
}
