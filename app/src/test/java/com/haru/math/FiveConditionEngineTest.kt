package com.haru.math

import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.curriculum.Operation
import com.haru.math.domain.math.FiveConditionEngine
import com.haru.math.domain.math.VisualKind
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.TemplateVariable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del motor de progresión por 5 condiciones (C1–C5):
 * - Expansión de plantillas en 5 valores concretos y distintos.
 * - *Shuffle Bag* sin adyacentes repetidos (nada de 5 → 5).
 * - Acierto excluye la condición para siempre dentro del nivel.
 * - Fallo mantiene la condición pendiente y salta a otra sin bloquearse.
 * - Cierre únicamente al completar las 5 condiciones.
 * - `exerciseUUID` único en cada presentación.
 */
class FiveConditionEngineTest {

    /** Plantilla de conteo 1..5: cinco valores posibles (1,2,3,4,5). */
    private fun countingTemplate(): ExerciseTemplate = ExerciseTemplate(
        id = "u1-t02",
        unitId = 1,
        levelNumber = 1,
        operation = Operation.COUNT,
        promptTemplate = "Toca y cuenta: ¿cuántos objetos ves?",
        expectedTemplate = "{count}",
        visualKind = VisualKind.COUNT_OBJECTS,
        difficulty = 1,
        variables = listOf(TemplateVariable("count", 1, 5)),
        tags = listOf("conteo"),
        formulaId = "u1-count-5",
    )

    /** Plantilla de suma con variable derivada (sum = a + b). */
    private fun additionTemplate(): ExerciseTemplate = ExerciseTemplate(
        id = "u2-t01",
        unitId = 2,
        levelNumber = 11,
        operation = Operation.ADD,
        promptTemplate = "¿Cuánto es {a} + {b}?",
        expectedTemplate = "{sum}",
        visualKind = VisualKind.COUNT_OBJECTS,
        difficulty = 1,
        variables = listOf(
            TemplateVariable("a", 0, 5),
            TemplateVariable("b", 0, 5),
            TemplateVariable("sum", 0, 10, expression = "a + b"),
        ),
        tags = listOf("suma"),
        formulaId = "u2-add-5",
    )

    @Test
    fun `expande las plantillas en cinco condiciones con resultados unicos`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))

        assertEquals(5, engine.conditions.size)
        assertEquals(5, engine.totalCount())
        val results = engine.conditions.map { it.expectedResult }
        assertEquals(5, results.toSet().size)
        assertEquals(listOf("C1", "C2", "C3", "C4", "C5"), engine.conditions.map { it.id })
        assertTrue(engine.conditions.all { !it.completed })
    }

    @Test
    fun `condiciones derivadas de suma con variable dependiente`() {
        val engine = FiveConditionEngine(listOf(additionTemplate()), LevelId(2, 1))

        assertEquals(5, engine.conditions.size)
        // Cada resultado debe ser coherente con la expresión declarada.
        engine.conditions.forEach { condition ->
            assertTrue(condition.expectedResult.toInt() in 0..10)
        }
        assertTrue(engine.conditions.map { it.expectedResult }.toSet().size == 5)
    }

    @Test
    fun `la bolsa nunca repite la condicion fallada inmediatamente`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))
        val seen = mutableListOf<String>()

        repeat(40) {
            val current = engine.current() ?: return@repeat
            seen += current.expectedResult
            engine.onIncorrect()
        }

        // Ningún par consecutivo de presentaciones repite el mismo resultado.
        for (i in 1 until seen.size) {
            assertNotEquals(
                "La condición $i repite a la inmediatamente anterior",
                seen[i - 1],
                seen[i],
            )
        }
    }

    @Test
    fun `el fallo no marca la condicion como completada`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))
        val current = engine.current()!!
        val solvedBefore = engine.solvedCount()

        engine.onIncorrect()

        assertFalse(current.completed)
        assertEquals(solvedBefore, engine.solvedCount())
        assertFalse(engine.isLevelComplete())
    }

    @Test
    fun `el acierto excluye la condicion completada del resto del nivel`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))
        val completed = mutableSetOf<String>()

        while (!engine.isLevelComplete()) {
            val current = engine.current() ?: break
            assertTrue(
                "La condición ${current.expectedResult} ya estaba completada",
                current.expectedResult !in completed,
            )
            completed += current.expectedResult
            engine.onCorrect()
        }

        assertEquals(5, completed.size)
        assertEquals(5, engine.solvedCount())
    }

    @Test
    fun `el nivel solo se completa al acertar las cinco condiciones`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))

        repeat(4) { index ->
            assertNotNull(engine.current())
            engine.onCorrect()
            if (index < 3) {
                assertFalse("Con ${index + 1}/5 aún no debe cerrar el nivel", engine.isLevelComplete())
            }
        }
        // Con 4/5 el nivel sigue abierto.
        assertFalse(engine.isLevelComplete())
        assertNotNull(engine.current())

        // El quinto acierto cierra el nivel.
        engine.onCorrect()
        assertTrue(engine.isLevelComplete())
        assertNull("Tras 5/5 no debe quedar condición activa", engine.current())
    }

    @Test
    fun `el exerciseUUID cambia en cada presentacion`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))
        val firstUuid = engine.exerciseUuid()

        engine.onIncorrect()
        val secondUuid = engine.exerciseUuid()
        assertNotEquals(firstUuid, secondUuid)

        engine.onCorrect()
        val thirdUuid = engine.exerciseUuid()
        assertNotEquals(secondUuid, thirdUuid)
    }

    @Test
    fun `un solo valor pendiente nunca bloquea el flujo`() {
        val engine = FiveConditionEngine(listOf(countingTemplate()), LevelId(1, 1))
        // Se aciertan 4 condiciones: queda exactamente 1 pendiente.
        repeat(4) { engine.onCorrect() }
        val pending = engine.current()
        assertNotNull(pending)
        assertFalse(pending!!.completed)

        // Fallar la última condición pendiente no debe devolver null ni atascarse.
        val next = engine.onIncorrect()
        assertNotNull("Con una sola pendiente el motor debe seguir presentándola", next)
        assertEquals(pending.expectedResult, next!!.expectedResult)
        assertFalse(next.completed)
    }

    @Test
    fun `plantilla sin apoyo visual no genera condiciones`() {
        val withoutVisual = countingTemplate().copy(visualKind = null)
        val engine = FiveConditionEngine(listOf(withoutVisual), LevelId(1, 1))

        assertTrue(engine.conditions.isEmpty())
        assertNull(engine.current())
        assertFalse(engine.isLevelComplete())
    }
}
