package com.haru.math.domain.model

import com.haru.math.domain.curriculum.Operation
import com.haru.math.domain.math.VisualKind

/** Variable numérica de una plantilla de ejercicio. */
data class TemplateVariable(
    val name: String,
    val min: Int,
    val max: Int,
    /**
     * Expresión que deriva el valor de otras variables (`sum = a + b`).
     * Si es null, el generador elige un valor dentro de [min]..[max].
     */
    val expression: String? = null,
) {
    init {
        require(name.isNotBlank()) { "El nombre de la variable es obligatorio." }
        require(min <= max) { "El rango de $name es inválido: $min..$max." }
        require(expression == null || expression.isNotBlank()) {
            "La expresión de $name no puede estar vacía."
        }
    }
}

/**
 * Plantilla declarativa para generar ejercicios. Los valores concretos los decide
 * el generador determinista; la plantilla solo describe el contrato pedagógico.
 */
data class ExerciseTemplate(
    val id: String,
    val unitId: Int,
    val levelNumber: Int,
    val operation: Operation,
    val promptTemplate: String,
    val expectedTemplate: String,
    val visualKind: VisualKind? = null,
    val difficulty: Int = 1,
    val variables: List<TemplateVariable> = emptyList(),
    val tags: List<String> = emptyList(),
    val formulaId: String? = null,
) {
    init {
        require(id.isNotBlank()) { "El id de la plantilla es obligatorio." }
        require(unitId in 1..5) { "unitId debe estar entre 1 y 5." }
        require(levelNumber in 1..50) { "levelNumber debe estar entre 1 y 50." }
        require(promptTemplate.isNotBlank()) { "El enunciado es obligatorio." }
        require(expectedTemplate.isNotBlank()) { "La respuesta esperada es obligatoria." }
        require(difficulty in 1..5) { "La dificultad debe estar entre 1 y 5." }
    }

    /** Sustituye `{variable}` por valores concretos. */
    fun render(values: Map<String, Int>): RenderedExerciseTemplate {
        fun interpolate(template: String): String =
            values.entries.fold(template) { text, (name, value) ->
                text.replace("{$name}", value.toString())
            }
        return RenderedExerciseTemplate(
            prompt = interpolate(promptTemplate),
            expectedAnswer = interpolate(expectedTemplate),
        )
    }
}

data class RenderedExerciseTemplate(
    val prompt: String,
    val expectedAnswer: String,
)
