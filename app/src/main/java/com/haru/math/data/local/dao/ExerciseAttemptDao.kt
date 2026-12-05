package com.haru.math.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.haru.math.data.local.entity.ExerciseAttemptEntity
import com.haru.math.data.local.entity.TopicMasteryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseAttemptDao {

    @Query("SELECT * FROM exercise_attempts WHERE student_id = :studentId ORDER BY created_at DESC")
    fun observeForStudent(studentId: String): Flow<List<ExerciseAttemptEntity>>

    @Query("SELECT * FROM exercise_attempts WHERE session_id = :sessionId ORDER BY created_at ASC")
    fun observeForSession(sessionId: String): Flow<List<ExerciseAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(attempt: ExerciseAttemptEntity)

    @Query("SELECT COUNT(*) FROM exercise_attempts WHERE session_id = :sessionId")
    suspend fun countForSession(sessionId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMastery(mastery: TopicMasteryEntity)

    /**
     * Registra el intento y actualiza el dominio del tema de forma atómica.
     * El repositorio calcula la nueva maestría; la base solo la persiste.
     */
    @Transaction
    suspend fun insertWithMastery(attempt: ExerciseAttemptEntity, mastery: TopicMasteryEntity) {
        insert(attempt)
        upsertMastery(mastery)
    }
}
