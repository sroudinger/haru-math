package com.haru.math.domain.model

/**
 * Niño o niña que usa Haru. El identificador lo genera la capa de aplicación;
 * el dominio solo valida invariantes y encapsula decisiones pedagógicas.
 */
data class Student(
    val id: String,
    val displayName: String,
    val age: Int,
    val preferredLanguage: String = "es",
    val avatarKey: String = "haru_default",
    val createdAt: Long,
    val isActive: Boolean = true,
) {
    init {
        require(id.isNotBlank()) { "El id del estudiante no puede estar vacío." }
        require(displayName.isNotBlank()) { "El nombre del estudiante no puede estar vacío." }
        require(age in 3..14) { "La edad debe estar entre 3 y 14 años." }
        require(preferredLanguage.isNotBlank()) { "El idioma preferido es obligatorio." }
    }

    /** Tono que Haru debe usar para este estudiante en un tema concreto. */
    fun resolveFramingMode(mastery: TopicMastery): FramingMode =
        FramingMode.resolve(
            age = age,
            mastery = mastery.calculateMastery(),
            consecutiveFailures = mastery.consecutiveFailures,
        )

    /** Un fallo repetido exige empatía antes de volver a explicar. */
    fun requiresEmpathy(mastery: TopicMastery): Boolean = mastery.requiresEmpathy()
}
