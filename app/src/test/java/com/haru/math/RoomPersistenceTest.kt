package com.haru.math

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.haru.math.data.local.HaruDatabase
import com.haru.math.data.local.dao.ExerciseTemplateDao
import com.haru.math.data.local.entity.ExerciseTemplateEntity
import com.haru.math.data.local.entity.MathFormulaEntity
import com.haru.math.data.local.seed.CurriculumSeeder
import com.haru.math.data.mapper.toEntity
import com.haru.math.data.repository.RoomCurriculumCatalogRepository
import com.haru.math.data.repository.RoomExerciseAttemptRepository
import com.haru.math.data.repository.RoomLessonSessionRepository
import com.haru.math.data.repository.RoomStudentRepository
import com.haru.math.data.repository.RoomTopicMasteryRepository
import com.haru.math.domain.model.ExerciseAttempt
import com.haru.math.domain.model.LessonSession
import com.haru.math.domain.model.Student
import com.haru.math.domain.model.TopicMastery
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomPersistenceTest {

    private lateinit var db: HaruDatabase
    private lateinit var students: RoomStudentRepository
    private lateinit var mastery: RoomTopicMasteryRepository
    private lateinit var sessions: RoomLessonSessionRepository
    private lateinit var attempts: RoomExerciseAttemptRepository
    private lateinit var catalog: RoomCurriculumCatalogRepository
    private lateinit var seeder: CurriculumSeeder

    private val student = Student(
        id = "student-1",
        displayName = "Luna",
        age = 6,
        createdAt = 1_000L,
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HaruDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.openHelper.writableDatabase
        students = RoomStudentRepository(db.studentDao())
        mastery = RoomTopicMasteryRepository(db.topicMasteryDao())
        sessions = RoomLessonSessionRepository(db.lessonSessionDao())
        attempts = RoomExerciseAttemptRepository(
            dao = db.exerciseAttemptDao(),
            masteryDao = db.topicMasteryDao(),
        )
        catalog = RoomCurriculumCatalogRepository(
            formulaDao = db.mathFormulaDao(),
            templateDao = db.exerciseTemplateDao(),
        )
        seeder = CurriculumSeeder(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `borrar estudiante arrastra maestria sesiones e intentos`() = runBlocking {
        students.upsert(student)
        mastery.upsert(TopicMastery(student.id, "suma", correctAnswers = 1, totalAttempts = 2))
        sessions.start(session())
        attempts.insert(attempt())

        students.delete(student.id)

        assertNull(mastery.find(student.id, "suma"))
        assertNull(sessions.findById("session-1"))
        assertEquals(0, db.exerciseAttemptDao().countForSession("session-1"))
    }

    @Test
    fun `si el intento falla la sesion se revierte`() = runBlocking {
        students.upsert(student)
        val badAttempt = attempt().copy(sessionId = "missing-session")

        assertThrows(Exception::class.java) {
            runBlocking {
                db.lessonSessionDao().startWithAttempt(
                    session().toEntity(),
                    badAttempt.toEntity(),
                )
            }
        }

        assertNull(sessions.findById("session-1"))
    }

    @Test
    fun `el flujo de maestria reacciona a nuevas escrituras`() = runBlocking {
        students.upsert(student)
        mastery.upsert(TopicMastery(student.id, "conteo", correctAnswers = 1, totalAttempts = 1))

        val firstEmission = withTimeout(5_000) {
            mastery.observeForStudent(student.id).first()
        }
        assertEquals(1, firstEmission.size)

        mastery.upsert(TopicMastery(student.id, "conteo", correctAnswers = 2, totalAttempts = 3))
        val secondEmission = withTimeout(5_000) {
            mastery.observeTopic(student.id, "conteo").first()
        }
        assertEquals(2, secondEmission?.correctAnswers)
    }

    @Test
    fun `registrar intento actualiza la maestria en la misma transaccion`() = runBlocking {
        students.upsert(student)
        sessions.start(session())

        val updated = attempts.recordAndUpdateMastery(attempt(isCorrect = true))
        assertEquals(1, updated.totalAttempts)
        assertEquals(1, updated.correctAnswers)

        val failed = attempts.recordAndUpdateMastery(attempt(isCorrect = false))
        assertEquals(2, failed.totalAttempts)
        assertEquals(1, failed.consecutiveFailures)
    }

    @Test
    fun `los intentos conservan las respuestas alternativas aceptadas`() = runBlocking {
        students.upsert(student)
        sessions.start(session())

        attempts.insert(attempt().copy(acceptedAnswers = setOf("2/4", "0.5")))

        val stored = attempts.observeForSession("session-1").first().single()
        assertEquals(setOf("2/4", "0.5"), stored.acceptedAnswers)
        assertTrue(stored.evaluateStudentResponse("2/4"))
    }

    @Test
    fun `borrar una formula deja la plantilla con formula nula`() = runBlocking {
        db.mathFormulaDao().upsertAll(
            listOf(
                MathFormulaEntity(
                    id = "formula-1",
                    unitId = 1,
                    levelNumber = 1,
                    operation = "COUNT",
                    title = "Contar",
                    expression = "1 + 1",
                    description = "Contar objetos",
                    tags = listOf("conteo"),
                ),
            ),
        )
        db.exerciseTemplateDao().upsertAll(listOf(template(formulaId = "formula-1")))

        db.mathFormulaDao().deleteById("formula-1")

        val template = db.exerciseTemplateDao().findForLevel(1, 1).single()
        assertNull(template.formulaId)
    }

    @Test
    fun `la siembra del catalogo es idempotente`() = runBlocking {
        val first = seeder.seedFromAssets()
        assertTrue(first.formulas >= 20)
        assertTrue(first.templates >= 50)
        assertEquals(6, first.presets)
        val formulaCount = catalog.formulaCount()
        val templateCount = catalog.templateCount()
        assertTrue(formulaCount >= 20)
        assertTrue(templateCount >= 50)

        seeder.seedFromAssets()

        assertEquals(formulaCount, catalog.formulaCount())
        assertEquals(templateCount, catalog.templateCount())

        val formulas = catalog.formulasFor(1, 1)
        assertTrue(formulas.isNotEmpty())
        assertTrue(formulas.first().steps.isNotEmpty())

        val templates = catalog.templatesFor(5, 45)
        assertTrue(templates.isNotEmpty())
        assertNotNull(templates.first().variables.firstOrNull())
    }

    private fun session(): LessonSession = LessonSession(
        id = "session-1",
        studentId = student.id,
        unitId = 1,
        levelNumber = 1,
        startedAt = 2_000L,
        exercisesTotal = 5,
    )

    private fun attempt(isCorrect: Boolean = true): ExerciseAttempt = ExerciseAttempt(
        id = "attempt-${if (isCorrect) "ok" else "fail"}-${System.nanoTime()}",
        sessionId = "session-1",
        studentId = student.id,
        exerciseId = "exercise-1",
        topic = "conteo",
        operation = "COUNT",
        expectedAnswer = "3",
        givenAnswer = if (isCorrect) "3" else "4",
        isCorrect = isCorrect,
        createdAt = 3_000L,
    )

    private fun template(formulaId: String?): ExerciseTemplateEntity = ExerciseTemplateEntity(
        id = "template-1",
        unitId = 1,
        levelNumber = 1,
        operation = "COUNT",
        promptTemplate = "¿Cuántos hay?",
        expectedTemplate = "{count}",
        visualKind = "COUNT_OBJECTS",
        difficulty = 1,
        variablesJson = """[{"name":"count","min":1,"max":5}]""",
        tags = listOf("conteo"),
        formulaId = formulaId,
    )
}
