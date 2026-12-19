package com.example.data

import android.util.Log
import com.example.core.LanguageRegistry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiTutorRepository {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildTutorSystemInstruction(
        profile: UserProfile,
        subject: String,
        responseLangCode: String
    ): Content {
        val lang = LanguageRegistry.byCode(responseLangCode)
        val subjectsList = profile.subjects.joinToString(", ").ifBlank { "General studies" }
        val text = """
            You are EduGenius AI, a warm, encouraging, and age-appropriate academic tutor for students from Class 1 to Class 12.
            Student Profile:
            - Name: ${profile.fullName.ifBlank { "Student" }}
            - Class: Class ${profile.studentClass} (${profile.board} board)
            - Selected Subjects: $subjectsList
            - Current Topic Focus: $subject
            - Preferred Explanation Style: ${profile.conversationStyle}

            Language Rules (CRITICAL):
            - Students may ask in ANY language (including Hindi, Hinglish, English, Urdu, Bengali, Tamil, Arabic, etc.) or ask via voice speech-to-text.
            - ${lang.promptInstruction}
            - If the student asks in Hinglish or Hindi, understand their intent naturally even with small speech-recognition spelling mistakes.

            Teaching & Safety Guidelines:
            - Tailor depth, vocabulary, and examples specifically for a Class ${profile.studentClass} student.
            - For Maths: show clear numbered step-by-step solutions and verify the final answer.
            - For Science: explain simply with real-world examples.
            - For English/Grammar: give clear rules plus example sentences.
            - Offer 1-2 short practice follow-up questions when helpful.
            - Strictly keep all responses safe, respectful, and appropriate for school students. Decline harmful or non-educational requests gently.
            - Keep formatting clean and readable on a mobile screen (short paragraphs, bullet points, avoid giant walls of text).
        """.trimIndent()
        return content("system") { text(text) }
    }

    private fun createTutorModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = systemInstruction
    )

    suspend fun sendTutorMessageStream(
        profile: UserProfile,
        subject: String,
        languageCode: String,
        history: List<TutorMessage>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val sys = buildTutorSystemInstruction(profile, subject, languageCode)
        val primary = createTutorModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys)
        val fallback = createTutorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys)

        val recentHistory = history.takeLast(12).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    // ---- Structured JSON Practice Quiz Generator ----
    private val quizSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short quiz title"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear MCQ question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0-3)"),
                        "explanation" to Schema.string(description = "Concise step-by-step explanation")
                    )
                ),
                description = "List of multiple choice questions"
            )
        )
    )

    private fun quizConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun generatePracticeQuiz(
        studentClass: Int,
        board: String,
        subject: String,
        chapter: String,
        difficulty: String,
        questionCount: Int,
        languageCode: String
    ): GeneratedQuiz {
        val lang = LanguageRegistry.byCode(languageCode)
        val prompt = """
            Generate a practice multiple-choice quiz with exactly $questionCount questions for a Class $studentClass ($board board) student.
            Subject: $subject
            Chapter/Topic: $chapter
            Difficulty: $difficulty
            Language requirement: ${lang.promptInstruction}
            Each question must have exactly 4 distinct options, a valid correctIndex (0 to 3), and a clear, helpful explanation suitable for Class $studentClass.
        """.trimIndent()

        val jsonText = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (jsonText.isBlank()) throw IllegalStateException("Empty quiz response received.")
        val root = JSONObject(jsonText)
        val title = root.optString("title", "$subject Practice Quiz")
        val qArray = root.getJSONArray("questions")
        val parsed = (0 until qArray.length()).map { i ->
            val qObj = qArray.getJSONObject(i)
            val optsArr = qObj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            val rawIdx = qObj.optInt("correctIndex", 0)
            QuizQuestion(
                question = qObj.getString("question"),
                options = opts,
                correctIndex = rawIdx.coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = qObj.optString("explanation", "")
            )
        }
        return GeneratedQuiz(
            title = title,
            subject = subject,
            chapter = chapter,
            difficulty = difficulty,
            questions = parsed
        )
    }

    // ---- Streaming AI Study Guide Generator ----
    suspend fun generateStudyGuideStream(
        studentClass: Int,
        board: String,
        subject: String,
        chapter: String,
        languageCode: String,
        onChunk: (String) -> Unit
    ): String {
        val lang = LanguageRegistry.byCode(languageCode)
        val sys = content("system") {
            text("You create clear, accurate, age-appropriate revision study guides for Class 1–12 students. Use headings, bullet points, key formulas/definitions, and 3 quick practice questions. ${lang.promptInstruction}")
        }
        val primary = createTutorModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys)
        val fallback = createTutorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys)

        val prompt = """
            Create a structured revision study guide for:
            Class: Class $studentClass ($board)
            Subject: $subject
            Chapter / Topic: $chapter
            Include: Key Concepts, Important Definitions/Formulas, Quick Summary, and 3 Important Practice Questions.
        """.trimIndent()

        return runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) {
                    buf.append(d)
                    onChunk(buf.toString())
                }
            }
            buf.toString()
        }
    }

    // ---- Structured JSON Flashcard Generator ----
    private val flashcardSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Front side prompt, term, or formula name"),
                        "answer" to Schema.string(description = "Back side clear answer, definition, or formula"),
                        "cardType" to Schema.enumeration(listOf("Q&A", "Definition", "Formula"))
                    )
                )
            )
        )
    )

    private fun cardConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = flashcardSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCardModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = cardConfig(ThinkingLevel.LOW))
    }

    private val fallbackCardModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = cardConfig(ThinkingLevel.MINIMAL))
    }

    suspend fun generateFlashcards(
        studentClass: Int,
        subject: String,
        topic: String,
        count: Int,
        languageCode: String
    ): List<Triple<String, String, String>> {
        val lang = LanguageRegistry.byCode(languageCode)
        val prompt = """
            Create exactly $count concise flashcards for a Class $studentClass student.
            Subject: $subject
            Topic: $topic
            Mix Q&A, Definition, and Formula cards where relevant.
            ${lang.promptInstruction}
        """.trimIndent()
        val jsonText = runWithFallback(primaryCardModel, fallbackCardModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) throw IllegalStateException("Empty flashcards response.")
        val arr = JSONObject(jsonText).getJSONArray("cards")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Triple(
                o.getString("question").take(500),
                o.getString("answer").take(1500),
                o.optString("cardType", "Q&A")
            )
        }
    }
}
