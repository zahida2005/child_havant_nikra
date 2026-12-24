package com.kids.havantnikra.domain.model

import kotlinx.serialization.Serializable

enum class ReadingLevel(
    val raw: String,
    val hebrewLabel: String,
    val badgeEmoji: String,
    val subtitle: String
) {
    EASY("easy", "חימום מהיר", "⚡", "חקירה קצרה וזורמת לחימום המוח"),
    MEDIUM("medium", "בלש בשטח", "🔍", "תעלומות, מדע והרפתקאות ברמה המרכזית"),
    HARD("hard", "אתגר מומחים", "🏆", "תיקי חקירה מורכבים לחשיבה מעמיקה");

    companion object {
        fun fromRaw(raw: String): ReadingLevel =
            entries.firstOrNull { it.raw.equals(raw.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class ComprehensionDimension(
    val raw: String,
    val hebrewTitle: String,
    val encouragement: String
) {
    LITERAL(
        "literal",
        "איתור עובדות בטקסט",
        "עין חדה! איתרת את הפרטים והראיות מתוך הטקסט בדיוק מרבי."
    ),
    INFERENCE(
        "inference",
        "הסקת מסקנות",
        "חשיבה של חוקר בכיר! חיברת בין הרמזים והבנת גם מה שמסתתר בין השורות."
    ),
    VOCABULARY(
        "vocabulary",
        "פיצוח אוצר מילים",
        "שליטה מעולה בשפה! פיצחת מילים חדשות והבנת את המשמעות שלהן בהקשר."
    ),
    MAIN_IDEA(
        "main_idea",
        "הרעיון המרכזי",
        "תפיסה מהירה! זיהית מיד את המסר והנקודה החשובה ביותר בסיפור."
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
    BUILTIN("builtin", "תיק מערכת"),
    IMPORTED("imported", "מיובא"),
    AI("ai", "נוצר ב-AI ✨");

    companion object {
        fun fromRaw(raw: String): StorySource =
            entries.firstOrNull { it.raw.equals(raw.trim(), ignoreCase = true) } ?: BUILTIN
    }
}

enum class DetectiveRank(val minStars: Int, val title: String, val emoji: String) {
    ROOKIE(0, "סוכן מתחיל", "🔎"),
    JUNIOR(10, "בלש שטח", "🕵️"),
    SENIOR(25, "חוקר בכיר", "🎖️"),
    MASTER(50, "ראש צוות חקירה", "🏅"),
    GRAND(80, "רב-בלש על", "👑");

    fun nextRank(): DetectiveRank? = entries.firstOrNull { it.minStars > this.minStars }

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
    val preferredLevel: ReadingLevel = ReadingLevel.MEDIUM,
    val onboardingCompleted: Boolean = false,
    val fontScale: Float = 1.0f,
    val streakDays: Int = 0,
    val lastCompletedEpochDay: Long = -1L,
    val geminiModel: String = "gemini-3.5-flash-lite",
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
