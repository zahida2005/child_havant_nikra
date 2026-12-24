package com.kids.havantnikra.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.SavedWord
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.StoryDto
import com.kids.havantnikra.domain.model.StoryParagraph
import com.kids.havantnikra.domain.model.StoryQuestion
import com.kids.havantnikra.domain.model.StorySource
import com.kids.havantnikra.domain.model.VocabularyItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val level: String,
    val topic: String,
    val preReadingQuestion: String,
    val vocabularyJson: String,
    val paragraphsJson: String,
    val questionsJson: String,
    val source: String = StorySource.BUILTIN.raw,
    val createdAt: Long = 0L
)

@Entity(tableName = "story_attempts")
data class StoryAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val storyId: String,
    val stars: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val literalCorrect: Int,
    val literalTotal: Int,
    val inferenceCorrect: Int,
    val inferenceTotal: Int,
    val vocabularyCorrect: Int,
    val vocabularyTotal: Int,
    val mainIdeaCorrect: Int,
    val mainIdeaTotal: Int,
    val completedAtEpochDay: Long,
    val timestamp: Long
)

@Entity(tableName = "saved_words")
data class SavedWordEntity(
    @PrimaryKey val word: String,
    val definition: String,
    val example: String,
    val storyTitle: String,
    val savedAt: Long
)

object StoryMapper {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun dtoToEntity(
        dto: StoryDto,
        source: StorySource = StorySource.BUILTIN,
        createdAt: Long = System.currentTimeMillis()
    ): StoryEntity = StoryEntity(
        id = dto.id,
        title = dto.title,
        level = dto.level,
        topic = dto.topic,
        preReadingQuestion = dto.preReadingQuestion,
        vocabularyJson = json.encodeToString(dto.vocabulary),
        paragraphsJson = json.encodeToString(dto.paragraphs),
        questionsJson = json.encodeToString(dto.questions),
        source = source.raw,
        createdAt = createdAt
    )

    fun entityToDomain(entity: StoryEntity): Story = Story(
        id = entity.id,
        title = entity.title,
        level = ReadingLevel.fromRaw(entity.level),
        topic = entity.topic,
        preReadingQuestion = entity.preReadingQuestion,
        vocabulary = runCatching {
            json.decodeFromString<List<VocabularyItem>>(entity.vocabularyJson)
        }.getOrDefault(emptyList()),
        paragraphs = runCatching {
            json.decodeFromString<List<StoryParagraph>>(entity.paragraphsJson)
        }.getOrDefault(emptyList()),
        questions = runCatching {
            json.decodeFromString<List<StoryQuestion>>(entity.questionsJson)
        }.getOrDefault(emptyList()),
        source = StorySource.fromRaw(entity.source),
        createdAt = entity.createdAt
    )

    fun savedWordToDomain(entity: SavedWordEntity): SavedWord = SavedWord(
        word = entity.word,
        definition = entity.definition,
        example = entity.example,
        storyTitle = entity.storyTitle,
        savedAt = entity.savedAt
    )
}
