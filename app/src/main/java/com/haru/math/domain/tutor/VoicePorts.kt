package com.haru.math.domain.tutor

import com.haru.math.domain.model.FramingMode
import kotlinx.coroutines.flow.StateFlow

/** Entrada de voz del niño. La implementación por defecto no necesita Vosk ni GMS. */
interface SpeechInput {
    val available: Boolean
    fun startListening()
    /** 0..1,para mover la boca del avatar mientras el niño habla. */
    fun amplitude(): Float
    suspend fun stopAndTranscribe(): SpeechResult

    /** Espera a que termine la captura por silencio. Por defecto se detiene manualmente. */
    suspend fun awaitTranscript(): SpeechResult = stopAndTranscribe()

    fun close()
}

data class SpeechResult(
    val transcript: String?,
    /** Motivo por el que no hay transcripción; se muestra con cariño al niño. */
    val note: String = "",
)

/** Salida de voz de Haru. La amplitud alimenta el lip-sync. */
interface VoiceOutput {
    fun speak(
        text: String,
        emotion: HaruEmotion,
        onAmplitude: (Float) -> Unit,
        onDone: () -> Unit = {},
    )
    fun stop()
}

/** Directiva de presentación del avatar (encuadre de cámara). */
enum class HaruPresentationDirective {
    /** Vista lateral normal: cuerpo entero, gesto natural. */
    NORMAL_SIDE,
    /** Enfoque pantalla completa: cara grande, centrado. */
    FULL_SCREEN_FOCUS,
    /** Solo mano en esquina: para conteo con dedos. */
    CORNER_HAND_ONLY,
}

/** Puente hacia HaruAvatarWidget, desacoplado de Compose. */
interface AvatarController {
    val emotion: StateFlow<HaruEmotion>
    val mouthAmplitude: StateFlow<Float>
    val eyeTarget: StateFlow<Pair<Float, Float>>
    val listening: StateFlow<Boolean>
    val framing: StateFlow<FramingMode?>
    val presentationDirective: StateFlow<HaruPresentationDirective>

    fun setEmotion(emotion: HaruEmotion)
    fun setMouthAmplitude(value: Float)
    fun setEyeTarget(x: Float, y: Float)
    fun setListening(active: Boolean)
    fun setFraming(mode: FramingMode?)
    fun setPresentationDirective(directive: HaruPresentationDirective)
}
