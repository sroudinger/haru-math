package com.haru.math.ui.exercise

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haru.math.graphics.ProceduralVisual
import com.haru.math.graphics.TracingCanvas
import com.haru.math.state.LessonViewModel
import com.haru.math.ui.components.HaruButton
import com.haru.math.ui.qaTag

@Composable
fun ExerciseScreen(
    viewModel: LessonViewModel,
    onOpenLab: () -> Unit,
    onObjectTapped: (Int) -> Unit = {},
    onStageElementTapped: (Int) -> Unit = {},
    whiteboardHeight: androidx.compose.ui.unit.Dp = 260.dp,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    val state = viewModel.state
    val exercise = state.exercise ?: return
    val visualHeight = (whiteboardHeight * 0.42f).coerceIn(120.dp, 220.dp)
    val canvasHeight = (whiteboardHeight * 0.58f).coerceIn(140.dp, 320.dp)

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val counted = state.objects.count { it.isCounted }
        val totalCount = state.currentCondition?.expectedCount ?: 0
        Text(
            "Nivel ${exercise.levelId}  ·  Contados: $counted de $totalCount",
            style = MaterialTheme.typography.body2,
            color = Color(0xFF1CB0F6),
            modifier = Modifier.qaTag("progress_text"),
        )
        Text(exercise.prompt, style = MaterialTheme.typography.h6, color = Color(0xFF333333), modifier = Modifier.padding(vertical = 6.dp))
        if (state.levelGoal.isNotBlank()) {
            Text(state.levelGoal, style = MaterialTheme.typography.body2, color = Color(0xFF1CB0F6), modifier = Modifier.padding(bottom = 4.dp))
        }

        Card(
            shape = RoundedCornerShape(28.dp),
            backgroundColor = Color(0xFFF7F7F7),
            modifier = if (fillHeight) Modifier.fillMaxWidth().weight(0.42f) else Modifier.fillMaxWidth().height(visualHeight),
        ) {
            Box(modifier = Modifier.fillMaxSize().qaTag("stage_area")) {
                ProceduralVisual(
                    visual = state.visualSpec ?: exercise.visual,
                    countedOrdinals = state.objects.filter { it.isCounted }.map { it.ordinal }.toSet(),
                    onObjectTapped = onObjectTapped,
                    onStageElementTapped = onStageElementTapped,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TracingCanvas(
            scaffold = exercise.scaffold,
            expectedSymbol = state.currentCondition?.expectedResult ?: exercise.expectedResult,
            clearSignal = viewModel.clearSignal,
            isSingleDigit = state.isSingleDigit,
            showGhostGuide = state.showGhostGuide,
            modifier = if (fillHeight) Modifier.fillMaxWidth().weight(0.58f).qaTag("tracing_canvas_box") else Modifier.fillMaxWidth().height(canvasHeight).qaTag("tracing_canvas_box"),
            onStrokesChanged = { viewModel.onStrokesChanged(it) },
            onFingerMove = { viewModel.onFingerMove(it) },
            onStrokeEnd = { viewModel.onStrokeEnd(it) },
            onRedFlash = { },
            onAutoErase = { },
        )

        // No hay botón "Comprobar" aquí: en single_digit la evaluación es automática al levantar el dedo;
        // en multi-dígito/fracción el botón único vive en LessonScreen.
        state.result?.let { result ->
            Card(
                shape = RoundedCornerShape(20.dp),
                backgroundColor = if (result.correct) Color(0xFFE8F6D8) else Color(0xFFFFF1D6),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).qaTag("result_feedback"),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(if (result.correct) "¡Muy bien!" else "Casi, casi…", style = MaterialTheme.typography.h6)
                    Text(result.explanation, style = MaterialTheme.typography.body2)
                    Text(
                        if (viewModel.isLevelCompleted()) "¡Nivel superado! El siguiente nodo ya está abierto."
                        else "Condición ${state.currentCondition?.id ?: ""} completada.",
                        style = MaterialTheme.typography.caption,
                        color = Color(0xFF666666),
                    )
                }
            }
        }
    }
}