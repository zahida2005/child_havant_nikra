package com.kids.havantnikra.data.remote

import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.StoryDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class OpenAnswerEvaluation(
    val understood: Boolean,
    val feedback: String
)

@Serializable
private data class ParagraphExplanationDto(
    val explanation: String
)

class GeminiApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun strictSafetySettings() = buildJsonArray {
        listOf(
            "HARM_CATEGORY_HARASSMENT",
            "HARM_CATEGORY_HATE_SPEECH",
            "HARM_CATEGORY_SEXUALLY_EXPLICIT",
            "HARM_CATEGORY_DANGEROUS_CONTENT"
        ).forEach { category ->
            add(
                buildJsonObject {
                    put("category", category)
                    put("threshold", "BLOCK_LOW_AND_ABOVE")
                }
            )
        }
    }

    private suspend fun postGenerateContent(
        apiKey: String,
        model: String,
        prompt: String,
        expectJson: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            val cleanModel = model.trim().ifBlank { "gemini-2.5-flash" }
            require(cleanKey.isNotBlank()) { "לא הוגדר מפתח Gemini API" }

            val requestPayload = buildJsonObject {
                put(
                    "contents",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put(
                                    "parts",
                                    buildJsonArray {
                                        add(buildJsonObject { put("text", prompt) })
                                    }
                                )
                            }
                        )
                    }
                )
                put("safetySettings", strictSafetySettings())
                put(
                    "generationConfig",
                    buildJsonObject {
                        put("temperature", 0.6)
                        if (expectJson) {
                            put("responseMimeType", "application/json")
                        }
                    }
                )
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
            val body = json.encodeToString(JsonObject.serializer(), requestPayload)
                .toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", cleanKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("שגיאת חיבור (${response.code}): בדקו את המפתח או החיבור לאינטרנט")
                }
                val root = json.parseToJsonElement(rawBody).jsonObject
                val text = root["candidates"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("content")
                    ?.jsonObject
                    ?.get("parts")
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("text")
                    ?.jsonPrimitive
                    ?.content
                    ?.trim()
                if (text.isNullOrBlank()) {
                    throw IllegalStateException("לא התקבלה תשובה תקינה מהמודל")
                }
                stripMarkdownFences(text)
            }
        }
    }

    suspend fun testConnection(apiKey: String, model: String): Result<String> {
        val prompt = """החזר JSON בלבד בפורמט: {"status":"ok","greeting":"שלום בלש הקריאה!"}"""
        return postGenerateContent(apiKey, model, prompt, expectJson = true).map {
            "החיבור ל-Gemini תקין ומוכן לשימוש!"
        }
    }

    suspend fun generateStory(
        apiKey: String,
        model: String,
        topic: String,
        level: ReadingLevel
    ): Result<StoryDto> {
        val storyId = "ai_${UUID.randomUUID().toString().take(8)}"
        val levelDescription = when (level) {
            ReadingLevel.EASY -> "רמת מתחיל (גילאי 7-8, משפטים פשוטים וברורים)"
            ReadingLevel.MEDIUM -> "רמת בינוני (גילאי 8-10, אוצר מילים עשיר ועלילה מעניינת)"
            ReadingLevel.HARD -> "רמת מתקדם (גילאי 10-11, טקסט מעמיק עם הסקת מסקנות)"
        }
        val prompt = """
אתה סופר ילדים ואיש חינוך מומחה להבנת הנקרא בעברית לילדים בגילאי 7-11.
כתוב סיפור חינוכי, בטוח, מרתק ומהנה בעברית בנושא: "${topic.trim()}" ב-$levelDescription.
החזר אובייקט JSON תקין בלבד (ללא טקסט נוסף) התואם בדיוק לסכמה הבאה:
{
  "id": "$storyId",
  "title": "כותרת הסיפור",
  "level": "${level.raw}",
  "topic": "${topic.trim()}",
  "preReadingQuestion": "שאלת פתיחה קצרה לחימום המוח לפני הקריאה",
  "vocabulary": [
    {"word": "מילה1", "definition": "פירוש פשוט לילדים", "example": "משפט דוגמה"},
    {"word": "מילה2", "definition": "פירוש פשוט לילדים", "example": "משפט דוגמה"}
  ],
  "paragraphs": [
    {
      "index": 0,
      "sentences": ["משפט 1.", "משפט 2.", "משפט 3."],
      "checkpointQuestion": {"question": "שאלת עצירה קצרה על פסקה 0", "options": ["תשובה א", "תשובה ב"], "correctIndex": 0}
    },
    {
      "index": 1,
      "sentences": ["משפט 1.", "משפט 2.", "משפט 3."],
      "checkpointQuestion": null
    }
  ],
  "questions": [
    {"id": "${storyId}_q1", "dimension": "literal", "type": "multiple_choice", "question": "...", "options": ["...", "...", "..."], "correctIndex": 0, "hint": "...", "evidenceParagraphIndex": 0, "evidenceSentenceIndex": 0},
    {"id": "${storyId}_q2", "dimension": "inference", "type": "multiple_choice", "question": "...", "options": ["...", "...", "..."], "correctIndex": 1, "hint": "...", "evidenceParagraphIndex": 1, "evidenceSentenceIndex": 1},
    {"id": "${storyId}_q3", "dimension": "vocabulary", "type": "multiple_choice", "question": "...", "options": ["...", "...", "..."], "correctIndex": 0, "hint": "...", "evidenceParagraphIndex": 0, "evidenceSentenceIndex": 1},
    {"id": "${storyId}_q4", "dimension": "literal", "type": "highlight_evidence", "question": "בלש הטקסט: לחץ על המשפט שמוכיח ש...", "options": [], "correctIndex": 0, "hint": "...", "evidenceParagraphIndex": 1, "evidenceSentenceIndex": 0},
    {"id": "${storyId}_q5", "dimension": "main_idea", "type": "multiple_choice", "question": "...", "options": ["...", "...", "..."], "correctIndex": 2, "hint": "...", "evidenceParagraphIndex": 1, "evidenceSentenceIndex": 2}
  ]
}
ודא שכל האינדקסים (correctIndex, evidenceParagraphIndex, evidenceSentenceIndex) חוקיים ומדויקים ושתי המילים ב-vocabulary אכן מופיעות בטקסט הסיפור.
        """.trimIndent()

        return postGenerateContent(apiKey, model, prompt, expectJson = true).mapCatching { rawJson ->
            val parsed = json.decodeFromString<StoryDto>(rawJson)
            require(parsed.title.isNotBlank() && parsed.paragraphs.isNotEmpty() && parsed.questions.isNotEmpty()) {
                "הסיפור שנוצר חסר שדות חובה"
            }
            parsed.copy(
                id = storyId,
                level = level.raw,
                topic = topic.trim().ifBlank { parsed.topic }
            )
        }
    }

    suspend fun explainParagraphSimply(
        apiKey: String,
        model: String,
        paragraphText: String
    ): Result<String> {
        val prompt = """
הסבר לילד בן 8 בעברית פשוטה, חמה וברורה (עד 2 משפטים קצרים בלבד!) מה קורה בפסקה הבאה:
"$paragraphText"
החזר JSON בלבד בפורמט: {"explanation": "ההסבר הפשוט כאן"}
        """.trimIndent()

        return postGenerateContent(apiKey, model, prompt, expectJson = true).mapCatching { raw ->
            runCatching {
                json.decodeFromString<ParagraphExplanationDto>(raw).explanation.trim()
            }.getOrDefault(raw.trim())
        }
    }

    suspend fun evaluateOpenAnswer(
        apiKey: String,
        model: String,
        storyTitle: String,
        storyText: String,
        openQuestion: String,
        childAnswer: String
    ): Result<OpenAnswerEvaluation> {
        val prompt = """
אתה מורה מעודד להבנת הנקרא לילדים בגילאי 7-11.
הסיפור: "$storyTitle"
טקסט הסיפור:
$storyText

השאלה הפתוחה שנשאלה: "$openQuestion"
תשובת הילד: "$childAnswer"

בדוק את תשובת הילד אך ורק על בסיס הבנת הנקרא והרעיון שבסיפור! התעלם לחלוטין משגיאות כתיב, ניסוח ילדותי או שגיאות הקלדה/הכתבה קולית.
החזר JSON בלבד בפורמט:
{"understood": true, "feedback": "משוב קצר, חם ומעודד בעברית לילד (משפט או שניים)"}
        """.trimIndent()

        return postGenerateContent(apiKey, model, prompt, expectJson = true).mapCatching { raw ->
            json.decodeFromString<OpenAnswerEvaluation>(raw)
        }
    }

    companion object {
        fun stripMarkdownFences(raw: String): String {
            var cleaned = raw.trim()
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.removePrefix("```json").removePrefix("```").trim()
                if (cleaned.endsWith("```")) {
                    cleaned = cleaned.removeSuffix("```").trim()
                }
            }
            return cleaned
        }
    }
}
