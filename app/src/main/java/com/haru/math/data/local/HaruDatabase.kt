package com.haru.math.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.haru.math.data.local.dao.ExerciseAttemptDao
import com.haru.math.data.local.dao.ExerciseTemplateDao
import com.haru.math.data.local.dao.HaruReactionPresetDao
import com.haru.math.data.local.dao.LessonSessionDao
import com.haru.math.data.local.dao.MathFormulaDao
import com.haru.math.data.local.dao.StudentDao
import com.haru.math.data.local.dao.TopicMasteryDao
import com.haru.math.data.local.entity.ExerciseAttemptEntity
import com.haru.math.data.local.entity.ExerciseTemplateEntity
import com.haru.math.data.local.entity.FormulaStepEntity
import com.haru.math.data.local.entity.HaruReactionPresetEntity
import com.haru.math.data.local.entity.LessonSessionEntity
import com.haru.math.data.local.entity.MathFormulaEntity
import com.haru.math.data.local.entity.StudentEntity
import com.haru.math.data.local.entity.TopicMasteryEntity

@Database(
    entities = [
        StudentEntity::class,
        TopicMasteryEntity::class,
        LessonSessionEntity::class,
        ExerciseAttemptEntity::class,
        HaruReactionPresetEntity::class,
        MathFormulaEntity::class,
        FormulaStepEntity::class,
        ExerciseTemplateEntity::class,
    ],
    version = HaruDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(HaruTypeConverters::class)
abstract class HaruDatabase : RoomDatabase() {

    abstract fun studentDao(): StudentDao
    abstract fun topicMasteryDao(): TopicMasteryDao
    abstract fun lessonSessionDao(): LessonSessionDao
    abstract fun exerciseAttemptDao(): ExerciseAttemptDao
    abstract fun mathFormulaDao(): MathFormulaDao
    abstract fun exerciseTemplateDao(): ExerciseTemplateDao
    abstract fun haruReactionPresetDao(): HaruReactionPresetDao

    companion object {
        const val VERSION = 1
        const val DATABASE_NAME = "haru_math.db"

        fun create(context: Context): HaruDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                HaruDatabase::class.java,
                DATABASE_NAME,
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(*HaruMigrations.ALL)
                .build()
    }
}
