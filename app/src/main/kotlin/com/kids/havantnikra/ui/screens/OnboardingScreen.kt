package com.kids.havantnikra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.kids.havantnikra.ui.util.AppVersionInfo

@Composable
fun OnboardingScreen(
    initialName: String,
    initialLevel: ReadingLevel,
    isEditingExisting: Boolean,
    onSaveProfile: (String, ReadingLevel) -> Unit
) {
    var childName by remember(initialName) { mutableStateOf(initialName) }
    var selectedLevel by remember(initialLevel) { mutableStateOf(initialLevel) }
    var showNameHint by remember { mutableStateOf(false) }

    val levelDescriptions = mapOf(
        ReadingLevel.EASY to "סיפורים קצרים ומהנים עם אוצר מילים ידידותי (מומלץ לכיתות א׳–ב׳)",
        ReadingLevel.MEDIUM to "הרפתקאות ותעלומות מרתקות עם שאלות חשיבה (מומלץ לכיתות ג׳–ד׳)",
        ReadingLevel.HARD to "טקסטים עשירים ומאתגרים לבלשי קריאה מנוסים (מומלץ לכיתות ד׳–ה׳)"
    )

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "🕵️‍♂️ בלש הקריאה",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }

            Text(
                text = if (isEditingExisting) "עריכת פרופיל הבלש" else "ברוכים הבאים למשרד החקירות!",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "איך קוראים לבלש או לבלשית שלנו, ובאיזו רמה תרצו להתחיל לחקור סיפורים?",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = childName,
                onValueChange = {
                    childName = it
                    showNameHint = false
                },
                label = { Text("השם שלי") },
                placeholder = { Text("למשל: דניאל או נועה") },
                singleLine = true,
                isError = showNameHint,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (showNameHint) {
                Text(
                    text = "כתבו את השם שלכם כדי שנוכל להכין לכם תעודת בלש!",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "בחרו רמת קריאה מועדפת:",
                    style = MaterialTheme.typography.titleLarge
                )

                ReadingLevel.entries.forEach { level ->
                    val isSelected = selectedLevel == level
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedLevel = level }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedLevel = level }
                            )
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                Text(
                                    text = "${level.badgeEmoji} ${level.hebrewLabel}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = levelDescriptions[level].orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (childName.trim().isEmpty()) {
                        showNameHint = true
                    } else {
                        onSaveProfile(childName.trim(), selectedLevel)
                    }
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text(
                    text = if (isEditingExisting) "שמור שינויים" else "בואו נתחיל לחקור! 🔍",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Text(
                text = "${AppVersionInfo.APP_HEBREW_NAME} • ${AppVersionInfo.displayVersion}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
