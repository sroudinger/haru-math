package com.haru.math

import com.haru.math.domain.curriculum.CurriculumRepository
import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.curriculum.Operation
import com.haru.math.domain.model.AnswerMatcher
import com.haru.math.domain.math.FiveConditionEngine
import com.haru.math.domain.math.VisualKind
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.TemplateVariable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File

@RunWith(Parameterized::class)
class CurriculumSeedCoverageTest(
    private val globalLevel: Int,
) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "level={0}")
        fun levels(): List<Array<Any>> = (1..50).map { arrayOf<Any>(it) }

        private val seed: List<ExerciseTemplate> by lazy { loadTemplates() }

        private fun loadTemplates(): List<ExerciseTemplate> {
            val candidates = listOf(
                File("app/src/main/assets/curriculum/math_seed.json"),
                File("../app/src/main/assets/curriculum/math_seed.json"),
            )
            val file = candidates.firstOrNull { it.exists() }
                ?: error("math_seed.json not found from ${File(".").absolutePath}")
            val root = MiniJson.parse(file.readText()) as Map<String, Any?>
            val arr = root["exerciseTemplates"] as List<Map<String, Any?>>
            return arr.map { o ->
                val vars = ((o["variables"] as? List<*>) ?: emptyList<Any?>()).map { v ->
                    val vm = v as Map<String, Any?>
                    TemplateVariable(
                        name = vm["name"] as String,
                        min = (vm["min"] as Number).toInt(),
                        max = (vm["max"] as Number).toInt(),
                        expression = vm["expression"] as? String,
                    )
                }
                val tags = ((o["tags"] as? List<*>) ?: emptyList<Any?>()).map { it as String }
                ExerciseTemplate(
                    id = o["id"] as String,
                    unitId = (o["unitId"] as Number).toInt(),
                    levelNumber = (o["levelNumber"] as Number).toInt(),
                    operation = Operation.valueOf(o["operation"] as String),
                    promptTemplate = o["promptTemplate"] as String,
                    expectedTemplate = o["expectedTemplate"] as String,
                    visualKind = (o["visualKind"] as? String)?.let { VisualKind.valueOf(it) },
                    difficulty = (o["difficulty"] as? Number)?.toInt() ?: 1,
                    variables = vars,
                    tags = tags,
                    formulaId = o["formulaId"] as? String,
                )
            }
        }
    }

    @Test
    fun `nivel tiene N condiciones validas y es completable`() {
        val curriculum = CurriculumRepository()
        val spec = curriculum.levelSpec(globalLevel)
        assertNotNull("spec missing for $globalLevel", spec)
        spec!!
        val levelId = spec.levelId

        val templates = seed.filter { it.unitId == levelId.unit && it.levelNumber == globalLevel }
        assertTrue("No templates for global level $globalLevel (unit=${levelId.unit})", templates.isNotEmpty())

        val engine = FiveConditionEngine(templates, levelId, maxConditions = spec.exercisesRequired)
        val n = engine.totalCount()
        assertTrue("N must be >=1 for level $globalLevel", n >= 1)
        assertTrue("N must be <=${spec.exercisesRequired} for level $globalLevel (got $n)", n <= spec.exercisesRequired)
        if (spec.nodeType == com.haru.math.domain.curriculum.NodeType.CHEST_BOSS) {
            assertEquals("Chest level $globalLevel must have 8 conditions", 8, n)
        }

        var guard = 0
        while (!engine.isLevelComplete() && guard < 400) {
            guard++
            val current = engine.current() ?: break
            assertFalse("blank expected on $globalLevel", current.expectedResult.isBlank())
            assertTrue(
                "expected not self-matching at level $globalLevel: ${current.expectedResult}",
                AnswerMatcher.matches(current.expectedResult, current.expectedResult, setOf(current.expectedResult))
            )
            assertNotNull("visual null at level $globalLevel", current.visualSpec)
            engine.onCorrect()
        }
        assertTrue("Level $globalLevel did not complete (N=$n solved=${engine.solvedCount()})", engine.isLevelComplete())
        assertEquals("completed count mismatch on $globalLevel", n, engine.solvedCount())
    }
}

/** Tiny JSON parser for test-only seed loading (no Android/org.json dependency). */
private object MiniJson {
    fun parse(s: String): Any? = Parser(s).parseValue()

