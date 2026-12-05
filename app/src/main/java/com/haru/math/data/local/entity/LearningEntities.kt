package com.haru.math.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "students",
    indices = [Index(value = ["display_name"])],
)
data class StudentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    val age: Int,
    @ColumnInfo(name = "preferred_language") val preferredLanguage: String,
    @ColumnInfo(name = "avatar_key") val avatarKey: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
)

@Entity(
    tableName = "topic_mastery",
    primaryKeys = ["student_id", "topic"],
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("student_id"), Index("topic")],
)
data class TopicMasteryEntity(
    @ColumnInfo(name = "student_id") val studentId: String,
    val topic: String,
    @ColumnInfo(name = "correct_answers") val correctAnswers: Int,
    @ColumnInfo(name = "total_attempts") val totalAttempts: Int,
    @ColumnInfo(name = "consecutive_failures") val consecutiveFailures: Int,
    @ColumnInfo(name = "last_practiced_at") val lastPracticedAt: Long?,
    @ColumnInfo(name = "mastery_score") val masteryScore: Double,
)

@Entity(
    tableName = "lesson_sessions",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("student_id"), Index(value = ["unit_id", "level_number"])],
)
data class LessonSessionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "student_id") val studentId: String,
    @ColumnInfo(name = "unit_id") val unitId: Int,
    @ColumnInfo(name = "level_number") val levelNumber: Int,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "completed_at") val completedAt: Long?,
    @ColumnInfo(name = "exercises_solved") val exercisesSolved: Int,
    @ColumnInfo(name = "exercises_total") val exercisesTotal: Int,
    val notes: String,
)

@Entity(
    tableName = "exercise_attempts",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = LessonSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("student_id"), Index("session_id"), Index("topic")],
)
data class ExerciseAttemptEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "student_id") val studentId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val topic: String,
    val operation: String,
    @ColumnInfo(name = "expected_answer") val expectedAnswer: String,
    @ColumnInfo(name = "given_answer") val givenAnswer: String,
    @ColumnInfo(name = "is_correct") val isCorrect: Boolean,
    val diagnosis: String?,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "accepted_answers") val acceptedAnswers: List<String>,
)
