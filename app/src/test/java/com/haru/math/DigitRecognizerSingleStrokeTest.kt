package com.haru.math

import com.haru.math.graphics.DigitRecognizer
import com.haru.math.graphics.InkPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del reconocedor de dígitos:
 * - Trazo continuo (un solo movimiento sin levantar el dedo) para `4` y `5`.
 * - Normalización de respuestas infantiles (O→0, S→5 en contexto de un dígito).
 * - Respaldo geométrico para el cero (óvalo cerrado).
 */
class DigitRecognizerSingleStrokeTest {

    /** Interpola puntos equidistantes entre dos extremos. */
    private fun segment(from: InkPoint, to: InkPoint, points: Int): List<InkPoint> {
        if (points <= 0) return emptyList()
        return (0 until points).map { step ->
            val t = step.toFloat() / points
            InkPoint(
                x = from.x + (to.x - from.x) * t,
                y = from.y + (to.y - from.y) * t,
            )
        }
    }

    /**
     * Trazo continuo de un `4` dibujado sin levantar el dedo:
     * vertical descendente → horizontal a la derecha → diagonal de vuelta arriba-izquierda.
     */
    private fun continuousFour(): List<List<InkPoint>> =
        listOf(
            segment(InkPoint(30f, 0f), InkPoint(30f, 100f), 14) +
                segment(InkPoint(30f, 100f), InkPoint(80f, 100f), 14) +
                segment(InkPoint(80f, 100f), InkPoint(0f, 40f), 14),
        )

    /**
     * Trazo continuo de un `5` dibujado sin levantar el dedo:
     * barra superior izquierda→derecha → bajada por la izquierda → panza hacia la derecha.
     */
    private fun continuousFive(): List<List<InkPoint>> =
        listOf(
            segment(InkPoint(0f, 0f), InkPoint(60f, 0f), 12) +
                segment(InkPoint(60f, 0f), InkPoint(0f, 45f), 12) +
                segment(InkPoint(0f, 45f), InkPoint(55f, 80f), 16),
        )

    /** Óvalo cerrado vertical (la forma con la que un niño dibuja el cero). */
    private fun closedOval(): List<List<InkPoint>> {
        val points = mutableListOf<InkPoint>()
        val cx = 50f
        val cy = 50f
        val rx = 22f
        val ry = 40f
        repeat(64) { step ->
            val angle = 2.0 * Math.PI * step / 64.0
            points += InkPoint(
                x = (cx + rx * Math.cos(angle)).toFloat(),
                y = (cy + ry * Math.sin(angle)).toFloat(),
            )
        }
        return listOf(points)
    }

    @Test
    fun `reconoce el cuatro en un solo trazo continuo`() {
        assertEquals('4', DigitRecognizer.recognizeSingleStroke(continuousFour(), "4"))
    }

    @Test
    fun `reconoce el cinco en un solo trazo continuo`() {
        assertEquals('5', DigitRecognizer.recognizeSingleStroke(continuousFive(), "5"))
    }

    @Test
    fun `no inventa digitos sin patron geometrico definido`() {
        // El 3 no tiene patrón de trazo continuo: el reconocedor no debe adivinarlo.
        assertNull(DigitRecognizer.recognizeSingleStroke(continuousFive(), "3"))
    }

    @Test
    fun `descarta trazos demasiado cortos`() {
        val tiny = listOf(listOf(InkPoint(0f, 0f), InkPoint(2f, 2f), InkPoint(4f, 1f)))
        assertNull(DigitRecognizer.recognizeSingleStroke(tiny, "4"))
    }

    @Test
    fun `solo aplica al digito esperado`() {
        // Un 5 dibujado continuo no valida la condición del 4.
        assertNull(DigitRecognizer.recognizeSingleStroke(continuousFive(), "4"))
    }

    @Test
    fun `normaliza letras parecidas solo en contexto de un digito`() {
        assertEquals("0", DigitRecognizer.normalize("O", "0"))
        assertEquals("5", DigitRecognizer.normalize("S", "5"))
        assertEquals("1", DigitRecognizer.normalize("l", "1"))
        // Fuera de contexto de un solo dígito no reescribe letras.
        assertNull(DigitRecognizer.normalize("S", "12"))
        // Los dígitos reales pasan intactos.
        assertEquals("7", DigitRecognizer.normalize("7", "7"))
    }

    @Test
    fun `detecta el cero como ovalo cerrado aunque el reconocedor devuelva vacio`() {
        assertTrue(DigitRecognizer.isClosedOval(closedOval()))
        // Una línea abierta no es un óvalo.
        assertFalse(DigitRecognizer.isClosedOval(listOf(segment(InkPoint(0f, 0f), InkPoint(100f, 100f), 20))))
    }

    @Test
    fun `normalizeTyped reescribe miradas solo en contexto de un digito`() {
        assertEquals("0", DigitRecognizer.normalizeTyped("O", "0"))
        // En contexto multi-dígito no se reescriben letras ni se destruye el texto,
        // para no corromper fracciones, negativos ni números de dos cifras.
        assertEquals("S", DigitRecognizer.normalizeTyped("S", "12"))
        assertEquals("4B", DigitRecognizer.normalizeTyped("4B", "42"))
        assertEquals("1/2", DigitRecognizer.normalizeTyped("1/2", "1/2"))
    }

    @Test
    fun `recognizeSimple devuelve respaldo para trazos simples`() {
        // Trazo vertical alto y estrecho → 1.
        val vertical = listOf(
            segment(InkPoint(50f, 0f), InkPoint(50f, 200f), 30),
        )
        assertEquals("1", DigitRecognizer.recognizeSimple(vertical, ('0'..'9').toSet()).symbol)

        // Óvalo cerrado → 0.
        assertEquals("0", DigitRecognizer.recognizeSimple(closedOval(), ('0'..'9').toSet()).symbol)

        // Trazo vacío → sin símbolo.
        assertEquals("", DigitRecognizer.recognizeSimple(emptyList(), ('0'..'9').toSet()).symbol)
    }
}
