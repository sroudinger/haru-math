package com.haru.math.data.local.seed

import android.content.Context
import androidx.room.withTransaction
import com.haru.math.data.local.HaruDatabase
import com.haru.math.data.local.entity.ExerciseTemplateEntity
import com.haru.math.data.local.entity.FormulaStepEntity
import com.haru.math.data.local.entity.HaruReactionPresetEntity
import com.haru.math.data.local.entity.MathFormulaEntity
import com.haru.math.domain.curriculum.Operation
import com.haru.math.domain.model.FramingMode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Resultado de una siembra idempotente del catálogo. */
data class SeedResult(
    val formulas: Int,
    val steps: Int,
    val templates: Int,
    val presets: Int,
)

/**
 * Siembra el catálogo matemático offline desde `assets/curriculum/math_seed.json`.
 *
 * Es idempotente: los identificadores son estables, los pasos se reemplazan por
 * fórmula y las plantillas/presets se hacen upsert. Ejecutar dos veces no duplica.
 */
class CurriculumSeeder(
    private val context: Context,
    private val database: HaruDatabase,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    suspend fun seedFromAssets(assetPath: String = ASSET_PATH): SeedResult {
        val raw = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        return seed(raw)
    }

    suspend fun seed(rawJson: String): SeedResult = database.withTransaction {
        val seed = json.decodeFromString<CurriculumSeedDto>(rawJson)

        val formulaEntities = seed.formulas.map { it.toEntity() }
        database.mathFormulaDao().upsertAll(formulaEntities)

        seed.formulas.forEach { formula ->
            val steps = formula.steps.map { step ->
                FormulaStepEntity(
                    formulaId = formula.id,
                    order = step.order,
                    instruction = step.instruction,
                    expression = step.expression,
                )
            }
            database.mathFormulaDao().replaceSteps(formula.id, steps)
        }

        val templateEntities = seed.exerciseTemplates.map { it.toEntity() }
        database.exerciseTemplateDao().upsertAll(templateEntities)

        val presetEntities = seed.reactionPresets.map { it.toEntity() }
        database.haruReactionPresetDao().upsertAll(presetEntities)

        SeedResult(
            formulas = formulaEntities.size,
            steps = seed.formulas.sumOf { it.steps.size },
            templates = templateEntities.size,
            presets = presetEntities.size,
        )
    }

    private fun FormulaSeedDto.toEntity(): MathFormulaEntity = MathFormulaEntity(
        id = id,
        unitId = unitId,
        levelNumber = levelNumber,
        operation = parseOperation(operation),
        title = title,
        expression = expression,
        description = description,
        tags = tags,
    )

    private fun TemplateSeedDto.toEntity(): ExerciseTemplateEntity = ExerciseTemplateEntity(
        id = id,
        unitId = unitId,
        levelNumber = levelNumber,
        operation = parseOperation(operation),
        promptTemplate = promptTemplate,
        expectedTemplate = expectedTemplate,
        visualKind = visualKind,
        difficulty = difficulty,
        variablesJson = json.encodeToString(variables),
        tags = tags,
        formulaId = formulaId,
    )

    private fun ReactionSeedDto.toEntity(): HaruReactionPresetEntity = HaruReactionPresetEntity(
        id = id,
        emotion = emotion,
        framingMode = parseFramingMode(framingMode),
        phrase = phrase,
        minMastery = minMastery,
        maxMastery = maxMastery,
        isActive = isActive,
    )

    private fun parseOperation(raw: String): String =
        Operation.valueOf(raw).name

    private fun parseFramingMode(raw: String): String =
        FramingMode.valueOf(raw).name

    private companion object {
        const val ASSET_PATH = "curriculum/math_seed.json"
    }
}

@Serializable
private data class CurriculumSeedDto(
    val version: Int = 1,
    val formulas: List<FormulaSeedDto> = emptyList(),
    val exerciseTemplates: List<TemplateSeedDto> = emptyList(),
    val reactionPresets: List<ReactionSeedDto> = emptyList(),
)

@Serializable
private data class FormulaSeedDto(
    val id: String,
    val unitId: Int,
    val levelNumber: Int,
    val operation: String,
    val title: String,
    val expression: String,
    val description: String,
    val tags: List<String> = emptyList(),
    val steps: List<FormulaStepSeedDto> = emptyList(),
)

@Serializable
private data class FormulaStepSeedDto(
    val order: Int,
    val instruction: String,
    val expression: String = "",
)

@Serializable
private data class TemplateSeedDto(
    val id: String,
    val unitId: Int,
    val levelNumber: Int,
    val operation: String,
    val promptTemplate: String,
    val expectedTemplate: String,
    val visualKind: String? = null,
    val difficulty: Int = 1,
    val variables: List<TemplateVariableSeedDto> = emptyList(),
    val tags: List<String> = emptyList(),
    val formulaId: String? = null,
)

@Serializable
private data class TemplateVariableSeedDto(
    val name: String,
    val min: Int,
    val max: Int,
    val expression: String? = null,
)

@Serializable
private data class ReactionSeedDto(
    val id: String,
    val emotion: String,
    val framingMode: String,
    val phrase: String,
    @SerialName("minMastery") val minMastery: Double = 0.0,
    @SerialName("maxMastery") val maxMastery: Double = 1.0,
    val isActive: Boolean = true,
)
