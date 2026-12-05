package com.haru.math.domain.model

/**
 * Intento de un ejercicio. Contiene la evaluación local del dominio: comparar la
 * respuesta del niño contra la esperada no debe vivir en la UI ni en Room.
 */
data class ExerciseAttempt(
    val id: String,
    val sessionId: String,
    val studentId: String,
    val exerciseId: String,
    val topic: String,
    val operation: String,
    val expectedAnswer: String,
    val givenAnswer: String,
    val isCorrect: Boolean,
    val diagnosis: String? = null,
    val durationMs: Long = 0,
    val createdAt: Long,
    val acceptedAnswers: Set<String> = emptySet(),
) {
    init {
        require(id.isNotBlank()) { "El id del intento es obligatorio." }
        require(sessionId.isNotBlank()) { "sessionId es obligatorio." }
        require(studentId.isNotBlank()) { "studentId es obligatorio." }
        require(exerciseId.isNotBlank()) { "exerciseId es obligatorio." }
        require(topic.isNotBlank()) { "topic es obligatorio." }
    }

    /**
     * Evalúa una respuesta cruda contra la esperada y las alternativas aceptadas.
     * Soporta equivalencia de fracciones (`2/4` equivale a `1/2`).
     */
    fun evaluateStudentResponse(rawAnswer: String): Boolean =
        AnswerMatcher.matches(rawAnswer, expectedAnswer, acceptedAnswers)

    companion object {
        fun normalize(raw: String): String = AnswerMatcher.normalize(raw)

        /** `2/4` y `1/2` representan la misma cantidad. */
        fun fractionsEquivalent(a: String, b: String): Boolean =
            AnswerMatcher.fractionsEquivalent(a, b)
    }
}
