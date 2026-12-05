package com.haru.math.data.mapper

import com.haru.math.data.local.entity.ExerciseAttemptEntity
import com.haru.math.data.local.entity.LessonSessionEntity
import com.haru.math.data.local.entity.StudentEntity
import com.haru.math.data.local.entity.TopicMasteryEntity
import com.haru.math.domain.model.ExerciseAttempt
import com.haru.math.domain.model.LessonSession
import com.haru.math.domain.model.Student
import com.haru.math.domain.model.TopicMastery

fun StudentEntity.toDomain(): Student = Student(
    id = id,
    displayName = displayName,
    age = age,
    preferredLanguage = preferredLanguage,
    avatarKey = avatarKey,
    createdAt = createdAt,
    isActive = isActive,
)

fun Student.toEntity(): StudentEntity = StudentEntity(
    id = id,
    displayName = displayName,
    age = age,
    preferredLanguage = preferredLanguage,
    avatarKey = avatarKey,
    createdAt = createdAt,
    isActive = isActive,
)

fun TopicMasteryEntity.toDomain(): TopicMastery = TopicMastery(
    studentId = studentId,
    topic = topic,
    correctAnswers = correctAnswers,
    totalAttempts = totalAttempts,
    consecutiveFailures = consecutiveFailures,
    lastPracticedAt = lastPracticedAt,
)

fun TopicMastery.toEntity(): TopicMasteryEntity = TopicMasteryEntity(
    studentId = studentId,
    topic = topic,
    correctAnswers = correctAnswers,
    totalAttempts = totalAttempts,
    consecutiveFailures = consecutiveFailures,
    lastPracticedAt = lastPracticedAt,
    masteryScore = calculateMastery(),
)

fun LessonSessionEntity.toDomain(): LessonSession = LessonSession(
    id = id,
    studentId = studentId,
    unitId = unitId,
    levelNumber = levelNumber,
    startedAt = startedAt,
    completedAt = completedAt,
    exercisesSolved = exercisesSolved,
    exercisesTotal = exercisesTotal,
    notes = notes,
)

fun LessonSession.toEntity(): LessonSessionEntity = LessonSessionEntity(
    id = id,
    studentId = studentId,
    unitId = unitId,
    levelNumber = levelNumber,
    startedAt = startedAt,
    completedAt = completedAt,
    exercisesSolved = exercisesSolved,
    exercisesTotal = exercisesTotal,
    notes = notes,
)

fun ExerciseAttemptEntity.toDomain(): ExerciseAttempt = ExerciseAttempt(
    id = id,
    sessionId = sessionId,
    studentId = studentId,
    exerciseId = exerciseId,
    topic = topic,
    operation = operation,
    expectedAnswer = expectedAnswer,
    givenAnswer = givenAnswer,
    isCorrect = isCorrect,
    diagnosis = diagnosis,
    durationMs = durationMs,
    createdAt = createdAt,
    acceptedAnswers = acceptedAnswers.toSet(),
)

fun ExerciseAttempt.toEntity(): ExerciseAttemptEntity = ExerciseAttemptEntity(
    id = id,
    sessionId = sessionId,
    studentId = studentId,
    exerciseId = exerciseId,
    topic = topic,
    operation = operation,
    expectedAnswer = expectedAnswer,
    givenAnswer = givenAnswer,
    isCorrect = isCorrect,
    diagnosis = diagnosis,
    durationMs = durationMs,
    createdAt = createdAt,
    acceptedAnswers = acceptedAnswers.toList(),
)
