package com.haru.math.domain.model

/**
 * Comparación pura de respuestas infantiles.
 *
 * Acepta diferencias de formato (` 1 / 2 `, `−3`, `×`) y fracciones equivalentes
 * (`2/4` = `1/2`). La usan tanto el intento persistido como las plantillas del
 * catálogo, para que la regla de corrección sea una sola en todo el dominio.
 */
object AnswerMatcher {

    fun matches(
        rawAnswer: String,
        expectedAnswer: String,
        acceptedAnswers: Set<String> = emptySet(),
    ): Boolean {
        val candidate = normalize(rawAnswer)
        if (candidate.isBlank()) return false
        return (acceptedAnswers + expectedAnswer).any { accepted ->
            val normalized = normalize(accepted)
            candidate == normalized || fractionsEquivalent(candidate, normalized)
        }
    }

    fun normalize(raw: String): String = raw
        .trim()
        .lowercase()
        .replace('−', '-')
        .replace('×', 'x')
        .replace('÷', '/')
        .replace('⁄', '/')
        .replace(" ", "")
        .replace(',', '.')

    /** `2/4` y `1/2` representan la misma cantidad. */
    fun fractionsEquivalent(a: String, b: String): Boolean {
        val left = parseFraction(a) ?: return false
        val right = parseFraction(b) ?: return false
        return left.first * right.second == right.first * left.second
    }

    private fun parseFraction(value: String): Pair<Long, Long>? {
        val parts = value.split('/')
        if (parts.size != 2) return null
        val numerator = parts[0].toLongOrNull() ?: return null
        val denominator = parts[1].toLongOrNull() ?: return null
        if (denominator == 0L) return null
        return numerator to denominator
    }
}
