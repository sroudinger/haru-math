package com.haru.math.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.haru.math.data.local.entity.ExerciseAttemptEntity
import com.haru.math.data.local.entity.LessonSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonSessionDao {

    @Query("SELECT * FROM lesson_sessions WHERE student_id = :studentId ORDER BY started_at DESC")
    fun observeForStudent(studentId: String): Flow<List<LessonSessionEntity>>

    @Query("SELECT * FROM lesson_sessions WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): LessonSessionEntity?

    @Upsert
    suspend fun upsert(session: LessonSessionEntity)

    @Query(
        "UPDATE lesson_sessions SET completed_at = :completedAt, exercises_solved = :solved " +
            "WHERE id = :sessionId",
    )
    suspend fun markComplete(sessionId: String, completedAt: Long, solved: Int)

    @Query("DELETE FROM lesson_sessions WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("DELETE FROM lesson_sessions WHERE student_id = :studentId")
    suspend fun deleteForStudent(studentId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: LessonSessionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttempt(attempt: ExerciseAttemptEntity)

    /**
     * Abre una sesión y registra el primer intento en una sola transacción.
     * Si el intento viola una FK, la sesión también se revierte.
     */
    @Transaction
    suspend fun startWithAttempt(session: LessonSessionEntity, attempt: ExerciseAttemptEntity) {
        insertSession(session)
        insertAttempt(attempt)
    }
}
