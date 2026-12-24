package com.kids.havantnikra.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.QuestionType
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.StoryQuestion
import com.kids.havantnikra.ui.theme.HintParagraphHighlight
import com.kids.havantnikra.ui.theme.ReadingCreamBackground
import com.kids.havantnikra.ui.theme.SuccessGreen
import com.kids.havantnikra.ui.theme.SuccessGreenContainer
import com.kids.havantnikra.ui.viewmodel.StorySessionUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    story: Story,
    sessionState: StorySessionUiState,
    isAiEnabled: Boolean,
    onSpeak: (String) -> Unit,
    onSubmitAnswer: (Int) -> Unit,
    onRevealHint: () -> Unit,
    onNextQuestion: () -> Unit,
    onUpdateOpenAnswer: (String) -> Unit,
    onSubmitOpenAnswerToAi: () -> Unit,
    onFinishBonusToSummary: (Boolean) -> Unit,
    onBackToReading: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (sessionState.isOnAiBonusQuestion) {
                            "אתגר בונוס פתוח ✨"
                        } else {
                            "פיצוח התיק (${sessionState.currentQuestionIndex + 1}/${story.questions.size})"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackToReading) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "חזרה לסיפור")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (sessionState.isOnAiBonusQuestion) {
            AiBonusOpenQuestionView(
                prompt = sessionState.aiOpenQuestionPrompt,
                answerInput = sessionState.childOpenAnswerInput,
                isEvaluating = sessionState.isEvaluatingOpenAnswer,
                evaluation = sessionState.openAnswerEvaluation,
                errorMessage = sessionState.openAnswerError,
                onSpeak = onSpeak,
                onUpdateInput = onUpdateOpenAnswer,
                onSubmitToAi = onSubmitOpenAnswerToAi,
                onFinish = onFinishBonusToSummary,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .imePadding()
            )
        } else {
            val question = story.questions.getOrNull(sessionState.currentQuestionIndex) ?: return@Scaffold
            StandardQuestionView(
                story = story,
                question = question,
                questionIndex = sessionState.currentQuestionIndex,
                totalQuestions = story.questions.size,
                selectedIndex = sessionState.selectedAnswerIndex,
                isCorrect = sessionState.isCurrentAnswerCorrect,
                showHintButton = sessionState.showHintButton,
                isHintRevealed = sessionState.isHintRevealed,
                onSpeak = onSpeak,
                onSubmitAnswer = onSubmitAnswer,
                onRevealHint = onRevealHint,
                onNextQuestion = onNextQuestion,
                isLastQuestion = sessionState.currentQuestionIndex == story.questions.lastIndex && !isAiEnabled,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun StandardQuestionView(
    story: Story,
    question: StoryQuestion,
    questionIndex: Int,
    totalQuestions: Int,
    selectedIndex: Int?,
    isCorrect: Boolean?,
    showHintButton: Boolean,
    isHintRevealed: Boolean,
    onSpeak: (String) -> Unit,
    onSubmitAnswer: (Int) -> Unit,
    onRevealHint: () -> Unit,
    onNextQuestion: () -> Unit,
    isLastQuestion: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LinearProgressIndicator(
            progress = { (questionIndex + 1).toFloat() / totalQuestions.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )

        // Comprehension Dimension Badge (weight-protected so speaker button never clips)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = question.parsedDimension.hebrewTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onSpeak(question.question) }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "הקרא שאלה")
            }
        }

        // Question Prompt Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (question.parsedType == QuestionType.HIGHLIGHT_EVIDENCE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "בלש הטקסט – איתור ראיה",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = question.question,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        when (question.parsedType) {
            QuestionType.MULTIPLE_CHOICE -> {
                question.options.forEachIndexed { idx, optionText ->
                    val isThisSelected = selectedIndex == idx
                    val borderColor = when {
                        isThisSelected && isCorrect == true -> SuccessGreen
                        isThisSelected && isCorrect == false -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    val containerColor = when {
                        isThisSelected && isCorrect == true -> SuccessGreenContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = containerColor),
                        border = BorderStroke(if (isThisSelected) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isCorrect != true) { onSubmitAnswer(idx) }
                    ) {
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            QuestionType.HIGHLIGHT_EVIDENCE -> {
                val targetParagraph = story.paragraphs.getOrNull(question.evidenceParagraphIndex)
                    ?: story.paragraphs.firstOrNull()

                Text(
                    text = "סמן את המשפט מתוך הפסקה שמהווה הוכחה לתשובה:",
                    style = MaterialTheme.typography.titleMedium
                )

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ReadingCreamBackground),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        targetParagraph?.sentences?.forEachIndexed { sIdx, sentence ->
                            val isThisSelected = selectedIndex == sIdx
                            val borderColor = when {
                                isThisSelected && isCorrect == true -> SuccessGreen
                                isThisSelected && isCorrect == false -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            val bgColor = when {
                                isThisSelected && isCorrect == true -> SuccessGreenContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = bgColor),
                                border = BorderStroke(if (isThisSelected) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isCorrect != true) { onSubmitAnswer(sIdx) }
                            ) {
                                Text(
                                    text = "🔍 $sentence",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Correct Answer Feedback
        AnimatedVisibility(visible = isCorrect == true) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SuccessGreenContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "פיצוח מדויק! עבודה מעולה 🎯",
                            style = MaterialTheme.typography.titleLarge,
                            color = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = onNextQuestion,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Text(
                            text = if (isLastQuestion) "לסיכום התיק! 🏆" else "לשאלה הבאה ⬅️",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        // Non-revealing Smart Hint Feedback
        AnimatedVisibility(visible = isCorrect == false) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "עדיין לא מדויק – בדוק שוב את הראיות בטקסט ונסה אפשרות אחרת.",
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (showHintButton && !isHintRevealed) {
                        FilledTonalButton(onClick = onRevealHint) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("קבל רמז מהתיק 💡")
                        }
                    }

                    if (isHintRevealed) {
                        Text(
                            text = "💡 רמז: ${question.hint}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        val evidenceParagraph = story.paragraphs.getOrNull(question.evidenceParagraphIndex)
                        if (evidenceParagraph != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = HintParagraphHighlight,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "📖 מתוך חלק ${question.evidenceParagraphIndex + 1} בסיפור:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = evidenceParagraph.sentences.joinToString(" "),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiBonusOpenQuestionView(
    prompt: String,
    answerInput: String,
    isEvaluating: Boolean,
    evaluation: com.kids.havantnikra.data.remote.OpenAnswerEvaluation?,
    errorMessage: String?,
    onSpeak: (String) -> Unit,
    onUpdateInput: (String) -> Unit,
    onSubmitToAi: () -> Unit,
    onFinish: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var voiceUnavailableMsg by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                val combined = if (answerInput.isBlank()) spoken else "$answerInput $spoken"
                onUpdateInput(combined)
            }
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "אתגר מחשבה פתוח (כוכב בונוס!)",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onSpeak(prompt) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "השמע שאלה")
                    }
                }
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "אפשר להקליד או לדבר למיקרופון – הבדיקה מתייחסת רק לרעיון ולהבנה, בלי קשר לשגיאות כתיב.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        OutlinedTextField(
            value = answerInput,
            onValueChange = onUpdateInput,
            label = { Text("המסקנה שלי") },
            placeholder = { Text("כתוב כאן או לחץ על הקלטה קולית...") },
            minLines = 3,
            enabled = !isEvaluating && evaluation == null,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (evaluation == null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "he-IL")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "דבר עכשיו בעברית...")
                            }
                            speechLauncher.launch(intent)
                        }.onFailure {
                            voiceUnavailableMsg = "זיהוי דיבור אינו זמין במכשיר זה – ניתן להקליד את התשובה."
                        }
                    },
                    enabled = !isEvaluating,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("הקלטה")
                }

                Button(
                    onClick = onSubmitToAi,
                    enabled = !isEvaluating && answerInput.trim().isNotEmpty(),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 50.dp)
                ) {
                    if (isEvaluating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("בדיקת תשובה ✨")
                    }
                }
            }
        }

        voiceUnavailableMsg?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }

        errorMessage?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }

        evaluation?.let { eval ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SuccessGreenContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (eval.understood) "🌟 זכית בכוכב בונוס!" else "💡 תודה על המחשבה!",
                        style = MaterialTheme.typography.titleLarge,
                        color = SuccessGreen
                    )
                    Text(text = eval.feedback, style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = { onFinish(eval.understood) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                    ) {
                        Text("לסיכום התיק! 🏆", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        if (evaluation == null) {
            TextButton(
                onClick = { onFinish(false) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("דלג לסיכום התיק")
            }
        }
    }
}
