package com.haru.math.domain.model

/**
 * Modo de encuadre pedagógico que Haru usa para hablarle al niño.
 *
 * Es lógica pura: no depende de Compose, Android ni del tutor remoto. La capa de
 * presentación decide cómo representarlo; el dominio solo decide *qué* tono toca.
 */
enum class FramingMode {
    /** Juego y exploración: niños pequeños con dominio medio. */
    PLAYFUL,

    /** Paciencia y pistas: rachas de fallos o dominio bajo. */
    ENCOURAGING,

    /** Instrucción concreta y breve: dominio alto. */
    DIRECT;

    companion object {
        fun resolve(age: Int, mastery: Double, consecutiveFailures: Int): FramingMode = when {
            consecutiveFailures >= 2 || mastery < 0.35 -> ENCOURAGING
            age <= 6 && mastery < 0.75 -> PLAYFUL
            mastery >= 0.75 -> DIRECT
            else -> PLAYFUL
        }
    }
}
