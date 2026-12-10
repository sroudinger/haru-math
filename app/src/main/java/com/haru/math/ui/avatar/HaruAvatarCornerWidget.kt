package com.haru.math.ui.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.haru.math.domain.model.FramingMode
import com.haru.math.domain.tutor.AvatarController
import com.haru.math.domain.tutor.HaruEmotion
import com.haru.math.domain.tutor.HaruPresentationDirective

/**
 * Avatar anclado a la esquina inferior derecha con insignia contraíble (48 dp).
 * - Pantallas < 700 dp alto: 96×115 dp expandido
 * - Pantallas ≥ 700 dp alto: 115×135 dp expandido
 * - Insignia contraída: 48 dp circular con rostro de Haru
 * - Auto-expande cuando Haru habla o celebra
 * - Colapso por swipe hacia el borde o toque en asa
 */
@Composable
fun HaruAvatarCornerWidget(
    controller: AvatarController,
    interactionState: HaruInteractionState,
    micRmsLevel: Float,
    onAvatarTapped: () -> Unit,
    modifier: Modifier = Modifier,
    pcmMouthProvider: (() -> Float?)? = null,
    avatarZoom: Float = 1f,
    avatarTranslationX: Dp = 0.dp,
    avatarTranslationY: Dp = (-4).dp,
    isCompactScreen: Boolean = false,
) {
    val framingMode: FramingMode? by controller.framing.collectAsState()
    val presentationDirective by controller.presentationDirective.collectAsState()
    val emotion by controller.emotion.collectAsState()

    // Tamaños responsivos
    val expandedWidth = if (isCompactScreen) 96.dp else 115.dp
    val expandedHeight = if (isCompactScreen) 115.dp else 135.dp
    val badgeSize = 48.dp

    // Estado de colapso (auto-expande cuando Haru habla, celebra o enfoque pantalla completa)
    var isCollapsed by remember { mutableStateOf(false) }
    LaunchedEffect(emotion, interactionState, presentationDirective) {
        val shouldExpand = emotion == HaruEmotion.CELEBRACION_NIVEL ||
            emotion == HaruEmotion.EUFORIA ||
            interactionState == HaruInteractionState.SPEAKING ||
            presentationDirective == HaruPresentationDirective.FULL_SCREEN_FOCUS
        if (shouldExpand) isCollapsed = false
    }

    Box(modifier = modifier) {
        if (isCollapsed) {
            // Insignia circular 48 dp: muestra rostro/busto real de Haru (recorte centrado).
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(badgeSize)
                    .zIndex(20f)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF3C4))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { isCollapsed = false },
                            onLongPress = { onAvatarTapped() },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                HaruAvatarWidget(
                    controller = controller,
                    interactionState = HaruInteractionState.IDLE,
                    micRmsLevel = 0f,
                    onAvatarTapped = { isCollapsed = false },
                    modifier = Modifier.size(badgeSize).clip(CircleShape),
                    pcmMouthProvider = null,
                    avatarZoom = 1.9f,
                    avatarTranslationX = 0.dp,
                    avatarTranslationY = 14.dp,
                    framingMode = com.haru.math.domain.model.FramingMode.ENCOURAGING,
                )
            }
        } else {
            // Avatar expandido completo
            HaruAvatarWidget(
                controller = controller,
                interactionState = interactionState,
                micRmsLevel = micRmsLevel,
                onAvatarTapped = onAvatarTapped,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(expandedWidth, expandedHeight)
                    .zIndex(10f),
                pcmMouthProvider = pcmMouthProvider,
                avatarZoom = avatarZoom,
                avatarTranslationX = avatarTranslationX,
                avatarTranslationY = avatarTranslationY,
                framingMode = framingMode,
            )

            // Asa de arrastre para colapsar (pequeña zona en la esquina superior-izquierda)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(20.dp)
                    .zIndex(15f)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDrag = { _, _ -> /* el arrastre colapsa al soltar */ },
                            onDragEnd = { isCollapsed = true },
                        )
                    },
            ) {
                // Indicador visual sutil (tres puntos)
                Canvas(Modifier.size(20.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    repeat(3) { i ->
                        drawCircle(
                            Color.White.copy(alpha = 0.4f),
                            2f,
                            Offset(cx, cy + (i - 1) * 5f),
                        )
                    }
                }
            }
        }
    }
}
