package com.haru.math.domain.math

import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.FormulaStep
import java.util.UUID
import kotlin.random.Random

/**
 * Motor de progresión de 5 condiciones (C1–C5) por nivel.
 *
 * Cada condición es un valor concreto y distinto derivado de las plantillas del
 * catálogo sembrado (por ejemplo, contar `0`, `1`, `2`, `3`, `4`). El niño debe
 * dominar las cinco para cerrar el nivel:
 *
 * - Acierto → la condición queda marcada `completed = true` y se excluye de la
 *   bolsa para no repetirse dentro del nivel.
 * - Fallo → la condición sigue pendiente y el motor salta a otra distinta,
 *   sin atascos ni repeticiones inmediatas (*Shuffle Bag* sin adyacentes).
 * - `exerciseUUID` cambia en cada presentación para que [LaunchedEffect] siempre
 *   dispare, aunque un valor pendiente vuelva a salir más adelante.
 * - Nivel completado únicamente cuando `C1 && C2 && C3 && C4 && C5 == true`.
 *
 * Lógica pura: sin Android, sin hilos y determinista para las pruebas.
 */
class FiveConditionEngine(
    templates: List<ExerciseTemplate>,
    private val levelId: LevelId,
    private val factory: CatalogExerciseFactory = CatalogExerciseFactory(),
) {

    /** Condiciones activas del nivel (C1..C5). */
    val conditions: List<Condition> = buildConditions(templates)

    /** Índice de la condición actual dentro de [conditions]. */
    private var currentIndex = -1

    /** UUID único para esta instancia del ejercicio (clave de recomposición). */
    private var exerciseUuid = UUID.randomUUID().toString()

    /** Último índice extraído del Shuffle Bag (para evitar adyacentes). */
    private var lastDrawnIndex = -1

    /** Bolsa de barajeo con índices de condiciones no completadas. */
    private val shuffleBag = ShuffleBag()

    init {
        refillBag()
        drawNext()
    }

    /** Condición que se está presentando ahora, o null si el nivel terminó. */
    fun current(): Condition? =
        if (currentIndex in conditions.indices) conditions[currentIndex] else null

    /** UUID actual para claves de Compose (LaunchedEffect). */
    fun exerciseUuid(): String = exerciseUuid

    /** Número de condiciones acertadas hasta ahora (0..5). */
    fun solvedCount(): Int = conditions.count { it.completed }

    /** Total de condiciones del nivel (normalmente 5). */
    fun totalCount(): Int = conditions.size

    /**
     * Regla de acierto: marca la condición actual como completada, la excluye de
     * la bolsa y avanza a otra condición pendiente. Devuelve la nueva condición
     * actual, o `null` si el nivel quedó cerrado (5/5).
     */
    fun onCorrect(): Condition? {
        val current = current() ?: return null
        current.completed = true
        refillBag()
        return advanceToNext()
    }

    /**
     * Regla de fallo: la condición actual sigue pendiente y el motor salta de
     * inmediato a otra condición pendiente distinta (sin repetir la fallada).
     */
    fun onIncorrect(): Condition? {
        refillBag()
        return advanceToNext()
    }

    /** True únicamente cuando C1..C5 están todas completadas (5/5). */
    fun isLevelComplete(): Boolean = conditions.isNotEmpty() && conditions.all { it.completed }

    /** Rellena la bolsa con los índices de condiciones pendientes. */
    private fun refillBag() {
        shuffleBag.refill(conditions.indices.filter { !conditions[it].completed })
    }

    /** Genera nuevo UUID para forzar recomposición en cada presentación. */
    private fun nextExerciseUuid(): String {
        exerciseUuid = UUID.randomUUID().toString()
        return exerciseUuid
    }

    /** Avanza al siguiente índice desde el Shuffle Bag (sin adyacentes). */
    private fun advanceToNext(): Condition? {
        val nextIdx = shuffleBag.drawExcluding(lastDrawnIndex)
        if (nextIdx < 0) {
            currentIndex = -1
            return null
        }
        currentIndex = nextIdx
        lastDrawnIndex = nextIdx
        nextExerciseUuid()
        return conditions[currentIndex]
    }

    /** Extrae el primer índice válido al iniciar el nivel. */
    private fun drawNext() {
        currentIndex = shuffleBag.drawExcluding(-1)
        lastDrawnIndex = currentIndex
    }

    /**
     * Expande las plantillas del nivel en exactamente 5 condiciones con valores
     * concretos y distintos (`exact_result` únicos). Usa [CatalogExerciseFactory]
     * para resolver variables dependientes (`sum = a + b`) de forma determinista.
     */
    private fun buildConditions(templates: List<ExerciseTemplate>): List<Condition> {
        val supported = templates.filter { factory.supports(it) }
        // Cada plantilla aporta un pozo de respuestas distintas; se intercalan por
        // rondas para que ninguna plantilla monopolice las cinco condiciones.
        val pools = supported.map { template ->
            template to factory.resolveDistinct(template, MAX_CONDITIONS)
        }
        val conditions = mutableListOf<Condition>()
        val seenResults = mutableSetOf<String>()
        var round = 0
        val maxRound = pools.maxOfOrNull { it.second.size } ?: 0

        while (conditions.size < MAX_CONDITIONS && round < maxRound) {
            for ((template, resolvedList) in pools) {
                if (conditions.size >= MAX_CONDITIONS) break
                val resolved = resolvedList.getOrNull(round) ?: continue
                val expected = resolved.expectedAnswer
                if (!seenResults.add(expected)) continue

                val expectedCount = resolved.values["count"]
                    ?: expected.toIntOrNull()
                    ?: 1
                conditions += Condition(
                    id = "C${conditions.size + 1}",
                    expectedResult = expected,
                    expectedCount = expectedCount.coerceIn(0, 20),
                    visualSpec = visualSpecFor(template, resolved),
                    formulaStep = template.formulaId?.let {
                        FormulaStep(
                            order = conditions.size + 1,
                            instruction = resolved.prompt,
                            expression = expected,
                        )
                    },
                    completed = false,
                )
            }
            round++
        }
        return conditions
    }

    /** Apoyo visual coherente con los valores resueltos de la plantilla. */
    private fun visualSpecFor(
        template: ExerciseTemplate,
        resolved: CatalogExerciseFactory.Resolved,
    ): VisualSpec {
        val kind = template.visualKind ?: VisualKind.COUNT_OBJECTS
        val values = resolved.values
        val expected = resolved.expectedAnswer
        val expectedInt = expected.toIntOrNull()
        return when (kind) {
            VisualKind.COUNT_OBJECTS -> VisualSpec(
                kind = VisualKind.COUNT_OBJECTS,
                count = values["count"] ?: expectedInt ?: 0,
                label = expected,
            )
            VisualKind.TENS_ONES -> {
                val n = values["n"] ?: expectedInt ?: 0
                VisualSpec(
                    kind = VisualKind.TENS_ONES,
                    valueA = n / 10,
                    valueB = n % 10,
                    count = n,
                    label = expected,
                )
            }
            VisualKind.BLOCKS -> VisualSpec(
                kind = VisualKind.BLOCKS,
                groups = values["groups"] ?: values["divisor"] ?: 0,
                perGroup = values["per"] ?: values["quotient"] ?: 0,
                valueA = values["a"] ?: 0,
                valueB = values["b"] ?: values["missing"] ?: 0,
                count = expectedInt ?: 0,
                label = expected,
            )
            VisualKind.BALANCE -> VisualSpec(
                kind = VisualKind.BALANCE,
                valueA = values["a"] ?: 0,
                valueB = values["b"] ?: 0,
                count = expectedInt ?: 0,
            )
            VisualKind.NUMBER_LINE -> VisualSpec(
                kind = VisualKind.NUMBER_LINE,
                valueA = values["a"] ?: 0,
                valueB = values["b"] ?: 0,
                count = expectedInt ?: 0,
                label = expected,
            )
            VisualKind.GROUP_ROWS -> VisualSpec(
                kind = VisualKind.GROUP_ROWS,
                groups = values["groups"] ?: values["rows"] ?: values["a"] ?: 1,
                perGroup = values["per"] ?: values["cols"] ?: values["b"] ?: 1,
                count = expectedInt ?: 0,
            )
            VisualKind.PIE -> VisualSpec(
                kind = VisualKind.PIE,
                parts = values["den"] ?: 2,
                selectedParts = values["num"] ?: 1,
                label = expected,
            )
        }
    }

    companion object {
        const val MAX_CONDITIONS = 5
    }
}

