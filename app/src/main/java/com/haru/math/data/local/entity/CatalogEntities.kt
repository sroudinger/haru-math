package com.haru.math.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "haru_reaction_presets")
data class HaruReactionPresetEntity(
    @PrimaryKey val id: String,
    val emotion: String,
    @ColumnInfo(name = "framing_mode") val framingMode: String,
    val phrase: String,
    @ColumnInfo(name = "min_mastery") val minMastery: Double,
    @ColumnInfo(name = "max_mastery") val maxMastery: Double,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
)

@Entity(
    tableName = "math_formulas",
    indices = [Index(value = ["unit_id", "level_number"]), Index("operation")],
)
data class MathFormulaEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "unit_id") val unitId: Int,
    @ColumnInfo(name = "level_number") val levelNumber: Int,
    val operation: String,
    val title: String,
    val expression: String,
    val description: String,
    val tags: List<String>,
)

@Entity(
    tableName = "formula_steps",
    primaryKeys = ["formula_id", "step_order"],
    foreignKeys = [
        ForeignKey(
            entity = MathFormulaEntity::class,
            parentColumns = ["id"],
            childColumns = ["formula_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("formula_id")],
)
data class FormulaStepEntity(
    @ColumnInfo(name = "formula_id") val formulaId: String,
    @ColumnInfo(name = "step_order") val order: Int,
    val instruction: String,
    val expression: String,
)

@Entity(
    tableName = "exercise_templates",
    foreignKeys = [
        ForeignKey(
            entity = MathFormulaEntity::class,
            parentColumns = ["id"],
            childColumns = ["formula_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["unit_id", "level_number"]), Index("formula_id")],
)
data class ExerciseTemplateEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "unit_id") val unitId: Int,
    @ColumnInfo(name = "level_number") val levelNumber: Int,
    val operation: String,
    @ColumnInfo(name = "prompt_template") val promptTemplate: String,
    @ColumnInfo(name = "expected_template") val expectedTemplate: String,
    @ColumnInfo(name = "visual_kind") val visualKind: String?,
    val difficulty: Int,
    @ColumnInfo(name = "variables_json") val variablesJson: String,
    val tags: List<String>,
    @ColumnInfo(name = "formula_id") val formulaId: String?,
)
