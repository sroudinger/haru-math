package com.haru.math.domain.model

/**
 * Dominio acumulado de un estudiante en un tema (por ejemplo `conteo-hasta-5`).
 *
 * La puntuación se calcula aquí y nunca en la UI. Es determinista: mismos datos,
 * mismo resultado, sin depender del reloj ni de Android.
 */
data class TopicMastery(
    val studentId: String,
    val topic: String,
    val correctAnswers: Int = 0,
    val totalAttempts: Int = 0,
    val consecutiveFailures: Int = 0,
    val lastPracticedAt: Long? = null,
) {
    init {
        require(studentId.isNotBlank()) { "studentId es obligatorio." }
        require(topic.isNotBlank()) { "topic es obligatorio." }
        require(correctAnswers >= 0) { "correctAnswers no puede ser negativo." }
        require(totalAttempts >= 0) { "totalAttempts no puede ser negativo." }
        require(correctAnswers <= totalAttempts) {
            "correctAnswers ($correctAnswers) no puede superar totalAttempts ($totalAttempts)."
        }
        require(consecutiveFailures >= 0) { "consecutiveFailures no puede ser negativo." }
    }

    val accuracy: Double
        get() = if (totalAttempts == 0) 0.0 else correctAnswers.toDouble() / totalAttempts

    /**
     * Mezcla precisión (80 %) y experiencia acumulada (20 %). Un tema con un solo
     * acierto no debe considerarse dominado; uno con 20 aciertos sí.
     */
    fun calculateMastery(): Double {
        if (totalAttempts == 0) return 0.0
        val experience = (totalAttempts / EXPERIENCE_TARGET).coerceIn(0.0, 1.0)
        return (accuracy * 0.8 + experience * 0.2).coerceIn(0.0, 1.0)
    }

    /** Haru debe validar emocionalmente antes de corregir. */
    fun requiresEmpathy(): Boolean =
        consecutiveFailures >= 2 || (totalAttempts >= 3 && calculateMastery() < EMPATHY_THRESHOLD)

    /** Registra un intento sin mutar el objeto original. */
    fun recordAttempt(correct: Boolean, at: Long): TopicMastery {
        val newCorrect = if (correct) correctAnswers + 1 else correctAnswers
        val newTotal = totalAttempts + 1
        val newFailures = if (correct) 0 else consecutiveFailures + 1
        return copy(
            correctAnswers = newCorrect,
            totalAttempts = newTotal,
            consecutiveFailures = newFailures,
            lastPracticedAt = at,
        )
    }

    companion object {
        private const val EXPERIENCE_TARGET = 20.0
        private const val EMPATHY_THRESHOLD = 0.40
    }
}
