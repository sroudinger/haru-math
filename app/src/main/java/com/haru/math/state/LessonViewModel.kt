package com.haru.math.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haru.math.domain.repository.CurriculumCatalogRepository
import com.haru.math.domain.curriculum.CurriculumRepository
import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.curriculum.LevelSpec
import com.haru.math.domain.math.Condition
import com.haru.math.domain.math.EvaluationResult
import com.haru.math.domain.math.Exercise
import com.haru.math.domain.math.FiveConditionEngine
import com.haru.math.domain.math.MathEvaluationEngine
import com.haru.math.domain.math.VisualSpec
import com.haru.math.domain.model.AnswerMatcher
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.FormulaStep
import com.haru.math.domain.progress.ProgressRepository
import com.haru.math.domain.tutor.AvatarController
import com.haru.math.domain.tutor.HaruEmotion
import com.haru.math.domain.tutor.HaruPresentationDirective
import com.haru.math.domain.tutor.HaruPromptBuilder
import com.haru.math.domain.tutor.TutorReply
import com.haru.math.data.repository.LearningRecorder
import com.haru.math.graphics.DigitRecognizer
import com.haru.math.graphics.InkPoint
import com.haru.math.graphics.InkSubmission
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Estado de la UI de la lección con motor de 5 condiciones.
 */
data class LessonUiState(
    val exercise: Exercise? = null,
    val visualSpec: VisualSpec? = null,
    val formulaStep: FormulaStep? = null,
    val result: EvaluationResult? = null,
    val tutorReply: TutorReply? = null,
    val levelTitle: String = "",
    val levelGoal: String = "",
    val stageActionPrompt: String = "",
    val objects: List<CountableObject> = emptyList(),
    val currentCondition: Condition? = null,
    val exerciseUuid: String = "",
    val isEvaluating: Boolean = false,
    val showRedFlash: Boolean = false,
    val levelCompleted: Boolean = false,
    val spokenText: String = "",
    val haruBubbleText: String = "",
    val isSingleDigit: Boolean = false,
    val showCountReset: Boolean = false,
    val clearSignal: Int = 0,
)

/** Objeto contable individual con estado binario isCounted. */
data class CountableObject(
    val index: Int,
    val ordinal: Int,
    val position: Offset,
    var isCounted: Boolean = false,
)

/**
 * ViewModel principal de la lección con motor de 5 condiciones (C1–C5),
 * persistencia en Room vía LearningRecorder y evaluación de trazo continuo.
 */
