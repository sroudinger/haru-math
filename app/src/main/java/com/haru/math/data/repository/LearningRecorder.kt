package com.haru.math.data.repository

import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.math.Exercise
import com.haru.math.domain.model.ExerciseAttempt
import com.haru.math.domain.model.LessonSession
import com.haru.math.domain.model.Student
import com.haru.math.domain.model.TopicMastery
import com.haru.math.domain.progress.LearningIdentity
import com.haru.math.domain.progress.TopicKeys
import com.haru.math.domain.repository.ExerciseAttemptRepository
import com.haru.math.domain.repository.LessonSessionRepository
import com.haru.math.domain.repository.StudentRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Puente entre un ejercicio interactivo y los repositorios de dominio.
 *
 * Los ViewModels no conocen DAOs ni entidades: solo llaman a este servicio con
 * hechos del ejercicio. El servicio resuelve el estudiante activo, abre la sesión
 * una sola vez por nivel y registra cada intento de forma atómica.
 */
class LearningRecorder(
    private val students: StudentRepository,
    private val sessions: LessonSessionRepository,
    private val attempts: ExerciseAttemptRepository,
    private val scope: CoroutineScope,
    private val studentProfile: () -> Pair<String, Int?>,
    private val clock: () -> Long = System::currentTimeMillis,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) {

    private val mutex = Mutex()
    private var activeStudentId: String? = null
    private var activeSession: LessonSession? = null

    @Volatile
    private var pendingLevel: LevelId? = null

    @Volatile
    private var pendingTotal: Int = DEFAULT_TOTAL

    /** Marca el nivel que se está abriendo. Se llama al cargar la lección. */
    fun startLevel(levelId: LevelId, exercisesTotal: Int) {
        pendingLevel = levelId
        pendingTotal = exercisesTotal
        scope.launch {
            mutex.withLock {
                // Cada entrada al nivel abre una sesión nueva, aunque la anterior
                // ya estuviera completa: así el historial no mezcla partidas.
                activeSession = null
            }
        }
    }

    /**
     * Registra el intento actual sin bloquear la UI. [onMastery] recibe el dominio
     * actualizado del tema para que el avatar decida empatía y encuadre.
     */
    fun recordAttempt(
        exercise: Exercise,
        givenAnswer: String,
        correct: Boolean,
        diagnosis: String,
        onMastery: (TopicMastery) -> Unit = {},
    ) {
        scope.launch {
            mutex.withLock {
                val student = ensureStudentLocked()
                val session = ensureSessionLocked(student, exercise.levelId)
                val attempt = ExerciseAttempt(
                    id = idFactory(),
                    sessionId = session.id,
                    studentId = student.id,
                    exerciseId = exercise.id,
                    topic = topicFor(exercise),
                    operation = exercise.operation.name,
                    expectedAnswer = exercise.expectedResult,
                    givenAnswer = givenAnswer,
                    isCorrect = correct,
                    diagnosis = diagnosis,
                    durationMs = 0,
                    createdAt = clock(),
                    acceptedAnswers = exercise.acceptedAnswers,
                )
                val mastery = attempts.recordAndUpdateMastery(attempt)
                onMastery(mastery)
            }
        }
    }

    /** Cierra la sesión cuando el nivel se completa. */
    fun completeLevel(
        levelId: LevelId,
        totalExercises: Int = pendingTotal,
        exercisesSolved: Int = totalExercises,
    ) {
        scope.launch {
            mutex.withLock {
                val student = ensureStudentLocked()
                val session = ensureSessionLocked(student, levelId)
                val total = totalExercises.coerceAtLeast(1)
                val solved = exercisesSolved.coerceIn(0, total)
                val updated = session.copy(exercisesTotal = total, exercisesSolved = solved)
                if (updated != session) sessions.start(updated) // upsert totals
                sessions.complete(
                    sessionId = updated.id,
                    at = clock(),
                    exercisesSolved = solved,
                )
                activeSession = updated.complete(clock())
            }
        }
    }

    private suspend fun ensureStudentLocked(): Student {
        val (rawName, rawAge) = studentProfile()
        val name = rawName.trim().ifBlank { DEFAULT_NAME }
        val age = (rawAge ?: DEFAULT_AGE).coerceIn(MIN_AGE, MAX_AGE)
        val existing = activeStudentId?.let { students.findById(it) }
        val resolved = existing?.copy(displayName = name, age = age)
            ?: Student(
                id = LearningIdentity.LOCAL_STUDENT_ID,
                displayName = name,
                age = age,
                createdAt = clock(),
            )
        if (resolved != existing) students.upsert(resolved)
        activeStudentId = resolved.id
        return resolved
    }

    private suspend fun ensureSessionLocked(student: Student, levelId: LevelId): LessonSession {
        activeSession?.let { current ->
            if (current.unitId == levelId.unit && current.levelNumber == levelId.level) {
                return current
            }
        }
        val total = if (pendingLevel == levelId) pendingTotal else DEFAULT_TOTAL
        val session = LessonSession(
            id = idFactory(),
            studentId = student.id,
            unitId = levelId.unit,
            levelNumber = levelId.level,
            startedAt = clock(),
            exercisesTotal = total,
        )
        sessions.start(session)
        activeSession = session
        return session
    }

    private fun topicFor(exercise: Exercise): String =
        TopicKeys.forLevel(exercise.levelId, exercise.operation)

    private companion object {
        const val DEFAULT_NAME = "Haru"
        const val DEFAULT_AGE = 6
        const val MIN_AGE = 3
        const val MAX_AGE = 14
        const val DEFAULT_TOTAL = 5
    }
}
