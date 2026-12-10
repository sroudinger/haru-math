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
    val showGhostGuide: Boolean = false,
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

    /** Carga un nivel y construye el motor de N condiciones (1..5) desde Room. */
    fun loadLevel(levelIdRaw: String) {
        val levelId = LevelId.from(levelIdRaw)
        val spec = curriculum.levelSpec(levelId) ?: return

        currentLevelId = levelId
        currentSpec = spec
        autoAdvanceJob?.cancel()
        redFlashJob?.cancel()
        welcomeFallbackJob?.cancel()

        // Cargar plantillas del catálogo sembrado (Room). El seed guarda levelNumber GLOBAL (1..50).
        viewModelScope.launch {
            val globalLevel = spec.levelNumber
            val templates = catalog.templatesFor(levelId.unit, globalLevel)
                .filter { it.visualKind != null }
                .filter { supportsOperation(it.operation) }
                .take(5)

            if (templates.isEmpty()) {
                // Fallback: genera ejercicios procedurales pero siempre dentro de un motor activo.
                loadProceduralFallback(spec, levelId)
                return@launch
            }

            engine = FiveConditionEngine(templates, levelId, maxConditions = spec.exercisesRequired)
            if (engine?.conditions.isNullOrEmpty()) {
                // La plantilla existe pero no se pudo resolver: caemos al generador.
                engine = null
                loadProceduralFallback(spec, levelId)
                return@launch
            }
            val firstCondition = engine?.current()
            setupCondition(firstCondition, spec, isFirst = true)
            learningRecorder.startLevel(levelId, engine?.totalCount() ?: 1)
            speakWelcome(levelId.raw)
        }
    }

    /** Fallback procedural cuando no hay plantillas en catálogo.
     *  Crea condiciones reales desde MathEvaluationEngine y las envuelve en un
     *  FiveConditionEngine activo para que currentCondition nunca sea null.
     */
    private fun loadProceduralFallback(spec: LevelSpec, levelId: LevelId) {
        val total = spec.exercisesRequired.coerceIn(1, 8)
        val seen = linkedSetOf<String>()
        val conditions = mutableListOf<Condition>()
        var attempt = 0
        while (conditions.size < total && attempt < 60) {
            val ex = math.generate(spec, attempt++)
            if (!seen.add(ex.expectedResult + "|" + ex.prompt)) continue
            conditions += Condition(
                id = "C${conditions.size + 1}",
                expectedResult = ex.expectedResult,
                expectedCount = ex.visual.count.coerceIn(0, 99),
                visualSpec = ex.visual,
                formulaStep = FormulaStep(conditions.size + 1, ex.prompt, ex.expectedResult),
                completed = false,
            )
        }
        if (conditions.isEmpty()) {
            val ex = math.generate(spec, 0)
            conditions += Condition("C1", ex.expectedResult, ex.visual.count.coerceIn(0, 99), ex.visual, FormulaStep(1, ex.prompt, ex.expectedResult), false)
        }
        engine = FiveConditionEngine.fromConditions(conditions, levelId)
        val first = engine?.current()
        if (first == null) {
            loadProceduralFallback(spec, levelId) // should not happen
            return
        }
        setupCondition(first, spec, isFirst = true)
        learningRecorder.startLevel(levelId, engine?.totalCount() ?: conditions.size)
        speakWelcome(levelId.raw)
    }

    /** Configura la UI para una condición específica. */
    private fun setupCondition(
        condition: Condition?,
        spec: LevelSpec,
        isFirst: Boolean = false,
    ) {
        if (condition == null) return

        val objects = buildCountableObjects(condition.visualSpec)
        val exercise = buildExerciseFromCondition(condition, spec)
        val countingPrompt = isCountingPrompt(condition.formulaStep?.instruction ?: exercise.prompt, spec)
        val singleDigit = isSingleDigitAnswer(exercise.expectedResult) &&
            exercise.scaffold == com.haru.math.domain.curriculum.ScaffoldLevel.FULL_TRACE
        // Paso 1 (conteo con objetos): ocultar guía punteada hasta completar el conteo.
        // Si no hay objetos que contar (ej. 0), mostrar guía directamente.
        val hasCountStep = countingPrompt && condition.expectedCount > 0 && objects.isNotEmpty()
        val showGuide = when {
            hasCountStep -> false
            countingPrompt && condition.expectedCount == 0 -> exercise.scaffold == com.haru.math.domain.curriculum.ScaffoldLevel.FULL_TRACE
            else -> exercise.scaffold == com.haru.math.domain.curriculum.ScaffoldLevel.FULL_TRACE
        }

        state = state.copy(
            exercise = exercise,
            visualSpec = condition.visualSpec,
            formulaStep = condition.formulaStep,
            levelTitle = spec.title,
            levelGoal = promptBuilder.friendlyGoal(spec.localLevel, spec.operation.name),
            stageActionPrompt = if (hasCountStep) "Paso 1: toca y cuenta los objetos. Luego escribirás el número."
                else (condition.formulaStep?.instruction ?: exercise.pedagogy.stageActionPrompt),
            objects = objects,
            currentCondition = condition,
            exerciseUuid = engine?.exerciseUuid() ?: UUID.randomUUID().toString(),
            isEvaluating = false,
            showRedFlash = false,
            isSingleDigit = singleDigit,
            showGhostGuide = showGuide,
            showCountReset = objects.any { it.isCounted },
        )

        if (isFirst) {
            speakWelcome(currentLevelId!!.raw)
        } else {
            speakConditionPrompt(condition)
        }
    }

    /**
     * Conteo = el niño debe descubrir la cantidad (sin guía punteada/spoiler).
     * Caligrafía/trazo guiado explícito conserva la guía.
     */
    private fun isCountingPrompt(prompt: String, spec: LevelSpec): Boolean {
        val p = prompt.lowercase()
        val explicitTracing = listOf("traza", "caligraf", "repasa el número", "dibuja el número")
            .any { p.contains(it) }
        if (explicitTracing) return false
        val counting = listOf("cuánt", "cuantos", "cuenta", "toca y cuenta")
            .any { p.contains(it) }
        return counting || spec.operation == com.haru.math.domain.curriculum.Operation.COUNT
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
        val base = math.generate(spec, 0)
        val expected = condition.expectedResult
        val isComparison = expected in setOf("<", ">", "=")
        return base.copy(
            prompt = condition.formulaStep?.instruction ?: condition.visualSpec.label.ifBlank { base.prompt },
            visual = condition.visualSpec,
            expectedResult = expected,
            operands = parseOperands(expected),
            acceptedAnswers = acceptedAnswersFor(expected),
            scaffold = when {
                isComparison -> com.haru.math.domain.curriculum.ScaffoldLevel.FREE_DRAW
                else -> base.scaffold
            },
        )
    }

    private fun acceptedAnswersFor(expected: String): Set<String> = when (expected) {
        "<" -> setOf("<", "menor", "menor que")
        ">" -> setOf(">", "mayor", "mayor que")
        "=" -> setOf("=", "igual", "igual que")
        else -> setOf(expected)
    }

    private fun isSingleDigitAnswer(expected: String): Boolean =
        expected.length == 1 && expected[0].isDigit()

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
        if (condition.expectedCount <= 0) return
        val counted = state.objects.count { it.isCounted }
        if (counted >= condition.expectedCount) {
            onCountComplete()
        }
    }

    /**
     * Conteo completado (Paso 1 -> Paso 2):
     * marca interacción previa como completada, anuncia el número y desbloquea la guía
     * punteada para que el niño trace/escriba y la respuesta se valide contra Room.
     */
    private fun onCountComplete() {
        val condition = state.currentCondition ?: return
        val counted = state.objects.count { it.isCounted }
        if (counted < condition.expectedCount) return
        // Si ya está en fase de escritura con guía, no repetir.
        if (state.showGhostGuide && state.objects.isNotEmpty()) return
        val n = condition.expectedCount
        state = state.copy(
            showGhostGuide = true,
            stageActionPrompt = "Ahora traza el número $n en la pizarra",
            showCountReset = true,
        )
        speak("Contaste $n. Ahora traza el número $n", HaruEmotion.CELEBRACION_NIVEL)
    }

    /* ──────────────────────────────────────────────────────────────
     *  PIZARRA DE TRAZO CONTINUO: evaluación al levantar el dedo
     * ────────────────────────────────────────────────────────────── */

    /** Recibe trazos mientras el dedo se desliza (sin evaluar). */
    fun onStrokesChanged(submission: InkSubmission) {
        if (state.isEvaluating) return
        lastSubmission = submission
    }

    /** Movimiento del dedo para gaze del avatar. */
    fun onFingerMove(point: InkPoint) {
        avatar.setEyeTarget((point.x / 1_000f - 0.5f) * 2f, (point.y / 600f - 0.5f) * 2f)
    }

    /**
     * Evaluación al levantar el dedo (ACTION_UP).
     * - single_digit: evaluación automática inmediata.
     * - multi-dígito/fracción/símbolo: también evalúa en lift, pero el botón "Comprobar"
     *   queda disponible en UI como acción explícita (sin duplicados).
     */
    fun onStrokeEnd(submission: InkSubmission) {
        if (state.isEvaluating) return
        val exercise = state.exercise ?: return
        val condition = state.currentCondition ?: return
        lastSubmission = submission
        state = state.copy(isEvaluating = true)
        val expected = condition.expectedResult
        val recognized = recognizeAnswer(submission, expected, state.isSingleDigit)
        val isCorrect = recognized != null && AnswerMatcher.matches(recognized, expected, exercise.acceptedAnswers)
        viewModelScope.launch {
            if (isCorrect) {
                state = state.copy(isEvaluating = false)
                // Flujo unificado conteo+escritura:
                // si el niño escribió el dígito correcto después de contar (o directamente),
                // se confirma la condición sin dejarlo atrapado entre dos mecánicas.
                val counted = state.objects.count { it.isCounted }
                val needsCount = condition.expectedCount > 0 && state.objects.isNotEmpty()
                if (needsCount && counted < condition.expectedCount) {
                    // Acepta la respuesta escrita como evidencia suficiente y sincroniza conteo.
                    val synced = state.objects.map { it.copy(isCounted = true) }
                    state = state.copy(objects = synced, showCountReset = true)
                }
                onStrokeCorrect(condition)
            } else {
                triggerRedFlashAndAutoErase()
            }
        }
    }

    /** Evaluación explícita (botón Comprobar) para respuestas no single_digit. */
    fun check() {
        if (state.isEvaluating || state.isSingleDigit) return
        val exercise = state.exercise ?: return
        val condition = state.currentCondition ?: return
        val expected = condition.expectedResult
        val submission = lastSubmission ?: return
        state = state.copy(isEvaluating = true)
        val recognized = recognizeAnswer(submission, expected, false)
        val isCorrect = recognized != null && AnswerMatcher.matches(recognized, expected, exercise.acceptedAnswers)
        viewModelScope.launch {
            if (isCorrect) {
                state = state.copy(isEvaluating = false)
                val counted = state.objects.count { it.isCounted }
                val needsCount = condition.expectedCount > 0 && state.objects.isNotEmpty()
                if (needsCount && counted < condition.expectedCount) {
                    val synced = state.objects.map { it.copy(isCounted = true) }
                    state = state.copy(objects = synced, showCountReset = true)
                }
                onStrokeCorrect(condition)
            } else {
                triggerRedFlashAndAutoErase()
            }
        }
    }

    private var lastSubmission: InkSubmission? = null

    private fun recognizeAnswer(submission: InkSubmission, expected: String, singleDigit: Boolean): String? {
        val isComparison = expected in setOf("<", ">", "=")
        if (isComparison) {
            return recognizeComparisonSymbol(submission.single)
        }
        return if (singleDigit) {
            val strokes = submission.single
            val geometric = DigitRecognizer.recognizeSingleStroke(strokes, expected)?.toString()
            geometric ?: DigitRecognizer.normalize(
                DigitRecognizer.recognizeSimple(strokes, ('0'..'9').toSet()).symbol,
                expected,
            )
        } else {
            val allowed = if (expected.contains('/')) ('0'..'9').toSet() + setOf('/') else ('0'..'9').toSet()
            val simple = DigitRecognizer.recognizeSimple(submission.single, allowed).symbol
            DigitRecognizer.normalize(simple, expected)
        }
    }

    /** Reconoce símbolos de comparación dibujados como trazo simple. */
    private fun recognizeComparisonSymbol(strokes: List<List<InkPoint>>): String? {
        val points = strokes.flatten()
        if (points.size < 2) return null
        val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
        val w = (maxX - minX).coerceAtLeast(1f); val h = (maxY - minY).coerceAtLeast(1f)
        val start = points.first(); val end = points.last()
        // '=' : dos trazos horizontales o trazo ancho y bajo en altura relativa
        if (strokes.size >= 2 && h < w * 0.8f) return "="
        if (h < w * 0.35f) return "="
        // '<' o '>' por dirección de apertura
        val midY = (minY + maxY) / 2f
        val leftMid = points.minByOrNull { kotlin.math.abs(it.y - midY) + it.x }?.x ?: minX
        val rightMid = points.minByOrNull { kotlin.math.abs(it.y - midY) + (maxX - it.x) }?.x ?: maxX
        val opensRight = (rightMid - leftMid) > w * 0.3f && start.x < end.x
        val opensLeft = (rightMid - leftMid) > w * 0.3f && start.x > end.x
        return when {
            opensLeft && !opensRight -> ">"
            opensRight && !opensLeft -> "<"
            end.x > start.x -> "<"
            end.x < start.x -> ">"
            else -> null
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
        lastSubmission = null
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
        val activeEngine = engine
        val total = activeEngine?.totalCount() ?: 1
        val solved = activeEngine?.solvedCount() ?: total

        // 1. Persistencia durable (N dinámico)
        learningRecorder.completeLevel(levelId, totalExercises = total, exercisesSolved = solved)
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