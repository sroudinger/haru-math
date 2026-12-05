package com.haru.math.domain.repository

import com.haru.math.domain.model.ExerciseAttempt
import com.haru.math.domain.model.LessonSession
import com.haru.math.domain.model.TopicMastery
import kotlinx.coroutines.flow.Flow

/** Contrato puro del historial de lecciones. */
interface LessonSessionRepository {
    fun observeForStudent(studentId: String): Flow<List<LessonSession>>
    suspend fun findById(id: String): LessonSession?
    suspend fun start(session: LessonSession)
    suspend fun update(session: LessonSession)
    suspend fun complete(sessionId: String, at: Long, exercisesSolved: Int)
    suspend fun delete(id: String)
}

/** Contrato puro de intentos de ejercicios. */
interface ExerciseAttemptRepository {
    fun observeForStudent(studentId: String): Flow<List<ExerciseAttempt>>
    fun observeForSession(sessionId: String): Flow<List<ExerciseAttempt>>
    suspend fun insert(attempt: ExerciseAttempt)
    /** Inserta el intento y actualiza el dominio del tema en una sola transacción. */
    suspend fun recordAndUpdateMastery(attempt: ExerciseAttempt): TopicMastery
}
