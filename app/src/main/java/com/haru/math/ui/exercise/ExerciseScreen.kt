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
) {
    val state = viewModel.state
    val exercise = state.exercise ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Nivel ${exercise.levelId}  ·  ${state.objects.count { it.isCounted }}/${state.currentCondition?.expectedCount ?: 0}",
            style = MaterialTheme.typography.body2,
            color = Color(0xFF888888),
            modifier = Modifier.qaTag("progress_text"),
        )
        Text(
            exercise.prompt,
            style = MaterialTheme.typography.h6,
            color = Color(0xFF333333),
            modifier = Modifier.padding(vertical = 10.dp),
        )
        if (state.levelGoal.isNotBlank()) {
            Text(
                state.levelGoal,
                style = MaterialTheme.typography.body2,
                color = Color(0xFF1CB0F6),
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        // Área visual (objetos contables, balanza, recta, etc.)
        Card(
            shape = RoundedCornerShape(28.dp),
            backgroundColor = Color(0xFFF7F7F7),
            modifier = Modifier.fillMaxWidth().height(180.dp).qaTag("stage_area"),
        ) {
            ProceduralVisual(
                visual = state.visualSpec ?: exercise.visual,
                onObjectTapped = onObjectTapped,
                onStageElementTapped = onStageElementTapped,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Pizarra de trazo con callbacks de flash rojo y auto-borrado
        TracingCanvas(
            scaffold = exercise.scaffold,
            expectedSymbol = state.currentCondition?.expectedResult ?: exercise.expectedResult,
            clearSignal = viewModel.clearSignal,
            isSingleDigit = state.isSingleDigit,
            modifier = Modifier.fillMaxWidth().height(260.dp).qaTag("tracing_canvas_box"),
            onStrokesChanged = { viewModel.onStrokesChanged(it) },
            onFingerMove = { viewModel.onFingerMove(it) },
            onStrokeEnd = { viewModel.onStrokeEnd(it) },
            onRedFlash = { /* UI maneja via state.showRedFlash */ },
            onAutoErase = { /* UI maneja via clearSignal */ },
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Botones principales
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                HaruButton(
                    "Limpiar",
                    { viewModel.clear() },
                    qaLabel = "btn_clear_canvas",
                    color = Color(0xFFFF8A80),
                    fontSize = 16,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                HaruButton(
                    if (state.isEvaluating) "Haru mira…" else "Comprobar",
                    { /* viewModel.check() - no usado en motor 5 cond */ },
                    qaLabel = "btn_check_answer",
                    color = Color(0xFF58CC02),
                    enabled = !state.isEvaluating,
                    fontSize = 16,
                )
            }
        }

        // Feedback de resultado
        state.result?.let { result ->
            Card(
                shape = RoundedCornerShape(20.dp),
                backgroundColor = if (result.correct) Color(0xFFE8F6D8) else Color(0xFFFFF1D6),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).qaTag("result_feedback"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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

        Spacer(modifier = Modifier.height(16.dp))

        // Botones secundarios
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                HaruButton("Pista", { viewModel.requestHint() }, color = Color(0xFF1CB0F6), fontSize = 16)
            }
            Box(modifier = Modifier.weight(1f)) {
                HaruButton("Laboratorio", onOpenLab, color = Color(0xFFFFC800), fontSize = 16, qaLabel = "btn_open_lab")
            }
        }
    }
}