package com.haru.math.domain.repository

import com.haru.math.domain.model.TopicMastery
import kotlinx.coroutines.flow.Flow

/** Contrato puro del dominio por tema. */
interface TopicMasteryRepository {
    fun observeForStudent(studentId: String): Flow<List<TopicMastery>>
    fun observeTopic(studentId: String, topic: String): Flow<TopicMastery?>
    suspend fun find(studentId: String, topic: String): TopicMastery?
    suspend fun upsert(mastery: TopicMastery)
    suspend fun recordAttempt(studentId: String, topic: String, correct: Boolean, at: Long): TopicMastery
}
