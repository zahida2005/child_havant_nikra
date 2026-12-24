package com.kids.havantnikra.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kids.havantnikra.domain.model.SavedWord

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    savedWords: List<SavedWord>,
    onSpeak: (String) -> Unit,
    onDeleteWord: (String) -> Unit,
    onBack: () -> Unit
) {
    var flashcardMode by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var isCardFlipped by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("אוצר המילים שלי (${savedWords.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "חזרה")
                    }
                },
                actions = {
                    if (savedWords.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                flashcardMode = !flashcardMode
                                cardIndex = 0
                                isCardFlipped = false
                            },
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.Style, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (flashcardMode) "רשימת מילים" else "כרטיסיות חזרה")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (savedWords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("📚", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "עדיין לא שמרת מילים לאוצר המילים!",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "במהלך הקריאה, לחץ על כל מילה עם קו תחתון ובחר 'שמור לאוצר המילים' כדי לתרגל אותה כאן.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (flashcardMode) {
            val safeIdx = cardIndex.coerceIn(0, savedWords.lastIndex)
            val current = savedWords[safeIdx]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = "כרטיסיית חזרה ${safeIdx + 1} מתוך ${savedWords.size}",
                    style = MaterialTheme.typography.titleMedium
                )

                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCardFlipped) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clickable { isCardFlipped = !isCardFlipped }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (!isCardFlipped) {
                            Text(
                                text = current.word,
                                style = MaterialTheme.typography.headlineLarge
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "לחץ על הכרטיסייה לגילוי הפירוש 👆",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = current.word,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = current.definition,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "דוגמה: \"${current.example}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                FilledTonalButton(onClick = { onSpeak("${current.word}. ${current.definition}") }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("השמע מילה ופירוש")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            cardIndex = (safeIdx - 1 + savedWords.size) % savedWords.size
                            isCardFlipped = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("הקודמת")
                    }
                    Button(
                        onClick = {
                            cardIndex = (safeIdx + 1) % savedWords.size
                            isCardFlipped = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("הבאה")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(savedWords, key = { it.word }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = item.word,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Row {
                                    IconButton(onClick = { onSpeak("${item.word}. ${item.definition}") }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "השמע")
                                    }
                                    IconButton(onClick = { onDeleteWord(item.word) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "מחק מילה")
                                    }
                                }
                            }
                            Text(text = item.definition, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "דוגמה: \"${item.example}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "מתוך: ${item.storyTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
