package com.haru.math.data.repository

import com.haru.math.data.local.dao.ExerciseTemplateDao
import com.haru.math.data.local.dao.HaruReactionPresetDao
import com.haru.math.data.local.dao.MathFormulaDao
import com.haru.math.data.mapper.toDomain
import com.haru.math.data.mapper.toEntity
import com.haru.math.domain.model.ExerciseTemplate
import com.haru.math.domain.model.HaruReactionPreset
import com.haru.math.domain.model.MathFormula
import com.haru.math.domain.repository.CurriculumCatalogRepository
import com.haru.math.domain.repository.HaruReactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomHaruReactionRepository(
    private val dao: HaruReactionPresetDao,
) : HaruReactionRepository {

    override fun observeAll(): Flow<List<HaruReactionPreset>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun findByMode(mode: String): List<HaruReactionPreset> =
        dao.findActiveByMode(mode).map { it.toDomain() }

    override suspend fun upsertAll(presets: List<HaruReactionPreset>) =
        dao.upsertAll(presets.map { it.toEntity() })

    override suspend fun count(): Int = dao.count()
}

class RoomCurriculumCatalogRepository(
    private val formulaDao: MathFormulaDao,
    private val templateDao: ExerciseTemplateDao,
) : CurriculumCatalogRepository {

    override fun observeFormulas(): Flow<List<MathFormula>> =
        formulaDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeTemplates(): Flow<List<ExerciseTemplate>> =
        templateDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun formulasFor(unitId: Int, levelNumber: Int): List<MathFormula> =
        formulaDao.findForLevel(unitId, levelNumber).map { it.toDomain() }

    override suspend fun templatesFor(unitId: Int, levelNumber: Int): List<ExerciseTemplate> =
        templateDao.findForLevel(unitId, levelNumber).map { it.toDomain() }

    override suspend fun formulaCount(): Int = formulaDao.count()

    override suspend fun templateCount(): Int = templateDao.count()
}
