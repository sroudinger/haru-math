package com.haru.math.domain.repository

import com.haru.math.domain.model.Student
import kotlinx.coroutines.flow.Flow

/** Contrato puro de estudiantes. La implementación vive en `data/repository`. */
interface StudentRepository {
    fun observeAll(): Flow<List<Student>>
    suspend fun findById(id: String): Student?
    suspend fun upsert(student: Student)
    suspend fun delete(id: String)
    suspend fun count(): Int
}
