package com.kids.havantnikra.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.DimensionScore
import com.kids.havantnikra.ui.theme.SuccessGreen
import com.kids.havantnikra.ui.util.AppVersionInfo
import com.kids.havantnikra.ui.viewmodel.HomeUiState
import com.kids.havantnikra.ui.viewmodel.ParentAiUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParentZoneScreen(
    homeUiState: HomeUiState,
    parentState: ParentAiUiState,
    onLoadGeminiSettings: () -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onTestAndSaveGemini: () -> Unit,
    onClearGeminiKey: () -> Unit,
    onImportJsonUri: (Uri) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        onLoadGeminiSettings()
    }

    var showApiKeyPlain by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportJsonUri(uri)
        }
    }

    val modelPresets = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "אזור הורים והגדרות",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "חזרה")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Progress Dashboard across 4 Comprehension Dimensions
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "📊 דשבורד התקדמות לפי 4 ממדי הבנה",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "תיקים שהושלמו: ${homeUiState.progressMap.size} מתוך ${homeUiState.allStories.size} • כוכבים: ${homeUiState.totalStars} • רצף: ${homeUiState.settings.streakDays} ימים",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        homeUiState.dimensionScores.forEach { dimScore ->
                            DimensionProgressRow(dimScore)
                        }

                        val practiced = homeUiState.dimensionScores.filter { it.total > 0 }
                        if (practiced.isNotEmpty()) {
                            val strongest = practiced.maxByOrNull { it.percentage }
                            val needsPractice = practiced.minByOrNull { it.percentage }
                            Text(
                                text = "נקודת חוזק: ${strongest?.dimension?.hebrewTitle ?: "-"} (${strongest?.percentage ?: 0}%) • מומלץ לתרגול נוסף: ${needsPractice?.dimension?.hebrewTitle ?: "-"} (${needsPractice?.percentage ?: 0}%)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "טרם הושלמו משימות קריאה – הנתונים יתעדכנו אוטומטית עם סיום הסיפור הראשון.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Offline JSON Stories Import
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "📂 ייבוא סיפורים ב-Offline",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "ניתן לטעון קובץ JSON מקומי עם סיפורים נוספים ולמזג אותם ישירות למסד הנתונים של האפליקציה ללא צורך באינטרנט.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ייבוא סיפורים מקובץ JSON")
                        }

                        parentState.importMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = if (parentState.isImportError) MaterialTheme.colorScheme.error else SuccessGreen,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            // 3. Optional Google Gemini AI Settings (stacked buttons prevent narrow-screen text clipping)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "✨ הגדרות Google AI / Gemini (אופציונלי)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "האפליקציה פועלת 100% Offline מהרגע הראשון. הזנת מפתח Gemini API תפתח יצירת תיקי חקירה חדשים, הסבר פסקאות ושאלת בונוס פתוחה.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = parentState.apiKeyInput,
                            onValueChange = onApiKeyChange,
                            label = { Text("Gemini API Key (מוצפן מקומית)") },
                            placeholder = { Text("AIza...") },
                            singleLine = true,
                            visualTransformation = if (showApiKeyPlain) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showApiKeyPlain = !showApiKeyPlain }) {
                                    Icon(
                                        imageVector = if (showApiKeyPlain) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = "הצג/הסתר מפתח"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("בחירת מודל:", style = MaterialTheme.typography.labelLarge)

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modelPresets.forEach { preset ->
                                FilterChip(
                                    selected = parentState.modelInput == preset,
                                    onClick = { onModelChange(preset) },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = parentState.modelInput,
                            onValueChange = onModelChange,
                            label = { Text("שם מודל Gemini") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = onTestAndSaveGemini,
                            enabled = !parentState.isTestingConnection,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                        ) {
                            if (parentState.isTestingConnection) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.CloudDone, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("בדוק חיבור ושמור מפתח")
                            }
                        }

                        OutlinedButton(
                            onClick = onClearGeminiKey,
                            enabled = !parentState.isTestingConnection,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("נקה מפתח וחזור למצב Offline")
                        }

                        parentState.statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = if (parentState.isStatusError) MaterialTheme.colorScheme.error else SuccessGreen,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            // 4. Subtle Footer Text with Creator Name (צחי דוד) & Version at the bottom of Parent Zone
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                    Text(
                        text = "נוצר על ידי ${AppVersionInfo.owner}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${AppVersionInfo.APP_HEBREW_NAME} • גרסה ${AppVersionInfo.versionName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun DimensionProgressRow(score: DimensionScore) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = score.dimension.hebrewTitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (score.total == 0) "טרם תורגל" else "${score.percentage}% (${score.correct}/${score.total})",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        LinearProgressIndicator(
            progress = { score.percentage / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
