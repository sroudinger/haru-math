package com.haru.math.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.haru.math.data.local.entity.TopicMasteryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TopicMasteryDao {

    @Query("SELECT * FROM topic_mastery WHERE student_id = :studentId ORDER BY topic ASC")
    fun observeForStudent(studentId: String): Flow<List<TopicMasteryEntity>>

    @Query("SELECT * FROM topic_mastery WHERE student_id = :studentId AND topic = :topic LIMIT 1")
    fun observeTopic(studentId: String, topic: String): Flow<TopicMasteryEntity?>

    @Query("SELECT * FROM topic_mastery WHERE student_id = :studentId AND topic = :topic LIMIT 1")
    suspend fun find(studentId: String, topic: String): TopicMasteryEntity?

    @Upsert
    suspend fun upsert(mastery: TopicMasteryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(masteries: List<TopicMasteryEntity>)

    @Query("DELETE FROM topic_mastery WHERE student_id = :studentId")
    suspend fun deleteForStudent(studentId: String)
}
