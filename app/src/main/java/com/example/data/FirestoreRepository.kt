package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.handleStreamError(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val toLog = fsErr ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ---- Student Profile ----
    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    suspend fun createInitialProfile(
        fullName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }
            val safeName = fullName.trim().ifBlank { "Student" }.take(120)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "fullName" to safeName,
                "email" to email.take(200),
                "photoUrl" to photoUrl?.take(1000),
                "studentClass" to 10,
                "board" to "CBSE",
                "academicSession" to "2026-27",
                "subjects" to listOf("Mathematics", "Science", "English"),
                "appLanguage" to "en",
                "tutorLanguage" to "hinglish",
                "conversationStyle" to "Friendly",
                "learningGoals" to listOf("Understand difficult subjects"),
                "dailyStudyGoalMinutes" to 60,
                "onboardingCompleted" to false,
                "onboardingStep" to 0,
                "darkMode" to false,
                "notificationsEnabled" to true,
                "studyStreak" to 0,
                "totalStudyMinutes" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(fields: Map<String, Any?>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleaned = fields
                .filterKeys { it != "userId" && it != "createdAt" && it != "id" }
                .filterValues { it != null }
                .toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(cleaned).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- AI Tutor Messages ----
    fun observeTutorMessages(uid: String): Flow<List<TutorMessage>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/tutorMessages"
        emitAll(
            db.collection("users").document(uid).collection("tutorMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TutorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun addTutorMessage(
        role: String,
        text: String,
        languageCode: String,
        subject: String?,
        viaVoice: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("tutorMessages").document()
        return try {
            val safeText = text.trim().take(11500)
            require(safeText.isNotEmpty()) { "Message cannot be empty" }
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to if (role == "model") "model" else "user",
                "text" to safeText,
                "languageCode" to languageCode.take(20).ifBlank { "en" },
                "subject" to subject?.take(60)?.ifBlank { null },
                "viaVoice" to viaVoice,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearTutorMessages(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tutorMessages"
        return try {
            val snap = db.collection("users").document(uid).collection("tutorMessages").get().await()
            if (snap.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Study Planner Tasks ----
    fun observeTasks(uid: String): Flow<List<StudyTask>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<StudyTask> { it.completed }.thenBy { it.dueDate })
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun addTask(
        title: String,
        description: String?,
        subject: String,
        dueDate: String,
        dueTime: String?,
        priority: String,
        taskType: String,
        durationMinutes: Int,
        reminderEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("tasks").document()
        return try {
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Task title is required" }
            val safePriority = if (priority in listOf("Low", "Medium", "High")) priority else "Medium"
            val safeType = if (taskType in listOf("Study", "Homework", "Exam Prep", "Revision")) taskType else "Study"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to description?.trim()?.take(600)?.ifBlank { null },
                "subject" to subject.trim().ifBlank { "General" }.take(60),
                "dueDate" to dueDate.trim().ifBlank { todayKey() }.take(40),
                "dueTime" to dueTime?.trim()?.take(20)?.ifBlank { null },
                "priority" to safePriority,
                "taskType" to safeType,
                "completed" to false,
                "durationMinutes" to durationMinutes.coerceIn(5, 480),
                "reminderEnabled" to reminderEnabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(taskId: String, updates: Map<String, Any?>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tasks/$taskId"
        return try {
            require(taskId.isNotBlank())
            val cleaned = updates
                .filterKeys { it != "userId" && it != "createdAt" && it != "id" }
                .filterValues { it != null }
                .toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(cleaned).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tasks/$taskId"
        return try {
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Flashcards ----
    fun observeFlashcards(uid: String): Flow<List<Flashcard>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/flashcards"
        emitAll(
            db.collection("users").document(uid).collection("flashcards")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Flashcard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun addFlashcard(
        subject: String,
        studentClass: Int,
        question: String,
        answer: String,
        cardType: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("flashcards").document()
        return try {
            val q = question.trim().take(500)
            val a = answer.trim().take(1500)
            require(q.isNotEmpty() && a.isNotEmpty()) { "Question and answer are required" }
            val safeType = if (cardType in listOf("Q&A", "Definition", "Formula")) cardType else "Q&A"
            val payload = mapOf(
                "userId" to uid,
                "subject" to subject.trim().ifBlank { "General" }.take(60),
                "studentClass" to studentClass.coerceIn(1, 12),
                "question" to q,
                "answer" to a,
                "cardType" to safeType,
                "mastered" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleFlashcardMastered(cardId: String, mastered: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/flashcards/$cardId"
        return try {
            db.collection("users").document(uid).collection("flashcards").document(cardId)
                .update(mapOf("mastered" to mastered, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcard(cardId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/flashcards/$cardId"
        return try {
            db.collection("users").document(uid).collection("flashcards").document(cardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Quiz Results & Study Logs ----
    fun observeQuizResults(uid: String): Flow<List<QuizResult>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/quizResults"
        emitAll(
            db.collection("users").document(uid).collection("quizResults")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuizResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun saveQuizResult(
        quizTitle: String,
        subject: String,
        chapter: String,
        studentClass: Int,
        difficulty: String,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("quizResults").document()
        return try {
            val safeDifficulty = if (difficulty in listOf("Easy", "Medium", "Hard")) difficulty else "Medium"
            val payload = mapOf(
                "userId" to uid,
                "quizTitle" to quizTitle.trim().ifBlank { "Practice Quiz" }.take(140),
                "subject" to subject.trim().ifBlank { "General" }.take(60),
                "chapter" to chapter.trim().ifBlank { "General" }.take(140),
                "studentClass" to studentClass.coerceIn(1, 12),
                "difficulty" to safeDifficulty,
                "score" to score.coerceIn(0, 100),
                "totalQuestions" to totalQuestions.coerceIn(1, 100),
                "durationSeconds" to durationSeconds.coerceIn(0, 7200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val mins = (durationSeconds / 60).coerceAtLeast(1)
            logStudyMinutes(subject, mins)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeStudyLogs(uid: String): Flow<List<StudyLog>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/studyLogs"
        emitAll(
            db.collection("users").document(uid).collection("studyLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun logStudyMinutes(subject: String, minutes: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeSubject = subject.trim().ifBlank { "General" }.take(60)
        val dateKey = todayKey()
        val slug = safeSubject.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(30)
        val docId = "${dateKey}_$slug"
        val docRef = db.collection("users").document(uid).collection("studyLogs").document(docId)
        val addedMins = minutes.coerceIn(1, 240)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingMins = (snap.get("minutes") as? Number)?.toInt() ?: 0
                docRef.update(
                    mapOf(
                        "minutes" to (existingMins + addedMins).coerceAtMost(720),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "subject" to safeSubject,
                        "minutes" to addedMins,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "totalStudyMinutes" to FieldValue.increment(addedMins.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Bookmarks ----
    fun observeBookmarks(uid: String): Flow<List<NoteBookmark>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NoteBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun toggleBookmark(noteId: String, bookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("bookmarks").document(noteId)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "bookmarked" to bookmarked,
                        "lastViewedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "noteId" to noteId,
                        "bookmarked" to bookmarked,
                        "lastViewedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNoteViewed(noteId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("bookmarks").document(noteId)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "lastViewedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "noteId" to noteId,
                        "bookmarked" to false,
                        "lastViewedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Official Notes Library ----
    fun observeNotes(uid: String): Flow<List<StudyNote>> = flow {
        if (uid.isBlank()) return@flow
        emitAll(
            db.collection("notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, "notes", OperationType.LIST)
        )
    }

    suspend fun adminAddNote(
        title: String,
        subject: String,
        chapter: String,
        topic: String?,
        studentClass: Int,
        board: String,
        noteType: String,
        content: String,
        pdfUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("notes").document()
        return try {
            val safeType = if (noteType in listOf("Notes", "Revision", "Important Questions", "PDF Material")) noteType else "Notes"
            val payload = mutableMapOf<String, Any?>(
                "authorUid" to uid,
                "title" to title.trim().take(180),
                "subject" to subject.trim().take(60),
                "chapter" to chapter.trim().take(160),
                "topic" to topic?.trim()?.take(160)?.ifBlank { null },
                "studentClass" to studentClass.coerceIn(1, 12),
                "board" to board.trim().ifBlank { "CBSE" }.take(40),
                "noteType" to safeType,
                "content" to content.trim().take(14500),
                "pdfUrl" to pdfUrl?.trim()?.take(1000)?.ifBlank { null },
                "verified" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteNote(noteId: String): Result<Unit> {
        val path = "notes/$noteId"
        return try {
            db.collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Quiz Bank (Admin-Managed) ----
    fun observeQuizBank(uid: String): Flow<List<QuizBank>> = flow {
        if (uid.isBlank()) return@flow
        emitAll(
            db.collection("quizzes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuizBank::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, "quizzes", OperationType.LIST)
        )
    }

    suspend fun adminDeleteQuiz(quizId: String): Result<Unit> {
        val path = "quizzes/$quizId"
        return try {
            db.collection("quizzes").document(quizId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Content Reports ----
    fun observeReports(uid: String, isAdmin: Boolean): Flow<List<ContentReport>> = flow {
        if (uid.isBlank()) return@flow
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, "reports", OperationType.LIST)
        )
    }

    suspend fun submitReport(targetType: String, targetId: String?, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("reports").document()
        return try {
            val safeTarget = if (targetType in listOf("AI Tutor", "Note", "Quiz", "Other")) targetType else "Other"
            val cleanReason = reason.trim().take(600)
            require(cleanReason.length >= 3) { "Please describe the issue briefly." }
            val payload = mutableMapOf<String, Any?>(
                "reporterUid" to uid,
                "targetType" to safeTarget,
                "targetId" to targetId?.take(128)?.ifBlank { null },
                "reason" to cleanReason,
                "status" to "Open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val safeStatus = if (status in listOf("Open", "Reviewed", "Resolved")) status else "Reviewed"
            db.collection("reports").document(reportId)
                .update(mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Admin: List Students ----
    fun observeAllStudents(uid: String, isAdmin: Boolean): Flow<List<UserProfile>> = flow {
        if (uid.isBlank() || !isAdmin) return@flow
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, "users", OperationType.LIST)
        )
    }

    companion object {
        fun todayKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
