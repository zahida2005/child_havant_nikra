package com.kids.havantnikra.data.remote

import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.StoryDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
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

data class GeminiModelPreset(
    val id: String,
    val displayLabel: String
)

data class GeminiConnectionResult(
    val resolvedModel: String,
    val message: String
)

private data class HttpAttemptOutcome(
    val code: Int,
    val rawBody: String,
    val isSuccessful: Boolean
)

class GeminiApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun strictInteractionsSafetySettings() = buildJsonArray {
        listOf(
            "harassment",
            "hate_speech",
            "sexually_explicit",
            "dangerous_content"
        ).forEach { harmType ->
            add(
                buildJsonObject {
                    put("type", harmType)
                    put("threshold", "block_low_and_above")
                }
            )
        }
    }

    private fun executeInteractionHttp(
        apiVersion: String,
        cleanKey: String,
        payloadBody: String
    ): HttpAttemptOutcome {
        val url = "https://generativelanguage.googleapis.com/$apiVersion/interactions"
        val body = payloadBody.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", cleanKey)
            .addHeader("Api-Revision", API_REVISION)
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        return try { client.newCall(request).execute().use { response ->
            HttpAttemptOutcome(
                code = response.code,
                rawBody = response.body?.string().orEmpty(),
                isSuccessful = response.isSuccessful
            )
        } } catch (e: java.io.IOException) {
            HttpAttemptOutcome(code = 0, rawBody = e.message.orEmpty(), isSuccessful = false)
        }
    }

    private fun buildInteractionPayload(
        modelId: String,
        prompt: String,
        expectJson: Boolean,
        includeThinkingConfig: Boolean
    ): String {
        val payload = buildJsonObject {
            put("model", modelId)
            put("input", prompt)
            put("store", false)
            put("safety_settings", strictInteractionsSafetySettings())
            if (includeThinkingConfig) {
                put(
                    "generation_config",
                    buildJsonObject {
                        put("thinking_level", "low")
                    }
                )
            }
            if (expectJson) {
                put(
                    "response_format",
                    buildJsonObject {
                        put("type", "text")
                        put("mime_type", "application/json")
                    }
                )
            }
        }
        return json.encodeToString(JsonObject.serializer(), payload)
    }

    private fun callSingleModelInteraction(
        cleanKey: String,
        modelId: String,
        prompt: String,
        expectJson: Boolean
    ): HttpAttemptOutcome {
        val payloadWithThinking = buildInteractionPayload(
            modelId = modelId,
            prompt = prompt,
            expectJson = expectJson,
            includeThinkingConfig = true
        )
        // Try stable v1 first; if 404 (e.g. preview/v1beta model), try v1beta
        var outcome = executeInteractionHttp("v1", cleanKey, payloadWithThinking)
        if (outcome.code == 404) {
            outcome = executeInteractionHttp("v1beta", cleanKey, payloadWithThinking)
        }
        // If a custom model does not accept thinking_level=low, retry once without generation_config
        if (outcome.code == 400 && outcome.rawBody.contains("thinking", ignoreCase = true)) {
            val plainPayload = buildInteractionPayload(
                modelId = modelId,
                prompt = prompt,
                expectJson = expectJson,
                includeThinkingConfig = false
            )
            outcome = executeInteractionHttp("v1beta", cleanKey, plainPayload)
        }
        return outcome
    }

    private suspend fun postInteraction(
        apiKey: String,
        model: String,
        prompt: String,
        expectJson: Boolean,
        allowModelFallback: Boolean = true
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = sanitizeApiKey(apiKey)
            require(cleanKey.isNotBlank()) { "לא הוגדר מפתח Gemini API" }

            val primaryModel = normalizeModelId(model)
            val candidateModels = if (allowModelFallback) {
                (listOf(primaryModel) + FALLBACK_MODELS).distinct()
            } else {
                listOf(primaryModel)
            }

            var lastOutcome: HttpAttemptOutcome? = null
            var lastTriedModel = primaryModel

            for (candidate in candidateModels) {
                lastTriedModel = candidate
                val outcome = callSingleModelInteraction(
                    cleanKey = cleanKey,
                    modelId = candidate,
                    prompt = prompt,
                    expectJson = expectJson
                )
                lastOutcome = outcome
                if (outcome.isSuccessful) {
                    val root = json.parseToJsonElement(outcome.rawBody).jsonObject
                    val text = extractInteractionOutputText(root)
                    if (text.isBlank()) {
                        throw IllegalStateException("לא התקבלה תשובת טקסט תקינה מהמודל ($candidate)")
                    }
                    return@runCatching stripMarkdownFences(text) to candidate
                }
                // Only fall back to next model if model was not found (404) or paid-only tier mismatch (403 on paid model)
                val shouldTryNext = outcome.code == 404 || outcome.code == 0 ||
                    outcome.code == 429 || outcome.code in 500..599 ||
                    (outcome.code == 403 && candidate in PAID_ONLY_MODELS)
                if (!shouldTryNext) {
                    break
                }
            }

            val failed = lastOutcome ?: HttpAttemptOutcome(0, "", false)
            throw IllegalStateException(formatHebrewApiError(failed.code, failed.rawBody, lastTriedModel))
        }
    }

    suspend fun testConnection(apiKey: String, model: String): Result<GeminiConnectionResult> {
        val requestedModel = normalizeModelId(model)
        val prompt = """החזר אובייקט JSON תקין בלבד בפורמט: {"status":"ok","greeting":"שלום בלש הקריאה!"}"""
        return postInteraction(
            apiKey = apiKey,
            model = requestedModel,
            prompt = prompt,
            expectJson = true,
            allowModelFallback = true
        ).map { (_, resolvedModel) ->
            val msg = if (resolvedModel == requestedModel) {
                "החיבור ל-Gemini תקין ומוכן לשימוש! (מודל פעיל: $resolvedModel)"
            } else {
                "החיבור ל-Gemini תקין! המודל הותאם אוטומטית למודל הפעיל בחשבונך: $resolvedModel"
            }
            GeminiConnectionResult(resolvedModel = resolvedModel, message = msg)
        }
    }

    suspend fun fetchAvailableModels(apiKey: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = sanitizeApiKey(apiKey)
            require(cleanKey.isNotBlank()) { "נא להזין מפתח Gemini API תחילה" }

            val url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"
            val request = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", cleanKey)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(formatHebrewApiError(response.code, rawBody, ""))
                }
                val root = json.parseToJsonElement(rawBody).jsonObject
                val modelsArray = root["models"]?.jsonArray ?: emptyList()
                val discovered = modelsArray.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val rawName = obj["name"]?.jsonPrimitive?.content.orEmpty()
                    val shortId = rawName.removePrefix("models/").trim()
                    shortId.takeIf { isModernTextGenerationModel(it) }
                }.distinct()

                if (discovered.isEmpty()) {
                    RECOMMENDED_MODELS.map { it.id }
                } else {
                    // Prioritize recommended models at the top of the discovered list
                    val recommendedOrder = RECOMMENDED_MODELS.map { it.id }
                    discovered.sortedWith(
                        compareBy<String> { id ->
                            val idx = recommendedOrder.indexOf(id)
                            if (idx >= 0) idx else Int.MAX_VALUE
                        }.thenByDescending { it }
                    )
                }
            }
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

        return postInteraction(apiKey, model, prompt, expectJson = true).mapCatching { (rawJson, _) ->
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
הסבר לילד בכיתה ד' בעברית פשוטה, חמה וברורה (עד 2 משפטים קצרים בלבד!) מה קורה בפסקה הבאה:
"$paragraphText"
החזר JSON בלבד בפורמט: {"explanation": "ההסבר הפשוט כאן"}
        """.trimIndent()

        return postInteraction(apiKey, model, prompt, expectJson = true).mapCatching { (raw, _) ->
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

        return postInteraction(apiKey, model, prompt, expectJson = true).mapCatching { (raw, _) ->
            json.decodeFromString<OpenAnswerEvaluation>(raw)
        }
    }

    private fun formatHebrewApiError(code: Int, rawBody: String, modelId: String): String {
        val serverMessage = runCatching {
            val root = json.parseToJsonElement(rawBody).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
                ?: root["errors"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull().orEmpty()

        val detailSuffix = if (serverMessage.isNotBlank()) " ($serverMessage)" else ""
        return when (code) {
            400 -> if (serverMessage.contains("API key", ignoreCase = true) ||
                serverMessage.contains("API_KEY", ignoreCase = true)
            ) {
                "המפתח אינו תקין (שגיאה 400). ודאו שהדבקתם את כל תווי המפתח מ-Google AI Studio ללא תווים חסרים."
            } else {
                "בקשה לא תקינה מול Gemini (400)$detailSuffix"
            }
            401, 403 -> if (modelId in PAID_ONLY_MODELS) {
                "המודל $modelId זמין לחשבונות בתשלום בלבד (403). בחרו מודל חינמי כמו gemini-4-hydrogen או gemini-3.5-flash-lite."
            } else {
                "אין הרשאה למפתח זה ($code). בדקו שהמפתח פעיל ב-Google AI Studio$detailSuffix"
            }
            404 -> "המודל '${modelId.ifBlank { "שנבחר" }}' לא נמצא (404). לחצו על 'משוך מודלים זמינים מהמפתח' כדי לבחור מודל פעיל בחשבונכם."
            0 -> "אין תקשורת עם Gemini (פסק זמן או אין אינטרנט). נסו שוב."
            500, 502, 503, 504 -> "המודל $modelId עמוס כרגע ($code). נסו שוב בעוד רגע או בחרו מודל אחר."
            429 -> "חריגה ממכסת הבקשות לדקה בחשבון החינמי (429). המתינו כחצי דקה ונסו שוב."
            else -> "שגיאת תקשורת מול Gemini (קוד $code). בדקו חיבור לאינטרנט או תקינות מפתח$detailSuffix"
        }
    }

    companion object {
        const val API_REVISION = "2026-05-20"
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

        val RECOMMENDED_MODELS: List<GeminiModelPreset> = listOf(
            GeminiModelPreset("gemini-3.5-flash-lite", "gemini-3.5-flash-lite • מומלץ, יציב וחינמי"),
            GeminiModelPreset("gemini-3.1-flash-lite", "gemini-3.1-flash-lite • קליל וחינמי"),
            GeminiModelPreset("gemini-helium", "gemini-helium • מהיר (לעיתים עמוס)"),
            GeminiModelPreset("gemini-4-hydrogen", "gemini-4-hydrogen • Gemini 4"),
            GeminiModelPreset("gemini-4-neon", "gemini-4-neon • מתקדם (בתשלום)"),
            GeminiModelPreset("gemini-4-carbon", "gemini-4-carbon • חשיבה עמוקה (בתשלום)")
        )

        private val FALLBACK_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-helium",
            "gemini-4-hydrogen"
        )

        private val PAID_ONLY_MODELS = setOf(
            "gemini-4-neon",
            "gemini-4-carbon"
        )

        private val INVISIBLE_AND_WHITESPACE_REGEX =
            Regex("[\\s\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF\"']")

        /**
         * Removes accidental spaces, line breaks, quotes, and invisible RTL/LTR BiDi marks
         * that Android clipboards often attach when copying keys in a Hebrew UI.
         */
        fun sanitizeApiKey(raw: String): String =
            raw.replace(INVISIBLE_AND_WHITESPACE_REGEX, "")

        /**
         * Cleans model names (stripping any leading `models/` prefix or hidden chars) and
         * automatically migrates deprecated/shut-down Gemini 1.5/2.0/2.5 model IDs to current models.
         */
        fun normalizeModelId(raw: String): String {
            val cleaned = raw
                .replace(INVISIBLE_AND_WHITESPACE_REGEX, "")
                .removePrefix("models/")
                .lowercase()
            if (cleaned.isBlank()) return DEFAULT_MODEL

            return when {
                cleaned.startsWith("gemini-1.5") -> DEFAULT_MODEL
                cleaned.startsWith("gemini-2.0-flash-lite") -> "gemini-3.5-flash-lite"
                cleaned.startsWith("gemini-2.0") -> DEFAULT_MODEL
                cleaned.startsWith("gemini-2.5-flash-lite") -> "gemini-3.5-flash-lite"
                cleaned.startsWith("gemini-2.5-pro") -> "gemini-4-hydrogen"
                cleaned.startsWith("gemini-2.5") -> DEFAULT_MODEL
                cleaned == "gemini-3-pro-preview" -> "gemini-4-hydrogen"
                cleaned == "gemini-3.5-flash" || cleaned == "gemini-3.7-flash" -> DEFAULT_MODEL
                cleaned == "gemini-4-argon" -> "gemini-4-carbon"
                else -> cleaned
            }
        }

        internal fun isModernTextGenerationModel(modelId: String): Boolean {
            val id = modelId.lowercase()
            if (!id.startsWith("gemini-") && !id.startsWith("gemma-4")) return false
            val excludedFragments = listOf(
                "gemini-1.",
                "gemini-2.0",
                "gemini-2.5",
                "embedding",
                "tts",
                "image",
                "banana",
                "transcribe",
                "live",
                "omni",
                "robotics",
                "computer-use",
                "decision",
                "veo",
                "imagen",
                "lyria",
                "aqa"
            )
            return excludedFragments.none { id.contains(it) }
        }

        fun extractInteractionOutputText(root: JsonObject): String {
            // Top-level convenience field if present
            root["output_text"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let {
                return it.trim()
            }

            val steps = root["steps"]?.jsonArray
            if (steps != null && steps.isNotEmpty()) {
                val trailingTexts = mutableListOf<String>()
                for (i in steps.indices.reversed()) {
                    val stepObj = steps[i].jsonObject
                    val stepType = stepObj["type"]?.jsonPrimitive?.content.orEmpty()
                    if (stepType == "model_output") {
                        val contentArray = stepObj["content"]?.jsonArray.orEmpty()
                        val stepText = buildString {
                            for (part in contentArray) {
                                val partObj = part.jsonObject
                                val partType = partObj["type"]?.jsonPrimitive?.content
                                if (partType == null || partType == "text") {
                                    val t = partObj["text"]?.jsonPrimitive?.content.orEmpty()
                                    append(t)
                                }
                            }
                        }
                        if (stepText.isNotBlank()) {
                            trailingTexts.add(0, stepText)
                        }
                    } else if (trailingTexts.isNotEmpty()) {
                        break
                    }
                }
                if (trailingTexts.isNotEmpty()) {
                    return trailingTexts.joinToString("").trim()
                }
            }

            // Fallback in case a proxy returns classic candidates structure
            val candidateText = root["candidates"]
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
            return candidateText.orEmpty()
        }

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
