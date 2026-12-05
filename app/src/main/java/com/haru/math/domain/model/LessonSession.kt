package com.haru.math.domain.model

/**
 * Sesión de una lección concreta. Guarda hechos, no estado de UI.
 */
data class LessonSession(
    val id: String,
    val studentId: String,
    val unitId: Int,
    val levelNumber: Int,
    val startedAt: Long,
    val completedAt: Long? = null,
    val exercisesSolved: Int = 0,
    val exercisesTotal: Int = 5,
    val notes: String = "",
) {
    init {
        require(id.isNotBlank()) { "El id de la sesión es obligatorio." }
        require(studentId.isNotBlank()) { "studentId es obligatorio." }
        require(unitId in 1..5) { "unitId debe estar entre 1 y 5." }
        require(levelNumber in 1..50) { "levelNumber debe estar entre 1 y 50." }
        require(exercisesSolved >= 0) { "exercisesSolved no puede ser negativo." }
        require(exercisesTotal > 0) { "exercisesTotal debe ser positivo." }
        require(exercisesSolved <= exercisesTotal) {
            "exercisesSolved no puede superar exercisesTotal."
        }
    }

    val isComplete: Boolean get() = completedAt != null && exercisesSolved >= exercisesTotal

    fun completionRatio(): Double =
        (exercisesSolved.toDouble() / exercisesTotal).coerceIn(0.0, 1.0)

    fun recordSolved(count: Int = 1): LessonSession =
        copy(exercisesSolved = (exercisesSolved + count).coerceAtMost(exercisesTotal))

    fun complete(at: Long): LessonSession = copy(completedAt = at)
}
