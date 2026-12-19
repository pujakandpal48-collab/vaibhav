package com.example.core

object CurriculumData {
    val boards = listOf("CBSE", "ICSE", "State Board", "Other")
    val sessions = listOf("2026-27", "2025-26", "2027-28")
    val streams = listOf("Science (PCM)", "Science (PCB)", "Commerce", "Humanities")
    val conversationStyles = listOf(
        "Friendly",
        "Step-by-Step",
        "Exam Focused",
        "Simple & Story-based"
    )
    val learningGoals = listOf(
        "Improve school grades",
        "Complete homework",
        "Prepare for examinations",
        "Understand difficult subjects",
        "Revise chapters",
        "Learn new skills"
    )
    val dailyGoalOptions = listOf(30, 45, 60, 90, 120, 180)
    val countries = listOf("India", "UAE", "Nepal", "Singapore", "United Kingdom", "United States", "Other")
    val indianStates = listOf(
        "Andhra Pradesh", "Assam", "Bihar", "Delhi", "Gujarat", "Haryana",
        "Karnataka", "Kerala", "Madhya Pradesh", "Maharashtra", "Odisha",
        "Punjab", "Rajasthan", "Tamil Nadu", "Telangana", "Uttar Pradesh",
        "Uttarakhand", "West Bengal", "Other"
    )

    val quotes = listOf(
        "Small daily progress adds up to extraordinary exam results.",
        "Every expert was once a curious student asking simple questions.",
        "Focus on understanding the 'why' — memorizing becomes effortless.",
        "Consistency beats intensity. Even 30 focused minutes today matter.",
        "Mistakes in practice quizzes are stepping stones to mastery."
    )

    fun subjectsFor(studentClass: Int, stream: String = ""): List<String> = when {
        studentClass <= 5 -> listOf(
            "Mathematics", "Environmental Studies", "English", "Hindi",
            "Computer Science", "General Knowledge"
        )
        studentClass <= 8 -> listOf(
            "Mathematics", "Science", "English", "Hindi", "Social Science",
            "Computer Science", "Sanskrit"
        )
        studentClass <= 10 -> listOf(
            "Mathematics", "Science", "English", "Hindi", "Social Science",
            "Computer Science", "Physics", "Chemistry", "Biology",
            "History", "Geography", "Political Science", "Economics"
        )
        else -> when (stream) {
            "Science (PCM)" -> listOf(
                "Physics", "Chemistry", "Mathematics", "English", "Computer Science", "Physical Education"
            )
            "Science (PCB)" -> listOf(
                "Physics", "Chemistry", "Biology", "English", "Mathematics", "Psychology"
            )
            "Commerce" -> listOf(
                "Accountancy", "Business Studies", "Economics", "Mathematics", "English", "Computer Science"
            )
            "Humanities" -> listOf(
                "History", "Geography", "Political Science", "Economics", "English", "Hindi", "Psychology"
            )
            else -> listOf(
                "Physics", "Chemistry", "Biology", "Mathematics", "English",
                "Computer Science", "History", "Geography", "Political Science",
                "Economics", "Accountancy", "Business Studies"
            )
        }
    }

    fun recommendedTopics(subject: String, studentClass: Int): List<String> = when (subject) {
        "Mathematics" -> if (studentClass <= 5) listOf("Fractions", "Multiplication Tables", "Shapes & Angles")
        else if (studentClass <= 8) listOf("Linear Equations", "Triangles & Congruence", "Algebraic Identities")
        else if (studentClass <= 10) listOf("Quadratic Equations", "Trigonometry", "Arithmetic Progressions")
        else listOf("Calculus Basics", "Matrices & Determinants", "Probability Distributions")

        "Science", "Biology" -> if (studentClass <= 8) listOf("Photosynthesis", "Human Digestive System", "Force & Pressure")
        else listOf("Life Processes", "Heredity & Evolution", "Control & Coordination")

        "Physics" -> listOf("Laws of Motion", "Optics & Reflection", "Electricity & Circuits")
        "Chemistry" -> listOf("Chemical Reactions", "Acids, Bases & Salts", "Periodic Classification")
        "English" -> listOf("Active & Passive Voice", "Tenses & Grammar", "Comprehension Practice")
        "Hindi" -> listOf("संधि और समास", "व्याकरण अभ्यास", "अनुच्छेद लेखन")
        "Social Science", "History" -> listOf("Nationalism & Freedom", "World Geography", "Indian Constitution")
        "Computer Science" -> listOf("Algorithms & Flowcharts", "Python Basics", "Number Systems")
        "Environmental Studies" -> listOf("Water Cycle", "Plants Around Us", "Healthy Habits")
        else -> listOf("Core Concepts", "Important Definitions", "Chapter Revision")
    }

    fun quoteForDay(dayOfYear: Int): String = quotes[dayOfYear % quotes.size]
}
