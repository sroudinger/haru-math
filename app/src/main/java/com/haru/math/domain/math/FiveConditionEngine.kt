package com.haru.math.domain.math

import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.FormulaStep
import java.util.UUID
import kotlin.random.Random

/**
 * Motor de progresión dinámico de N condiciones por nivel.
 * Lecciones/labs: 1..5. Cofres (exercisesRequired=8): hasta 8.
 */
class FiveConditionEngine private constructor(
    val conditions: List<Condition>,
    private val levelId: LevelId,
) {
    constructor(
        templates: List<ExerciseTemplate>,
        levelId: LevelId,
        factory: CatalogExerciseFactory = CatalogExerciseFactory(),
        maxConditions: Int = 5,
    ) : this(buildConditions(templates, factory, maxConditions), levelId)

    /** Número total de condiciones del nivel (1..5). */
    fun totalCount(): Int = conditions.size

    private var currentIndex = -1
    private var exerciseUuid = UUID.randomUUID().toString()
    private var lastDrawnIndex = -1
    private val shuffleBag = ShuffleBag()

    init {
        refillBag()
        drawNext()
    }

    fun current(): Condition? = if (currentIndex in conditions.indices) conditions[currentIndex] else null
    fun exerciseUuid(): String = exerciseUuid
    fun solvedCount(): Int = conditions.count { it.completed }
    fun isLevelComplete(): Boolean = conditions.isNotEmpty() && conditions.all { it.completed }

    internal fun refillBag() {
        shuffleBag.refill(conditions.indices.filter { !conditions[it].completed })
    }

    private fun nextExerciseUuid(): String {
        exerciseUuid = UUID.randomUUID().toString()
        return exerciseUuid
    }

    internal fun advanceToNext(): Condition? {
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

    private fun drawNext() {
        currentIndex = shuffleBag.drawExcluding(-1)
        lastDrawnIndex = currentIndex
        if (currentIndex >= 0) nextExerciseUuid()
    }

    fun onCorrect(): Condition? {
        val current = current() ?: return null
        current.completed = true
        refillBag()
        return advanceToNext()
    }

    fun onIncorrect(): Condition? {
        refillBag()
        return advanceToNext()
    }

    companion object {
        fun fromConditions(conditions: List<Condition>, levelId: LevelId): FiveConditionEngine {
            val safe = conditions.ifEmpty {
                listOf(Condition("C1", "0", 0, VisualSpec(VisualKind.COUNT_OBJECTS, count = 0), null, false))
            }
            return FiveConditionEngine(safe, levelId)
        }

        fun buildConditions(
            templates: List<ExerciseTemplate>,
            factory: CatalogExerciseFactory,
            maxConditions: Int = 5,
        ): List<Condition> {
            val cap = maxConditions.coerceIn(1, 8)
            val supported = templates.filter { factory.supports(it) }.take(cap)
            if (supported.isEmpty()) return emptyList()

            val pools = supported.map { template -> template to factory.resolveDistinct(template, cap) }
            val target = pools.sumOf { it.second.size }.coerceIn(1, cap)
            val conditions = mutableListOf<Condition>()
            val seenResults = mutableSetOf<String>()
            var round = 0
            val maxRound = pools.maxOfOrNull { it.second.size } ?: 0

            while (conditions.size < target && round < maxRound) {
                for ((template, resolvedList) in pools) {
                    if (conditions.size >= target) break
                    val resolved = resolvedList.getOrNull(round) ?: continue
                    val expected = resolved.expectedAnswer
                    if (!seenResults.add(expected)) continue
                    val visual = visualSpecFor(template, resolved)
                    val expectedCount = resolved.values["count"]
                        ?: resolved.values["n"]
                        ?: expected.toIntOrNull()
                        ?: visual.count
                    conditions += Condition(
                        id = "C${conditions.size + 1}",
                        expectedResult = expected,
                        expectedCount = expectedCount.coerceIn(0, 99),
                        visualSpec = visual,
                        formulaStep = FormulaStep(
                            order = conditions.size + 1,
                            instruction = resolved.prompt,
                            expression = expected,
                        ),
                        completed = false,
                    )
                }
                round++
            }

            if (conditions.isEmpty()) {
                val t = supported.first()
                val resolved = factory.resolveDistinct(t, 1).firstOrNull()
                val expected = resolved?.expectedAnswer ?: t.expectedTemplate.removeSurrounding("{", "}")
                val visual = if (resolved != null) visualSpecFor(t, resolved)
                else VisualSpec(kind = t.visualKind ?: VisualKind.COUNT_OBJECTS, count = expected.toIntOrNull() ?: 0, label = expected)
                return listOf(
                    Condition("C1", expected, expected.toIntOrNull() ?: visual.count, visual, FormulaStep(1, resolved?.prompt ?: t.promptTemplate, expected), false)
                )
            }
            return conditions.take(target)
        }

        private fun visualSpecFor(template: ExerciseTemplate, resolved: CatalogExerciseFactory.Resolved): VisualSpec {
            val kind = template.visualKind ?: VisualKind.COUNT_OBJECTS
            val values = resolved.values
            val expected = resolved.expectedAnswer
            val expectedInt = expected.toIntOrNull()
            return when (kind) {
                VisualKind.COUNT_OBJECTS -> VisualSpec(
                    kind = VisualKind.COUNT_OBJECTS,
                    count = values["count"] ?: expectedInt ?: values["larger"] ?: 0,
                    valueA = values["a"] ?: 0,
                    valueB = values["b"] ?: 0,
                    label = expected,
                )
                VisualKind.TENS_ONES -> {
                    val n = values["n"] ?: expectedInt ?: 0
                    VisualSpec(kind = VisualKind.TENS_ONES, valueA = n / 10, valueB = n % 10, count = n, label = expected)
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
                VisualKind.BALANCE -> VisualSpec(kind = VisualKind.BALANCE, valueA = values["a"] ?: 0, valueB = values["b"] ?: 0, count = expectedInt ?: 0)
                VisualKind.NUMBER_LINE -> VisualSpec(kind = VisualKind.NUMBER_LINE, valueA = values["a"] ?: 0, valueB = values["b"] ?: 0, count = expectedInt ?: 0, label = expected)
                VisualKind.GROUP_ROWS -> VisualSpec(
                    kind = VisualKind.GROUP_ROWS,
                    groups = values["groups"] ?: values["rows"] ?: values["a"] ?: 1,
                    perGroup = values["per"] ?: values["cols"] ?: values["b"] ?: 1,
                    count = expectedInt ?: 0,
                )
                VisualKind.PIE -> VisualSpec(kind = VisualKind.PIE, parts = values["den"] ?: 2, selectedParts = values["num"] ?: 1, label = expected)
            }
        }
    }
}

data class Condition(
    val id: String,
    val expectedResult: String,
    val expectedCount: Int,
    val visualSpec: VisualSpec,
    val formulaStep: FormulaStep?,
    var completed: Boolean = false,
)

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

    fun drawExcluding(exclude: Int): Int {
        if (bag.isEmpty()) return -1
        if (bag.size == 1) return bag.removeAt(0)
        // Busca un índice distinto al excluido; la bolsa ya está barajada.
        val idx = bag.indexOfFirst { it != exclude }
        return if (idx >= 0) bag.removeAt(idx) else bag.removeAt(0)
    }
}