    private class Parser(private val s: String) {
        var i = 0
        fun skipWs() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun parseValue(): Any? {
            skipWs()
            return when (val c = s[i]) {
                '"' -> parseString()
                '{' -> parseObject()
                '[' -> parseArray()
                't' -> { i += 4; true }
                'f' -> { i += 5; false }
                'n' -> { i += 4; null }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '$c' at $i")
            }
        }
        fun parseString(): String {
            i++ // "
            val sb = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                if (c == '"') break
                if (c == '\\') {
                    when (val n = s[i++]) {
                        '"', '\\', '/' -> sb.append(n)
                        'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t'); 'b' -> sb.append('\b'); 'f' -> sb.append('\u000c')
                        'u' -> { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                        else -> sb.append(n)
                    }
                } else sb.append(c)
            }
            return sb.toString()
        }
        fun parseArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            i++ // [
            skipWs(); if (s[i] == ']') { i++; return list }
            while (true) {
                list += parseValue(); skipWs()
                if (s[i] == ',') { i++; continue }
                if (s[i] == ']') { i++; break }
                error("Bad array at $i")
            }
            return list
        }
        fun parseObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            i++ // {
            skipWs(); if (s[i] == '}') { i++; return map }
            while (true) {
                skipWs(); val key = parseString(); skipWs(); check(s[i++] == ':'); val v = parseValue(); map[key] = v
                skipWs()
                if (s[i] == ',') { i++; continue }
                if (s[i] == '}') { i++; break }
                error("Bad object at $i")
            }
            return map
        }
        fun parseNumber(): Number {
            val start = i
            while (i < s.length && s[i] in "-+0123456789.eE") i++
            val raw = s.substring(start, i)
            return if (raw.contains('.') || raw.contains('e') || raw.contains('E')) raw.toDouble() else raw.toLong()
        }
    }
}


class Unit1CurriculumRangeTest {
    private fun loadTemplates(): List<com.haru.math.domain.model.ExerciseTemplate> {
        val file = listOf(
            java.io.File("src/main/assets/curriculum/math_seed.json"),
            java.io.File("app/src/main/assets/curriculum/math_seed.json"),
        ).firstOrNull { it.exists() }
        val json = when {
            file != null -> file.readText()
            else -> {
                val stream = javaClass.classLoader?.getResourceAsStream("curriculum/math_seed.json")
                    ?: javaClass.classLoader?.getResourceAsStream("assets/curriculum/math_seed.json")
                    ?: error("math_seed.json not found in working dir or classpath")
                stream.bufferedReader().use { it.readText() }
            }
        }
        val root = MiniJson.parse(json) as Map<String, Any?>
        val arr = root["exerciseTemplates"] as List<Map<String, Any?>>
        return arr.map { o ->
            val vars = ((o["variables"] as? List<*>) ?: emptyList<Any?>()).map { v ->
                val vm = v as Map<String, Any?>
                com.haru.math.domain.model.TemplateVariable(
                    name = vm["name"] as String,
                    min = (vm["min"] as Number).toInt(),
                    max = (vm["max"] as Number).toInt(),
                    expression = vm["expression"] as? String,
                )
            }
            val tags = ((o["tags"] as? List<*>) ?: emptyList<Any?>()).map { it as String }
            com.haru.math.domain.model.ExerciseTemplate(
                id = o["id"] as String,
                unitId = (o["unitId"] as Number).toInt(),
                levelNumber = (o["levelNumber"] as Number).toInt(),
                operation = com.haru.math.domain.curriculum.Operation.valueOf(o["operation"] as String),
                promptTemplate = o["promptTemplate"] as String,
                expectedTemplate = o["expectedTemplate"] as String,
                visualKind = (o["visualKind"] as? String)?.let { com.haru.math.domain.math.VisualKind.valueOf(it) },
                difficulty = (o["difficulty"] as? Number)?.toInt() ?: 1,
                variables = vars,
                tags = tags,
                formulaId = o["formulaId"] as? String,
            )
        }
    }

    @org.junit.Test
    fun `nivel 1_1 solo 0 1 2 y nivel 1_2 solo 3 4 5`() {
        val templates = loadTemplates()
        val l1 = templates.filter { it.unitId == 1 && it.levelNumber == 1 }
        val l2 = templates.filter { it.unitId == 1 && it.levelNumber == 2 }
        assertTrue(l1.isNotEmpty()); assertTrue(l2.isNotEmpty())
        val v1 = l1.flatMap { t -> t.variables.filter { it.name == "count" }.flatMap { v -> listOf(v.min, v.max) } }
        val v2 = l2.flatMap { t -> t.variables.filter { it.name == "count" }.flatMap { v -> listOf(v.min, v.max) } }
        assertTrue("L1.1 must be within 0..2 but was $v1", v1.all { it in 0..2 })
        assertTrue("L1.2 must be within 3..5 but was $v2", v2.all { it in 3..5 })
        assertEquals(listOf(0,0,1,2), v1.sorted())
        assertEquals(listOf(3,5), v2.sorted())
    }
}

