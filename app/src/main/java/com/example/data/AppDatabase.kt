package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY importedAt ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY importedAt ASC")
    suspend fun getCoursesOnce(): List<CourseEntity>

    @Query("SELECT * FROM units ORDER BY courseId ASC, orderIndex ASC")
    fun observeAllUnits(): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeUnitsForCourse(courseId: String): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE courseId = :courseId")
    suspend fun getUnitsForCourseOnce(courseId: String): List<UnitEntity>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun getCourseCount(): Int

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    suspend fun getCourseById(courseId: String): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnits(units: List<UnitEntity>)

    @Query("DELETE FROM units WHERE courseId = :courseId")
    suspend fun deleteUnitsForCourse(courseId: String)

    @Query("DELETE FROM courses WHERE id = :courseId")
    suspend fun deleteCourseById(courseId: String)

    @Query("UPDATE units SET isCompleted = :completed WHERE courseId = :courseId AND id = :unitId")
    suspend fun updateCompleted(courseId: String, unitId: String, completed: Boolean)

    @Query("UPDATE units SET isReviewed = :reviewed WHERE courseId = :courseId AND id = :unitId")
    suspend fun updateReviewed(courseId: String, unitId: String, reviewed: Boolean)

    @Query("UPDATE units SET isBookmarked = :bookmarked WHERE courseId = :courseId AND id = :unitId")
    suspend fun updateBookmarked(courseId: String, unitId: String, bookmarked: Boolean)

    @Query("UPDATE units SET userNote = :note WHERE courseId = :courseId AND id = :unitId")
    suspend fun updateNote(courseId: String, unitId: String, note: String)

    @Query(
        "UPDATE units SET bestQuizScore = CASE WHEN bestQuizScore IS NULL OR :score > bestQuizScore THEN :score ELSE bestQuizScore END, " +
            "totalQuizCount = :total WHERE courseId = :courseId AND id = :unitId"
    )
    suspend fun updateQuizScore(courseId: String, unitId: String, score: Int, total: Int)

    @Transaction
    suspend fun upsertCoursePreservingProgress(course: CourseEntity, newUnits: List<UnitEntity>) {
        val existingById = getUnitsForCourseOnce(course.id).associateBy { it.id }
        val mergedUnits = newUnits.map { unit ->
            val old = existingById[unit.id]
            if (old != null) {
                unit.copy(
                    isCompleted = old.isCompleted,
                    isReviewed = old.isReviewed,
                    isBookmarked = old.isBookmarked,
                    userNote = old.userNote,
                    bestQuizScore = old.bestQuizScore
                )
            } else {
                unit
            }
        }
        insertCourse(course)
        deleteUnitsForCourse(course.id)
        insertUnits(mergedUnits)
    }
}

@Database(
    entities = [CourseEntity::class, UnitEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE units ADD COLUMN wordsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE units ADD COLUMN isReviewed INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bailian_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
        }
    }
}
