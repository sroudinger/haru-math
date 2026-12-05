package com.haru.math.domain.model

import com.haru.math.domain.curriculum.Operation

/** Paso concreto de una fórmula del catálogo offline. */
data class FormulaStep(
    val order: Int,
    val instruction: String,
    val expression: String,
) {
    init {
        require(order > 0) { "El orden del paso debe ser positivo." }
        require(instruction.isNotBlank()) { "La instrucción del paso es obligatoria." }
    }
}

/** Fórmula pedagógica de una unidad y nivel. Vive en SQLite, no en el código. */
data class MathFormula(
    val id: String,
    val unitId: Int,
    val levelNumber: Int,
    val operation: Operation,
    val title: String,
    val expression: String,
    val description: String,
    val tags: List<String> = emptyList(),
    val steps: List<FormulaStep> = emptyList(),
) {
    init {
        require(id.isNotBlank()) { "El id de la fórmula es obligatorio." }
        require(unitId in 1..5) { "unitId debe estar entre 1 y 5." }
        require(levelNumber in 1..50) { "levelNumber debe estar entre 1 y 50." }
        require(title.isNotBlank()) { "El título de la fórmula es obligatorio." }
        require(expression.isNotBlank()) { "La expresión de la fórmula es obligatoria." }
        require(steps.map { it.order }.distinct().size == steps.size) {
            "Los pasos de la fórmula no pueden repetir orden."
        }
    }

    fun orderedSteps(): List<FormulaStep> = steps.sortedBy { it.order }
}
