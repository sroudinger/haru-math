package com.haru.math.graphics

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Normalización de candidatos "parecidos a dígitos" y respaldo geométrico para el cero.
 *
 * Los niños escriben con el dedo y los motores de tinta digital suelen devolver la
 * letra que se parece al número (O por 0, S por 5, B por 8...). Este objeto se aplica
 * en la frontera del reconocedor, así que funciona igual con las plantillas locales,
 * con un futuro ML Kit Digital Ink y con el campo de texto.
 *
 * Incluye detección geométrica de trazo continuo para 4 y 5 (single-stroke variants)
 * usados en ejercicios single_digit donde el niño no levanta el dedo.
 */
object DigitRecognizer {

    /** Cuarto de vuelta en radianes (45°): umbral de cambio de dirección. */
    private val QUARTER_TURN: Double = kotlin.math.PI / 4.0

    /** Equivalencias visuales que un niño dibuja y un OCR interpreta como letra. */
    private val lookalikes = mapOf(
        'O' to '0', 'o' to '0',
        'I' to '1', 'l' to '1',
        'Z' to '2', 'z' to '2',
        'E' to '3', '€' to '3',
        'A' to '4', 'H' to '4', '+' to '4',
        'S' to '5', 's' to '5', '$' to '5',
        'b' to '6', 'G' to '6',
        'T' to '7', '/' to '7', '?' to '7',
        'B' to '8', '&' to '8',
        'g' to '9', 'q' to '9', 'P' to '9',
    )

    /** Patrones geométricos de trazo continuo para 4 y 5 (un solo trazo, sin levantar). */
    private val singleStrokePatterns = mapOf(
        '4' to SingleStrokePattern(
            minStrokes = 1,
            maxStrokes = 2,
            minDirectionChanges = 2,
            description = "vertical down, horizontal right, diagonal up-left"
        ),
        '5' to SingleStrokePattern(
            minStrokes = 1,
            maxStrokes = 2,
            minDirectionChanges = 2,
            description = "horizontal left, vertical down, curve right"
        ),
    )

    private data class SingleStrokePattern(
        val minStrokes: Int,
        val maxStrokes: Int,
        val minDirectionChanges: Int,
        val description: String,
    )

    private fun singleDigitContext(expected: String?): Boolean =
        expected?.length == 1 && expected[0].isDigit()

    /**
     * Convierte el símbolo devuelto por el reconocedor a un dígito.
     * Solo se reescriben letras cuando el ejercicio espera un único dígito,
     * para no romper fracciones, negativos ni números de varias cifras.
     */
    fun normalize(candidate: String?, expected: String?): String? {
        val raw = candidate?.trim()?.take(8) ?: return null
        if (raw.length == 1) {
            val char = raw[0]
            if (char.isDigit()) return char.toString()
            return if (singleDigitContext(expected)) lookalikes[char]?.toString() else null
        }
        val digits = raw.filter { it.isDigit() }
        return digits.ifBlank { null }
    }

    /** Igual que [normalize], pero para lo que el niño escribe en el campo de texto. */
    fun normalizeTyped(value: String, expected: String?): String {
        if (!singleDigitContext(expected)) return value.take(8)
        return value.take(8).map { char ->
            when {
                char.isDigit() -> char
                else -> lookalikes[char] ?: char
            }
        }.joinToString("")
    }

    /**
     * Detección geométrica de respaldo: un trazo cerrado con proporción de óvalo
     * vertical se acepta como cero aunque el reconocedor principal devuelva vacío.
     */
    fun isClosedOval(strokes: List<List<InkPoint>>): Boolean {
        val points = strokes.flatten().filter {
            it.x.isFinite() && it.y.isFinite() && kotlin.math.abs(it.x) < 1e6f && kotlin.math.abs(it.y) < 1e6f
        }
        if (points.size < 8) return false

        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val width = maxX - minX
        val height = maxY - minY
        if (width < 12f || height < 12f) return false

        val aspect = width / height
        if (aspect !in 0.30f..1.45f) return false

        val closure = hypot(points.first().x - points.last().x, points.first().y - points.last().y)
        if (closure > max(width, height) * 0.40f) return false

        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        // Un óvalo cerrado reparte puntos por los cuatro cuadrantes (con tolerancia).
        val occupied = points.map { (it.x < centerX) to (it.y < centerY) }.toSet()
        return occupied.size >= 3
    }

