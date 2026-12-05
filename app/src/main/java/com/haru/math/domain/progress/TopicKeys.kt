package com.haru.math.domain.progress

import com.haru.math.domain.curriculum.LevelId
import com.haru.math.domain.curriculum.Operation

/** Identidad local única mientras la app no soporte varios perfiles. */
object LearningIdentity {
    const val LOCAL_STUDENT_ID = "local-student"
}

/**
 * Clave estable de maestría. Incluye unidad y nivel local para que el mapa pueda
 * mostrar el porcentaje real de cada nodo y no el agregado de toda la operación.
 */
object TopicKeys {
    fun forLevel(levelId: LevelId, operation: Operation): String =
        "u${levelId.unit}l${levelId.level}-${operation.name.lowercase()}"
}
