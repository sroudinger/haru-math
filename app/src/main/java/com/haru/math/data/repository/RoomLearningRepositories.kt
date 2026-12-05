package com.haru.math.data.repository

import com.haru.math.data.local.dao.ExerciseAttemptDao
import com.haru.math.data.local.dao.LessonSessionDao
import com.haru.math.data.local.dao.StudentDao
import com.haru.math.data.local.dao.TopicMasteryDao
import com.haru.math.data.mapper.toDomain
import com.haru.math.data.mapper.toEntity
import com.haru.math.domain.model.ExerciseAttempt
import com.haru.math.domain.model.LessonSession
import com.haru.math.domain.model.Student
import com.haru.math.domain.model.TopicMastery
import com.haru.math.domain.repository.ExerciseAttemptRepository
import com.haru.math.domain.repository.LessonSessionRepository
import com.haru.math.domain.repository.StudentRepository
import com.haru.math.domain.repository.TopicMasteryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomStudentRepository(
    private val dao: StudentDao,
) : StudentRepository {

    override fun observeAll(): Flow<List<Student>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun findById(id: String): Student? = dao.findById(id)?.toDomain()

    override suspend fun upsert(student: Student) = dao.upsert(student.toEntity())

    override suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    override suspend fun count(): Int = dao.count()
}

class RoomTopicMasteryRepository(
    private val dao: TopicMasteryDao,
) : TopicMasteryRepository {

    override fun observeForStudent(studentId: String): Flow<List<TopicMastery>> =
        dao.observeForStudent(studentId).map { rows -> rows.map { it.toDomain() } }

    override fun observeTopic(studentId: String, topic: String): Flow<TopicMastery?> =
        dao.observeTopic(studentId, topic).map { it?.toDomain() }

    override suspend fun find(studentId: String, topic: String): TopicMastery? =
        dao.find(studentId, topic)?.toDomain()

    override suspend fun upsert(mastery: TopicMastery) = dao.upsert(mastery.toEntity())

    override suspend fun recordAttempt(
        studentId: String,
        topic: String,
        correct: Boolean,
        at: Long,
    ): TopicMastery {
        val current = dao.find(studentId, topic)?.toDomain()
            ?: TopicMastery(studentId = studentId, topic = topic)
        val updated = current.recordAttempt(correct, at)
        dao.upsert(updated.toEntity())
        return updated
    }
}

class RoomLessonSessionRepository(
    private val dao: LessonSessionDao,
) : LessonSessionRepository {

    override fun observeForStudent(studentId: String): Flow<List<LessonSession>> =
        dao.observeForStudent(studentId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun findById(id: String): LessonSession? = dao.findById(id)?.toDomain()

    override suspend fun start(session: LessonSession) = dao.upsert(session.toEntity())

    override suspend fun update(session: LessonSession) = dao.upsert(session.toEntity())

    override suspend fun complete(sessionId: String, at: Long, exercisesSolved: Int) =
        dao.markComplete(sessionId, at, exercisesSolved)

    override suspend fun delete(id: String) {
        dao.deleteById(id)
    }
}

class RoomExerciseAttemptRepository(
    private val dao: ExerciseAttemptDao,
    private val masteryDao: TopicMasteryDao,
) : ExerciseAttemptRepository {

    override fun observeForStudent(studentId: String): Flow<List<ExerciseAttempt>> =
        dao.observeForStudent(studentId).map { rows -> rows.map { it.toDomain() } }

    override fun observeForSession(sessionId: String): Flow<List<ExerciseAttempt>> =
        dao.observeForSession(sessionId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun insert(attempt: ExerciseAttempt) = dao.insert(attempt.toEntity())

    override suspend fun recordAndUpdateMastery(attempt: ExerciseAttempt): TopicMastery {
        val current = masteryDao.find(attempt.studentId, attempt.topic)?.toDomain()
            ?: TopicMastery(studentId = attempt.studentId, topic = attempt.topic)
        val updated = current.recordAttempt(attempt.isCorrect, attempt.createdAt)
        dao.insertWithMastery(attempt.toEntity(), updated.toEntity())
        return updated
    }
}
