package com.haru.math.data.repository

import com.haru.math.data.local.dao.LessonSessionDao
import com.haru.math.domain.progress.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Progreso del mapa respaldado por Room.
 *
 * No crea una tabla nueva: una lección terminada ya queda registrada como
 * `LessonSession.completedAt != null` y `exercisesSolved >= exercisesTotal`.
 * A partir de esas filas se derivan los nodos completados del currículo. Así el
 * progreso sobrevive reinicios y comparte la misma fuente que los intentos y la
 * maestría.
 *
 * [markComplete] mantiene una confirmación optimista en memoria para que el mapa
 * reaccione en el mismo instante; la escritura durable la realiza
 * [LearningRecorder.completeLevel] al cerrar la sesión.
 */
class OfflinePedagogyRepository(
    private val sessionDao: LessonSessionDao,
    private val studentId: String,
    private val scope: CoroutineScope,
) : ProgressRepository {

    private val _completed = MutableStateFlow<Set<String>>(emptySet())
    private val lock = Any()
    private var fromDatabase: Set<String> = emptySet()
    private val optimistic = linkedSetOf<String>()

    init {
        scope.launch {
            sessionDao.observeForStudent(studentId).collect { sessions ->
                val completed = sessions
                    .filter { it.completedAt != null && it.exercisesSolved >= it.exercisesTotal && it.exercisesTotal > 0 }
                    .mapNotNull { it.toCurriculumNodeId() }
                    .toSet()
                synchronized(lock) {
                    fromDatabase = completed
                    optimistic.removeAll(completed)
                    publishLocked()
                }
            }
        }
    }

    override fun completed(): Set<String> = _completed.value

    override fun observeCompleted(): Flow<Set<String>> = _completed.asStateFlow()

    override fun isComplete(nodeId: String): Boolean = nodeId in _completed.value

    override fun markComplete(nodeId: String) {
        synchronized(lock) {
            optimistic += nodeId
            publishLocked()
        }
    }

    override fun reset() {
        synchronized(lock) {
            optimistic.clear()
            fromDatabase = emptySet()
            _completed.value = emptySet()
        }
        // El borrado durable se hace fuera del lock porque es suspend.
        scope.launch { sessionDao.deleteForStudent(studentId) }
    }

    private fun publishLocked() {
        _completed.value = fromDatabase + optimistic
    }

    private fun com.haru.math.data.local.entity.LessonSessionEntity.toCurriculumNodeId(): String? {
        val local = ((levelNumber - 1) % 10) + 1
        return when (local) {
            9 -> "lab-$unitId"
            10 -> "chest-$unitId"
            in 1..8 -> "lesson-$unitId.$local"
            else -> null
        }
    }
}