    /**
     * Reconocimiento geométrico de trazo continuo para single_digit.
     * Devuelve el dígito reconocido ('4' o '5') si el patrón coincide,
     * o null si no se puede determinar.
     *
     * Se usa cuando [normalize] devuelve null pero el niño dibujó en un solo gesto.
     */
    fun recognizeSingleStroke(strokes: List<List<InkPoint>>, expected: String?): Char? {
        val expectedDigit = expected?.firstOrNull()?.let { if (it.isDigit()) it else null } ?: return null
        val pattern = singleStrokePatterns[expectedDigit] ?: return null

        // Filtrar puntos válidos
        val allPoints = strokes.flatten().filter {
            it.x.isFinite() && it.y.isFinite() && kotlin.math.abs(it.x) < 1e6f && kotlin.math.abs(it.y) < 1e6f
        }
        if (allPoints.size < 10) return null // muy pocos puntos

        // Unificar en un solo trazo ordenado por tiempo (aproximado por índice)
        val unifiedStroke = if (strokes.size == 1) {
            strokes[0]
        } else {
            // Múltiples trazos: concatenar en orden (heurística: el más largo primero)
            strokes.sortedByDescending { it.size }.flatten()
        }
        if (unifiedStroke.size < 10) return null

        // Verificar cambios de dirección significativos
        val directionChanges = countDirectionChanges(unifiedStroke)
        if (directionChanges < pattern.minDirectionChanges) return null

        // Verificar bbox razonable
        val minX = unifiedStroke.minOf { it.x }
        val maxX = unifiedStroke.maxOf { it.x }
        val minY = unifiedStroke.minOf { it.y }
        val maxY = unifiedStroke.maxOf { it.y }
        val width = maxX - minX
        val height = maxY - minY
        if (width < 15f || height < 15f) return null

        // Heurísticas específicas por dígito
        return when (expectedDigit) {
            '4' -> recognizeFour(unifiedStroke, width, height)
            '5' -> recognizeFive(unifiedStroke, width, height)
            else -> null
        }
    }

    private fun countDirectionChanges(stroke: List<InkPoint>): Int {
        if (stroke.size < 3) return 0
        var changes = 0
        for (i in 1 until stroke.size - 1) {
            val p0 = stroke[i - 1]
            val p1 = stroke[i]
            val p2 = stroke[i + 1]
            val angle1: Double = atan2((p1.y - p0.y).toDouble(), (p1.x - p0.x).toDouble())
            val angle2: Double = atan2((p2.y - p1.y).toDouble(), (p2.x - p1.x).toDouble())
            val diff: Double = kotlin.math.abs(angle2 - angle1)
            val normalizedDiff: Double = if (diff > kotlin.math.PI) 2.0 * kotlin.math.PI - diff else diff
            if (normalizedDiff > QUARTER_TURN) { // > 45 grados
                changes++
            }
        }
        return changes
    }

    /** Reconoce el '4' en trazo continuo: vertical bajada + horizontal derecha + diagonal subida-izq. */
    private fun recognizeFour(stroke: List<InkPoint>, width: Float, height: Float): Char? {
        val start = stroke.first()
        val end = stroke.last()
        val midIdx = stroke.size / 2
        val mid = stroke[midIdx]

        // Inicio arriba, final arriba-izquierda (o medio)
        val startsTop = start.y < mid.y
        val endsLeftOfStart = end.x < start.x + width * 0.3f
        val goesDownThenRightThenUp = stroke.any { it.y > start.y + height * 0.4 } &&
            stroke.any { it.x > start.x + width * 0.4 } &&
            stroke.any { it.y < mid.y }

        if (startsTop && endsLeftOfStart && goesDownThenRightThenUp) return '4'
        return null
    }

    /** Reconoce el '5' en trazo continuo: horizontal izquierda + vertical bajada + curva derecha. */
    private fun recognizeFive(stroke: List<InkPoint>, width: Float, height: Float): Char? {
        val start = stroke.first()
        val end = stroke.last()

        // Inicio izquierda, final derecha-abajo
        val startsLeft = start.x < end.x
        val goesRightThenDownThenRight = stroke.any { it.x > start.x + width * 0.5 } &&
            stroke.any { it.y > start.y + height * 0.4 } &&
            stroke.any { it.x > start.x + width * 0.7 }

        // Alternativa: horizontal superior + vertical + curva (estilo escolar)
        val hasTopHorizontal = stroke.take(stroke.size / 3).any { it.y < start.y + height * 0.25 }
        val hasVerticalDown = stroke.any { it.y > start.y + height * 0.5 }
        val hasBottomCurve = stroke.drop(stroke.size * 2 / 3).any { it.x > start.x + width * 0.6 }

        if ((startsLeft && goesRightThenDownThenRight) || (hasTopHorizontal && hasVerticalDown && hasBottomCurve)) return '5'
        return null
    }

