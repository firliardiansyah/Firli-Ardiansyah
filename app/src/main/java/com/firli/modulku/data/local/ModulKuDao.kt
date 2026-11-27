package com.firli.modulku.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ModulKuDao {
    // Profiles
    @Query("SELECT * FROM profiles WHERE id = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE email = :email LIMIT 1")
    suspend fun getProfileByEmail(email: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE id = :userId LIMIT 1")
    suspend fun getProfileById(userId: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    // Semesters
    @Query("SELECT * FROM semesters WHERE userId = :userId ORDER BY semesterNumber ASC")
    fun observeSemesters(userId: String): Flow<List<SemesterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesters(semesters: List<SemesterEntity>)

    // Courses
    @Query("SELECT * FROM courses WHERE userId = :userId ORDER BY semesterNumber ASC, courseName ASC")
    fun observeCourses(userId: String): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE userId = :userId")
    suspend fun getCoursesOnce(userId: String): List<CourseEntity>

    @Query("SELECT COUNT(*) FROM courses WHERE userId = :userId")
    suspend fun getCourseCount(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(course: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourses(courses: List<CourseEntity>)

    @Query("DELETE FROM courses WHERE id = :courseId AND userId = :userId")
    suspend fun deleteCourse(courseId: String, userId: String)

    // Modules
    @Query("SELECT * FROM modules WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeModules(userId: String): Flow<List<ModuleEntity>>

    @Query("SELECT * FROM modules WHERE userId = :userId")
    suspend fun getModulesOnce(userId: String): List<ModuleEntity>

    @Query("SELECT * FROM modules WHERE id = :moduleId AND userId = :userId LIMIT 1")
    suspend fun getModuleById(moduleId: String, userId: String): ModuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModule(module: ModuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModules(modules: List<ModuleEntity>)

    @Update
    suspend fun updateModule(module: ModuleEntity)

    @Query("DELETE FROM modules WHERE id = :moduleId AND userId = :userId")
    suspend fun deleteModule(moduleId: String, userId: String)

    // Notes
    @Query("SELECT * FROM notes WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeNotes(userId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE userId = :userId")
    suspend fun getNotesOnce(userId: String): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :noteId AND userId = :userId")
    suspend fun deleteNote(noteId: String, userId: String)

    // Assignments
    @Query("SELECT * FROM assignments WHERE userId = :userId ORDER BY deadlineMillis ASC")
    fun observeAssignments(userId: String): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments WHERE userId = :userId")
    suspend fun getAssignmentsOnce(userId: String): List<AssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignment(assignment: AssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignments(assignments: List<AssignmentEntity>)

    @Query("DELETE FROM assignments WHERE id = :assignmentId AND userId = :userId")
    suspend fun deleteAssignment(assignmentId: String, userId: String)

    // Bookmarks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE userId = :userId AND moduleId = :moduleId")
    suspend fun deleteBookmark(userId: String, moduleId: String)

    // Study History
    @Query("SELECT * FROM study_history WHERE userId = :userId ORDER BY createdAt DESC LIMIT 30")
    fun observeHistory(userId: String): Flow<List<StudyHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: StudyHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryBatch(items: List<StudyHistoryEntity>)
}
