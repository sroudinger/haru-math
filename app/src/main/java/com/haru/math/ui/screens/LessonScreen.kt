package com.haru.math.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haru.math.domain.model.FormulaStep
import com.haru.math.state.LessonViewModel
import com.haru.math.ui.avatar.HaruAvatarCornerWidget
import com.haru.math.ui.avatar.HaruInteractionState
import com.haru.math.ui.components.TopStatusBar
import com.haru.math.ui.exercise.ExerciseScreen

/**
 * Pantalla de nivel con motor de 5 condiciones, pizarra responsiva y avatar contraíble.
 * - Pizarra ocupa 42-48% del alto útil
 * - Avatar en esquina con zIndex independiente, insignia 48 dp contraíble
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
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightDp = with(density) { configuration.screenHeightDp.dp }
    val isCompact = screenHeightDp < 700.dp

    // Proporción de pizarra: 48% en compacto, 42% en grande
    val whiteboardPercent = if (isCompact) 0.48f else 0.42f
    val whiteboardHeight = 260.dp * whiteboardPercent

    // Cargar nivel al montar
    LaunchedEffect(levelIdRaw) {
        viewModel.loadLevel(levelIdRaw)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F9FF)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // ─── Barra superior ───
            TopStatusBar(
                title = "Nivel $levelIdRaw",
                streak = streak,
                stars = stars,
                showBack = true,
                onBack = onBack,
                onSettings = onSettings,
            )

            // ─── Área principal: Coach + Pizarra + Botones ───
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Coach card (flexible)
                PedagogicalCoach(
                    title = viewModel.state.levelTitle,
                    bubble = viewModel.state.haruBubbleText.ifBlank { viewModel.state.spokenText },
                    action = viewModel.state.stageActionPrompt,
                    formulaStep = viewModel.state.formulaStep,
                )

                // Flash rojo de error sobre la pizarra
                if (viewModel.state.showRedFlash) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(whiteboardHeight)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.Red.copy(alpha = 0.15f)),
                    )
                }

                // Pizarra: ocupa % fijo del alto útil
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(whiteboardHeight),
                ) {
                    ExerciseScreen(
                        viewModel = viewModel,
                        onOpenLab = onOpenLab,
                        onObjectTapped = { index -> viewModel.onObjectTapped(index) },
                        onStageElementTapped = { /* manejado por el ViewModel */ },
                    )
                }

                // Botones de acción (flexible)
                ActionButtons(
                    viewModel = viewModel,
                    isCompact = isCompact,
                    onOpenLab = onOpenLab,
                )

                // Botón resetear conteo (si hay objetos contados)
                if (viewModel.state.showCountReset) {
                    Button(
                        onClick = { viewModel.resetCounting() },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFFF57C00)),
                    ) {
                        Text("Contar de nuevo", color = Color.White, style = MaterialTheme.typography.body1)
                    }
                }
            }
        }

        // ─── Avatar en esquina con zIndex superior (por encima de la pizarra) ───
        HaruAvatarCornerWidget(
            controller = viewModel.avatar,
            interactionState = HaruInteractionState.IDLE,
            micRmsLevel = 0f,
            onAvatarTapped = { /* delegado a HaruMathApp */ },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 0.dp, bottom = 0.dp),
            isCompactScreen = isCompact,
        )
    }
}

/** Tarjeta pedagógica con título, burbuja de Haru, acción y paso de fórmula opcional. */
@Composable
private fun PedagogicalCoach(
    title: String,
    bubble: String,
    action: String,
    formulaStep: FormulaStep? = null,
) {
    if (title.isBlank() && bubble.isBlank() && action.isBlank() && formulaStep == null) return
    Card(
        shape = RoundedCornerShape(18.dp),
        backgroundColor = Color(0xFFE7F4FF),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (title.isNotBlank()) {
                Text(title, style = MaterialTheme.typography.subtitle1, color = Color(0xFF1CB0F6))
            }
            if (bubble.isNotBlank()) {
                Text(bubble, style = MaterialTheme.typography.body1, color = Color(0xFF333333))
            }
            if (formulaStep != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Paso ${formulaStep.order}: ${formulaStep.instruction}",
                    style = MaterialTheme.typography.caption,
                    color = Color(0xFF666666),
                )
            }
            if (action.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(action, style = MaterialTheme.typography.caption, color = Color(0xFF666666))
            }
        }
    }
}

/** Botones de acción responsivos. */
@Composable
private fun ActionButtons(
    viewModel: LessonViewModel,
    isCompact: Boolean,
    onOpenLab: () -> Unit,
) {
    val btnHeight = if (isCompact) 44.dp else 48.dp
    val btnFontSize = if (isCompact) 14.sp else 16.sp

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { viewModel.clear() },
            modifier = Modifier.weight(1f).height(btnHeight),
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFFFF8A80)),
        ) {
            Text("Limpiar", color = Color.White, fontSize = btnFontSize, style = MaterialTheme.typography.button)
        }
        Button(
            onClick = { /* La comprobación es automática al levantar el dedo */ },
            modifier = Modifier.weight(1f).height(btnHeight),
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF58CC02)),
            enabled = viewModel.state.exercise != null && !viewModel.state.isEvaluating,
        ) {
            Text(
                if (viewModel.state.isEvaluating) "Haru mira…" else "Comprobar",
                color = Color.White,
                fontSize = btnFontSize,
                style = MaterialTheme.typography.button,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { viewModel.requestHint() },
            modifier = Modifier.weight(1f).height(btnHeight),
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF1CB0F6)),
        ) {
            Text("Pista", color = Color.White, fontSize = btnFontSize, style = MaterialTheme.typography.button)
        }
        Button(
            onClick = onOpenLab,
            modifier = Modifier.weight(1f).height(btnHeight),
            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFFFFC800)),
        ) {
            Text("Laboratorio", color = Color.Black, fontSize = btnFontSize, style = MaterialTheme.typography.button)
        }
    }
}
