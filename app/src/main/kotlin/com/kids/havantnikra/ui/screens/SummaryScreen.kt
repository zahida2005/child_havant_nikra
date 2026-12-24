package com.kids.havantnikra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.MissionResult
import com.kids.havantnikra.ui.theme.AmberStar
import com.kids.havantnikra.ui.theme.AmberStarContainer
import com.kids.havantnikra.ui.theme.CoralContainer
import com.kids.havantnikra.ui.theme.CoralStreak
import com.kids.havantnikra.ui.theme.SuccessGreenContainer

@Composable
fun SummaryScreen(
    childName: String,
    result: MissionResult,
    onReturnHome: () -> Unit
) {
    val displayName = childName.ifBlank { "בלש אלוף" }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "🎉 המשימה הושלמה!",
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                text = "כל הכבוד $displayName על פיצוח הסיפור \"${result.storyTitle}\"!",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )

            // Stars Earned Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = AmberStarContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(result.starsEarned.coerceIn(1, 4)) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = AmberStar,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                    Text(
                        text = "זכית ב-${result.starsEarned} כוכבי בלש!",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (result.bonusAiStar) {
                        Text(
                            text = "כולל כוכב בונוס על התשובה הפתוחה! ✨",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            // Updated Streak Badge
            Surface(
                color = CoralContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "🔥 רצף קריאה יומי: ${result.newStreakDays} ימים ברצף!",
                        style = MaterialTheme.typography.titleLarge,
                        color = CoralStreak
                    )
                }
            }

            // Strongest Dimension Personalized Encouragement
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SuccessGreenContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🌟 נקודת החוזק שלך במשימה: ${result.strongestDimension.hebrewTitle}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = result.strongestDimension.encouragement,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Per-Dimension Breakdown
            if (result.dimensionScores.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "סיכום לפי ממדי הבנה:",
                            style = MaterialTheme.typography.titleMedium
                        )
                        result.dimensionScores.forEach { score ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(score.dimension.hebrewTitle, fontWeight = FontWeight.SemiBold)
                                    Text("${score.correct}/${score.total} בניסיון ראשון")
                                }
                                LinearProgressIndicator(
                                    progress = { score.percentage / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onReturnHome,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Text("חזרה למסך הבית 🏠", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
