package com.kids.havantnikra.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.Story
import com.kids.havantnikra.domain.model.StoryProgressInfo
import com.kids.havantnikra.ui.components.AboutAppDialog
import com.kids.havantnikra.ui.components.LevelBadge
import com.kids.havantnikra.ui.components.ParentMathGateDialog
import com.kids.havantnikra.ui.components.TopicTagChip
import com.kids.havantnikra.ui.theme.AmberStar
import com.kids.havantnikra.ui.theme.AmberStarContainer
import com.kids.havantnikra.ui.theme.CoralContainer
import com.kids.havantnikra.ui.theme.CoralStreak
import com.kids.havantnikra.ui.theme.SuccessGreen
import com.kids.havantnikra.ui.util.AppVersionInfo
import com.kids.havantnikra.ui.viewmodel.AiStoryCreatorState
import com.kids.havantnikra.ui.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    aiCreatorState: AiStoryCreatorState,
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
    var showAboutDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    val childDisplayName = uiState.settings.childName.ifBlank { "בלש צעיר" }
    val isAiEnabled = uiState.settings.geminiKeyVerified

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🕵️‍♂️ בלש הקריאה",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { showAboutDialog = true }
                        ) {
                            Text(
                                text = "v${AppVersionInfo.versionName}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showAboutDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "אודות וגרסה")
                    }
                    OutlinedButton(
                        onClick = { showParentGate = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("אזור הורים")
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Greeting + Detective Rank + Streak + Stars Dashboard Card
            item {
                DetectiveHeroCard(
                    childName = childDisplayName,
                    rankEmoji = uiState.detectiveRank.emoji,
                    rankTitle = uiState.detectiveRank.title,
                    streakDays = uiState.settings.streakDays,
                    totalStars = uiState.totalStars,
                    completedCount = uiState.progressMap.size,
                    totalStoriesCount = uiState.allStories.size,
                    onEditProfile = onEditProfile
                )
            }

            // Dynamic AI Story Creator Button (shown ONLY when Gemini API key is verified in Parent Zone)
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
                            .height(58.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "צור סיפור חדש עם AI ✨",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }

            // "My Vocabulary" Card
            item {
                VocabularyBannerCard(
                    savedCount = uiState.savedWords.size,
                    onClick = onOpenVocabulary
                )
            }

            // Reading Level Filter Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "בחר משימת קריאה (${uiState.filteredStories.size} סיפורים):",
                        style = MaterialTheme.typography.titleLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedLevel == null,
                                onClick = { onSelectLevel(null) },
                                label = { Text("הכל (${uiState.allStories.size})") }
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

                    // Topic Tags Filter Row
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

            // Stories List
            items(uiState.filteredStories, key = { it.id }) { story ->
                StoryListCard(
                    story = story,
                    progress = uiState.progressMap[story.id],
                    onClick = { onOpenStory(story.id) }
                )
            }

            // Footer Version & Release Tag info
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${AppVersionInfo.APP_HEBREW_NAME} • גרסה ${AppVersionInfo.versionName} • תגית ${AppVersionInfo.gitTag} • ${AppVersionInfo.owner}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

    if (showAboutDialog) {
        AboutAppDialog(
            totalStoriesCount = uiState.allStories.size,
            isAiActive = isAiEnabled,
            onDismiss = { showAboutDialog = false }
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
    rankEmoji: String,
    rankTitle: String,
    streakDays: Int,
    totalStars: Int,
    completedCount: Int,
    totalStoriesCount: Int,
    onEditProfile: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "שלום, $childName! 👋",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "דרגת בלש: $rankEmoji $rankTitle • הושלמו $completedCount מתוך $totalStoriesCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEditProfile) {
                    Icon(Icons.Default.Edit, contentDescription = "עריכת פרופיל")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = CoralContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("🔥", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "$streakDays ימים",
                                style = MaterialTheme.typography.titleLarge,
                                color = CoralStreak
                            )
                            Text("רצף קריאה", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Surface(
                    color = AmberStarContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("⭐", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "$totalStars כוכבים",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text("ניקוד מצטבר", style = MaterialTheme.typography.bodyMedium)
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "אוצר המילים שלי",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (savedCount == 0) {
                            "שמור מילים חדשות מתוך הסיפורים ותרגל בכרטיסיות!"
                        } else {
                            "$savedCount מילים שמורות • לחץ לתרגול בכרטיסיות והשמעה"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            FilledTonalButton(onClick = onClick) {
                Text("פתיחה")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryListCard(
    story: Story,
    progress: StoryProgressInfo?,
    onClick: () -> Unit
) {
    val isCompleted = progress != null
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = if (isCompleted) {
            BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.6f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                LevelBadge(level = story.level)

                if (progress != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "הושלם",
                            tint = SuccessGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        repeat(progress.bestStars.coerceIn(1, 4)) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = AmberStar,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = story.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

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
        "תעלומה במוזיאון הדינוזאורים",
        "מסע בחללית לכוכב צדק",
        "החתול שלמד לדבר עברית",
        "תחרות רובוטיקה בבית הספר",
        "אי המטמון הסודי"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("✨ יצירת סיפור חדש עם AI", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "על איזה נושא תרצה לחקור היום? כתוב נושא משלך או בחר רעיון:",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("נושא הסיפור") },
                    placeholder = { Text("למשל: דולפין שמצא מצפן עתיק") },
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

                Text("רמת קריאה:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReadingLevel.entries.forEach { option ->
                        FilterChip(
                            selected = level == option,
                            onClick = { if (!creatorState.isGenerating) level = option },
                            label = { Text(option.hebrewLabel) }
                        )
                    }
                }

                if (creatorState.isGenerating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("הבלש כותב עבורך סיפור מיוחד...")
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
                Text("צור סיפור!")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !creatorState.isGenerating) {
                Text("ביטול")
            }
        }
    )
}
