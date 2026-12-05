package com.haru.math.domain.repository

import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.HaruReactionPreset
import com.haru.math.domain.model.MathFormula
import kotlinx.coroutines.flow.Flow

/** Presets de reacción editables por la familia. */
interface HaruReactionRepository {
    fun observeAll(): Flow<List<HaruReactionPreset>>
    suspend fun findByMode(mode: String): List<HaruReactionPreset>
    suspend fun upsertAll(presets: List<HaruReactionPreset>)
    suspend fun count(): Int
}

/** Catálogo matemático offline: fórmulas y plantillas de ejercicios. */
interface CurriculumCatalogRepository {
    fun observeFormulas(): Flow<List<MathFormula>>
    fun observeTemplates(): Flow<List<ExerciseTemplate>>
    suspend fun formulasFor(unitId: Int, levelNumber: Int): List<MathFormula>
    suspend fun templatesFor(unitId: Int, levelNumber: Int): List<ExerciseTemplate>
    suspend fun formulaCount(): Int
    suspend fun templateCount(): Int
}
