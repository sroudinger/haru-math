package com.haru.math.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.haru.math.data.local.entity.FormulaStepEntity
import com.haru.math.data.local.entity.MathFormulaEntity

/** Relación 1:N entre una fórmula y sus pasos, resuelta por Room. */
data class MathFormulaWithSteps(
    @Embedded val formula: MathFormulaEntity,
    @Relation(parentColumn = "id", entityColumn = "formula_id")
    val steps: List<FormulaStepEntity>,
)
