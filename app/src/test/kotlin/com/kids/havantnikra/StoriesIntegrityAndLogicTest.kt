package com.kids.havantnikra

import com.kids.havantnikra.data.local.StoryMapper
import com.kids.havantnikra.data.preferences.UserPreferencesDataStore
import com.kids.havantnikra.data.remote.GeminiApiService
import com.kids.havantnikra.domain.model.ComprehensionDimension
import com.kids.havantnikra.domain.model.DetectiveRank
import com.kids.havantnikra.domain.model.QuestionType
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.StoryDto
import com.kids.havantnikra.domain.model.StorySource
import com.kids.havantnikra.domain.model.VocabularyItem
import com.kids.havantnikra.ui.util.HebrewWordMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StoriesIntegrityAndLogicTest {

    private fun loadStoriesFile(): File {
        val candidates = listOf(
            File("src/main/assets/stories.json"),
            File("app/src/main/assets/stories.json")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun `all 30 offline stories parse cleanly and have valid indices and tags`() {
        val rawJson = loadStoriesFile().readText(Charsets.UTF_8)
        val dtos = StoryMapper.json.decodeFromString<List<StoryDto>>(rawJson)
        assertEquals(30, dtos.size)

        val domainStories = dtos.map { dto ->
            StoryMapper.entityToDomain(StoryMapper.dtoToEntity(dto, StorySource.BUILTIN))
        }

        assertEquals(10, domainStories.count { it.level == ReadingLevel.EASY })
        assertEquals(10, domainStories.count { it.level == ReadingLevel.MEDIUM })
        assertEquals(10, domainStories.count { it.level == ReadingLevel.HARD })

        val seenDimensions = mutableSetOf<ComprehensionDimension>()

        domainStories.forEach { story ->
            assertTrue("Story ${story.id} must have title", story.title.isNotBlank())
            assertTrue("Story ${story.id} must have tags", story.tags.isNotEmpty())
            assertTrue("Story ${story.id} must have paragraphs", story.paragraphs.isNotEmpty())
            assertTrue("Story ${story.id} must have questions", story.questions.isNotEmpty())

            story.paragraphs.forEach { p ->
                assertTrue(p.sentences.isNotEmpty())
                p.checkpointQuestion?.let { cp ->
                    assertTrue(cp.correctIndex in cp.options.indices)
                }
            }

            story.questions.forEach { q ->
                seenDimensions.add(q.parsedDimension)
                assertTrue(
                    "Invalid evidenceParagraphIndex in ${q.id}",
                    q.evidenceParagraphIndex in story.paragraphs.indices
                )
                val evidencePara = story.paragraphs[q.evidenceParagraphIndex]
                assertTrue(
                    "Invalid evidenceSentenceIndex in ${q.id}",
                    q.evidenceSentenceIndex in evidencePara.sentences.indices
                )
                if (q.parsedType == QuestionType.MULTIPLE_CHOICE) {
                    assertTrue("Invalid correctIndex in ${q.id}", q.correctIndex in q.options.indices)
                }
            }
        }

        assertEquals(ComprehensionDimension.entries.toSet(), seenDimensions)
    }

    @Test
    fun `hebrew word matcher handles punctuation prefixes and plurals`() {
        val vocab = listOf(
            VocabularyItem("מכתש", "בור עגול", "דוגמה"),
            VocabularyItem("שריון", "כיסוי קשה", "דוגמה"),
            VocabularyItem("מסקרן", "מעורר סקרנות", "דוגמה")
        )

        assertNotNull(HebrewWordMatcher.findMatchingVocabulary("מכתשים.", vocab))
        assertNotNull(HebrewWordMatcher.findMatchingVocabulary("השריון", vocab))
        assertNotNull(HebrewWordMatcher.findMatchingVocabulary("מסקרן,", vocab))
    }

    @Test
    fun `streak and detective rank calculations are accurate`() {
        assertEquals(1, UserPreferencesDataStore.computeNextStreak(0, -1L, 100L))
        assertEquals(1, UserPreferencesDataStore.computeNextStreak(1, 100L, 100L))
        assertEquals(2, UserPreferencesDataStore.computeNextStreak(1, 100L, 101L))
        assertEquals(1, UserPreferencesDataStore.computeNextStreak(5, 100L, 105L))

        assertEquals(DetectiveRank.ROOKIE, DetectiveRank.forStars(0))
        assertEquals(DetectiveRank.JUNIOR, DetectiveRank.forStars(12))
        assertEquals(DetectiveRank.GRAND, DetectiveRank.forStars(90))
    }

    @Test
    fun `gemini markdown fence stripper cleans json responses`() {
        val fenced = "```json\n{\"status\":\"ok\"}\n```"
        assertEquals("{\"status\":\"ok\"}", GeminiApiService.stripMarkdownFences(fenced))
    }

    @Test
    fun `gemini api key is sanitized from hidden characters`() {
        val raw = " \u200F\"AIzaSy abc\n123\u200E\" "
        assertEquals("AIzaSyabc123", GeminiApiService.sanitizeApiKey(raw))
    }

    @Test
    fun `legacy gemini model ids migrate to current models`() {
        assertEquals("gemini-3.5-flash-lite", GeminiApiService.normalizeModelId("gemini-2.5-flash"))
        assertEquals("gemini-4-hydrogen", GeminiApiService.normalizeModelId("models/Gemini-4-Hydrogen"))
        assertEquals("gemini-3.5-flash-lite", GeminiApiService.normalizeModelId(""))
    }

    @Test
    fun `interaction output text is extracted from model_output steps`() {
        val json = kotlinx.serialization.json.Json.parseToJsonElement(
            """{"steps":[{"type":"thought"},{"type":"model_output","content":[{"type":"text","text":"שלום"}]}]}"""
        ) as kotlinx.serialization.json.JsonObject
        assertEquals("שלום", GeminiApiService.extractInteractionOutputText(json))
    }
}
