package com.kids.havantnikra.domain.model

import kotlinx.serialization.Serializable

enum class ReadingLevel(val raw: String, val hebrewLabel: String, val badgeEmoji: String) {
    EASY("easy", "מתחיל", "🌱"),
    MEDIUM("medium", "בינוני", "🔍"),
    HARD("hard", "מתקדם", "🏆");

    companion object {
        fun fromRaw(raw: String): ReadingLevel =
            entries.firstOrNull { it.raw.equals(raw.trim(), ignoreCase = true) } ?: EASY
    }
}

enum class ComprehensionDimension(
    val raw: String,
    val hebrewTitle: String,
    val encouragement: String
) {
    LITERAL(
        "literal",
        "איתור מידע גלוי",
        "עיני נץ של בלש! אתה מוצא פרטים מדויקים בטקסט בקלות!"
    ),
    INFERENCE(
        "inference",
        "הסקת מסקנות",
        "מוח של חוקר על! אתה יודע לקרוא בין השורות ולהבין רמזים נסתרים!"
    ),
    VOCABULARY(
        "vocabulary",
        "אוצר מילים",
        "אלוף המילים! אתה מפענח מילים חדשות ומשתמש בהן בחוכמה!"
    ),
    MAIN_IDEA(
        "main_idea",
        "רעיון מרכזי",
        "ראייה רחבה! אתה תופס מיד את המסר והרעיון הכי חשוב בסיפור!"
    );

    companion object {
        fun fromRaw(raw: String): ComprehensionDimension =
            entries.firstOrNull { it.raw.equals(raw.trim(), ignoreCase = true) } ?: LITERAL
    }
}

enum class QuestionType(val raw: String) {
    MULTIPLE_CHOICE("multiple_choice"),
    HIGHLIGHT_EVIDENCE("highlight_evidence");

    companion object {
        fun fromRaw(raw: String): QuestionType =
            entries.firstOrNull { it.raw.equals(raw.trim(), ignoreCase = true) } ?: MULTIPLE_CHOICE
    }
}

enum class StorySource(val raw: String, val hebrewTag: String) {
    BUILTIN("builtin", "ספרייה"),
    IMPORTED("imported", "מיובא"),
    AI("ai", "נוצר ב-AI ✨");

    companion object {
        fun fromRaw(raw: String): StorySource =
            entries.firstOrNull { it.raw.equals(raw.trim(), ignoreCase = true) } ?: BUILTIN
    }
}

enum class DetectiveRank(val minStars: Int, val title: String, val emoji: String) {
    ROOKIE(0, "בלש מתחיל", "🔎"),
    JUNIOR(10, "חוקר צעיר", "🕵️"),
    SENIOR(25, "בלש מומחה", "🎖️"),
    MASTER(50, "קצין חקירות קריאה", "🏅"),
    GRAND(80, "רב-בלש הקריאה", "👑");

    companion object {
        fun forStars(stars: Int): DetectiveRank =
            entries.lastOrNull { stars >= it.minStars } ?: ROOKIE
    }
}

@Serializable
data class VocabularyItem(
    val word: String,
    val definition: String,
    val example: String
)

@Serializable
data class CheckpointQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

@Serializable
data class StoryParagraph(
    val index: Int,
    val sentences: List<String>,
    val checkpointQuestion: CheckpointQuestion? = null
)

@Serializable
data class StoryQuestion(
    val id: String,
    val dimension: String,
    val type: String,
    val question: String,
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val hint: String = "",
    val evidenceParagraphIndex: Int = 0,
    val evidenceSentenceIndex: Int = 0
) {
    val parsedDimension: ComprehensionDimension
        get() = ComprehensionDimension.fromRaw(dimension)

    val parsedType: QuestionType
        get() = QuestionType.fromRaw(type)
}

@Serializable
data class StoryDto(
    val id: String,
    val title: String,
    val level: String,
    val topic: String,
    val preReadingQuestion: String,
    val vocabulary: List<VocabularyItem> = emptyList(),
    val paragraphs: List<StoryParagraph> = emptyList(),
    val questions: List<StoryQuestion> = emptyList()
)

data class Story(
    val id: String,
    val title: String,
    val level: ReadingLevel,
    val topic: String,
    val preReadingQuestion: String,
    val vocabulary: List<VocabularyItem>,
    val paragraphs: List<StoryParagraph>,
    val questions: List<StoryQuestion>,
    val source: StorySource = StorySource.BUILTIN,
    val createdAt: Long = 0L
) {
    /** Topic tags extracted from the Hebrew topic phrase (e.g. "מדע והרפתקאות" -> ["מדע והרפתקאות", "מדע", "הרפתקאות"]) */
    val tags: List<String>
        get() {
            val base = mutableListOf<String>()
            if (topic.isNotBlank()) {
                base.add(topic.trim())
            }
            if (source != StorySource.BUILTIN) {
                base.add(source.hebrewTag)
            }
            return base.distinct()
        }

    val fullText: String
        get() = paragraphs.joinToString("\n\n") { it.sentences.joinToString(" ") }
}

data class StoryProgressInfo(
    val storyId: String,
    val bestStars: Int,
    val attemptsCount: Int,
    val lastCompletedAt: Long
)

data class DimensionScore(
    val dimension: ComprehensionDimension,
    val correct: Int,
    val total: Int
) {
    val percentage: Int
        get() = if (total <= 0) 0 else ((correct.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

data class SavedWord(
    val word: String,
    val definition: String,
    val example: String,
    val storyTitle: String,
    val savedAt: Long
)

data class UserSettings(
    val childName: String = "",
    val preferredLevel: ReadingLevel = ReadingLevel.EASY,
    val onboardingCompleted: Boolean = false,
    val fontScale: Float = 1.0f,
    val streakDays: Int = 0,
    val lastCompletedEpochDay: Long = -1L,
    val geminiModel: String = "gemini-2.5-flash",
    val hasGeminiKey: Boolean = false,
    val geminiKeyVerified: Boolean = false
)

data class MissionResult(
    val storyId: String,
    val storyTitle: String,
    val starsEarned: Int,
    val bonusAiStar: Boolean,
    val newStreakDays: Int,
    val dimensionScores: List<DimensionScore>,
    val strongestDimension: ComprehensionDimension
)
