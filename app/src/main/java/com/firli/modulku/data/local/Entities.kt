package com.firli.modulku.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.firli.modulku.domain.AssignmentStatus
import com.firli.modulku.domain.DocumentFormat
import com.firli.modulku.domain.SyncState

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val email: String,
    val fullName: String,
    val university: String = "",
    val major: String = "",
    val currentSemester: Int = 1,
    val avatarUrl: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val semesterNumber: Int,
    val academicYear: String,
    val syncState: String = SyncState.LOCAL_ONLY.name
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val semesterNumber: Int,
    val courseCode: String,
    val courseName: String,
    val lecturerName: String,
    val academicYear: String,
    val folderColorHex: String = "#0F294A",
    val syncState: String = SyncState.LOCAL_ONLY.name,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "modules")
data class ModuleEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val courseId: String,
    val courseName: String,
    val semesterNumber: Int,
    val title: String,
    val description: String,
    val keywords: String,
    val fileName: String,
    val fileFormat: String = DocumentFormat.PDF.name,
    val fileSizeBytes: Long = 0L,
    val localFilePath: String = "",
    val storagePath: String = "",
    val pageCount: Int = 1,
    val extractedTextPreview: String = "",
    val isBookmarked: Boolean = false,
    val isOfflineSaved: Boolean = false,
    val lastOpenedAt: Long? = null,
    val syncState: String = SyncState.LOCAL_ONLY.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val formatEnum: DocumentFormat
        get() = DocumentFormat.fromName(fileFormat)
    val syncEnum: SyncState
        get() = SyncState.fromName(syncState)
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val courseId: String? = null,
    val moduleId: String? = null,
    val moduleTitle: String = "",
    val title: String,
    val content: String,
    val localImagePath: String = "",
    val imageUrl: String = "",
    val syncState: String = SyncState.LOCAL_ONLY.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val syncEnum: SyncState
        get() = SyncState.fromName(syncState)
}

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val courseId: String? = null,
    val courseName: String,
    val title: String,
    val description: String,
    val deadlineMillis: Long,
    val status: String = AssignmentStatus.TODO.name,
    val reminderEnabled: Boolean = true,
    val syncState: String = SyncState.LOCAL_ONLY.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val statusEnum: AssignmentStatus
        get() = AssignmentStatus.fromName(status)
    val syncEnum: SyncState
        get() = SyncState.fromName(syncState)
}

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val moduleId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_history")
data class StudyHistoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val moduleId: String? = null,
    val activityType: String, // "OPEN_MODULE", "UPLOAD_MODULE", "NOTE_CREATED", "TASK_DONE", "AI_QUERY"
    val activityTitle: String,
    val detail: String,
    val createdAt: Long = System.currentTimeMillis()
)
