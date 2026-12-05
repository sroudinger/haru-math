package com.haru.math.domain.progress

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Progreso durable del mapa. La UI observa [observeCompleted] para reconstruirse
 * cuando la sesión activa termina un nivel; [markComplete] existe para los
 * consumidores síncronos y para el modo QA.
 */
interface ProgressRepository {
    fun completed(): Set<String>
    fun observeCompleted(): Flow<Set<String>>
    fun isComplete(nodeId: String): Boolean
    fun markComplete(nodeId: String)
    fun reset()
}

/** Implementación de test/QA: vive solo en memoria y nunca toca disco. */
class InMemoryProgressRepository : ProgressRepository {
    private val completedNodes = MutableStateFlow<Set<String>>(emptySet())

    override fun completed(): Set<String> = completedNodes.value

    override fun observeCompleted(): Flow<Set<String>> = completedNodes.asStateFlow()

    override fun isComplete(nodeId: String): Boolean = nodeId in completedNodes.value

    override fun markComplete(nodeId: String) {
        completedNodes.update { it + nodeId }
    }

    override fun reset() {
        completedNodes.value = emptySet()
    }
}
