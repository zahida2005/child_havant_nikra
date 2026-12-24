package com.kids.havantnikra.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kids.havantnikra.data.repository.ReadingRepository
import com.kids.havantnikra.domain.model.DetectiveRank
import com.kids.havantnikra.domain.model.DimensionScore
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.SavedWord
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.StoryProgressInfo
import com.kids.havantnikra.domain.model.UserSettings
import com.kids.havantnikra.domain.model.VocabularyItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val allStories: List<Story> = emptyList(),
    val filteredStories: List<Story> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val selectedLevel: ReadingLevel? = null,
    val selectedTag: String? = null,
    val progressMap: Map<String, StoryProgressInfo> = emptyMap(),
    val totalStars: Int = 0,
    val detectiveRank: DetectiveRank = DetectiveRank.ROOKIE,
    val savedWords: List<SavedWord> = emptyList(),
    val dimensionScores: List<DimensionScore> = emptyList()
)

data class ParentAiUiState(
    val apiKeyInput: String = "",
    val modelInput: String = "gemini-3.5-flash-lite",
    val availableModels: List<String> = emptyList(),
    val isLoadingModels: Boolean = false,
    val isTestingConnection: Boolean = false,
    val statusMessage: String? = null,
    val isStatusError: Boolean = false,
    val importMessage: String? = null,
    val isImportError: Boolean = false
)

data class AiStoryCreatorState(
    val isGenerating: Boolean = false,
    val errorMessage: String? = null
)

