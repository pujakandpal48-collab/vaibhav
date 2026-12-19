package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val dob: String? = null,
    val country: String? = null,
    val state: String? = null,
    val city: String? = null,
    val studentClass: Int = 10,
    val stream: String? = null,
    val schoolName: String? = null,
    val board: String = "CBSE",
    val academicSession: String? = "2026-27",
    val subjects: List<String> = emptyList(),
    val appLanguage: String = "en",
    val tutorLanguage: String = "hinglish",
    val conversationStyle: String = "Friendly",
    val learningGoals: List<String> = emptyList(),
    val dailyStudyGoalMinutes: Int = 60,
    val onboardingCompleted: Boolean = false,
    val onboardingStep: Int = 0,
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val studyStreak: Int = 0,
    val totalStudyMinutes: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TutorMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val languageCode: String = "en",
    val subject: String? = null,
    val viaVoice: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val subject: String = "General",
    val dueDate: String = "",
    val dueTime: String? = null,
    val priority: String = "Medium",
    val taskType: String = "Study",
    val completed: Boolean = false,
    val durationMinutes: Int = 30,
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "General",
    val studentClass: Int = 10,
    val question: String = "",
    val answer: String = "",
    val cardType: String = "Q&A",
    val mastered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class QuizResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quizTitle: String = "",
    val subject: String = "General",
    val chapter: String = "General",
    val studentClass: Int = 10,
    val difficulty: String = "Medium",
    val score: Int = 0,
    val totalQuestions: Int = 5,
    val durationSeconds: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val noteId: String = "",
    val bookmarked: Boolean = false,
    @ServerTimestamp val lastViewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val subject: String = "General",
    val minutes: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val title: String = "",
    val subject: String = "",
    val chapter: String = "",
    val topic: String? = null,
    val studentClass: Int = 10,
    val board: String = "CBSE",
    val noteType: String = "Notes",
    val content: String = "",
    val pdfUrl: String? = null,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizBank(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val title: String = "",
    val subject: String = "",
    val chapter: String = "",
    val studentClass: Int = 10,
    val difficulty: String = "Medium",
    val timerMinutes: Int = 10,
    val questions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetType: String = "AI Tutor",
    val targetId: String? = null,
    val reason: String = "",
    val status: String = "Open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeneratedQuiz(
    val title: String,
    val subject: String,
    val chapter: String,
    val difficulty: String,
    val questions: List<QuizQuestion>
)
