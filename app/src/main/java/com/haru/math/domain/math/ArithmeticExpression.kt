package com.haru.math.domain.math

/**
 * Evaluador aritmético mínimo para las variables derivadas de una plantilla.
 *
 * Las plantillas del catálogo describen relaciones como `a + b`, `divisor * cociente`
 * o `max(0, a - b)` sin necesitar un motor de expresiones completo. Solo se admiten
 * enteros, sumas, restas, multiplicaciones, divisiones exactas, paréntesis y las
 * funciones `max`, `min` y `abs`. Cualquier expresión inválida devuelve `null`: la
 * capa que construye el ejercicio decide entonces caer al generador procedural.
 */
object ArithmeticExpression {

    fun evaluate(expression: String, variables: Map<String, Int>): Int? {
        val tokens = tokenize(expression) ?: return null
        val parser = Parser(tokens, variables)
        val value = parser.parseExpression() ?: return null
        if (!parser.atEnd()) return null
        if (value < Int.MIN_VALUE || value > Int.MAX_VALUE) return null
        return value.toInt()
    }

    private fun tokenize(expression: String): List<String>? {
        val tokens = mutableListOf<String>()
        var index = 0
        while (index < expression.length) {
            val char = expression[index]
            when {
                char.isWhitespace() -> index++
                char.isDigit() -> {
                    val start = index
                    while (index < expression.length && expression[index].isDigit()) index++
                    tokens += expression.substring(start, index)
                }
                char.isLetter() || char == '_' -> {
                    val start = index
                    while (index < expression.length &&
                        (expression[index].isLetterOrDigit() || expression[index] == '_')
                    ) {
                        index++
                    }
                    tokens += expression.substring(start, index)
                }
                char in "+-*/(),%" -> {
                    tokens += char.toString()
                    index++
                }
                else -> return null
            }
        }
        return tokens
    }

    private class Parser(
        private val tokens: List<String>,
        private val variables: Map<String, Int>,
    ) {
        private var position = 0

        fun atEnd(): Boolean = position >= tokens.size

        fun parseExpression(): Long? {
            var left = parseTerm() ?: return null
            while (!atEnd() && (peek() == "+" || peek() == "-")) {
                val operator = next()
                val right = parseTerm() ?: return null
                left = if (operator == "+") left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Long? {
            var left = parseFactor() ?: return null
            while (!atEnd() && (peek() == "*" || peek() == "/" || peek() == "%")) {
                val operator = next()
                val right = parseFactor() ?: return null
                when (operator) {
                    "*" -> left *= right
                    "/" -> {
                        if (right == 0L) return null
                        left /= right
                    }
                    "%" -> {
                        if (right == 0L) return null
                        left %= right
                    }
                }
            }
            return left
        }

        private fun parseFactor(): Long? {
            if (atEnd()) return null
            val token = next() ?: return null
            return when (token) {
                "+" -> parseFactor()
                "-" -> parseFactor()?.let { -it }
                "(" -> {
                    val value = parseExpression() ?: return null
                    if (next() != ")") return null
                    value
                }
                else -> when {
                    token.first().isDigit() -> token.toLongOrNull()
                    token.first().isLetter() || token.first() == '_' -> {
                        if (!atEnd() && peek() == "(") {
                            parseFunction(token)
                        } else {
                            variables[token]?.toLong()
                        }
                    }
                    else -> null
                }
            }
        }

        private fun parseFunction(name: String): Long? {
            if (next() != "(") return null
            val arguments = mutableListOf<Long>()
            if (peek() != ")") {
                arguments += parseExpression() ?: return null
                while (!atEnd() && peek() == ",") {
                    next()
                    arguments += parseExpression() ?: return null
                }
            }
            if (next() != ")") return null
            return when (name.lowercase()) {
                "max" -> arguments.maxOrNull()
                "min" -> arguments.minOrNull()
                "abs" -> arguments.firstOrNull()?.let { kotlin.math.abs(it) }
                else -> null
            }
        }

        private fun peek(): String? = tokens.getOrNull(position)

        private fun next(): String? = tokens.getOrNull(position).also { if (it != null) position++ }
    }
}
