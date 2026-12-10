package com.haru.math.domain.math

import com.haru.math.domain.curriculum.CurriculumSpeechCatalog
import com.haru.math.domain.curriculum.LevelSpec
import com.haru.math.domain.curriculum.Operation
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.TemplateVariable

/**
 * Convierte una plantilla del catálogo offline en valores concretos.
 *
 * El catálogo describe relaciones (`sum = a + b`, `product = groups * per`) y la
 * fábrica las resuelve con aritmética pura. Es determinista: la misma plantilla y
 * el mismo intento producen exactamente el mismo ejercicio, sin reloj ni azar.
 *
 * Si una plantilla no se puede resolver (por ejemplo, una comparación con
 * símbolos `<`, `=` o `>`, o una secuencia gráfica), [resolve] devuelve `null` y
 * el ViewModel conserva el ejercicio del generador procedural.
 */
class CatalogExerciseFactory(
    private val evaluator: (String, Map<String, Int>) -> Int? = ArithmeticExpression::evaluate,
) {

    /** Valores concretos de una plantilla ya validada. */
    data class Resolved(
        val values: Map<String, Int>,
        val prompt: String,
        val expectedAnswer: String,
    )

    /** Una plantilla es generable si su respuesta y su apoyo visual son derivables. */
    fun supports(template: ExerciseTemplate): Boolean {
        if (template.visualKind == null) return false
        return when (template.operation) {
            // COUNT: conteo numérico, comparaciones por símbolo y secuencias/variantes numéricas.
            Operation.COUNT -> {
                val t = template.expectedTemplate
                t == "{count}" || t == "{symbol}" || t.matches(Regex("\\{[A-Za-z_][A-Za-z0-9_]*\\}"))
            }
            Operation.PLACE_VALUE,
            Operation.ADD,
            Operation.SUB,
            Operation.MUL,
            Operation.DIV,
            Operation.FRACTION,
            -> true
        }
    }

    /** Resuelve la plantilla o devuelve `null` si ningún muestreo es válido. */
    fun resolve(template: ExerciseTemplate, attempt: Int): Resolved? {
        if (!supports(template)) return null
        // Plantilla fija (sin variables): respuesta/prompt ya vienen concretos.
        if (template.variables.isEmpty() && !template.promptTemplate.contains('{') && !template.expectedTemplate.contains('{')) {
            return Resolved(emptyMap(), template.promptTemplate.trim(), template.expectedTemplate.trim())
        }
        for (sample in 0 until MAX_SAMPLES) {
            val seed = attempt * MAX_SAMPLES + sample
            val values = resolveVariables(template, seed) ?: continue
            if (!withinDeclaredRanges(template, values)) continue
            if (!respectsArithmeticConstraints(template, values)) continue
            val rendered = render(template, values) ?: continue
            return Resolved(values, rendered.first, rendered.second)
        }
        return null
    }

    /**
     * Resuelve hasta [limit] ejercicios distintos (por respuesta esperada) de una
     * plantilla. Sirve para expandir un nivel en sus N condiciones.
     */
    fun resolveDistinct(template: ExerciseTemplate, limit: Int): List<Resolved> {
        if (!supports(template) || limit <= 0) return emptyList()
        if (template.variables.isEmpty() && !template.promptTemplate.contains('{') && !template.expectedTemplate.contains('{')) {
            return listOf(Resolved(emptyMap(), template.promptTemplate.trim(), template.expectedTemplate.trim()))
        }
        val distinct = LinkedHashMap<String, Resolved>()
        var seed = 0
        val maxSeed = MAX_SAMPLES * MAX_ATTEMPTS
        while (distinct.size < limit && seed < maxSeed) {
            val values = resolveVariables(template, seed)
            seed++
            if (values == null) continue
            if (!withinDeclaredRanges(template, values)) continue
            if (!respectsArithmeticConstraints(template, values)) continue
            val rendered = render(template, values) ?: continue
            distinct.putIfAbsent(rendered.second, Resolved(values, rendered.first, rendered.second))
        }
        // Caso especial comparación: garantiza las 3 opciones reales si existen.
        if (distinct.isEmpty() && template.expectedTemplate == "{symbol}") {
            listOf("<", "=", ">").forEach { sym -> distinct.putIfAbsent(sym, Resolved(mapOf("symbol" to 0), template.promptTemplate, sym)) }
        }
        return distinct.values.take(limit).toList()
    }

    /**
     * Construye un [Exercise] a partir del ejercicio base del generador, que
     * aporta andamiaje, pistas y pedagogía; la plantilla sustituye los valores,
     * el enunciado y la respuesta.
     */
    fun build(
        template: ExerciseTemplate,
        spec: LevelSpec,
        base: Exercise,
        attempt: Int,
        speech: CurriculumSpeechCatalog,
    ): Exercise? {
        val resolved = resolve(template, attempt) ?: return null
        val expected = resolved.expectedAnswer
        val exercise = base.copy(
            operation = template.operation,
            prompt = resolved.prompt,
            visual = visualFor(template, base.visual, resolved.values, expected),
            expectedResult = expected,
            operands = operandsFor(template, resolved.values),
            acceptedAnswers = setOf(expected),
        )
        return exercise.copy(pedagogy = speech.payload(spec, exercise))
    }

    private fun resolveVariables(template: ExerciseTemplate, seed: Int): Map<String, Int>? {
        val resolved = linkedMapOf<String, Int>()
        val pending = template.variables.toMutableList()

        // Primero las variables libres; después las derivadas, en pasadas sucesivas
        // hasta que todas tengan valor. Si queda alguna, hay un ciclo o falta una
        // referencia y la plantilla cae al generador.
        pending.filter { it.expression == null }.forEach { variable ->
            resolved[variable.name] = pick(template.id, variable, seed)
        }
        pending.removeAll { it.expression == null }

        var progress = true
        while (pending.isNotEmpty() && progress) {
            progress = false
            val iterator = pending.iterator()
            while (iterator.hasNext()) {
                val variable = iterator.next()
                val expression = variable.expression ?: continue
                if (!identifiers(expression).all { it in resolved }) continue
                val value = evaluator(expression, resolved) ?: continue
                resolved[variable.name] = value
                iterator.remove()
                progress = true
            }
        }
        return if (pending.isEmpty()) resolved else null
    }

    private fun pick(templateId: String, variable: TemplateVariable, seed: Int): Int {
        val span = (variable.max.toLong() - variable.min.toLong() + 1L).coerceAtLeast(1L)
        val raw = ((templateId.hashCode().toLong() * 31L + variable.name.hashCode()) * 31L + seed)
        val offset = ((raw % span) + span) % span
        return (variable.min.toLong() + offset).toInt()
    }

    private fun identifiers(expression: String): List<String> =
        IDENTIFIER.findAll(expression).map { it.value }.filterNot { it in FUNCTIONS }.toList()

    private fun withinDeclaredRanges(template: ExerciseTemplate, values: Map<String, Int>): Boolean =
        template.variables.all { variable ->
            val value = values[variable.name] ?: return@all false
            value in variable.min..variable.max
        }

    private fun respectsArithmeticConstraints(
        template: ExerciseTemplate,
        values: Map<String, Int>,
    ): Boolean {
        return when (template.expectedTemplate) {
            "{share}" -> {
                val total = values["total"] ?: return false
                val groups = values["groups"] ?: return false
                groups != 0 && total % groups == 0
            }
            "{quotient}" -> {
                val total = values["total"] ?: return false
                val divisor = values["divisor"] ?: return false
                divisor != 0 && total % divisor == 0
            }
            "{part}" -> {
                val total = values["total"] ?: return false
                total % 4 == 0
            }
            else -> true
        }
    }

    private fun render(template: ExerciseTemplate, values: Map<String, Int>): Pair<String, String>? {
        val rendered = template.render(values)
        var prompt = rendered.prompt
        var expected = rendered.expectedAnswer

        // `symbol` no es numérico: se deduce comparando los operandos.
        if (prompt.contains("{symbol}") || expected.contains("{symbol}")) {
            val a = values["a"] ?: return null
            val b = values["b"] ?: return null
            val symbol = when {
                a < b -> "<"
                a > b -> ">"
                else -> "="
            }
            prompt = prompt.replace("{symbol}", symbol)
            expected = expected.replace("{symbol}", symbol)
        }

        if (prompt.contains('{') || expected.contains('{')) return null
        val cleanPrompt = prompt.trim()
        val cleanExpected = expected.trim()
        if (cleanPrompt.isBlank() || cleanExpected.isBlank()) return null
        return cleanPrompt to cleanExpected
    }

    private fun operandsFor(template: ExerciseTemplate, values: Map<String, Int>): List<Int> =
        when (template.operation) {
            Operation.ADD,
            Operation.MUL,
            -> listOfNotNull(values["a"], values["b"], values["c"])
            Operation.SUB -> listOfNotNull(values["a"], values["b"])
            Operation.DIV -> listOfNotNull(values["total"], values["divisor"] ?: values["groups"])
            Operation.FRACTION -> listOfNotNull(values["num"], values["den"])
            Operation.PLACE_VALUE -> listOfNotNull(values["n"])
            Operation.COUNT -> listOfNotNull(values["count"] ?: values["larger"])
        }

    /**
     * Usa el tipo de apoyo que ya eligió el generador para el nivel; así el
     * catálogo no cambia el lenguaje visual de la pizarra.
     */
    private fun visualFor(
        template: ExerciseTemplate,
        base: VisualSpec,
        values: Map<String, Int>,
        expected: String,
    ): VisualSpec {
        val expectedInt = expected.toIntOrNull()
        val a = values["a"]
        val b = values["b"]
        val total = values["total"] ?: values["n"] ?: values["count"] ?: expectedInt
        return when (base.kind) {
            VisualKind.COUNT_OBJECTS -> {
                val raw = values["count"] ?: expectedInt ?: base.count
                val count = enforceUnit1Range(template, raw)
                VisualSpec(
                    kind = VisualKind.COUNT_OBJECTS,
                    count = count,
                    valueA = a ?: 0,
                    valueB = b ?: values["missing"] ?: 0,
                    groups = values["groups"] ?: values["divisor"] ?: 0,
                    perGroup = values["per"] ?: values["quotient"] ?: 0,
                    label = expected,
                )
            }
            VisualKind.TENS_ONES -> {
                val number = enforceUnit1Range(template, values["n"] ?: expectedInt ?: base.count)
                val tens = values["tens"] ?: (number / 10)
                val units = values["units"] ?: (number - tens * 10)
                VisualSpec(
                    kind = VisualKind.TENS_ONES,
                    valueA = tens,
                    valueB = units,
                    count = number,
                    label = "$tens decenas",
                )
            }
            VisualKind.BLOCKS -> VisualSpec(
                kind = VisualKind.BLOCKS,
                groups = values["groups"] ?: values["divisor"] ?: 0,
                perGroup = values["per"] ?: values["quotient"] ?: 0,
                valueA = a ?: 0,
                valueB = b ?: values["missing"] ?: 0,
                count = expectedInt ?: base.count,
                label = expected,
            )
            VisualKind.BALANCE -> VisualSpec(
                kind = VisualKind.BALANCE,
                valueA = a ?: 0,
                valueB = b ?: 0,
                count = expectedInt ?: base.count,
            )
            VisualKind.NUMBER_LINE -> VisualSpec(
                kind = VisualKind.NUMBER_LINE,
                valueA = a ?: 0,
                valueB = b ?: 0,
                count = expectedInt ?: base.count,
                label = expected,
            )
            VisualKind.GROUP_ROWS -> when (template.operation) {
                Operation.MUL -> {
                    val (groups, perGroup) = mulGroupsPer(values, expectedInt)
                    VisualSpec(
                        kind = VisualKind.GROUP_ROWS,
                        groups = groups,
                        perGroup = perGroup,
                        count = expectedInt ?: base.count,
                    )
                }
                Operation.DIV -> VisualSpec(
                    kind = VisualKind.GROUP_ROWS,
                    groups = values["groups"] ?: values["divisor"] ?: base.groups,
                    perGroup = values["share"] ?: values["quotient"] ?: base.perGroup,
                    count = total ?: base.count,
                )
                else -> VisualSpec(
                    kind = VisualKind.GROUP_ROWS,
                    groups = values["groups"] ?: b ?: base.groups,
                    perGroup = values["per"] ?: a ?: base.perGroup,
                    count = expectedInt ?: base.count,
                )
            }
            VisualKind.PIE -> VisualSpec(
                kind = VisualKind.PIE,
                parts = values["den"] ?: base.parts,
                selectedParts = values["num"] ?: base.selectedParts,
                label = expected,
            )
        }
    }

    /** Filas y columnas coherentes para el dibujo de multiplicaciones. */
    private fun mulGroupsPer(values: Map<String, Int>, expected: Int?): Pair<Int, Int> {
        val groups = values["groups"]
        val per = values["per"]
        if (groups != null && per != null) return groups to per

        val rows = values["rows"]
        val cols = values["cols"]
        if (rows != null && cols != null) return rows to cols

        val a = values["a"]
        val b = values["b"]
        val c = values["c"]
        if (a != null && b != null) {
            return a to (if (c != null) b * c else b)
        }
        // Tablas de un solo factor: el multiplicador sale de la respuesta.
        if (a != null && a > 0 && expected != null && expected % a == 0) {
            return (expected / a) to a
        }
        return 1 to (expected ?: 1)
    }

    /**
     * Guardrail curricular: Unidad 1 niveles 1 y 2 tienen rangos numéricos estrictos
     * definidos por título. Evita que plantillas mal configuradas generen valores fuera.
     */
    private fun enforceUnit1Range(template: ExerciseTemplate, value: Int): Int {
        if (template.unitId != 1) return value
        return when (template.levelNumber) {
            1 -> value.coerceIn(0, 2)
            2 -> value.coerceIn(3, 5)
            3 -> value.coerceIn(0, 5)
            4 -> value.coerceIn(6, 7)
            5 -> value.coerceIn(8, 9)
            6 -> value.coerceIn(0, 9)
            7 -> value.coerceIn(0, 90)
            8, 9, 10 -> value.coerceIn(0, 99)
            else -> value
        }
    }

    private companion object {
        const val MAX_SAMPLES = 32
        const val MAX_ATTEMPTS = 40
        val IDENTIFIER = Regex("[A-Za-z_][A-Za-z0-9_]*")
        val FUNCTIONS = setOf("max", "min", "abs")
    }
}