/**
 * Bolsa de barajeo (Shuffle Bag) sin repeticiones adyacentes.
 * Mantiene una lista mutable de índices; al vaciarse se rellena con los pendientes.
 */
internal class ShuffleBag(
    private val random: Random = Random.Default,
) {
    private val bag = mutableListOf<Int>()

    fun refill(indices: List<Int>) {
        bag.clear()
        bag.addAll(indices)
        bag.shuffle(random)
    }

    fun isEmpty(): Boolean = bag.isEmpty()

    fun size(): Int = bag.size

    /** Extrae un índice que no sea [exclude]. Si solo queda [exclude], lo permite tras 3 intentos. */
    fun drawExcluding(exclude: Int): Int {
        if (bag.isEmpty()) return -1
        var attempts = 0
        while (attempts < 3) {
            val idx = random.nextInt(bag.size)
            val drawn = bag.removeAt(idx)
            if (drawn != exclude || bag.isEmpty()) return drawn
            // Volver a meterlo e intentar otro
            bag.add(drawn)
            attempts++
        }
        // Último recurso: permitir el excluido
        return bag.removeAt(random.nextInt(bag.size))
    }
}

/**
 * Una condición individual del nivel (C1–C5): un valor concreto a dominar.
 */
data class Condition(
    val id: String,
    val expectedResult: String,
    val expectedCount: Int,
    val visualSpec: VisualSpec,
    val formulaStep: FormulaStep?,
    var completed: Boolean = false,
)
