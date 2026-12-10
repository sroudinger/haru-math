package com.haru.math.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haru.math.domain.model.FormulaStep
import com.haru.math.state.LessonViewModel
import com.haru.math.ui.avatar.HaruAvatarCornerWidget
import com.haru.math.ui.avatar.HaruInteractionState
import com.haru.math.ui.components.TopStatusBar
import com.haru.math.ui.exercise.ExerciseScreen

/**
 * Pantalla de nivel con motor de N condiciones (1..5), pizarra responsiva.
 * Pizarra: 48% del alto útil en compacto (<700dp) y 42% en pantallas grandes.
 */
@Composable
fun LessonScreen(
    viewModel: LessonViewModel,
    levelIdRaw: String,
    streak: Int = 1,
    stars: Int = 0,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onOpenLab: () -> Unit,
) {
    LaunchedEffect(levelIdRaw) { viewModel.loadLevel(levelIdRaw) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF5F9FF))) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopStatusBar(
                title = "Nivel $levelIdRaw",
                streak = streak,
                stars = stars,
                showBack = true,
                onBack = onBack,
                onSettings = onSettings,
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                val isCompact = maxHeight < 700.dp
                val btnHeight = if (isCompact) 48.dp else 52.dp
                val btnFontSize = if (isCompact) 14.sp else 16.sp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PedagogicalCoach(
                        title = viewModel.state.levelTitle,
                        bubble = viewModel.state.haruBubbleText.ifBlank { viewModel.state.spokenText },
                        action = viewModel.state.stageActionPrompt,
                        formulaStep = viewModel.state.formulaStep,
                    )

                    // Zona central: usa peso para eliminar espacio vacío inferior (~35% antes).
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(28.dp))
                            .background(if (viewModel.state.showRedFlash) Color.Red.copy(alpha = 0.15f) else Color.Transparent),
                    ) {
                        ExerciseScreen(
                            viewModel = viewModel,
                            onOpenLab = onOpenLab,
                            onObjectTapped = { index -> viewModel.onObjectTapped(index) },
                            onStageElementTapped = { },
                            whiteboardHeight = this@BoxWithConstraints.maxHeight * 0.6f,
                            modifier = Modifier.fillMaxSize(),
                            fillHeight = true,
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.clear() },
                            modifier = Modifier.weight(1f).height(btnHeight),
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFFFF8A80)),
                        ) { Text("Limpiar", color = Color.White, fontSize = btnFontSize) }

                        if (!viewModel.state.isSingleDigit) {
                            Button(
                                onClick = { viewModel.check() },
                                modifier = Modifier.weight(1f).height(btnHeight),
                                colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF58CC02)),
                                enabled = viewModel.state.exercise != null && !viewModel.state.isEvaluating,
                            ) {
                                Text(if (viewModel.state.isEvaluating) "Haru mira…" else "Comprobar", color = Color.White, fontSize = btnFontSize)
                            }
                        }

                        Button(
                            onClick = { viewModel.requestHint() },
                            modifier = Modifier.weight(1f).height(btnHeight),
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF1CB0F6)),
                        ) { Text("Pista", color = Color.White, fontSize = btnFontSize) }
                    }

                    if (viewModel.state.showCountReset) {
                        Button(
                            onClick = { viewModel.resetCounting() },
                            modifier = Modifier.fillMaxWidth().height(btnHeight),
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFFF57C00)),
                        ) { Text("Contar de nuevo", color = Color.White, fontSize = btnFontSize) }
                    }
                }

                HaruAvatarCornerWidget(
                    controller = viewModel.avatar,
                    interactionState = HaruInteractionState.IDLE,
                    micRmsLevel = 0f,
                    onAvatarTapped = { },
                    modifier = Modifier.align(Alignment.BottomEnd),
                    isCompactScreen = isCompact,
                )
            }
        }
    }
}

@Composable
private fun PedagogicalCoach(title: String, bubble: String, action: String, formulaStep: FormulaStep? = null) {
    if (title.isBlank() && bubble.isBlank() && action.isBlank() && formulaStep == null) return
    Card(shape = RoundedCornerShape(18.dp), backgroundColor = Color(0xFFE7F4FF), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.subtitle1, color = Color(0xFF1CB0F6))
            if (bubble.isNotBlank()) Text(bubble, style = MaterialTheme.typography.body1, color = Color(0xFF333333))
            if (formulaStep != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Paso ${formulaStep.order}: ${formulaStep.instruction}", style = MaterialTheme.typography.caption, color = Color(0xFF666666))
            }
            if (action.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(action, style = MaterialTheme.typography.caption, color = Color(0xFF666666))
            }
        }
    }
}
