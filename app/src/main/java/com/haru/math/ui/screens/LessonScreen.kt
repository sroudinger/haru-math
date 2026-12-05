package com.haru.math.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.haru.math.graphics.drawConfetti
import com.haru.math.state.ExerciseViewModel
import com.haru.math.ui.components.TopStatusBar
import com.haru.math.ui.exercise.ExerciseScreen

/**
 * Pantalla de nivel: andamiaje, pizarra y narración de Haru. Envuelve
 * [ExerciseScreen] para no duplicar la lógica de reconocimiento y lip-sync.
 */
@Composable
fun LessonScreen(
    viewModel: ExerciseViewModel,
    levelIdRaw: String,
    streak: Int = 1,
    stars: Int = 0,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onOpenLab: () -> Unit,
) {
    var countedIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var previousExerciseId by remember { mutableStateOf<String?>(null) }

    val exercise = viewModel.state.exercise
    val levelId = exercise?.levelId?.raw ?: levelIdRaw
    val objectCount = exercise?.visual?.count ?: 0
    val showResetButton = countedIndices.isNotEmpty() && countedIndices.size < objectCount

    LaunchedEffect(levelId) {
        previousExerciseId = null
        countedIndices = emptySet()
        viewModel.speakWelcome(levelId)
    }
    LaunchedEffect(exercise?.id) {
        val currentId = exercise?.id
        if (currentId != null && previousExerciseId != null && currentId != previousExerciseId) {
            countedIndices = emptySet()
            viewModel.speakExercisePrompt()
        }
        previousExerciseId = currentId
    }

    Column(Modifier.fillMaxSize()) {
        TopStatusBar(
            title = "Nivel $levelId",
            streak = streak,
            stars = stars,
            showBack = true,
            onBack = onBack,
            onSettings = onSettings,
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PedagogicalCoach(
                title = viewModel.state.levelTitle,
                bubble = viewModel.state.haruBubbleText.ifBlank { viewModel.state.spokenText },
                action = viewModel.state.stageActionPrompt,
            )
            if (viewModel.state.result?.correct == true) {
                Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                    drawConfetti(Offset(size.width / 2f, size.height - 6f))
                }
            }
            if (levelId == "1.1") {
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        objectCount == 0 -> "Toca la cesta vacía para descubrir qué significa el cero"
                        countedIndices.isEmpty() -> "Toca las manzanas para contar en voz alta."
                        else -> "Has tocado ${countedIndices.size} objetos. ¡Sigue contando!"
                    },
                    style = MaterialTheme.typography.body2,
                    color = Color(0xFF46A302),
                    textAlign = TextAlign.Center,
                )
            }
            if (levelId == "1.6") {
                val vecinos = exercise?.visual?.label
                    ?.split(',')
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                if (vecinos.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        vecinos.forEach { value ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                backgroundColor = Color(0xFFEAF6FF),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Text(
                                    value,
                                    style = MaterialTheme.typography.h5,
                                    color = Color(0xFF2B70C9),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = Color(0xFFFFF3D6),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            Text(
                                "?",
                                style = MaterialTheme.typography.h5,
                                color = Color(0xFFB07700),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            ExerciseScreen(
                viewModel = viewModel,
                onOpenLab = onOpenLab,
                onObjectTapped = { index ->
                    if (objectCount == 0) {
                        viewModel.explainZero()
                    } else if (index !in countedIndices) {
                        countedIndices = countedIndices + index
                        viewModel.onObjectTapped(index + 1)
                    }
                },
                onStageElementTapped = { value -> viewModel.onStageElementTapped(value) },
            )
        }
        if (showResetButton) {
            Button(
                onClick = { countedIndices = emptySet() },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFFF57C00)),
            ) {
                Text(
                    "Contar de nuevo",
                    style = MaterialTheme.typography.body1,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Tarjeta simple con lo que Haru dice y la acción concreta en la pizarra. */
@Composable
private fun PedagogicalCoach(title: String, bubble: String, action: String) {
    if (title.isBlank() && bubble.isBlank() && action.isBlank()) return
    Card(
        shape = RoundedCornerShape(18.dp),
        backgroundColor = Color(0xFFE7F4FF),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            if (title.isNotBlank()) {
                Text(title, style = MaterialTheme.typography.subtitle1, color = Color(0xFF1CB0F6))
            }
            if (bubble.isNotBlank()) {
                Text(bubble, style = MaterialTheme.typography.body1, color = Color(0xFF333333))
            }
            if (action.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(action, style = MaterialTheme.typography.caption, color = Color(0xFF666666))
            }
        }
    }
}
