package com.kids.havantnikra.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kids.havantnikra.data.repository.ReadingRepository
import com.kids.havantnikra.ui.screens.ActiveReadingScreen
import com.kids.havantnikra.ui.screens.HomeScreen
import com.kids.havantnikra.ui.screens.OnboardingScreen
import com.kids.havantnikra.ui.screens.ParentZoneScreen
import com.kids.havantnikra.ui.screens.PreReadingScreen
import com.kids.havantnikra.ui.screens.QuizScreen
import com.kids.havantnikra.ui.screens.SummaryScreen
import com.kids.havantnikra.ui.screens.VocabularyScreen
import com.kids.havantnikra.ui.util.HebrewTtsManager
import com.kids.havantnikra.ui.viewmodel.AppViewModel
import com.kids.havantnikra.ui.viewmodel.StorySessionViewModel

object Routes {
    const val ONBOARDING = "onboarding?edit={edit}"
    const val HOME = "home"
    const val VOCABULARY = "vocabulary"
    const val PARENT_ZONE = "parent_zone"
    const val STORY_SESSION = "story_session/{storyId}"
    const val PRE_READING = "pre_reading"
    const val ACTIVE_READING = "active_reading"
    const val QUIZ = "quiz"
    const val SUMMARY = "summary"
}

@Composable
fun AppNavGraph(repository: ReadingRepository) {
    val context = LocalContext.current
    val appViewModel: AppViewModel = viewModel(factory = AppViewModel.factory(repository))
    val homeState by appViewModel.homeUiState.collectAsState()
    val parentState by appViewModel.parentAiState.collectAsState()
    val aiCreatorState by appViewModel.aiCreatorState.collectAsState()

    val ttsManager = remember { HebrewTtsManager(context) }
    val isTtsSpeaking by ttsManager.isSpeaking.collectAsState()
    val listenTracker = remember { com.kids.havantnikra.ui.util.ListenTracker(context) }
    val listenMarks by listenTracker.marks.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            ttsManager.shutdown()
        }
    }

    if (homeState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val startDestination = if (homeState.settings.onboardingCompleted) {
        Routes.HOME
    } else {
        "onboarding?edit=false"
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(
            route = Routes.ONBOARDING,
            arguments = listOf(
                navArgument("edit") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val isEdit = backStackEntry.arguments?.getBoolean("edit") ?: false
            OnboardingScreen(
                initialName = homeState.settings.childName,
                initialLevel = homeState.settings.preferredLevel,
                isEditingExisting = isEdit,
                onSaveProfile = { name, level ->
                    appViewModel.saveProfile(name, level, applyFilter = !isEdit)
                    if (isEdit) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                uiState = homeState,
                aiCreatorState = aiCreatorState,
                listenMarks = listenMarks,
                onSelectLevel = appViewModel::selectLevelFilter,
                onSelectTag = appViewModel::selectTagFilter,
                onOpenStory = { storyId ->
                    navController.navigate("story_session/$storyId")
                },
                onOpenVocabulary = {
                    navController.navigate(Routes.VOCABULARY)
                },
                onEditProfile = {
                    navController.navigate("onboarding?edit=true")
                },
                onOpenParentZone = {
                    navController.navigate(Routes.PARENT_ZONE)
                },
                onGenerateAiStory = { topic, level ->
                    appViewModel.generateAiStory(topic, level) { createdStoryId ->
                        navController.navigate("story_session/$createdStoryId")
                    }
                },
                onClearAiError = appViewModel::clearAiCreatorError
            )
        }

        composable(Routes.VOCABULARY) {
            VocabularyScreen(
                savedWords = homeState.savedWords,
                onSpeak = ttsManager::speak,
                onDeleteWord = appViewModel::deleteSavedWord,
                onBack = {
                    ttsManager.stop()
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.PARENT_ZONE) {
            ParentZoneScreen(
                homeUiState = homeState,
                parentState = parentState,
                onLoadGeminiSettings = appViewModel::loadExistingGeminiSettings,
                onApiKeyChange = appViewModel::updateApiKeyInput,
                onModelChange = appViewModel::updateModelInput,
                onTestAndSaveGemini = appViewModel::testAndSaveGeminiConnection,
                onLoadModels = appViewModel::loadAvailableGeminiModels,
                onClearGeminiKey = appViewModel::clearGeminiApiKey,
                listenMarkCount = listenMarks.size,
                onClearListenMarks = listenTracker::clearAll,
                onImportJsonUri = { uri -> appViewModel.importStoriesFromUri(context, uri) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.STORY_SESSION,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType })
        ) { sessionEntry ->
            val storyId = sessionEntry.arguments?.getString("storyId").orEmpty()
            val sessionViewModel: StorySessionViewModel = viewModel(
                viewModelStoreOwner = sessionEntry,
                factory = StorySessionViewModel.factory(storyId, repository)
            )
            val sessionState by sessionViewModel.uiState.collectAsState()
            val innerNav = rememberNavController()
            val savedWordSet = remember(homeState.savedWords) {
                homeState.savedWords.map { it.word }.toSet()
            }

            if (sessionState.isLoading || sessionState.story == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val story = sessionState.story!!
                NavHost(
                    navController = innerNav,
                    startDestination = Routes.PRE_READING
                ) {
                    composable(Routes.PRE_READING) {
                        PreReadingScreen(
                            story = story,
                            savedWordSet = savedWordSet,
                            onSpeak = ttsManager::speak,
                            onSaveWord = { vocab ->
                                appViewModel.saveVocabularyWord(vocab, story.title)
                            },
                            onStartReading = {
                                ttsManager.stop()
                                innerNav.navigate(Routes.ACTIVE_READING)
                            },
                            onBack = {
                                ttsManager.stop()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(Routes.ACTIVE_READING) {
                        ActiveReadingScreen(
                            story = story,
                            sessionState = sessionState,
                            fontScale = homeState.settings.fontScale,
                            isAiEnabled = homeState.settings.geminiKeyVerified,
                            isTtsSpeaking = isTtsSpeaking,
                            savedWordSet = savedWordSet,
                            onAdjustFontScale = appViewModel::adjustFontScale,
                            onSpeakText = { text ->
                                listenTracker.record(storyId, sessionViewModel.hasAnsweredFirstQuestion)
                                ttsManager.speak(text)
                            },
                            onStopSpeak = ttsManager::stop,
                            onToggleFocusMode = sessionViewModel::toggleFocusMode,
                            onSelectFocusedSentence = sessionViewModel::selectFocusedSentence,
                            onAdvanceFocusedSentence = sessionViewModel::advanceFocusSentence,
                            onTapVocabularyWord = sessionViewModel::openVocabularyPopup,
                            onDismissVocabularyPopup = sessionViewModel::dismissVocabularyPopup,
                            onSaveVocabularyWord = { vocab ->
                                appViewModel.saveVocabularyWord(vocab, story.title)
                            },
                            onRequestAiExplanation = sessionViewModel::requestAiParagraphExplanation,
                            onDismissAiExplanation = sessionViewModel::dismissAiExplanationSheet,
                            onAnswerCheckpoint = sessionViewModel::answerCheckpoint,
                            onGoToParagraph = sessionViewModel::goToParagraph,
                            onFinishReadingToQuiz = {
                                innerNav.navigate(Routes.QUIZ)
                            },
                            onBack = {
                                innerNav.popBackStack()
                            }
                        )
                    }

                    composable(Routes.QUIZ) {
                        QuizScreen(
                            story = story,
                            sessionState = sessionState,
                            isAiEnabled = homeState.settings.geminiKeyVerified,
                            onSpeak = ttsManager::speak,
                            onSubmitAnswer = sessionViewModel::submitQuestionAnswer,
                            onRevealHint = sessionViewModel::revealHint,
                            onNextQuestion = {
                                ttsManager.stop()
                                sessionViewModel.advanceFromQuestion(
                                    isAiAvailable = homeState.settings.geminiKeyVerified,
                                    onMissionFinished = {
                                        innerNav.navigate(Routes.SUMMARY) {
                                            popUpTo(Routes.PRE_READING) { inclusive = false }
                                        }
                                    }
                                )
                            },
                            onUpdateOpenAnswer = sessionViewModel::updateOpenAnswerInput,
                            onSubmitOpenAnswerToAi = sessionViewModel::submitOpenAnswerToAi,
                            onFinishBonusToSummary = { earnedBonus ->
                                ttsManager.stop()
                                sessionViewModel.finalizeMission(earnedBonus) {
                                    innerNav.navigate(Routes.SUMMARY) {
                                        popUpTo(Routes.PRE_READING) { inclusive = false }
                                    }
                                }
                            },
                            onBackToReading = {
                                ttsManager.stop()
                                innerNav.popBackStack()
                            }
                        )
                    }

                    composable(Routes.SUMMARY) {
                        val result = sessionState.missionResult
                        if (result != null) {
                            SummaryScreen(
                                childName = homeState.settings.childName,
                                result = result,
                                onReturnHome = {
                                    ttsManager.stop()
                                    navController.popBackStack(Routes.HOME, inclusive = false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