    /**
     * Reconocimiento simple de un solo trazo (para compatibilidad con código existente).
     * Devuelve el símbolo reconocido y confianza básica.
     */
    data class SimpleRecognition(
        val symbol: String,
        val confidence: Float = 0.8f,
    )

    fun recognizeSimple(strokes: List<List<InkPoint>>, allowedDigits: Set<Char>): SimpleRecognition {
        val allPoints = strokes.flatten().filter {
            it.x.isFinite() && it.y.isFinite() && kotlin.math.abs(it.x) < 1e6f && kotlin.math.abs(it.y) < 1e6f
        }
        if (allPoints.isEmpty()) return SimpleRecognition("", 0f)

        // Heurística simple: bounding box aspect ratio
        val minX = allPoints.minOf { it.x }
        val maxX = allPoints.maxOf { it.x }
        val minY = allPoints.minOf { it.y }
        val maxY = allPoints.maxOf { it.y }
        val width = maxX - minX
        val height = maxY - minY

        // Cero: óvalo cerrado
        if (isClosedOval(strokes)) return SimpleRecognition("0", 0.85f)

        // Uno: trazo vertical simple
        if (height > width * 2.5f) return SimpleRecognition("1", 0.8f)

        // Siete: trazo horizontal + diagonal
        if (strokes.size == 1 && width > height * 1.5f) return SimpleRecognition("7", 0.7f)

        val start = allPoints.first()
        val end = allPoints.last()
        val midBand = allPoints.filter { it.y in (minY + height * 0.35f)..(minY + height * 0.65f) }
        val hasLeftMid = midBand.any { it.x < minX + width * 0.35f }
        val hasRightMid = midBand.any { it.x > minX + width * 0.65f }
        val hasRightTop = allPoints.any { it.x > minX + width * 0.65f && it.y < minY + height * 0.4f }
        val endsBottomRight = end.x > minX + width * 0.45f && end.y > minY + height * 0.7f
        val endsBottomLeft = end.x < minX + width * 0.55f && end.y > minY + height * 0.7f

        // '2': termina abajo-derecha y cruza hacia la izquierda en la parte media/baja
        val crossesLeft = allPoints.any { it.x < minX + width * 0.60f && it.y > minY + height * 0.25f && it.y < minY + height * 0.95f }
        val hasBottomBase = allPoints.any { it.y > minY + height * 0.75f && it.x > minX + width * 0.45f }
        val wentDownRightSide = allPoints.any { it.x > minX + width * 0.55f && it.y > minY + height * 0.15f && it.y < minY + height * 0.65f }
        if (endsBottomRight && hasBottomBase && crossesLeft && (wentDownRightSide || start.y < minY + height * 0.55f)) {
            return SimpleRecognition("2", 0.72f)
        }
        // '3': abierto a la derecha con dos lóbulos
        if (endsBottomRight && hasRightMid && !hasLeftMid && start.y < minY + height * 0.35f) {
            return SimpleRecognition("3", 0.68f)
        }
        // '5': arranca arriba-derecha/izq y termina abajo-derecha con barriga derecha
        if (endsBottomRight && hasRightMid && start.x > minX + width * 0.4f && !hasRightTop) {
            return SimpleRecognition("5", 0.66f)
        }
        // '6': termina abajo con curva/lazo izquierdo
        if (end.y > minY + height * 0.6f && hasLeftMid && !endsBottomRight) {
            return SimpleRecognition("6", 0.66f)
        }
        // '9': lazo arriba y termina abajo
        if (start.x > minX + width * 0.4f && end.y > minY + height * 0.7f && !endsBottomRight) {
            return SimpleRecognition("9", 0.66f)
        }
        // '8': cerrado/alto con ocupación en ambos lados
        val aspect = if (height == 0f) 1f else width / height
        if (aspect in 0.45f..1.1f && hasLeftMid && hasRightMid) {
            return SimpleRecognition("8", 0.62f)
        }

        // Por defecto: devolver el primer dígito permitido como fallback
        val fallback = allowedDigits.firstOrNull()?.toString() ?: "0"
        return SimpleRecognition(fallback, 0.5f)
    }
}