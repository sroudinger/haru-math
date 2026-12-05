package com.haru.math.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.haru.math.domain.curriculum.CurriculumRepository
import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.math.EvaluationResult
import com.haru.math.domain.math.Exercise
import com.haru.math.domain.math.MathEvaluationEngine
import com.haru.math.domain.progress.ProgressRepository
import com.haru.math.domain.tutor.AvatarController
import com.haru.math.domain.tutor.HaruEmotion
import com.haru.math.domain.tutor.HaruPromptBuilder
import com.haru.math.domain.tutor.TutorReply
import java.util.UUID

data class LessonUiState(
    val exercise: Exercise? = null,
    val result: EvaluationResult? = null,
    val tutorReply: TutorReply? = null,
    val lessonTotal: Int = 50,
    val levelTitle: String = "",
    val levelGoal: String = "",
    val stageActionPrompt: String = "",
    val tapNarrationTemplates: List<String> = emptyList(),
    val objetosContados: Int = 0,
    val solvedInLesson: Int = 0,
    val lessonCompleted: Boolean = false,
    /** Índices ya contados para evitar repeticiones en el conteo táctil. */
    val countedIndices: Set<Int> = emptySet(),
    /** UUID único para esta instancia del ejercicio (evita que LaunchedEffect se congele). */
    val exerciseUuid: String = "",
    /** La respuesta esperada del ejercicio actual (para comparación de no-repetición). */
    val previousExpectedAnswer: String = "",
)

/** Modelo ViewModel para la pantalla de lección principal. */
class LessonViewModel(
    private val curriculum: CurriculumRepository,
    private val math: MathEvaluationEngine,
    private val progress: ProgressRepository?,
    private val avatar: AvatarController?,
    private val promptBuilder: HaruPromptBuilder = HaruPromptBuilder(),
) : ViewModel() {

    var state by mutableStateOf(LessonUiState())
        private set

    /** Cargar un nivel específico. */
    fun loadLevel(levelIdRaw: String) {
        val levelId = LevelId.from(levelIdRaw)
        val spec = curriculum.levelSpec(levelId) ?: return
        val exercise = math.generate(spec, 0)

        state = LessonUiState(
            exercise = exercise,
            lessonTotal = spec.exercisesRequired,
            levelTitle = spec.title,
            levelGoal = promptBuilder.friendlyGoal(levelId.level, spec.operation.name),
            stageActionPrompt = exercise.pedagogy.stageActionPrompt,
            tapNarrationTemplates = exercise.pedagogy.tapNarrationTemplates,
            objetosContados = 0,
            countedIndices = emptySet(),
            exerciseUuid = generateExerciseUuid(),
            previousExpectedAnswer = exercise.expectedResult,
        )

        avatar?.setEmotion(HaruEmotion.ANIMO_CURIOSO)
    }

    /** Marca un objeto como contado y actualiza el total. */
    fun marcarObjetoContado(index: Int) {
        if (index in state.countedIndices) return
        val newIndices = state.countedIndices + index
        state = state.copy(countedIndices = newIndices, objetosContados = newIndices.size)
    }

    /** Reinicia el conteo de objetos (borra todos los índices contados). */
    fun reiniciarConteo() {
        state = state.copy(countedIndices = emptySet(), objetosContados = 0)
    }

    /** Genera un UUID único para esta instancia del ejercicio. */
    private fun generateExerciseUuid(): String = UUID.randomUUID().toString()

    /** Obtiene el siguiente ejercicio asegurando que la respuesta no sea igual a la anterior. */
    fun proximoEjercicio(attempt: Int = 1) {
        val previous = state.exercise ?: return
        val levelId = previous.levelId
        val spec = curriculum.levelSpec(levelId) ?: return

        var candidate = math.generate(spec, attempt)
        for (offset in 1..6) {
            if (candidate.expectedResult != state.previousExpectedAnswer) break
            candidate = math.generate(spec, attempt + offset)
        }

        state = state.copy(
            exercise = candidate,
            result = null,
            tutorReply = null,
            objetosContados = 0,
            countedIndices = emptySet(),
            exerciseUuid = generateExerciseUuid(),
            previousExpectedAnswer = candidate.expectedResult,
        )

        avatar?.setEmotion(HaruEmotion.EXPLICANDO)
    }

    /** Procesa la respuesta del niño y evalúa. */
    fun checkAnswer(answer: String) {
        val exercise = state.exercise ?: return
        val result = math.evaluate(exercise, answer)
        val solved = if (result.correct) state.solvedInLesson + 1 else state.solvedInLesson
        val completed = solved >= state.lessonTotal

        val emotion = when {
            !result.correct -> HaruEmotion.EMPATIA_SUAVE
            completed -> HaruEmotion.CELEBRACION_NIVEL
            else -> HaruEmotion.EUFORIA
        }

        val feedback = if (result.correct) {
            promptBuilder.celebration(exercise.expectedResult, completed)
        } else {
            listOf(promptBuilder.empathy(), result.hint)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }

        state = state.copy(
            result = result,
            tutorReply = TutorReply(emotion, feedback),
            solvedInLesson = solved,
            lessonCompleted = completed,
        )

        if (completed) {
            val nodeId = curriculum.nodeFor(exercise.levelId)?.id
            if (nodeId != null) progress?.markComplete(nodeId)
        }

        avatar?.setEmotion(emotion)
    }

    /** Reinicia la lección completa. */
    fun reiniciarLeccion() {
        state = LessonUiState()
        avatar?.setEmotion(HaruEmotion.ANIMO_CURIOSO)
    }
}
