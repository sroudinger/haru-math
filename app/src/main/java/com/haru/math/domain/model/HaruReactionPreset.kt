package com.haru.math.domain.model

/** Reacción de Haru almacenada como preset editable por la familia. */
data class HaruReactionPreset(
    val id: String,
    val emotion: String,
    val framingMode: FramingMode,
    val phrase: String,
    val minMastery: Double = 0.0,
    val maxMastery: Double = 1.0,
    val isActive: Boolean = true,
) {
    init {
        require(id.isNotBlank()) { "El id del preset es obligatorio." }
        require(emotion.isNotBlank()) { "La emoción es obligatoria." }
        require(phrase.isNotBlank()) { "La frase es obligatoria." }
        require(minMastery in 0.0..1.0) { "minMastery debe estar entre 0 y 1." }
        require(maxMastery in 0.0..1.0) { "maxMastery debe estar entre 0 y 1." }
        require(minMastery <= maxMastery) { "minMastery no puede superar maxMastery." }
    }

    fun matches(mode: FramingMode, mastery: Double): Boolean =
        isActive && framingMode == mode && mastery in minMastery..maxMastery
}