class LessonViewModel(
    private val curriculum: CurriculumRepository,
    private val catalog: CurriculumCatalogRepository,
    private val math: MathEvaluationEngine,
    private val progress: ProgressRepository,
    private val learningRecorder: LearningRecorder,
    val avatar: AvatarController,
    private val voice: com.haru.math.domain.tutor.VoiceOutput,
    private val promptBuilder: HaruPromptBuilder = HaruPromptBuilder(),
) : ViewModel() {

    var state by mutableStateOf(LessonUiState())
        private set

    private var engine: FiveConditionEngine? = null
    private var currentLevelId: LevelId? = null
    private var currentSpec: LevelSpec? = null
    private var autoAdvanceJob: Job? = null
    private var redFlashJob: Job? = null
    private var welcomeFallbackJob: Job? = null

    /** Carga un nivel y construye el motor de 5 condiciones desde Room. */
    fun loadLevel(levelIdRaw: String) {
        val levelId = LevelId.from(levelIdRaw)
        val spec = curriculum.levelSpec(levelId) ?: return

        currentLevelId = levelId
        currentSpec = spec
        autoAdvanceJob?.cancel()
        redFlashJob?.cancel()
        welcomeFallbackJob?.cancel()

        // Cargar plantillas del catálogo sembrado (Room)
        viewModelScope.launch {
            val templates = catalog.templatesFor(levelId.unit, levelId.level)
                .filter { it.visualKind != null }
                .filter { supportsOperation(it.operation) }
                .take(5)

            if (templates.isEmpty()) {
                // Fallback: generar ejercicio procedural único
                loadProceduralFallback(spec, levelId)
                return@launch
            }

            engine = FiveConditionEngine(templates, levelId)
            if (engine?.conditions.isNullOrEmpty()) {
                // La plantilla existe pero no se pudo resolver: caemos al generador.
                engine = null
                loadProceduralFallback(spec, levelId)
                return@launch
            }
            val firstCondition = engine?.current()
            setupCondition(firstCondition, spec, isFirst = true)
            learningRecorder.startLevel(levelId, engine?.totalCount() ?: 5)
            speakWelcome(levelId.raw)
        }
    }

    /** Fallback procedural cuando no hay plantillas en catálogo. */
    private fun loadProceduralFallback(spec: LevelSpec, levelId: LevelId) {
        val exercise = math.generate(spec, 0)
        val objects = buildCountableObjects(exercise.visual)
        state = LessonUiState(
            exercise = exercise,
            visualSpec = exercise.visual,
            levelTitle = spec.title,
            levelGoal = promptBuilder.friendlyGoal(levelId.level, spec.operation.name),
            stageActionPrompt = exercise.pedagogy.stageActionPrompt,
            objects = objects,
            exerciseUuid = UUID.randomUUID().toString(),
            isSingleDigit = exercise.scaffold == com.haru.math.domain.curriculum.ScaffoldLevel.FULL_TRACE &&
                exercise.expectedResult.length == 1 && exercise.expectedResult[0].isDigit(),
        )
        speakWelcome(levelId.raw)
    }

    /** Configura la UI para una condición específica. */
    private fun setupCondition(
        condition: Condition?,
        spec: LevelSpec,
        isFirst: Boolean = false,
    ) {
        if (condition == null) {
            // Nivel completado (debería haber disparado completeLevel antes)
            return
        }

        val objects = buildCountableObjects(condition.visualSpec)
        val exercise = buildExerciseFromCondition(condition, spec)

        state = state.copy(
            exercise = exercise,
            visualSpec = condition.visualSpec,
            formulaStep = condition.formulaStep,
            levelTitle = spec.title,
            levelGoal = promptBuilder.friendlyGoal(spec.localLevel, spec.operation.name),
            stageActionPrompt = condition.formulaStep?.instruction ?: exercise.pedagogy.stageActionPrompt,
            objects = objects,
            currentCondition = condition,
            exerciseUuid = engine?.exerciseUuid() ?: UUID.randomUUID().toString(),
            isEvaluating = false,
            showRedFlash = false,
            isSingleDigit = exercise.scaffold == com.haru.math.domain.curriculum.ScaffoldLevel.FULL_TRACE
                && exercise.expectedResult.length == 1 && exercise.expectedResult[0].isDigit(),
            showCountReset = objects.any { it.isCounted },
        )

        if (isFirst) {
            speakWelcome(currentLevelId!!.raw)
        } else {
            speakConditionPrompt(condition)
        }
    }

    /** Construye objetos contables a partir del VisualSpec. */
    private fun buildCountableObjects(visualSpec: VisualSpec): List<CountableObject> {
        // El cero se representa con la cesta vacía (0 objetos).
        val count = visualSpec.count.coerceIn(0, 20)
        return (0 until count).map { index ->
            // Posición simple en grid; ProceduralVisual la recalcula
            CountableObject(
                index = index,
                ordinal = index + 1,
                position = Offset(0f, 0f),
                isCounted = false,
            )
        }
    }

    /** Construye un Exercise base desde la condición (para pedagogía/andamiaje). */
    private fun buildExerciseFromCondition(condition: Condition, spec: LevelSpec): Exercise {
        // Usar el generador procedural como base y sobrescribir valores clave
        val base = math.generate(spec, 0)
        return base.copy(
            prompt = condition.formulaStep?.instruction ?: condition.visualSpec.label,
            visual = condition.visualSpec,
            expectedResult = condition.expectedResult,
            operands = parseOperands(condition.expectedResult),
            acceptedAnswers = setOf(condition.expectedResult),
        )
    }

    /** Parsea operandos simples desde la respuesta esperada. */
    private fun parseOperands(expected: String): List<Int> {
        return expected.filter { it.isDigit() }.map { it - '0' }.take(2).ifEmpty { listOf(0, 0) }
    }

    /** Narración de bienvenida al nivel. */
    private fun speakWelcome(levelIdRaw: String) {
        val level = LevelId.from(levelIdRaw).level
        val welcome = promptBuilder.welcome(level)
        welcomeFallbackJob?.cancel()
        speak(welcome, HaruEmotion.ANIMO_CURIOSO) {
            welcomeFallbackJob?.cancel()
            speakCurrentConditionPrompt()
        }
        welcomeFallbackJob = viewModelScope.launch {
            delay(6_000)
            if (state.spokenText == welcome) speakCurrentConditionPrompt()
        }
    }

    /** Narración del enunciado de la condición actual. */
    private fun speakCurrentConditionPrompt() {
        val condition = state.currentCondition ?: return
        val text = condition.formulaStep?.instruction ?: state.stageActionPrompt
        speak(text, HaruEmotion.EXPLICANDO)
    }

    private fun speakConditionPrompt(condition: Condition) {
        val text = condition.formulaStep?.instruction ?: condition.visualSpec.label
        speak(text, HaruEmotion.EXPLICANDO)
    }

    /** Único punto de salida de voz sincronizado con burbuja. */
    private fun speak(text: String, emotion: HaruEmotion, onDone: () -> Unit = {}) {
        state = state.copy(spokenText = text, haruBubbleText = text)
        avatar.setEmotion(emotion)
        voice.speak(
            text = text,
            emotion = emotion,
            onAmplitude = { amplitude -> avatar.setMouthAmplitude(amplitude) },
            onDone = onDone,
        )
    }

    /* ──────────────────────────────────────────────────────────────
     *  CONTEO TÁCTIL: cardinalidad estricta (isCounted + ordinal)
     * ────────────────────────────────────────────────────────────── */

    /** Marca un objeto como contado si no lo estaba; Haru dice el ordinal. */
    fun onObjectTapped(index: Int) {
        val objects = state.objects.toMutableList()
        if (index !in objects.indices) return
        val obj = objects[index]
        if (obj.isCounted) {
            speak("Esa ya está contada, toca otra", HaruEmotion.ANIMO_CURIOSO)
            return
        }
        obj.isCounted = true
        speak(obj.ordinal.toString(), HaruEmotion.EUFORIA)
        state = state.copy(
            objects = objects,
            showCountReset = true,
        )
        checkCountComplete()
    }

    /** Reinicia todos los objetos a no contados. */
    fun resetCounting() {
        val objects = state.objects.map { it.copy(isCounted = false) }
        state = state.copy(objects = objects, showCountReset = false)
    }

    /** Verifica si se alcanzó el conteo esperado. */
    private fun checkCountComplete() {
        val condition = state.currentCondition ?: return
        val counted = state.objects.count { it.isCounted }
        if (counted >= condition.expectedCount) {
            onCountComplete()
        }
    }

    /** Conteo completado → marca condición y avanza (o cierra el nivel). */
    private fun onCountComplete() {
        val activeEngine = engine ?: return
        val condition = state.currentCondition ?: return
        // En el quinto acierto `onCorrect()` devuelve null porque no queda siguiente
        // condición; por eso no se puede usar su retorno para decidir el flujo.
        activeEngine.onCorrect()
        speak("¡${condition.id.replace("C", "")} completado!", HaruEmotion.CELEBRACION_NIVEL)
        if (activeEngine.isLevelComplete()) {
            completeLevel()
        } else {
            advanceToNextCondition()
        }
    }

    /* ──────────────────────────────────────────────────────────────
     *  PIZARRA DE TRAZO CONTINUO: evaluación al levantar el dedo
     * ────────────────────────────────────────────────────────────── */

    /** Recibe trazos mientras el dedo se desliza (sin evaluar). */
    fun onStrokesChanged(submission: InkSubmission) {
        if (state.isEvaluating) return
        // No evaluamos aquí; solo actualizamos reconocimiento visual si se desea
    }

    /** Movimiento del dedo para gaze del avatar. */
    fun onFingerMove(point: InkPoint) {
        avatar.setEyeTarget((point.x / 1_000f - 0.5f) * 2f, (point.y / 600f - 0.5f) * 2f)
    }

    /**
     * Evaluación al levantar el dedo (ACTION_UP).
     * - Trazo continuo single_digit: DigitRecognizer vs exact_result
     * - Correcto → avanza; Incorrecto → flash rojo 350ms + auto-borrado + recordatorio
     */
    fun onStrokeEnd(submission: InkSubmission) {
        if (state.isEvaluating) return
        val exercise = state.exercise ?: return
        val condition = state.currentCondition ?: return

        state = state.copy(isEvaluating = true)

        val expected = condition.expectedResult
        val isSingleDigitMode = state.isSingleDigit

        // Reconocimiento: trazo único + variante geométrica 4/5.
        // Se intenta primero el patrón continuo del dígito esperado porque
        // `recognizeSimple` siempre devuelve un candidato de reserva y nunca null,
        // lo que ocultaría la variante de un solo trazo del 4 y del 5.
        val recognized = if (isSingleDigitMode) {
            val strokes = submission.single
            val geometric = DigitRecognizer.recognizeSingleStroke(strokes, expected)?.toString()
            geometric ?: DigitRecognizer.normalize(
                DigitRecognizer.recognizeSimple(strokes, ('0'..'9').toSet()).symbol,
                expected,
            )
        } else {
            // Multi-dígito o fracción: usar recognizer estándar
            DigitRecognizer.normalize(
                DigitRecognizer.recognizeSimple(submission.single, ('0'..'9').toSet()).symbol,
                expected,
            )
        }

        val isCorrect = recognized != null && AnswerMatcher.matches(recognized, expected, exercise.acceptedAnswers)

        viewModelScope.launch {
            if (isCorrect) {
                // Acierto inmediato: marcar condición, avanzar
                state = state.copy(isEvaluating = false)
                onStrokeCorrect(condition)
            } else {
                // Fallo: flash rojo 350ms + auto-borrado + recordatorio
                triggerRedFlashAndAutoErase()
            }
        }
    }

    private fun onStrokeCorrect(condition: Condition) {
        val activeEngine = engine ?: return
        // Igual que en el conteo: el quinto acierto devuelve null y cierra el nivel.
        activeEngine.onCorrect()
        speak("¡${condition.id.replace("C", "")} completado!", HaruEmotion.CELEBRACION_NIVEL)
        if (activeEngine.isLevelComplete()) {
            completeLevel()
        } else {
            advanceToNextCondition()
        }
    }

    /** Flash rojo 350ms + auto-borrado + recordatorio de no levantar el dedo. */
    private fun triggerRedFlashAndAutoErase() {
        redFlashJob?.cancel()
        state = state.copy(showRedFlash = true, isEvaluating = false)

        redFlashJob = viewModelScope.launch {
            delay(350)
            state = state.copy(showRedFlash = false, clearSignal = state.clearSignal + 1)
            speak("No levantes el dedo hasta terminar el número", HaruEmotion.EMPATIA_SUAVE)
        }
    }

    /** Señal de borrado para TracingCanvas (incrementa clearSignal). */
    val clearSignal: Int
        get() = state.clearSignal

    /** Borra la pizarra manualmente. */
    fun clear() {
        state = state.copy(clearSignal = state.clearSignal + 1)
    }

    /* ──────────────────────────────────────────────────────────────
     *  AVANCE DE CONDICIONES Y CIERRE DE NIVEL
     * ────────────────────────────────────────────────────────────── */

    private fun advanceToNextCondition() {
        val nextCondition = engine?.current()
        val spec = currentSpec ?: return
        setupCondition(nextCondition, spec)
    }

    /** Completa el nivel: persiste en Room, resetea encuadre Haru, desbloquea siguiente. */
    private fun completeLevel() {
        val levelId = currentLevelId ?: return
        val nodeId = curriculum.nodeFor(levelId)?.id ?: "lesson-${levelId.raw}"

        // 1. Persistencia durable
        learningRecorder.completeLevel(levelId)
        progress.markComplete(nodeId)

        // 2. Resetea encuadre de Haru a NORMAL_SIDE antes de navegar
        avatar.setPresentationDirective(HaruPresentationDirective.NORMAL_SIDE)

        // 3. UI de celebración
        state = state.copy(
            levelCompleted = true,
            haruBubbleText = "¡Nivel superado! ¡Muy bien!",
            spokenText = "¡Nivel superado! ¡Muy bien!",
        )
        speak("¡Nivel superado! ¡Muy bien!", HaruEmotion.CELEBRACION_NIVEL)

        // 4. Evento de navegación one-shot (consumido por HaruMathApp)
        autoAdvanceJob?.cancel()
        autoAdvanceJob = viewModelScope.launch {
            delay(1_500)
            // La navegación la maneja HaruMathApp observando levelCompleted
        }
    }

    /* ──────────────────────────────────────────────────────────────
     *  UTILIDADES
     * ────────────────────────────────────────────────────────────── */

    fun isLevelCompleted(): Boolean = state.levelCompleted

    fun getExerciseUuid(): String = state.exerciseUuid

    override fun onCleared() {
        super.onCleared()
        autoAdvanceJob?.cancel()
        redFlashJob?.cancel()
        welcomeFallbackJob?.cancel()
    }

    /** Si se deniega el permiso de micrófono, solo cae la entrada por voz; pizarra y pistas siguen vivas. */
    fun onVoicePermissionDenied() {
        state = state.copy(
            haruBubbleText = "Sin permiso de micrófono no puedo escucharte, pero puedes escribir o pedir pistas. La pizarra sigue funcionando.",
            spokenText = "Sin permiso de micrófono no puedo escucharte, pero puedes escribir o pedir pistas. La pizarra sigue funcionando.",
        )
        speak("Sin permiso de micrófono no puedo escucharte, pero puedes escribir o pedir pistas. La pizarra sigue funcionando.", HaruEmotion.EMPATIA_SUAVE)
    }

    /** Pide una pista a Haru. */
    fun requestHint() {
        speak("Mira con atención y cuenta despacio.", HaruEmotion.ANIMO_CURIOSO)
    }

    companion object {
        const val DEBUG_TAG = "LessonViewModel"

        private fun supportsOperation(op: com.haru.math.domain.curriculum.Operation): Boolean = when (op) {
            com.haru.math.domain.curriculum.Operation.COUNT,
            com.haru.math.domain.curriculum.Operation.ADD,
            com.haru.math.domain.curriculum.Operation.SUB,
            com.haru.math.domain.curriculum.Operation.MUL,
            com.haru.math.domain.curriculum.Operation.DIV,
            com.haru.math.domain.curriculum.Operation.FRACTION,
            com.haru.math.domain.curriculum.Operation.PLACE_VALUE -> true
        }
    }
}