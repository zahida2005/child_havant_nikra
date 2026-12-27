package com.kids.havantnikra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.DetectiveRank
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.StoryProgressInfo
import com.kids.havantnikra.ui.components.LevelBadge
import com.kids.havantnikra.ui.components.ParentMathGateDialog
import com.kids.havantnikra.ui.components.TopicTagChip
import com.kids.havantnikra.ui.theme.AmberStar
import com.kids.havantnikra.ui.theme.DetectiveBlue
import com.kids.havantnikra.ui.theme.DetectiveBlueDark
import com.kids.havantnikra.ui.theme.SuccessGreen
import com.kids.havantnikra.ui.theme.SuccessGreenContainer
import com.kids.havantnikra.ui.viewmodel.AiStoryCreatorState
import com.kids.havantnikra.ui.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    aiCreatorState: AiStoryCreatorState,
    listenMarks: Map<String, com.kids.havantnikra.ui.util.ListenMark> = emptyMap(),
    onSelectLevel: (ReadingLevel?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenVocabulary: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenParentZone: () -> Unit,
    onGenerateAiStory: (topic: String, level: ReadingLevel) -> Unit,
    onClearAiError: () -> Unit
) {
    var showParentGate by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    val childDisplayName = uiState.settings.childName.ifBlank { "חוקר" }
    val isAiEnabled = uiState.settings.geminiKeyVerified

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "🕵️ בלש הקריאה",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    FilledTonalButton(
                        onClick = { showParentGate = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("הורים", maxLines = 1)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 4th-Grade Detective Agent ID & Rank Progression Card
            item {
                DetectiveHeroCard(
                    childName = childDisplayName,
                    rank = uiState.detectiveRank,
                    streakDays = uiState.settings.streakDays,
                    totalStars = uiState.totalStars,
                    completedCount = uiState.progressMap.size,
                    totalStoriesCount = uiState.allStories.size,
                    onEditProfile = onEditProfile
                )
            }

            // Dynamic AI Story Creator Button (shown ONLY when Gemini API key is verified)
            if (isAiEnabled) {
                item {
                    Button(
                        onClick = {
                            onClearAiError()
                            showAiDialog = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "צור תיק חקירה חדש עם AI ✨",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            // Field Dictionary & Flashcards Banner (clipping-safe with weight(1f))
            item {
                VocabularyBannerCard(
                    savedCount = uiState.savedWords.size,
                    onClick = onOpenVocabulary
                )
            }

            // Reading Level & Topic Tags Filter Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "תיקי חקירה פתוחים (${uiState.filteredStories.size}):",
                        style = MaterialTheme.typography.titleLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedLevel == null,
                                onClick = { onSelectLevel(null) },
                                label = { Text("כל התיקים (${uiState.allStories.size})") }
                            )
                        }
                        items(ReadingLevel.entries) { level ->
                            val count = uiState.allStories.count { it.level == level }
                            FilterChip(
                                selected = uiState.selectedLevel == level,
                                onClick = { onSelectLevel(level) },
                                label = { Text("${level.badgeEmoji} ${level.hebrewLabel} ($count)") }
                            )
                        }
                    }

                    if (uiState.availableTags.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.availableTags) { tag ->
                                FilterChip(
                                    selected = uiState.selectedTag == tag,
                                    onClick = { onSelectTag(tag) },
                                    label = { Text("#$tag") }
                                )
                            }
                        }
                    }
                }
            }

            // Case File Story Cards
            items(uiState.filteredStories, key = { it.id }) { story ->
                StoryListCard(
                    story = story,
                    progress = uiState.progressMap[story.id],
                    listenMark = listenMarks[story.id],
                    onClick = { onOpenStory(story.id) }
                )
            }

            if (listenMarks.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Color(0xFF8E24AA) to "סגול: הוקרא לפני השאלה הראשונה",
                                Color(0xFF00B8D4) to "תכלת: הוקרא אחרי השאלה הראשונה"
                            ).forEach { (c, label) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(c))
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showParentGate) {
        ParentMathGateDialog(
            onUnlocked = {
                showParentGate = false
                onOpenParentZone()
            },
            onDismiss = { showParentGate = false }
        )
    }

    if (showAiDialog) {
        AiCreateStoryDialog(
            defaultLevel = uiState.settings.preferredLevel,
            creatorState = aiCreatorState,
            onGenerate = { topic, level ->
                onGenerateAiStory(topic, level)
            },
            onDismiss = {
                if (!aiCreatorState.isGenerating) {
                    showAiDialog = false
                }
            }
        )
    }
}

