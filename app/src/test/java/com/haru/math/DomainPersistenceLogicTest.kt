package com.haru.math

import com.haru.math.domain.model.ExerciseAttempt
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.FramingMode
import com.haru.math.domain.model.LessonSession
import com.haru.math.domain.model.Student
import com.haru.math.domain.model.TemplateVariable
import com.haru.math.domain.model.TopicMastery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainPersistenceLogicTest {

    @Test
    fun `la maestria combina precision y experiencia`() {
        val mastery = TopicMastery(
            studentId = "s1",
            topic = "suma-hasta-5",
            correctAnswers = 8,
            totalAttempts = 10,
        )
        assertEquals(0.74, mastery.calculateMastery(), 0.0001)
        assertEquals(0.8, mastery.accuracy, 0.0001)
    }

    @Test
    fun `dos fallos seguidos piden empatia`() {
        val mastery = TopicMastery(
            studentId = "s1",
            topic = "resta",
            correctAnswers = 3,
            totalAttempts = 5,
            consecutiveFailures = 2,
        )
        assertTrue(mastery.requiresEmpathy())
        assertFalse(mastery.requiresEmpathy().not())
    }

    @Test
    fun `el modo de encuadre responde a la edad y al dominio`() {
        assertEquals(FramingMode.ENCOURAGING, FramingMode.resolve(5, 0.2, 0))
        assertEquals(FramingMode.ENCOURAGING, FramingMode.resolve(5, 0.8, 2))
        assertEquals(FramingMode.PLAYFUL, FramingMode.resolve(5, 0.6, 0))
        assertEquals(FramingMode.DIRECT, FramingMode.resolve(9, 0.9, 0))
    }

    @Test
    fun `el estudiante resuelve su encuadre a partir de la maestria`() {
        val student = Student(
            id = "s1",
            displayName = "Luna",
            age = 5,
            createdAt = 1L,
        )
        val mastery = TopicMastery(
            studentId = "s1",
            topic = "conteo",
            correctAnswers = 1,
            totalAttempts = 5,
            consecutiveFailures = 1,
        )
        assertEquals(FramingMode.ENCOURAGING, student.resolveFramingMode(mastery))
        assertTrue(student.requiresEmpathy(mastery))
    }

    @Test
    fun `evaluar respuesta acepta formato y fracciones equivalentes`() {
        val attempt = ExerciseAttempt(
            id = "a1",
            sessionId = "s1",
            studentId = "st1",
            exerciseId = "ex1",
            topic = "fracciones",
            operation = "FRACTION",
            expectedAnswer = "1/2",
            givenAnswer = "2/4",
            isCorrect = true,
            createdAt = 1L,
        )
        assertTrue(attempt.evaluateStudentResponse("2/4"))
        assertTrue(attempt.evaluateStudentResponse(" 1 / 2 "))
        assertFalse(attempt.evaluateStudentResponse("3/4"))
        assertFalse(attempt.evaluateStudentResponse(""))
    }

    @Test
    fun `una sesion no puede superar su total de ejercicios`() {
        val session = LessonSession(
            id = "s1",
            studentId = "st1",
            unitId = 1,
            levelNumber = 1,
            startedAt = 10L,
            exercisesSolved = 4,
            exercisesTotal = 5,
        )
        val completed = session.recordSolved(3).complete(20L)
        assertEquals(5, completed.exercisesSolved)
        assertEquals(1.0, completed.completionRatio(), 0.0001)
        assertTrue(completed.isComplete)
    }

    @Test
    fun `las plantillas interpolan sus variables`() {
        val template = ExerciseTemplate(
            id = "t1",
            unitId = 2,
            levelNumber = 11,
            operation = com.haru.math.domain.curriculum.Operation.ADD,
            promptTemplate = "¿Cuánto es {a} + {b}?",
            expectedTemplate = "{sum}",
            variables = listOf(
                TemplateVariable("a", 1, 5),
                TemplateVariable("b", 1, 5),
                TemplateVariable("sum", 2, 10),
            ),
        )
        val rendered = template.render(mapOf("a" to 2, "b" to 3, "sum" to 5))
        assertEquals("¿Cuánto es 2 + 3?", rendered.prompt)
        assertEquals("5", rendered.expectedAnswer)
    }
}
