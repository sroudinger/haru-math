package com.haru.math.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.haru.math.data.local.entity.ExerciseTemplateEntity
import com.haru.math.data.local.entity.FormulaStepEntity
import com.haru.math.data.local.entity.HaruReactionPresetEntity
import com.haru.math.data.local.entity.MathFormulaEntity
import com.haru.math.data.local.relation.MathFormulaWithSteps
import kotlinx.coroutines.flow.Flow

@Dao
interface MathFormulaDao {

    @Transaction
    @Query("SELECT * FROM math_formulas ORDER BY unit_id ASC, level_number ASC, id ASC")
    fun observeAll(): Flow<List<MathFormulaWithSteps>>

    @Transaction
    @Query(
        "SELECT * FROM math_formulas WHERE unit_id = :unitId AND level_number = :levelNumber " +
            "ORDER BY id ASC",
    )
    suspend fun findForLevel(unitId: Int, levelNumber: Int): List<MathFormulaWithSteps>

    @Query("SELECT * FROM math_formulas WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): MathFormulaEntity?

    @Upsert
    suspend fun upsertAll(formulas: List<MathFormulaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<FormulaStepEntity>)

    @Query("DELETE FROM formula_steps WHERE formula_id = :formulaId")
    suspend fun deleteStepsFor(formulaId: String)

    @Query("SELECT COUNT(*) FROM math_formulas")
    suspend fun count(): Int

    @Query("DELETE FROM math_formulas WHERE id = :id")
    suspend fun deleteById(id: String): Int

    /** Reemplaza los pasos de una fórmula de forma atómica. */
    @Transaction
    suspend fun replaceSteps(formulaId: String, steps: List<FormulaStepEntity>) {
        deleteStepsFor(formulaId)
        if (steps.isNotEmpty()) insertSteps(steps)
    }
}

@Dao
interface ExerciseTemplateDao {

    @Query("SELECT * FROM exercise_templates ORDER BY unit_id ASC, level_number ASC, id ASC")
    fun observeAll(): Flow<List<ExerciseTemplateEntity>>

    @Query(
        "SELECT * FROM exercise_templates WHERE unit_id = :unitId AND level_number = :levelNumber " +
            "ORDER BY difficulty ASC, id ASC",
    )
    suspend fun findForLevel(unitId: Int, levelNumber: Int): List<ExerciseTemplateEntity>

    @Upsert
    suspend fun upsertAll(templates: List<ExerciseTemplateEntity>)

    @Query("SELECT COUNT(*) FROM exercise_templates")
    suspend fun count(): Int
}

@Dao
interface HaruReactionPresetDao {

    @Query("SELECT * FROM haru_reaction_presets ORDER BY id ASC")
    fun observeAll(): Flow<List<HaruReactionPresetEntity>>

    @Query("SELECT * FROM haru_reaction_presets WHERE framing_mode = :mode AND is_active = 1")
    suspend fun findActiveByMode(mode: String): List<HaruReactionPresetEntity>

    @Upsert
    suspend fun upsertAll(presets: List<HaruReactionPresetEntity>)

    @Query("SELECT COUNT(*) FROM haru_reaction_presets")
    suspend fun count(): Int
}
