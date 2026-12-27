package com.kids.havantnikra.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kids.havantnikra.data.remote.OpenAnswerEvaluation
import com.kids.havantnikra.data.repository.ReadingRepository
import com.kids.havantnikra.domain.model.MissionResult
import com.kids.havantnikra.domain.model.QuestionType
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.VocabularyItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StorySessionUiState(
    val isLoading: Boolean = true,
    val story: Story? = null,
    // Active Reading state
    val currentParagraphIndex: Int = 0,
    val isFocusMode: Boolean = false,
    val focusedSentenceIndex: Int = 0,
    val solvedCheckpoints: Set<Int> = emptySet(),
    val checkpointWrongFeedback: Boolean = false,
    val selectedVocabWord: VocabularyItem? = null,
    // Optional AI Paragraph Explanation BottomSheet
    val showAiExplanationSheet: Boolean = false,
    val isExplainingParagraph: Boolean = false,
    val aiParagraphExplanation: String? = null,
    // Comprehension Quiz state
    val currentQuestionIndex: Int = 0,
    val selectedAnswerIndex: Int? = null,
    val isCurrentAnswerCorrect: Boolean? = null,
    val showHintButton: Boolean = false,
    val isHintRevealed: Boolean = false,
    val currentQuestionAttempts: Int = 0,
    val firstTryCorrectMap: Map<String, Boolean> = emptyMap(),
    // Optional AI Bonus Open Question at end of quiz
    val isOnAiBonusQuestion: Boolean = false,
    val aiOpenQuestionPrompt: String = "",
    val childOpenAnswerInput: String = "",
    val isEvaluatingOpenAnswer: Boolean = false,
    val openAnswerEvaluation: OpenAnswerEvaluation? = null,
    val openAnswerError: String? = null,
    // Final Mission Summary
    val missionResult: MissionResult? = null
)

