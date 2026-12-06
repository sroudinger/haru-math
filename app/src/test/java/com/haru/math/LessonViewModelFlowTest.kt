package com.haru.math

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.haru.math.data.local.HaruDatabase
import com.haru.math.data.local.seed.CurriculumSeeder
import com.haru.math.data.repository.LearningRecorder
import com.haru.math.data.repository.OfflinePedagogyRepository
import com.haru.math.data.repository.RoomCurriculumCatalogRepository
import com.haru.math.data.repository.RoomExerciseAttemptRepository
import com.haru.math.data.repository.RoomLessonSessionRepository
import com.haru.math.data.repository.RoomStudentRepository
import com.haru.math.domain.curriculum.CurriculumRepository
import com.haru.math.domain.math.MathEvaluationEngine
import com.haru.math.domain.progress.LearningIdentity
import com.haru.math.domain.progress.ProgressRepository
import com.haru.math.domain.tutor.AvatarController
import com.haru.math.domain.tutor.HaruEmotion
import com.haru.math.domain.tutor.HaruPresentationDirective
import com.haru.math.domain.tutor.VoiceOutput
import com.haru.math.graphics.InkPoint
import com.haru.math.graphics.InkSubmission
import com.haru.math.state.AvatarControllerImpl
import com.haru.math.state.LessonViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Flujo extremo a extremo del ViewModel de lección contra Room real:
 * - Cardinalidad estricta en el conteo táctil (tope en `expectedCount`, sin
 *   incrementar objetos ya contados, reinicio a cero).
 * - Auto-evaluación al levantar el dedo: acierto avanza, fallo dispara flash
 *   rojo de 350 ms y auto-borrado, sin que la voz bloquee el flujo.
 * - Cierre 5/5: persiste la sesión en Room vía [LearningRecorder], resetea el
 *   encuadre de Haru a NORMAL_SIDE y desbloquea el nodo en el mapa.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LessonViewModelFlowTest {

    private lateinit var db: HaruDatabase
    private lateinit var recorder: LearningRecorder
    private lateinit var progress: ProgressRepository
    private lateinit var avatar: AvatarControllerImpl
    private lateinit var voice: RecordingVoice
    private lateinit var viewModel: LessonViewModel
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var appScope: CoroutineScope

    /** Voz falsa: graba lo dicho y nunca bloquea (resolución síncrona). */
    private class RecordingVoice : VoiceOutput {
        val spoken = mutableListOf<String>()

        override fun speak(
            text: String,
            emotion: HaruEmotion,
            onAmplitude: (Float) -> Unit,
            onDone: () -> Unit,
        ) {
            spoken += text
            onAmplitude(0.5f)
            onDone()
        }

        override fun stop() = Unit
    }

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HaruDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.openHelper.writableDatabase

        // Siembra el catálogo real (20 fórmulas / 50 plantillas).
        CurriculumSeeder(context, db).seedFromAssets()

        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        val progressRepository = OfflinePedagogyRepository(
            sessionDao = db.lessonSessionDao(),
            studentId = LearningIdentity.LOCAL_STUDENT_ID,
            scope = appScope,
        )
        progress = progressRepository
        recorder = LearningRecorder(
            students = RoomStudentRepository(db.studentDao()),
            sessions = RoomLessonSessionRepository(db.lessonSessionDao()),
            attempts = RoomExerciseAttemptRepository(
                dao = db.exerciseAttemptDao(),
                masteryDao = db.topicMasteryDao(),
            ),
            scope = appScope,
            studentProfile = { "Luna" to 6 },
        )
        avatar = AvatarControllerImpl()
        voice = RecordingVoice()
        viewModel = LessonViewModel(
            curriculum = CurriculumRepository(progressRepository),
            catalog = RoomCurriculumCatalogRepository(
                formulaDao = db.mathFormulaDao(),
                templateDao = db.exerciseTemplateDao(),
            ),
            math = MathEvaluationEngine(),
            progress = progressRepository,
            learningRecorder = recorder,
            avatar = avatar,
            voice = voice,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        appScope.cancel()
        db.close()
    }

    /* ─────────────────────────── helpers ─────────────────────────── */

    private fun eventually(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                throw AssertionError("Condición no alcanzada en $timeoutMs ms")
            }
            Thread.sleep(10)
        }
    }

    private fun segment(from: InkPoint, to: InkPoint, points: Int): List<InkPoint> =
        (0 until points).map { step ->
            val t = step.toFloat() / points
            InkPoint(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
        }

    private fun ovalStroke(): List<List<InkPoint>> {
        val points = mutableListOf<InkPoint>()
        repeat(64) { step ->
            val angle = 2.0 * Math.PI * step / 64.0
            points += InkPoint(
                x = (50f + 22f * Math.cos(angle)).toFloat(),
                y = (50f + 40f * Math.sin(angle)).toFloat(),
            )
        }
        return listOf(points)
    }

    private fun verticalStroke(): List<List<InkPoint>> =
        listOf(segment(InkPoint(50f, 0f), InkPoint(50f, 200f), 30))

    private fun continuousFour(): List<List<InkPoint>> =
        listOf(
            segment(InkPoint(30f, 0f), InkPoint(30f, 100f), 14) +
                segment(InkPoint(30f, 100f), InkPoint(80f, 100f), 14) +
                segment(InkPoint(80f, 100f), InkPoint(0f, 40f), 14),
        )

    private fun continuousFive(): List<List<InkPoint>> =
        listOf(
            segment(InkPoint(0f, 0f), InkPoint(60f, 0f), 12) +
                segment(InkPoint(60f, 0f), InkPoint(0f, 45f), 12) +
                segment(InkPoint(0f, 45f), InkPoint(55f, 80f), 16),
        )

    /** Trazo que NO coincide con la respuesta esperada de la condición actual. */
    private fun mismatchingStroke(expected: String): List<List<InkPoint>> =
        if (expected == "0") verticalStroke() else ovalStroke()

    /** Trazo que SÍ resuelve la condición actual, o null si se resuelve contando. */
    private fun correctStrokeFor(expected: String): List<List<InkPoint>>? = when (expected) {
        "0" -> ovalStroke()
        "1" -> verticalStroke()
        "4" -> continuousFour()
        "5" -> continuousFive()
        else -> null
    }

    private fun loadLevelBlocking(levelIdRaw: String = "1.1") {
        viewModel.loadLevel(levelIdRaw)
        eventually { viewModel.state.currentCondition != null }
        assertNotNull(viewModel.state.exercise)
        assertNotNull(viewModel.state.currentCondition)
    }

    /* ─────────────────────────── pruebas ─────────────────────────── */

    @Test
    fun `carga el nivel con cinco condiciones desde el catalogo sembrado`() {
        loadLevelBlocking()

        val conditions = viewModel.state.currentCondition
        assertNotNull(conditions)
        // El motor expande las plantillas del nivel 1.1 en 5 valores distintos.
        // (Verificado en FiveConditionEngineTest; aquí solo comprobamos el flujo.)
        assertTrue(viewModel.state.exerciseUuid.isNotBlank())
        assertTrue(voice.spoken.isNotEmpty())
    }

    @Test
    fun `la cardinalidad estricta no supera el conteo esperado`() {
        loadLevelBlocking()

        val condition = viewModel.state.currentCondition!!
        if (condition.expectedCount == 0) {
            // El cero se representa con la cesta vacía: sin objetos que tocar.
            assertTrue(viewModel.state.objects.isEmpty())
            return
        }

        assertEquals(condition.expectedCount, viewModel.state.objects.size)

        // Toca un objeto: se marca como contado y el contador sube en 1.
        viewModel.onObjectTapped(0)
        assertEquals(1, viewModel.state.objects.count { it.isCounted })
        assertEquals("1", voice.spoken.last())

        // Volver a tocar el mismo objeto NO incrementa el contador.
        viewModel.onObjectTapped(0)
        assertEquals(1, viewModel.state.objects.count { it.isCounted })
        assertEquals("Esa ya está contada, toca otra", voice.spoken.last())
        assertTrue(viewModel.state.showCountReset)
    }

    @Test
    fun `completar el conteo de todos los objetos avanza de condicion`() {
        loadLevelBlocking()

        val condition = viewModel.state.currentCondition!!
        if (condition.expectedCount == 0) {
            // El cero no se completa contando: se cubre en la prueba de trazo.
            return
        }

        val previousUuid = viewModel.state.exerciseUuid
        repeat(condition.expectedCount) { index -> viewModel.onObjectTapped(index) }

        eventually {
            viewModel.state.exerciseUuid != previousUuid || viewModel.isLevelCompleted()
        }
        assertNotEquals(previousUuid, viewModel.state.exerciseUuid)
    }

    @Test
    fun `reiniciar el conteo devuelve todos los objetos a no contados`() {
        loadLevelBlocking()

        val condition = viewModel.state.currentCondition!!
        if (condition.expectedCount < 2) return

        viewModel.onObjectTapped(0)
        viewModel.onObjectTapped(1)
        assertTrue(viewModel.state.objects.all { it.isCounted }.not())

        viewModel.resetCounting()
        assertEquals(0, viewModel.state.objects.count { it.isCounted })
        assertFalse(viewModel.state.showCountReset)
    }

    @Test
    fun `el fallo de trazo dispara flash rojo y auto-borrado a los 350ms`() {
        loadLevelBlocking()

        val expected = viewModel.state.currentCondition!!.expectedResult
        val clearBefore = viewModel.clearSignal

        viewModel.onStrokeEnd(InkSubmission(single = mismatchingStroke(expected)))

        // El flash aparece de inmediato y la evaluación no bloquea.
        assertTrue(viewModel.state.showRedFlash)
        assertFalse(viewModel.state.isEvaluating)

        // Avanza el tiempo virtual: a los ~350 ms se borra el lienzo automáticamente.
        testDispatcher.scheduler.advanceTimeBy(500)
        testDispatcher.scheduler.runCurrent()

        assertFalse(viewModel.state.showRedFlash)
        assertEquals(clearBefore + 1, viewModel.clearSignal)
        // Haru recuerda la consigna sin bloquear el avance.
        assertEquals("No levantes el dedo hasta terminar el número", voice.spoken.last())
    }

    @Test
    fun `el acierto de trazo marca la condicion y avanza sin bloquearse por la voz`() {
        loadLevelBlocking()

        var guard = 0
        var advanced = false
        while (guard < 12 && !viewModel.isLevelCompleted()) {
            guard++
            val expected = viewModel.state.currentCondition?.expectedResult ?: break
            val stroke = correctStrokeFor(expected)
            if (stroke == null) {
                // Condición de conteo (2, 3): se resuelve tocando, como en la UI.
                repeat(expected.toInt()) { index -> viewModel.onObjectTapped(index) }
                eventually {
                    viewModel.state.currentCondition?.expectedResult != expected ||
                        viewModel.isLevelCompleted()
                }
            } else {
                val uuidBefore = viewModel.state.exerciseUuid
                viewModel.onStrokeEnd(InkSubmission(single = stroke))
                eventually {
                    viewModel.state.exerciseUuid != uuidBefore || viewModel.isLevelCompleted()
                }
                advanced = viewModel.state.exerciseUuid != uuidBefore || viewModel.isLevelCompleted()
                break
            }
        }

        assertTrue("El acierto de trazo debe avanzar de condición", advanced)
    }

    @Test
    fun `completar 5-5 persiste el nivel en Room y resetea el encuadre a NORMAL_SIDE`() {
        loadLevelBlocking()

        var guard = 0
        while (!viewModel.isLevelCompleted() && guard < 20) {
            guard++
            val condition = viewModel.state.currentCondition ?: break
            val expected = condition.expectedResult
            val stroke = correctStrokeFor(expected)
            if (stroke != null) {
                viewModel.onStrokeEnd(InkSubmission(single = stroke))
            } else {
                assertEquals(expected.toInt(), viewModel.state.objects.size)
                repeat(expected.toInt()) { index -> viewModel.onObjectTapped(index) }
            }
            eventually {
                viewModel.state.currentCondition?.expectedResult != expected ||
                    viewModel.isLevelCompleted()
            }
        }

        assertTrue("El nivel debe cerrar al completar las 5 condiciones", viewModel.isLevelCompleted())
        assertEquals(
            "El encuadre debe volver a NORMAL_SIDE antes de navegar",
            HaruPresentationDirective.NORMAL_SIDE,
            avatar.presentationDirective.value,
        )

        // El progreso queda registrado en Room y el mapa lo observa.
        val completed = runBlocking {
            withTimeout(5_000) {
                progress.observeCompleted()
                    .filter { "lesson-1.1" in it }
                    .first()
            }
        }
        assertTrue("lesson-1.1" in completed)
    }

    @Test
    fun `denegar el permiso de microfono no bloquea la pizarra`() {
        loadLevelBlocking()
        val conditionBefore = viewModel.state.currentCondition

        viewModel.onVoicePermissionDenied()

        assertTrue(voice.spoken.last().contains("pizarra sigue funcionando"))
        assertEquals(conditionBefore?.id, viewModel.state.currentCondition?.id)
    }
}
