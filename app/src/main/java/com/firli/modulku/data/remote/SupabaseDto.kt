package com.firli.modulku.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseAuthRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseRecoverRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    val id: String = "",
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: SupabaseUserDto? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
    val id: String,
    @Json(name = "full_name") val fullName: String = "",
    val university: String = "",
    val major: String = "",
    @Json(name = "current_semester") val currentSemester: Int = 1,
    @Json(name = "avatar_url") val avatarUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class SupabaseCourseDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "semester_number") val semesterNumber: Int,
    @Json(name = "course_code") val courseCode: String,
    @Json(name = "course_name") val courseName: String,
    @Json(name = "lecturer_name") val lecturerName: String = "",
    @Json(name = "academic_year") val academicYear: String = "",
    @Json(name = "folder_color") val folderColor: String = "#0F294A"
)

@JsonClass(generateAdapter = true)
data class SupabaseModuleDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "course_id") val courseId: String,
    val title: String,
    val description: String = "",
    val keywords: String = "",
    @Json(name = "file_name") val fileName: String,
    @Json(name = "file_format") val fileFormat: String = "PDF",
    @Json(name = "file_size_bytes") val fileSizeBytes: Long = 0L,
    @Json(name = "storage_path") val storagePath: String = "",
    @Json(name = "page_count") val pageCount: Int = 1,
    @Json(name = "is_offline_saved") val isOfflineSaved: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SupabaseNoteDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "course_id") val courseId: String? = null,
    @Json(name = "module_id") val moduleId: String? = null,
    val title: String,
    val content: String,
    @Json(name = "image_url") val imageUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class SupabaseAssignmentDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "course_id") val courseId: String? = null,
    @Json(name = "course_name") val courseName: String = "",
    val title: String,
    val description: String = "",
    @Json(name = "deadline_millis") val deadlineMillis: Long,
    val status: String = "TODO",
    @Json(name = "reminder_enabled") val reminderEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SupabaseBookmarkDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "module_id") val moduleId: String
)

@JsonClass(generateAdapter = true)
data class SupabaseHistoryDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "module_id") val moduleId: String? = null,
    @Json(name = "activity_type") val activityType: String,
    @Json(name = "activity_title") val activityTitle: String,
    val detail: String = ""
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUrlRequest(
    val expiresIn: Int = 3600
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUrlResponse(
    val signedURL: String = ""
)
