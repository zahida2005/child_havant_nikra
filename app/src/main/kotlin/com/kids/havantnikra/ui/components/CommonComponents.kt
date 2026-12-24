package com.kids.havantnikra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.VocabularyItem
import com.kids.havantnikra.ui.theme.DetectiveBlueContainer
import com.kids.havantnikra.ui.theme.DetectiveOnBlueContainer
import com.kids.havantnikra.ui.theme.LevelEasyBg
import com.kids.havantnikra.ui.theme.LevelEasyGreen
import com.kids.havantnikra.ui.theme.LevelHardBg
import com.kids.havantnikra.ui.theme.LevelHardPurple
import com.kids.havantnikra.ui.theme.LevelMediumBg
import com.kids.havantnikra.ui.theme.LevelMediumOrange
import com.kids.havantnikra.ui.util.AppVersionInfo
import kotlin.random.Random

@Composable
fun LevelBadge(level: ReadingLevel, modifier: Modifier = Modifier) {
    val (bg, fg) = when (level) {
        ReadingLevel.EASY -> LevelEasyBg to LevelEasyGreen
        ReadingLevel.MEDIUM -> LevelMediumBg to LevelMediumOrange
        ReadingLevel.HARD -> LevelHardBg to LevelHardPurple
    }
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = "${level.badgeEmoji} ${level.hebrewLabel}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TopicTagChip(tag: String, modifier: Modifier = Modifier) {
    Surface(
        color = DetectiveBlueContainer.copy(alpha = 0.65f),
        contentColor = DetectiveOnBlueContainer,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = "#$tag",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun VocabularyPopupDialog(
    item: VocabularyItem,
    isSaved: Boolean,
    onSpeak: (String) -> Unit,
    onSaveWord: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📖 ${item.word}",
                    style = MaterialTheme.typography.headlineSmall
                )
                FilledTonalButton(onClick = { onSpeak("${item.word}. ${item.definition}") }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "השמע מילה"
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("השמע")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = item.definition,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = "דוגמה: \"${item.example}\"",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isSaved) onSaveWord()
                    onDismiss()
                }
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Check else Icons.Default.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isSaved) "שמור באוצר המילים" else "שמור לאוצר המילים")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("סגור")
            }
        }
    )
}

@Composable
fun ParentMathGateDialog(
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val factorA by remember { mutableIntStateOf(Random.nextInt(4, 10)) }
    val factorB by remember { mutableIntStateOf(Random.nextInt(4, 10)) }
    var input by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("כניסה לאזור הורים", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "כדי להיכנס להגדרות ההורים, פתרו את תרגיל הכפל:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "$factorA × $factorB = ?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.filter { ch -> ch.isDigit() }
                        showError = false
                    },
                    label = { Text("התשובה שלך") },
                    singleLine = true,
                    isError = showError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Text(
                        text = "התשובה לא נכונה, נסו שוב.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (input.toIntOrNull() == factorA * factorB) {
                        onUnlocked()
                    } else {
                        showError = true
                    }
                }
            ) {
                Text("כניסה")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ביטול")
            }
        }
    )
}

@Composable
fun AboutAppDialog(
    totalStoriesCount: Int,
    isAiActive: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("אודות ${AppVersionInfo.APP_HEBREW_NAME}", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "אפליקציה אינטראקטיבית לשיפור הבנת הנקרא בעברית לילדים (גילאי 7–11).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text("👤 יוצר ובעלים (Owner): ${AppVersionInfo.owner}", fontWeight = FontWeight.SemiBold)
                Text("🏷️ גרסה (Version): ${AppVersionInfo.versionName} (Build ${AppVersionInfo.versionCode})")
                Text("🔖 תגית שחרור (Git Tag): ${AppVersionInfo.gitTag}")
                Text("📚 סיפורים זמינים ב-Offline: $totalStoriesCount")
                Text(
                    text = if (isAiActive) "✨ מצב: Offline מלא + Gemini AI פעיל" else "📴 מצב: 100% Offline",
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("סגור")
            }
        }
    )
}
