package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.friendlyFirestoreMessage
import com.example.data.AiTutorRepository
import com.example.data.ContentReport
import com.example.data.FirestoreRepository
import com.example.data.Flashcard
import com.example.data.GeneratedQuiz
import com.example.data.NoteBookmark
import com.example.data.QuizBank
import com.example.data.QuizResult
import com.example.data.StudyLog
import com.example.data.StudyNote
import com.example.data.StudyTask
import com.example.data.TutorMessage
import com.example.data.UserProfile
import com.example.data.isCurrentUserAdmin
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "EduGeniusVM"

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(val profile: UserProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Streaming(val text: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface QuizGenState {
    data object Idle : QuizGenState
    data object Loading : QuizGenState
    data class Ready(val quiz: GeneratedQuiz) : QuizGenState
    data class Error(val message: String) : QuizGenState
}

class EduGeniusViewModel(
    private val currentUserId: String,
    private val firestoreRepo: FirestoreRepository,
    private val aiRepo: AiTutorRepository = AiTutorRepository()
) : ViewModel() {

    val isAdmin: Boolean = isCurrentUserAdmin()

    init {
        ensureProfileExists()
    }

    private fun ensureProfileExists() {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            firestoreRepo.createInitialProfile(
                fullName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString()
            )
        }
    }

    private suspend fun <T> unwrapFirestoreError(
        error: Throwable,
        onError: suspend (String) -> Unit
    ) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        onError(friendlyFirestoreMessage(fsErr ?: error))
    }

    val profileState: StateFlow<ProfileUiState> = firestoreRepo.observeProfile(currentUserId)
        .map<UserProfile?, ProfileUiState> { profile ->
            if (profile != null) ProfileUiState.Ready(profile) else ProfileUiState.Loading
        }
        .catch { error ->
            unwrapFirestoreError<UserProfile?>(error) { msg ->
                emit(ProfileUiState.Error(msg))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProfileUiState.Loading)

    val tutorMessages: StateFlow<List<TutorMessage>> = firestoreRepo.observeTutorMessages(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<TutorMessage>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasks: StateFlow<List<StudyTask>> = firestoreRepo.observeTasks(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<StudyTask>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val flashcards: StateFlow<List<Flashcard>> = firestoreRepo.observeFlashcards(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<Flashcard>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quizResults: StateFlow<List<QuizResult>> = firestoreRepo.observeQuizResults(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<QuizResult>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val studyLogs: StateFlow<List<StudyLog>> = firestoreRepo.observeStudyLogs(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<StudyLog>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookmarks: StateFlow<List<NoteBookmark>> = firestoreRepo.observeBookmarks(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<NoteBookmark>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val officialNotes: StateFlow<List<StudyNote>> = firestoreRepo.observeNotes(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<StudyNote>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quizBank: StateFlow<List<QuizBank>> = firestoreRepo.observeQuizBank(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<QuizBank>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<ContentReport>> = firestoreRepo.observeReports(currentUserId, isAdmin)
        .catch { error ->
            unwrapFirestoreError<List<ContentReport>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allStudents: StateFlow<List<UserProfile>> = firestoreRepo.observeAllStudents(currentUserId, isAdmin)
        .catch { error ->
            unwrapFirestoreError<List<UserProfile>>(error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _tutorAiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val tutorAiState: StateFlow<AiTaskState> = _tutorAiState.asStateFlow()

    private val _studyGuideState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val studyGuideState: StateFlow<AiTaskState> = _studyGuideState.asStateFlow()

    private val _quizGenState = MutableStateFlow<QuizGenState>(QuizGenState.Idle)
    val quizGenState: StateFlow<QuizGenState> = _quizGenState.asStateFlow()

    private val _isGeneratingCards = MutableStateFlow(false)
    val isGeneratingCards: StateFlow<Boolean> = _isGeneratingCards.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // ---- Profile / Onboarding ----
    fun saveProfileUpdates(fields: Map<String, Any?>, successToast: String? = null) {
        viewModelScope.launch {
            val res = firestoreRepo.updateProfile(fields)
            res.onSuccess {
                if (!successToast.isNullOrBlank()) _snackbarMessage.value = successToast
            }.onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
        }
    }

    fun setAppLanguage(code: String) {
        saveProfileUpdates(mapOf("appLanguage" to code))
    }

    fun setTutorLanguage(code: String) {
        saveProfileUpdates(mapOf("tutorLanguage" to code))
    }

    fun toggleDarkMode(enabled: Boolean) {
        saveProfileUpdates(mapOf("darkMode" to enabled))
    }

    // ---- AI Study Tutor ----
    fun askTutor(
        question: String,
        subject: String,
        languageCode: String,
        viaVoice: Boolean
    ) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: UserProfile(userId = currentUserId)
        val priorHistory = tutorMessages.value

        viewModelScope.launch {
            _tutorAiState.value = AiTaskState.Loading
            firestoreRepo.addTutorMessage(
                role = "user",
                text = clean,
                languageCode = languageCode,
                subject = subject,
                viaVoice = viaVoice
            ).onFailure { err ->
                _snackbarMessage.value = friendlyFirestoreMessage(err)
            }
            try {
                val reply = aiRepo.sendTutorMessageStream(
                    profile = profile,
                    subject = subject,
                    languageCode = languageCode,
                    history = priorHistory,
                    userPrompt = clean,
                    onChunk = { partial ->
                        _tutorAiState.value = AiTaskState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    firestoreRepo.addTutorMessage(
                        role = "model",
                        text = reply,
                        languageCode = languageCode,
                        subject = subject,
                        viaVoice = false
                    )
                    _tutorAiState.value = AiTaskState.Idle
                } else {
                    _tutorAiState.value = AiTaskState.Error("Received an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor AI timed out", e)
                _tutorAiState.value = AiTaskState.Error("Tutor took too long to respond. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor AI failed", e)
                _tutorAiState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to reach AI Tutor.")
            }
        }
    }

    fun dismissTutorError() {
        _tutorAiState.value = AiTaskState.Idle
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            firestoreRepo.clearTutorMessages()
                .onSuccess { _snackbarMessage.value = "Chat history cleared." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // ---- AI Study Guide ----
    fun generateStudyGuide(subject: String, chapter: String, languageCode: String) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            _studyGuideState.value = AiTaskState.Loading
            try {
                val text = aiRepo.generateStudyGuideStream(
                    studentClass = profile.studentClass,
                    board = profile.board,
                    subject = subject,
                    chapter = chapter,
                    languageCode = languageCode,
                    onChunk = { partial -> _studyGuideState.value = AiTaskState.Streaming(partial) }
                )
                if (text.isBlank()) {
                    _studyGuideState.value = AiTaskState.Error("No study guide text returned.")
                } else {
                    _studyGuideState.value = AiTaskState.Streaming(text)
                }
            } catch (e: TimeoutCancellationException) {
                _studyGuideState.value = AiTaskState.Error("Study guide generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study guide failed", e)
                _studyGuideState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate guide.")
            }
        }
    }

    fun clearStudyGuide() {
        _studyGuideState.value = AiTaskState.Idle
    }

    // ---- AI Practice Quiz ----
    fun generateQuiz(
        subject: String,
        chapter: String,
        difficulty: String,
        questionCount: Int,
        languageCode: String
    ) {
        val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            _quizGenState.value = QuizGenState.Loading
            try {
                val quiz = aiRepo.generatePracticeQuiz(
                    studentClass = profile.studentClass,
                    board = profile.board,
                    subject = subject,
                    chapter = chapter.ifBlank { "$subject Core Concepts" },
                    difficulty = difficulty,
                    questionCount = questionCount.coerceIn(3, 10),
                    languageCode = languageCode
                )
                _quizGenState.value = QuizGenState.Ready(quiz)
            } catch (e: TimeoutCancellationException) {
                _quizGenState.value = QuizGenState.Error("Quiz generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz gen failed", e)
                _quizGenState.value = QuizGenState.Error(e.localizedMessage ?: "Could not generate quiz.")
            }
        }
    }

    fun resetQuiz() {
        _quizGenState.value = QuizGenState.Idle
    }

    fun recordQuizResult(
        quizTitle: String,
        subject: String,
        chapter: String,
        difficulty: String,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int
    ) {
        val studentClass = (profileState.value as? ProfileUiState.Ready)?.profile?.studentClass ?: 10
        viewModelScope.launch {
            firestoreRepo.saveQuizResult(
                quizTitle = quizTitle,
                subject = subject,
                chapter = chapter,
                studentClass = studentClass,
                difficulty = difficulty,
                score = score,
                totalQuestions = totalQuestions,
                durationSeconds = durationSeconds
            ).onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // ---- Planner Tasks ----
    fun addTask(
        title: String,
        description: String?,
        subject: String,
        dueDate: String,
        dueTime: String?,
        priority: String,
        taskType: String,
        durationMinutes: Int,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            firestoreRepo.addTask(title, description, subject, dueDate, dueTime, priority, taskType, durationMinutes, reminderEnabled)
                .onSuccess { _snackbarMessage.value = "Task added to planner." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun toggleTaskComplete(task: StudyTask) {
        viewModelScope.launch {
            val newState = !task.completed
            firestoreRepo.updateTask(task.id, mapOf("completed" to newState))
                .onSuccess {
                    if (newState) {
                        firestoreRepo.logStudyMinutes(task.subject, task.durationMinutes)
                    }
                }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteTask(taskId)
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // ---- Flashcards ----
    fun addFlashcard(subject: String, question: String, answer: String, cardType: String) {
        val studentClass = (profileState.value as? ProfileUiState.Ready)?.profile?.studentClass ?: 10
        viewModelScope.launch {
            firestoreRepo.addFlashcard(subject, studentClass, question, answer, cardType)
                .onSuccess { _snackbarMessage.value = "Flashcard saved." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun generateAiFlashcards(subject: String, topic: String, languageCode: String) {
        val studentClass = (profileState.value as? ProfileUiState.Ready)?.profile?.studentClass ?: 10
        viewModelScope.launch {
            _isGeneratingCards.value = true
            try {
                val cards = aiRepo.generateFlashcards(studentClass, subject, topic, 5, languageCode)
                cards.forEach { (q, a, type) ->
                    firestoreRepo.addFlashcard(subject, studentClass, q, a, type)
                }
                _snackbarMessage.value = "Added ${cards.size} AI flashcards!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Flashcard gen failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Failed to generate flashcards."
            } finally {
                _isGeneratingCards.value = false
            }
        }
    }

    fun toggleFlashcardMastered(card: Flashcard) {
        viewModelScope.launch {
            firestoreRepo.toggleFlashcardMastered(card.id, !card.mastered)
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun deleteFlashcard(cardId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteFlashcard(cardId)
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // ---- Bookmarks & Study Logs ----
    fun toggleBookmark(noteId: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            firestoreRepo.toggleBookmark(noteId, !currentlyBookmarked)
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun markNoteViewed(noteId: String) {
        viewModelScope.launch {
            firestoreRepo.markNoteViewed(noteId)
        }
    }

    fun logQuickStudyMinutes(subject: String, minutes: Int) {
        viewModelScope.launch {
            firestoreRepo.logStudyMinutes(subject, minutes)
                .onSuccess { _snackbarMessage.value = "Logged $minutes min for $subject!" }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // ---- Reports & Admin ----
    fun submitReport(targetType: String, targetId: String?, reason: String) {
        viewModelScope.launch {
            firestoreRepo.submitReport(targetType, targetId, reason)
                .onSuccess { _snackbarMessage.value = "Thank you — report submitted for review." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun adminPublishNote(
        title: String,
        subject: String,
        chapter: String,
        topic: String?,
        studentClass: Int,
        board: String,
        noteType: String,
        content: String,
        pdfUrl: String?
    ) {
        viewModelScope.launch {
            firestoreRepo.adminAddNote(title, subject, chapter, topic, studentClass, board, noteType, content, pdfUrl)
                .onSuccess { _snackbarMessage.value = "Official note published." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun adminDeleteNote(noteId: String) {
        viewModelScope.launch {
            firestoreRepo.adminDeleteNote(noteId)
                .onSuccess { _snackbarMessage.value = "Note deleted." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun adminUpdateReportStatus(reportId: String, status: String) {
        viewModelScope.launch {
            firestoreRepo.adminUpdateReportStatus(reportId, status)
                .onSuccess { _snackbarMessage.value = "Report marked $status." }
                .onFailure { _snackbarMessage.value = friendlyFirestoreMessage(it) }
        }
    }
}