class StorySessionViewModel(
    private val storyId: String,
    private val repository: ReadingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorySessionUiState())
    val uiState: StateFlow<StorySessionUiState> = _uiState.asStateFlow()

    init {
        loadStory()
    }

    private fun loadStory() {
        viewModelScope.launch {
            val loaded = repository.getStoryById(storyId)
            val openPrompt = if (loaded != null) {
                "במילים שלך: מה החלק שהכי אהבת או שלמדת מהסיפור \"${loaded.title}\", ולמה?"
            } else {
                ""
            }
            _uiState.value = StorySessionUiState(
                isLoading = false,
                story = loaded,
                aiOpenQuestionPrompt = openPrompt
            )
        }
    }

    // --- Active Reading Actions ---

    fun toggleFocusMode() {
        val cur = _uiState.value
        _uiState.value = cur.copy(
            isFocusMode = !cur.isFocusMode,
            focusedSentenceIndex = 0
        )
    }

    fun selectFocusedSentence(index: Int) {
        _uiState.value = _uiState.value.copy(focusedSentenceIndex = index)
    }

    fun advanceFocusSentence() {
        val cur = _uiState.value
        val paragraph = cur.story?.paragraphs?.getOrNull(cur.currentParagraphIndex) ?: return
        val next = (cur.focusedSentenceIndex + 1) % paragraph.sentences.size.coerceAtLeast(1)
        _uiState.value = cur.copy(focusedSentenceIndex = next)
    }

    fun openVocabularyPopup(item: VocabularyItem) {
        _uiState.value = _uiState.value.copy(selectedVocabWord = item)
    }

    fun dismissVocabularyPopup() {
        _uiState.value = _uiState.value.copy(selectedVocabWord = null)
    }

    /** True once the child attempted any comprehension question in this session. */
    @Volatile
    var hasAnsweredFirstQuestion: Boolean = false
        private set

    fun answerCheckpoint(paragraphIndex: Int, optionIndex: Int) {
        hasAnsweredFirstQuestion = true
        val cur = _uiState.value
        val checkpoint = cur.story?.paragraphs?.getOrNull(paragraphIndex)?.checkpointQuestion ?: return
        if (optionIndex == checkpoint.correctIndex) {
            _uiState.value = cur.copy(
                solvedCheckpoints = cur.solvedCheckpoints + paragraphIndex,
                checkpointWrongFeedback = false
            )
        } else {
            _uiState.value = cur.copy(checkpointWrongFeedback = true)
        }
    }

    fun goToParagraph(index: Int) {
        val cur = _uiState.value
        val story = cur.story ?: return
        if (index in story.paragraphs.indices) {
            _uiState.value = cur.copy(
                currentParagraphIndex = index,
                focusedSentenceIndex = 0,
                checkpointWrongFeedback = false,
                showAiExplanationSheet = false,
                aiParagraphExplanation = null
            )
        }
    }

    fun requestAiParagraphExplanation() {
        val cur = _uiState.value
        val paragraph = cur.story?.paragraphs?.getOrNull(cur.currentParagraphIndex) ?: return
        val paragraphText = paragraph.sentences.joinToString(" ")
        _uiState.value = cur.copy(
            showAiExplanationSheet = true,
            isExplainingParagraph = true,
            aiParagraphExplanation = null
        )
        viewModelScope.launch {
            val res = repository.explainParagraphWithAi(paragraphText)
            _uiState.value = _uiState.value.copy(
                isExplainingParagraph = false,
                aiParagraphExplanation = res.getOrElse {
                    "לא הצלחנו להתחבר ל-AI כרגע (מצב Offline). טיפ בלשי: נסה להקשיב לפסקה בהקראה קולית או ללחוץ על המילים המסומנות בקו!"
                }
            )
        }
    }

    fun dismissAiExplanationSheet() {
        _uiState.value = _uiState.value.copy(showAiExplanationSheet = false)
    }

    // --- Comprehension Quiz Actions ---

    fun submitQuestionAnswer(chosenIndex: Int) {
        val cur = _uiState.value
        if (cur.isCurrentAnswerCorrect == true) return
        val story = cur.story ?: return
        val question = story.questions.getOrNull(cur.currentQuestionIndex) ?: return

        val expectedIndex = when (question.parsedType) {
            QuestionType.MULTIPLE_CHOICE -> question.correctIndex
            QuestionType.HIGHLIGHT_EVIDENCE -> question.evidenceSentenceIndex
        }

        val attempts = cur.currentQuestionAttempts + 1
        val isCorrect = chosenIndex == expectedIndex

        if (isCorrect) {
            val updatedFirstTry = cur.firstTryCorrectMap.toMutableMap()
            if (!updatedFirstTry.containsKey(question.id)) {
                updatedFirstTry[question.id] = (attempts == 1)
            }
            _uiState.value = cur.copy(
                selectedAnswerIndex = chosenIndex,
                isCurrentAnswerCorrect = true,
                showHintButton = false,
                currentQuestionAttempts = attempts,
                firstTryCorrectMap = updatedFirstTry
            )
        } else {
            val updatedFirstTry = cur.firstTryCorrectMap.toMutableMap()
            updatedFirstTry.putIfAbsent(question.id, false)
            // Do NOT reveal the answer! Offer "קבל רמז" and allow retry.
            _uiState.value = cur.copy(
                selectedAnswerIndex = chosenIndex,
                isCurrentAnswerCorrect = false,
                showHintButton = true,
                currentQuestionAttempts = attempts,
                firstTryCorrectMap = updatedFirstTry
            )
        }
    }

    fun revealHint() {
        _uiState.value = _uiState.value.copy(isHintRevealed = true)
    }

    fun advanceFromQuestion(isAiAvailable: Boolean, onMissionFinished: () -> Unit) {
        val cur = _uiState.value
        val story = cur.story ?: return
        if (cur.currentQuestionIndex + 1 < story.questions.size) {
            _uiState.value = cur.copy(
                currentQuestionIndex = cur.currentQuestionIndex + 1,
                selectedAnswerIndex = null,
                isCurrentAnswerCorrect = null,
                showHintButton = false,
                isHintRevealed = false,
                currentQuestionAttempts = 0
            )
        } else if (isAiAvailable && !cur.isOnAiBonusQuestion) {
            _uiState.value = cur.copy(
                isOnAiBonusQuestion = true,
                selectedAnswerIndex = null,
                isCurrentAnswerCorrect = null
            )
        } else {
            finalizeMission(bonusAiStar = false, onMissionFinished = onMissionFinished)
        }
    }

    fun updateOpenAnswerInput(text: String) {
        _uiState.value = _uiState.value.copy(
            childOpenAnswerInput = text,
            openAnswerError = null
        )
    }

    fun submitOpenAnswerToAi() {
        val cur = _uiState.value
        val story = cur.story ?: return
        if (cur.childOpenAnswerInput.trim().length < 2) {
            _uiState.value = cur.copy(openAnswerError = "כתוב או הקלט תשובה קצרה משלך!")
            return
        }
        viewModelScope.launch {
            _uiState.value = cur.copy(isEvaluatingOpenAnswer = true, openAnswerError = null)
            val result = repository.evaluateOpenAnswerWithAi(
                story = story,
                openQuestion = cur.aiOpenQuestionPrompt,
                childAnswer = cur.childOpenAnswerInput.trim()
            )
            result.fold(
                onSuccess = { eval ->
                    _uiState.value = _uiState.value.copy(
                        isEvaluatingOpenAnswer = false,
                        openAnswerEvaluation = eval
                    )
                },
                onFailure = {
                    _uiState.value = _uiState.value.copy(
                        isEvaluatingOpenAnswer = false,
                        openAnswerError = "לא הצלחנו לבדוק מול ה-AI כרגע (מצב Offline) – אפשר להמשיך ישר לסיכום המשימה!"
                    )
                }
            )
        }
    }

    fun finalizeMission(bonusAiStar: Boolean, onMissionFinished: () -> Unit) {
        val cur = _uiState.value
        val story = cur.story ?: return
        if (cur.missionResult != null) {
            onMissionFinished()
            return
        }
        viewModelScope.launch {
            val summary = repository.recordCompletedMission(
                story = story,
                firstTryCorrectByQuestionId = cur.firstTryCorrectMap,
                bonusAiStar = bonusAiStar
            )
            _uiState.value = _uiState.value.copy(missionResult = summary)
            onMissionFinished()
        }
    }

    companion object {
        fun factory(storyId: String, repository: ReadingRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StorySessionViewModel(storyId, repository) as T
                }
            }
    }
}
