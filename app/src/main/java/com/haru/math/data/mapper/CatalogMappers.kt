package com.haru.math.data.mapper

import com.haru.math.data.local.entity.ExerciseTemplateEntity
import com.haru.math.data.local.entity.FormulaStepEntity
import com.haru.math.data.local.entity.HaruReactionPresetEntity
import com.haru.math.data.local.entity.MathFormulaEntity
import com.haru.math.data.local.relation.MathFormulaWithSteps
import com.haru.math.domain.curriculum.Operation
import com.haru.math.domain.math.VisualKind
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.FramingMode
import com.haru.math.domain.model.HaruReactionPreset
import com.haru.math.domain.model.MathFormula
import com.haru.math.domain.model.TemplateVariable
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val variablesJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class TemplateVariableDto(
    val name: String,
    val min: Int,
    val max: Int,
    val expression: String? = null,
)

fun MathFormulaWithSteps.toDomain(): MathFormula = MathFormula(
    id = formula.id,
    unitId = formula.unitId,
    levelNumber = formula.levelNumber,
    operation = formula.operation.toOperation(),
    title = formula.title,
    expression = formula.expression,
    description = formula.description,
    tags = formula.tags,
    steps = steps.map { it.toDomain() },
)

fun MathFormulaEntity.toDomain(steps: List<FormulaStepEntity>): MathFormula = MathFormula(
    id = id,
    unitId = unitId,
    levelNumber = levelNumber,
    operation = operation.toOperation(),
    title = title,
    expression = expression,
    description = description,
    tags = tags,
    steps = steps.map { it.toDomain() },
)

fun FormulaStepEntity.toDomain() = com.haru.math.domain.model.FormulaStep(
    order = order,
    instruction = instruction,
    expression = expression,
)

fun MathFormula.toEntity(): MathFormulaEntity = MathFormulaEntity(
    id = id,
    unitId = unitId,
    levelNumber = levelNumber,
    operation = operation.name,
    title = title,
    expression = expression,
    description = description,
    tags = tags,
)

fun MathFormula.stepEntities(): List<FormulaStepEntity> = steps.map { step ->
    FormulaStepEntity(
        formulaId = id,
        order = step.order,
        instruction = step.instruction,
        expression = step.expression,
    )
}

fun ExerciseTemplateEntity.toDomain(): ExerciseTemplate = ExerciseTemplate(
    id = id,
    unitId = unitId,
    levelNumber = levelNumber,
    operation = operation.toOperation(),
    promptTemplate = promptTemplate,
    expectedTemplate = expectedTemplate,
    visualKind = visualKind?.let { runCatching { VisualKind.valueOf(it) }.getOrNull() },
    difficulty = difficulty,
    variables = decodeVariables(variablesJson),
    tags = tags,
    formulaId = formulaId,
)

fun ExerciseTemplate.toEntity(): ExerciseTemplateEntity = ExerciseTemplateEntity(
    id = id,
    unitId = unitId,
    levelNumber = levelNumber,
    operation = operation.name,
    promptTemplate = promptTemplate,
    expectedTemplate = expectedTemplate,
    visualKind = visualKind?.name,
    difficulty = difficulty,
    variablesJson = encodeVariables(variables),
    tags = tags,
    formulaId = formulaId,
)

fun HaruReactionPresetEntity.toDomain(): HaruReactionPreset = HaruReactionPreset(
    id = id,
    emotion = emotion,
    framingMode = FramingMode.valueOf(framingMode),
    phrase = phrase,
    minMastery = minMastery,
    maxMastery = maxMastery,
    isActive = isActive,
)

fun HaruReactionPreset.toEntity(): HaruReactionPresetEntity = HaruReactionPresetEntity(
    id = id,
    emotion = emotion,
    framingMode = framingMode.name,
    phrase = phrase,
    minMastery = minMastery,
    maxMastery = maxMastery,
    isActive = isActive,
)

private fun String.toOperation(): Operation =
    runCatching { Operation.valueOf(this) }.getOrDefault(Operation.COUNT)

private fun decodeVariables(raw: String): List<TemplateVariable> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        variablesJson.decodeFromString<List<TemplateVariableDto>>(raw)
            .map { TemplateVariable(it.name, it.min, it.max, it.expression) }
    }.getOrDefault(emptyList())
}

private fun encodeVariables(variables: List<TemplateVariable>): String =
    variablesJson.encodeToString(
        variables.map { TemplateVariableDto(it.name, it.min, it.max, it.expression) },
    )
