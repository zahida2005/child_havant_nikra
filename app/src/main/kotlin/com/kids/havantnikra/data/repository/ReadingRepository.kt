package com.kids.havantnikra.data.repository

import android.content.Context
import com.kids.havantnikra.data.local.AppDao
import com.kids.havantnikra.data.local.SavedWordEntity
import com.kids.havantnikra.data.local.StoryAttemptEntity
import com.kids.havantnikra.data.local.StoryMapper
import com.kids.havantnikra.data.preferences.UserPreferencesDataStore
import com.kids.havantnikra.data.remote.GeminiApiService
import com.kids.havantnikra.data.remote.GeminiConnectionResult
import com.kids.havantnikra.data.remote.OpenAnswerEvaluation
import com.kids.havantnikra.domain.model.ComprehensionDimension
import com.kids.havantnikra.domain.model.DimensionScore
import com.kids.havantnikra.domain.model.MissionResult
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.SavedWord
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.StoryDto
import com.kids.havantnikra.domain.model.StoryProgressInfo
import com.kids.havantnikra.domain.model.StorySource
import com.kids.havantnikra.domain.model.UserSettings
import com.kids.havantnikra.domain.model.VocabularyItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ReadingRepository(
    private val appContext: Context,
    private val dao: AppDao,
    private val preferences: UserPreferencesDataStore,
    private val geminiApi: GeminiApiService
) {

    val userSettingsFlow: Flow<UserSettings> = preferences.userSettingsFlow

    val storiesFlow: Flow<List<Story>> = dao.observeAllStories().map { entities ->
        entities.map(StoryMapper::entityToDomain)
    }

    val storyProgressMapFlow: Flow<Map<String, StoryProgressInfo>> =
        dao.observeAllAttempts().map { attempts ->
            attempts.groupBy { it.storyId }.mapValues { (storyId, list) ->
                StoryProgressInfo(
                    storyId = storyId,
                    bestStars = list.maxOfOrNull { it.stars } ?: 0,
                    attemptsCount = list.size,
                    lastCompletedAt = list.maxOfOrNull { it.timestamp } ?: 0L
                )
            }
        }

    val totalStarsFlow: Flow<Int> = storyProgressMapFlow.map { map ->
        map.values.sumOf { it.bestStars }
    }

    val overallDimensionScoresFlow: Flow<List<DimensionScore>> =
        dao.observeAllAttempts().map { attempts ->
            listOf(
                DimensionScore(
                    ComprehensionDimension.LITERAL,
                    attempts.sumOf { it.literalCorrect },
                    attempts.sumOf { it.literalTotal }
                ),
                DimensionScore(
                    ComprehensionDimension.INFERENCE,
                    attempts.sumOf { it.inferenceCorrect },
                    attempts.sumOf { it.inferenceTotal }
                ),
                DimensionScore(
                    ComprehensionDimension.VOCABULARY,
                    attempts.sumOf { it.vocabularyCorrect },
                    attempts.sumOf { it.vocabularyTotal }
                ),
                DimensionScore(
                    ComprehensionDimension.MAIN_IDEA,
                    attempts.sumOf { it.mainIdeaCorrect },
                    attempts.sumOf { it.mainIdeaTotal }
                )
            )
        }

    val savedWordsFlow: Flow<List<SavedWord>> = dao.observeSavedWords().map { list ->
        list.map(StoryMapper::savedWordToDomain)
    }

    /** Seeds the 30 offline builtin stories from app/src/main/assets/stories.json on first run. */
    suspend fun ensureSeededFromAssets() = withContext(Dispatchers.IO) {
        if (dao.getStoryCount() >= 30) return@withContext
        runCatching {
            val rawJson = appContext.assets.open("stories.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            val dtos = StoryMapper.json.decodeFromString<List<StoryDto>>(rawJson)
            val entities = dtos.mapIndexed { index, dto ->
                StoryMapper.dtoToEntity(
                    dto = dto,
                    source = StorySource.BUILTIN,
                    createdAt = index.toLong()
                )
            }
            dao.upsertStories(entities)
        }
    }

    suspend fun getStoryById(storyId: String): Story? = withContext(Dispatchers.IO) {
        dao.getStoryById(storyId)?.let(StoryMapper::entityToDomain)
    }

    /** Merges external offline JSON stories imported via Parent Zone into Room DB. */
    suspend fun importStoriesFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawJson.trim()
            val dtos: List<StoryDto> = if (trimmed.startsWith("[")) {
                StoryMapper.json.decodeFromString<List<StoryDto>>(trimmed)
            } else {
                listOf(StoryMapper.json.decodeFromString<StoryDto>(trimmed))
            }
            require(dtos.isNotEmpty()) { "הקובץ אינו מכיל סיפורים" }
            val now = System.currentTimeMillis()
            val entities = dtos.mapIndexed { idx, dto ->
                require(dto.id.isNotBlank() && dto.title.isNotBlank() && dto.paragraphs.isNotEmpty()) {
                    "מבנה הסיפור '${dto.title}' אינו תקין"
                }
                StoryMapper.dtoToEntity(
                    dto = dto,
                    source = StorySource.IMPORTED,
                    createdAt = now + idx
                )
            }
            dao.upsertStories(entities)
            entities.size
        }
    }

    suspend fun saveProfile(name: String, level: ReadingLevel) {
        preferences.saveProfile(name, level)
    }

    suspend fun setFontScale(scale: Float) {
        preferences.setFontScale(scale)
    }

    suspend fun saveVocabularyWord(item: VocabularyItem, storyTitle: String) = withContext(Dispatchers.IO) {
        dao.saveWord(
            SavedWordEntity(
                word = item.word,
                definition = item.definition,
                example = item.example,
                storyTitle = storyTitle,
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSavedWord(word: String) = withContext(Dispatchers.IO) {
        dao.deleteSavedWord(word)
    }

    suspend fun recordCompletedMission(
        story: Story,
        firstTryCorrectByQuestionId: Map<String, Boolean>,
        bonusAiStar: Boolean
    ): MissionResult = withContext(Dispatchers.IO) {
        val questions = story.questions
        val totalQ = questions.size.coerceAtLeast(1)
        val firstTryCorrectCount = questions.count { firstTryCorrectByQuestionId[it.id] == true }

        val ratio = firstTryCorrectCount.toFloat() / totalQ.toFloat()
        val baseStars = when {
            ratio >= 0.85f -> 3
            ratio >= 0.55f -> 2
            else -> 1
        }
        val finalStars = (baseStars + if (bonusAiStar) 1 else 0).coerceAtMost(4)

        fun countDim(dim: ComprehensionDimension): Pair<Int, Int> {
            val dimQs = questions.filter { it.parsedDimension == dim }
            val correct = dimQs.count { firstTryCorrectByQuestionId[it.id] == true }
            return correct to dimQs.size
        }

        val (litC, litT) = countDim(ComprehensionDimension.LITERAL)
        val (infC, infT) = countDim(ComprehensionDimension.INFERENCE)
        val (vocC, vocT) = countDim(ComprehensionDimension.VOCABULARY)
        val (mainC, mainT) = countDim(ComprehensionDimension.MAIN_IDEA)

        val todayEpochDay = LocalDate.now().toEpochDay()
        dao.insertAttempt(
            StoryAttemptEntity(
                storyId = story.id,
                stars = finalStars,
                correctCount = firstTryCorrectCount,
                totalQuestions = questions.size,
                literalCorrect = litC,
                literalTotal = litT,
                inferenceCorrect = infC,
                inferenceTotal = infT,
                vocabularyCorrect = vocC,
                vocabularyTotal = vocT,
                mainIdeaCorrect = mainC,
                mainIdeaTotal = mainT,
                completedAtEpochDay = todayEpochDay,
                timestamp = System.currentTimeMillis()
            )
        )

        val newStreak = preferences.recordReadingDay(todayEpochDay)

        val scores = listOf(
            DimensionScore(ComprehensionDimension.LITERAL, litC, litT),
            DimensionScore(ComprehensionDimension.INFERENCE, infC, infT),
            DimensionScore(ComprehensionDimension.VOCABULARY, vocC, vocT),
            DimensionScore(ComprehensionDimension.MAIN_IDEA, mainC, mainT)
        ).filter { it.total > 0 }

        val strongest = scores.maxWithOrNull(
            compareBy<DimensionScore> { it.percentage }.thenBy { it.correct }
        )?.dimension ?: ComprehensionDimension.LITERAL

        MissionResult(
            storyId = story.id,
            storyTitle = story.title,
            starsEarned = finalStars,
            bonusAiStar = bonusAiStar,
            newStreakDays = newStreak,
            dimensionScores = scores,
            strongestDimension = strongest
        )
    }

    // --- Optional Google Gemini AI Capabilities ---

    suspend fun getDecryptedGeminiConfig(): Pair<String, String> =
        preferences.getDecryptedGeminiKeyAndModel()

    suspend fun testAndSaveGeminiConfig(apiKey: String, model: String): Result<GeminiConnectionResult> {
        val result = geminiApi.testConnection(apiKey, model)
        result.onSuccess { ok ->
            preferences.saveGeminiConfig(apiKey, ok.resolvedModel, verified = true)
        }
        return result
    }

    suspend fun fetchGeminiModels(apiKey: String): Result<List<String>> =
        geminiApi.fetchAvailableModels(apiKey)

    suspend fun saveGeminiConfigOffline(apiKey: String, model: String) {
        preferences.saveGeminiConfig(apiKey, model, verified = apiKey.isNotBlank())
    }

    suspend fun clearGeminiKey() {
        preferences.clearGeminiKey()
    }

    suspend fun generateAiStory(topic: String, level: ReadingLevel): Result<Story> {
        val (apiKey, model) = preferences.getDecryptedGeminiKeyAndModel()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("לא הוגדר מפתח Gemini באזור ההורים"))
        }
        return geminiApi.generateStory(apiKey, model, topic, level).mapCatching { dto ->
            val entity = StoryMapper.dtoToEntity(
                dto = dto,
                source = StorySource.AI,
                createdAt = System.currentTimeMillis()
            )
            dao.upsertStory(entity)
            StoryMapper.entityToDomain(entity)
        }
    }

    suspend fun explainParagraphWithAi(paragraphText: String): Result<String> {
        val (apiKey, model) = preferences.getDecryptedGeminiKeyAndModel()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("מצב Offline פעיל – לא הוגדר מפתח AI"))
        }
        return geminiApi.explainParagraphSimply(apiKey, model, paragraphText)
    }

    suspend fun evaluateOpenAnswerWithAi(
        story: Story,
        openQuestion: String,
        childAnswer: String
    ): Result<OpenAnswerEvaluation> {
        val (apiKey, model) = preferences.getDecryptedGeminiKeyAndModel()
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("מצב Offline פעיל"))
        }
        return geminiApi.evaluateOpenAnswer(
            apiKey = apiKey,
            model = model,
            storyTitle = story.title,
            storyText = story.fullText,
            openQuestion = openQuestion,
            childAnswer = childAnswer
        )
    }
}