class AppViewModel(
    private val repository: ReadingRepository
) : ViewModel() {

    private val selectedLevelFlow = MutableStateFlow<ReadingLevel?>(null)
    private val selectedTagFlow = MutableStateFlow<String?>(null)

    private val _parentAiState = MutableStateFlow(ParentAiUiState())
    val parentAiState: StateFlow<ParentAiUiState> = _parentAiState.asStateFlow()

    private val _aiCreatorState = MutableStateFlow(AiStoryCreatorState())
    val aiCreatorState: StateFlow<AiStoryCreatorState> = _aiCreatorState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeededFromAssets()
        }
    }

    private val baseDataFlow = combine(
        repository.userSettingsFlow,
        repository.storiesFlow,
        repository.storyProgressMapFlow,
        repository.totalStarsFlow,
        repository.savedWordsFlow
    ) { settings, stories, progress, stars, words ->
        BaseDataTuple(settings, stories, progress, stars, words)
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        baseDataFlow,
        repository.overallDimensionScoresFlow,
        selectedLevelFlow,
        selectedTagFlow
    ) { base, dimensions, levelFilter, tagFilter ->
        val levelFiltered = if (levelFilter == null) {
            base.stories
        } else {
            base.stories.filter { it.level == levelFilter }
        }
        val availableTags = levelFiltered
            .flatMap { it.tags }
            .distinct()
            .sorted()

        val activeTag = tagFilter?.takeIf { it in availableTags }
        val finalStories = if (activeTag == null) {
            levelFiltered
        } else {
            levelFiltered.filter { activeTag in it.tags }
        }

        HomeUiState(
            isLoading = false,
            settings = base.settings,
            allStories = base.stories,
            filteredStories = finalStories,
            availableTags = availableTags,
            selectedLevel = levelFilter,
            selectedTag = activeTag,
            progressMap = base.progress,
            totalStars = base.stars,
            detectiveRank = DetectiveRank.forStars(base.stars),
            savedWords = base.words,
            dimensionScores = dimensions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    private data class BaseDataTuple(
        val settings: UserSettings,
        val stories: List<Story>,
        val progress: Map<String, StoryProgressInfo>,
        val stars: Int,
        val words: List<SavedWord>
    )

    fun saveProfile(name: String, level: ReadingLevel, applyFilter: Boolean = true) {
        viewModelScope.launch {
            repository.saveProfile(name, level)
            if (applyFilter) {
                selectedLevelFlow.value = level
            }
        }
    }

    fun selectLevelFilter(level: ReadingLevel?) {
        selectedLevelFlow.value = level
        selectedTagFlow.value = null
    }

    fun selectTagFilter(tag: String?) {
        selectedTagFlow.value = if (selectedTagFlow.value == tag) null else tag
    }

    fun adjustFontScale(delta: Float) {
        val current = homeUiState.value.settings.fontScale
        viewModelScope.launch {
            repository.setFontScale((current + delta).coerceIn(0.85f, 1.55f))
        }
    }

    fun saveVocabularyWord(item: VocabularyItem, storyTitle: String) {
        viewModelScope.launch {
            repository.saveVocabularyWord(item, storyTitle)
        }
    }

    fun deleteSavedWord(word: String) {
        viewModelScope.launch {
            repository.deleteSavedWord(word)
        }
    }

    fun generateAiStory(
        topic: String,
        level: ReadingLevel,
        onStoryCreated: (String) -> Unit
    ) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _aiCreatorState.value = AiStoryCreatorState(isGenerating = true, errorMessage = null)
            val result = repository.generateAiStory(topic.trim(), level)
            result.fold(
                onSuccess = { created ->
                    _aiCreatorState.value = AiStoryCreatorState(isGenerating = false, errorMessage = null)
                    onStoryCreated(created.id)
                },
                onFailure = { err ->
                    _aiCreatorState.value = AiStoryCreatorState(
                        isGenerating = false,
                        errorMessage = err.message ?: "לא הצלחנו ליצור סיפור כרגע. אפשר להמשיך בכל הסיפורים ב-Offline!"
                    )
                }
            )
        }
    }

    fun clearAiCreatorError() {
        _aiCreatorState.value = _aiCreatorState.value.copy(errorMessage = null)
    }

    // --- Parent Zone Actions ---

    fun loadExistingGeminiSettings() {
        viewModelScope.launch {
            val (key, model) = repository.getDecryptedGeminiConfig()
            _parentAiState.value = _parentAiState.value.copy(
                apiKeyInput = key,
                modelInput = model,
                statusMessage = null,
                importMessage = null
            )
        }
    }

    fun updateApiKeyInput(value: String) {
        _parentAiState.value = _parentAiState.value.copy(apiKeyInput = com.kids.havantnikra.data.remote.GeminiApiService.sanitizeApiKey(value), statusMessage = null)
    }

    fun updateModelInput(value: String) {
        _parentAiState.value = _parentAiState.value.copy(modelInput = value, statusMessage = null)
    }

    fun testAndSaveGeminiConnection() {
        val key = _parentAiState.value.apiKeyInput.trim()
        val model = _parentAiState.value.modelInput.trim().ifBlank { "gemini-3.5-flash-lite" }
        if (key.isBlank()) {
            _parentAiState.value = _parentAiState.value.copy(
                statusMessage = "נא להדביק מפתח Gemini API לפני הבדיקה",
                isStatusError = true
            )
            return
        }
        viewModelScope.launch {
            _parentAiState.value = _parentAiState.value.copy(
                isTestingConnection = true,
                statusMessage = null
            )
            val result = repository.testAndSaveGeminiConfig(key, model)
            result.fold(
                onSuccess = { ok ->
                    _parentAiState.value = _parentAiState.value.copy(
                        isTestingConnection = false,
                        modelInput = ok.resolvedModel,
                        statusMessage = ok.message,
                        isStatusError = false
                    )
                },
                onFailure = { err ->
                    // Still allow saving locally or report clear offline-safe message
                    _parentAiState.value = _parentAiState.value.copy(
                        isTestingConnection = false,
                        statusMessage = err.message ?: "הבדיקה נכשלה – בדקו חיבור לאינטרנט או תקינות מפתח",
                        isStatusError = true
                    )
                }
            )
        }
    }

    fun loadAvailableGeminiModels() {
        val key = _parentAiState.value.apiKeyInput
        viewModelScope.launch {
            _parentAiState.value = _parentAiState.value.copy(isLoadingModels = true, statusMessage = null)
            repository.fetchGeminiModels(key).fold(
                onSuccess = { models ->
                    _parentAiState.value = _parentAiState.value.copy(
                        isLoadingModels = false,
                        availableModels = models,
                        statusMessage = "נמצאו ${models.size} מודלים זמינים במפתח שלכם",
                        isStatusError = false
                    )
                },
                onFailure = { err ->
                    _parentAiState.value = _parentAiState.value.copy(
                        isLoadingModels = false,
                        statusMessage = err.message ?: "לא הצלחנו למשוך רשימת מודלים",
                        isStatusError = true
                    )
                }
            )
        }
    }

    fun clearGeminiApiKey() {
        viewModelScope.launch {
            repository.clearGeminiKey()
            _parentAiState.value = _parentAiState.value.copy(
                apiKeyInput = "",
                statusMessage = "המפתח נמחק. האפליקציה פועלת במצב 100% Offline טהור.",
                isStatusError = false
            )
        }
    }

    fun importStoriesFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val readResult = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: throw IllegalStateException("לא ניתן לקרוא את הקובץ שנבחר")
            }
            readResult.fold(
                onSuccess = { rawJson ->
                    repository.importStoriesFromJson(rawJson).fold(
                        onSuccess = { count ->
                            _parentAiState.value = _parentAiState.value.copy(
                                importMessage = "יובאו בהצלחה $count סיפורים לספרייה המקומית!",
                                isImportError = false
                            )
                        },
                        onFailure = { err ->
                            _parentAiState.value = _parentAiState.value.copy(
                                importMessage = "שגיאה בייבוא JSON: ${err.message}",
                                isImportError = true
                            )
                        }
                    )
                },
                onFailure = { err ->
                    _parentAiState.value = _parentAiState.value.copy(
                        importMessage = "שגיאה בפתיחת קובץ: ${err.message}",
                        isImportError = true
                    )
                }
            )
        }
    }

    companion object {
        fun factory(repository: ReadingRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(repository) as T
                }
            }
    }
}
