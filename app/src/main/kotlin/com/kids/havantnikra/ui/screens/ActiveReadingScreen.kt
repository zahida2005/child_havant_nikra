package com.kids.havantnikra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kids.havantnikra.domain.model.CheckpointQuestion
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.VocabularyItem
import com.kids.havantnikra.ui.components.VocabularyPopupDialog
import com.kids.havantnikra.ui.theme.AssistantFontFamily
import com.kids.havantnikra.ui.theme.DetectiveBlue
import com.kids.havantnikra.ui.theme.FocusSentenceHighlight
import com.kids.havantnikra.ui.theme.ReadingCardSurface
import com.kids.havantnikra.ui.theme.ReadingCreamBackground
import com.kids.havantnikra.ui.theme.ReadingInkColor
import com.kids.havantnikra.ui.theme.SuccessGreen
import com.kids.havantnikra.ui.theme.SuccessGreenContainer
import com.kids.havantnikra.ui.util.HebrewWordMatcher
import com.kids.havantnikra.ui.viewmodel.StorySessionUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActiveReadingScreen(
    story: Story,
    sessionState: StorySessionUiState,
    fontScale: Float,
    isAiEnabled: Boolean,
    isTtsSpeaking: Boolean,
    savedWordSet: Set<String>,
    onAdjustFontScale: (Float) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onSelectFocusedSentence: (Int) -> Unit,
    onAdvanceFocusedSentence: () -> Unit,
    onTapVocabularyWord: (VocabularyItem) -> Unit,
    onDismissVocabularyPopup: () -> Unit,
    onSaveVocabularyWord: (VocabularyItem) -> Unit,
    onRequestAiExplanation: () -> Unit,
    onDismissAiExplanation: () -> Unit,
    onAnswerCheckpoint: (Int, Int) -> Unit,
    onGoToParagraph: (Int) -> Unit,
    onFinishReadingToQuiz: () -> Unit,
    onBack: () -> Unit
) {
    val paragraphIndex = sessionState.currentParagraphIndex
    val paragraph = story.paragraphs.getOrNull(paragraphIndex) ?: return
    val totalParagraphs = story.paragraphs.size
    val checkpoint = paragraph.checkpointQuestion
    val isCheckpointSolved = checkpoint == null || paragraphIndex in sessionState.solvedCheckpoints

    val scaledFontSize = (21f * fontScale).sp
    val scaledLineHeight = (36f * fontScale).sp

    Scaffold(
        containerColor = ReadingCreamBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = story.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "חלק ${paragraphIndex + 1} מתוך $totalParagraphs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        onStopSpeak()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "חזרה")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ReadingCreamBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ReadingCreamBackground)
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinearProgressIndicator(
                progress = { (paragraphIndex + 1).toFloat() / totalParagraphs.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Responsive Helper Toolbar (FlowRow + compact buttons so nothing EVER clips on narrow screens!)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ReadingCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onAdjustFontScale(0.1f) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                        ) {
                            Text("א+", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onAdjustFontScale(-0.1f) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
                        ) {
                            Text("א-", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (isTtsSpeaking) {
                                    onStopSpeak()
                                } else {
                                    val textToRead = if (sessionState.isFocusMode) {
                                        paragraph.sentences.getOrElse(sessionState.focusedSentenceIndex) {
                                            paragraph.sentences.joinToString(" ")
                                        }
                                    } else {
                                        paragraph.sentences.joinToString(" ")
                                    }
                                    onSpeakText(textToRead)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        ) {
                            Icon(
                                imageVector = if (isTtsSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTtsSpeaking) "עצור" else "הקראה", maxLines = 1)
                        }

                        FilterChip(
                            selected = sessionState.isFocusMode,
                            onClick = onToggleFocusMode,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CenterFocusStrong,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            label = { Text("פוקוס", maxLines = 1) }
                        )
                    }
                }
            }

            // Paragraph Reading Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ReadingCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (sessionState.isFocusMode) {
                        Text(
                            text = "🎯 מצב פוקוס: לחץ על משפט כדי להתמקד בו",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = DetectiveBlue
                        )
                        paragraph.sentences.forEachIndexed { idx, sentence ->
                            val isFocused = idx == sessionState.focusedSentenceIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = if (isFocused) FocusSentenceHighlight else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectFocusedSentence(idx) }
                                    .padding(10.dp)
                            ) {
                                SentenceWithClickableVocabulary(
                                    sentence = sentence,
                                    vocabulary = story.vocabulary,
                                    fontSize = scaledFontSize,
                                    lineHeight = scaledLineHeight,
                                    dimmed = !isFocused,
                                    onWordClick = onTapVocabularyWord
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onAdvanceFocusedSentence,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("המשפט הבא ⬅️")
                        }
                    } else {
                        SentenceWithClickableVocabulary(
                            sentence = paragraph.sentences.joinToString(" "),
                            vocabulary = story.vocabulary,
                            fontSize = scaledFontSize,
                            lineHeight = scaledLineHeight,
                            dimmed = false,
                            onWordClick = onTapVocabularyWord
                        )
                    }

                    if (story.vocabulary.isNotEmpty()) {
                        Text(
                            text = "💡 מילים עם קו תחתון נפתחות בלחיצה להסבר מהיר",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Optional AI Explanation Button
            if (isAiEnabled) {
                FilledTonalButton(
                    onClick = onRequestAiExplanation,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("לא הבנתי עד הסוף – תסביר לי בקצרה ✨")
                }
            }

            // Checkpoint Question Card
            if (checkpoint != null) {
                CheckpointQuestionCard(
                    checkpoint = checkpoint,
                    isSolved = isCheckpointSolved,
                    showWrongFeedback = sessionState.checkpointWrongFeedback,
                    onSelectOption = { optIndex -> onAnswerCheckpoint(paragraphIndex, optIndex) }
                )
            }

            // Paragraph Navigation Buttons (heightIn avoids text clipping)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                if (paragraphIndex > 0) {
                    OutlinedButton(
                        onClick = {
                            onStopSpeak()
                            onGoToParagraph(paragraphIndex - 1)
                        },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                    ) {
                        Text("החלק הקודם")
                    }
                }

                Button(
                    onClick = {
                        onStopSpeak()
                        if (paragraphIndex + 1 < totalParagraphs) {
                            onGoToParagraph(paragraphIndex + 1)
                        } else {
                            onFinishReadingToQuiz()
                        }
                    },
                    enabled = isCheckpointSolved,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 54.dp)
                ) {
                    Text(
                        text = if (paragraphIndex + 1 < totalParagraphs) {
                            "לחלק הבא ⬅️"
                        } else {
                            "לפיצוח השאלות! 🕵️"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    sessionState.selectedVocabWord?.let { vocab ->
        VocabularyPopupDialog(
            item = vocab,
            isSaved = vocab.word in savedWordSet,
            onSpeak = onSpeakText,
            onSaveWord = { onSaveVocabularyWord(vocab) },
            onDismiss = onDismissVocabularyPopup
        )
    }

    if (sessionState.showAiExplanationSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismissAiExplanation
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "✨ פירוש מהיר של הפסקה",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (sessionState.isExplainingParagraph) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        Text("מנתח את הפסקה עבורך...")
                    }
                } else {
                    val explanation = sessionState.aiParagraphExplanation.orEmpty()
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(onClick = { onSpeakText(explanation) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("השמע")
                        }
                        Button(onClick = onDismissAiExplanation) {
                            Text("הבנתי, תודה!")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SentenceWithClickableVocabulary(
    sentence: String,
    vocabulary: List<VocabularyItem>,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    dimmed: Boolean,
    onWordClick: (VocabularyItem) -> Unit
) {
    val textColor = if (dimmed) ReadingInkColor.copy(alpha = 0.42f) else ReadingInkColor
    val annotated = buildAnnotatedString {
        val tokens = sentence.split(" ")
        tokens.forEachIndexed { idx, token ->
            val matchedVocab = HebrewWordMatcher.findMatchingVocabulary(token, vocabulary)
            if (matchedVocab != null) {
                val link = LinkAnnotation.Clickable(
                    tag = matchedVocab.word,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = if (dimmed) DetectiveBlue.copy(alpha = 0.55f) else DetectiveBlue,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        )
                    ),
                    linkInteractionListener = {
                        onWordClick(matchedVocab)
                    }
                )
                withLink(link) {
                    append(token)
                }
            } else {
                append(token)
            }
            if (idx < tokens.lastIndex) {
                append(" ")
            }
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = AssistantFontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = textColor
        )
    )
}

@Composable
private fun CheckpointQuestionCard(
    checkpoint: CheckpointQuestion,
    isSolved: Boolean,
    showWrongFeedback: Boolean,
    onSelectOption: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSolved) SuccessGreenContainer else MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSolved) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (isSolved) "בדיקת הביניים עברה בהצלחה!" else "🛑 בדיקת הבנה מהירה לפני שממשיכים:",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = checkpoint.question,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            )

            checkpoint.options.forEachIndexed { idx, opt ->
                val isCorrectChoice = isSolved && idx == checkpoint.correctIndex
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCorrectChoice) SuccessGreenContainer else ReadingCardSurface
                    ),
                    border = if (isCorrectChoice) {
                        BorderStroke(2.dp, SuccessGreen)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSolved) { onSelectOption(idx) }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (showWrongFeedback && !isSolved) {
                Text(
                    text = "לא מדויק – בדוק שוב בפסקה למעלה ונסה את האפשרות השנייה 🔍",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