@Composable
private fun DetectiveHeroCard(
    childName: String,
    rank: DetectiveRank,
    streakDays: Int,
    totalStars: Int,
    completedCount: Int,
    totalStoriesCount: Int,
    onEditProfile: () -> Unit
) {
    val nextRank = rank.nextRank()
    val progressToNext = if (nextRank == null) {
        1f
    } else {
        val span = (nextRank.minStars - rank.minStars).coerceAtLeast(1)
        ((totalStars - rank.minStars).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(DetectiveBlueDark, DetectiveBlue)
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "היי $childName, מוכן לחקירה?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${rank.emoji} דרגה: ${rank.title} • פוצחו $completedCount מתוך $totalStoriesCount תיקים",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                IconButton(
                    onClick = onEditProfile,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "עריכת פרופיל")
                }
            }

            // XP / Rank Progress Bar tailored for 4th-grade gamification
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { progressToNext },
                    color = AmberStar,
                    trackColor = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = if (nextRank != null) {
                        "עוד ${(nextRank.minStars - totalStars).coerceAtLeast(0)} כוכבים לעלייה לדרגת ${nextRank.title} ${nextRank.emoji}"
                    } else {
                        "הגעת לדרגה הגבוהה ביותר בסוכנות! 👑"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("🔥", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$streakDays ימים",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "רצף חקירות",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("⭐", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$totalStars כוכבים",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ניקוד מצטבר",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VocabularyBannerCard(
    savedCount: Int,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "מילון השטח וכרטיסיות ($savedCount)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = if (savedCount == 0) {
                        "שמור מילים חדשות מהסיפורים ותרגל אותן בכרטיסיות"
                    } else {
                        "לחץ לחזרה מהירה בכרטיסיות מתהפכות והשמעה קולית"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "פתיחה",
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryListCard(
    story: Story,
    progress: StoryProgressInfo?,
    listenMark: com.kids.havantnikra.ui.util.ListenMark? = null,
    onClick: () -> Unit
) {
    val isCompleted = progress != null
    val caseLabel = remember(story.id) {
        val digits = story.id.filter { it.isDigit() }
        if (digits.isNotEmpty()) "תיק #${digits.takeLast(2)}" else "תיק מיוחד"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = if (isCompleted) {
            BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.65f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = caseLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    LevelBadge(level = story.level)
                }

                if (progress != null) {
                    Surface(
                        color = SuccessGreenContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "פוצח",
                                tint = SuccessGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            repeat(progress.bestStars.coerceIn(1, 4)) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = AmberStar,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (listenMark != null) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (listenMark == com.kids.havantnikra.ui.util.ListenMark.BEFORE_FIRST_ANSWER)
                                    Color(0xFF8E24AA) else Color(0xFF00B8D4)
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = story.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                story.tags.forEach { tag ->
                    TopicTagChip(tag = tag)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiCreateStoryDialog(
    defaultLevel: ReadingLevel,
    creatorState: AiStoryCreatorState,
    onGenerate: (String, ReadingLevel) -> Unit,
    onDismiss: () -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(defaultLevel) }
    val suggestions = listOf(
        "תעלומה במוזיאון המדע",
        "משימת חילוץ בתחנת החלל",
        "הצופן הסודי בספריית בית הספר",
        "תחרות הרובוטיקה הארצית",
        "האי הנעלם בלב האוקיינוס"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("✨ יצירת תיק חקירה חדש עם AI", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "איזה נושא מעניין אותך לחקור? כתוב נושא משלך או בחר רעיון:",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("נושא החקירה") },
                    placeholder = { Text("למשל: ארכיאולוגים שמצאו עיר תת-ימית") },
                    enabled = !creatorState.isGenerating,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { idea ->
                        SuggestionChip(
                            onClick = { if (!creatorState.isGenerating) topic = idea },
                            label = { Text(idea) }
                        )
                    }
                }

                Text("רמת קושי:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReadingLevel.entries.forEach { option ->
                        FilterChip(
                            selected = level == option,
                            onClick = { if (!creatorState.isGenerating) level = option },
                            label = { Text("${option.badgeEmoji} ${option.hebrewLabel}") }
                        )
                    }
                }

                if (creatorState.isGenerating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("מחבר תיק חקירה חדש...")
                    }
                }

                creatorState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(topic, level) },
                enabled = topic.trim().isNotEmpty() && !creatorState.isGenerating
            ) {
                Text("צור תיק!")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !creatorState.isGenerating) {
                Text("ביטול")
            }
        }
    )
}
