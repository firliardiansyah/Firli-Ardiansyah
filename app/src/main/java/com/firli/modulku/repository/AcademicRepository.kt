package com.firli.modulku.repository

import android.content.Context
import android.net.Uri
import com.firli.modulku.data.local.AssignmentEntity
import com.firli.modulku.data.local.BookmarkEntity
import com.firli.modulku.data.local.CourseEntity
import com.firli.modulku.data.local.ModulKuDao
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.data.local.NoteEntity
import com.firli.modulku.data.local.SemesterEntity
import com.firli.modulku.data.local.StudyHistoryEntity
import com.firli.modulku.data.preferences.SessionPreferences
import com.firli.modulku.data.remote.SupabaseAssignmentDto
import com.firli.modulku.data.remote.SupabaseBookmarkDto
import com.firli.modulku.data.remote.SupabaseClientProvider
import com.firli.modulku.data.remote.SupabaseCourseDto
import com.firli.modulku.data.remote.SupabaseModuleDto
import com.firli.modulku.data.remote.SupabaseNoteDto
import com.firli.modulku.domain.AssignmentStatus
import com.firli.modulku.domain.DocumentFormat
import com.firli.modulku.domain.SyncState
import com.firli.modulku.utils.AssignmentReminderReceiver
import com.firli.modulku.utils.FileValidationUtils
import com.firli.modulku.utils.NetworkUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class AcademicRepository(
    private val context: Context,
    private val dao: ModulKuDao,
    private val sessionPrefs: SessionPreferences
) {
    fun observeSemesters(userId: String): Flow<List<SemesterEntity>> = dao.observeSemesters(userId)
    fun observeCourses(userId: String): Flow<List<CourseEntity>> = dao.observeCourses(userId)
    fun observeModules(userId: String): Flow<List<ModuleEntity>> = dao.observeModules(userId)
    fun observeNotes(userId: String): Flow<List<NoteEntity>> = dao.observeNotes(userId)
    fun observeAssignments(userId: String): Flow<List<AssignmentEntity>> = dao.observeAssignments(userId)
    fun observeHistory(userId: String): Flow<List<StudyHistoryEntity>> = dao.observeHistory(userId)

    suspend fun saveCourse(
        userId: String,
        courseId: String?,
        semesterNumber: Int,
        courseCode: String,
        courseName: String,
        lecturerName: String,
        academicYear: String
    ): Result<Unit> {
        if (courseName.isBlank() || courseCode.isBlank()) {
            return Result.failure(IllegalArgumentException("Kode dan nama mata kuliah wajib diisi."))
        }
        val entity = CourseEntity(
            id = courseId ?: UUID.randomUUID().toString(),
            userId = userId,
            semesterNumber = semesterNumber.coerceIn(1, 8),
            courseCode = courseCode.trim().uppercase(),
            courseName = courseName.trim(),
            lecturerName = lecturerName.trim(),
            academicYear = academicYear.trim(),
            syncState = SyncState.PENDING_SYNC.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCourse(entity)
        return Result.success(Unit)
    }

    suspend fun deleteCourse(userId: String, courseId: String) {
        dao.deleteCourse(courseId, userId)
    }

    suspend fun importAndSaveModule(
        userId: String,
        course: CourseEntity,
        title: String,
        description: String,
        keywords: String,
        documentUri: Uri,
        saveOffline: Boolean
    ): Result<ModuleEntity> = withContext(Dispatchers.IO) {
        if (title.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Judul modul wajib diisi."))
        }
        val imported = FileValidationUtils.importDocumentSafely(context, documentUri)
            .getOrElse { return@withContext Result.failure(it) }

        val moduleId = UUID.randomUUID().toString()
        val entity = ModuleEntity(
            id = moduleId,
            userId = userId,
            courseId = course.id,
            courseName = course.courseName,
            semesterNumber = course.semesterNumber,
            title = title.trim(),
            description = description.trim(),
            keywords = keywords.trim(),
            fileName = imported.fileName,
            fileFormat = imported.format.name,
            fileSizeBytes = imported.sizeBytes,
            localFilePath = imported.localPath,
            storagePath = "$userId/${moduleId}_${imported.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}",
            pageCount = imported.pageCount,
            isOfflineSaved = saveOffline,
            syncState = SyncState.PENDING_SYNC.name,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertModule(entity)
        dao.insertHistory(
            StudyHistoryEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                moduleId = moduleId,
                activityType = "UPLOAD_MODULE",
                activityTitle = "Unggah: ${entity.title}",
                detail = "${course.courseName} • ${imported.format.name} (${imported.pageCount} hal)"
            )
        )
        Result.success(entity)
    }

    suspend fun updateModuleMetadata(
        userId: String,
        module: ModuleEntity,
        newTitle: String,
        newDescription: String,
        newKeywords: String
    ): Result<Unit> {
        if (newTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Judul modul tidak boleh kosong."))
        }
        val updated = module.copy(
            title = newTitle.trim(),
            description = newDescription.trim(),
            keywords = newKeywords.trim(),
            syncState = SyncState.PENDING_SYNC.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertModule(updated)
        return Result.success(Unit)
    }

    suspend fun deleteModule(userId: String, module: ModuleEntity, accessToken: String) {
        if (module.localFilePath.isNotBlank()) {
            File(module.localFilePath).delete()
        }
        dao.deleteBookmark(userId, module.id)
        dao.deleteModule(module.id, userId)
        val service = SupabaseClientProvider.getService()
        if (service != null && accessToken.isNotBlank() && NetworkUtils.isOnline(context)) {
            try {
                service.deleteModule(
                    apiKey = SupabaseClientProvider.anonKey,
                    bearer = "Bearer $accessToken",
                    idEq = "eq.${module.id}"
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun toggleBookmark(userId: String, module: ModuleEntity) {
        val next = !module.isBookmarked
        dao.upsertModule(module.copy(isBookmarked = next, updatedAt = System.currentTimeMillis()))
        if (next) {
            dao.upsertBookmark(
                BookmarkEntity(
                    id = "${userId}_${module.id}",
                    userId = userId,
                    moduleId = module.id
                )
            )
        } else {
            dao.deleteBookmark(userId, module.id)
        }
    }

    suspend fun toggleOfflineSaved(module: ModuleEntity) {
        dao.upsertModule(
            module.copy(
                isOfflineSaved = !module.isOfflineSaved,
                syncState = SyncState.PENDING_SYNC.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun markModuleOpened(userId: String, module: ModuleEntity) {
        val now = System.currentTimeMillis()
        dao.upsertModule(module.copy(lastOpenedAt = now))
        dao.insertHistory(
            StudyHistoryEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                moduleId = module.id,
                activityType = "OPEN_MODULE",
                activityTitle = "Membaca: ${module.title}",
                detail = "${module.courseName} • ${module.fileFormat}"
            )
        )
    }

    suspend fun downloadModuleFromSupabase(module: ModuleEntity, accessToken: String): Result<ModuleEntity> =
        withContext(Dispatchers.IO) {
            val localFile = File(module.localFilePath)
            if (module.localFilePath.isNotBlank() && localFile.exists()) {
                val updated = module.copy(isOfflineSaved = true)
                dao.upsertModule(updated)
                return@withContext Result.success(updated)
            }

            val service = SupabaseClientProvider.getService()
                ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi untuk unduhan cloud."))
            if (accessToken.isBlank() || module.storagePath.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Dokumen belum diunggah ke penyimpanan cloud."))
            }

            try {
                val signRes = service.createSignedUrl(
                    apiKey = SupabaseClientProvider.anonKey,
                    bearer = "Bearer $accessToken",
                    path = module.storagePath
                )
                val signedPath = signRes.body()?.signedURL.orEmpty()
                if (!signRes.isSuccessful || signedPath.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Gagal membuat Signed URL dokumen."))
                }
                val fullUrl = if (signedPath.startsWith("http")) signedPath
                else "${SupabaseClientProvider.baseUrl}/storage/v1$signedPath"

                val dlRes = service.downloadFromUrl(fullUrl)
                val body = dlRes.body() ?: return@withContext Result.failure(IllegalStateException("File unduhan kosong."))

                val modulesDir = File(context.filesDir, "modules").apply { mkdirs() }
                val dest = File(modulesDir, "${module.id.take(8)}_${module.fileName}")
                body.byteStream().use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                val updated = module.copy(
                    localFilePath = dest.absolutePath,
                    isOfflineSaved = true,
                    pageCount = if (module.formatEnum == DocumentFormat.PDF) FileValidationUtils.countPdfPages(dest) else 1
                )
                dao.upsertModule(updated)
                Result.success(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    // Notes
    suspend fun saveNote(
        userId: String,
        noteId: String?,
        title: String,
        content: String,
        module: ModuleEntity?,
        imageUri: Uri?,
        existingImagePath: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (title.isBlank() || content.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Judul dan isi catatan wajib diisi."))
        }
        val imagePath = if (imageUri != null) {
            FileValidationUtils.copyNoteImageSafely(context, imageUri).getOrDefault(existingImagePath)
        } else {
            existingImagePath
        }
        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            id = noteId ?: UUID.randomUUID().toString(),
            userId = userId,
            courseId = module?.courseId,
            moduleId = module?.id,
            moduleTitle = module?.title.orEmpty(),
            title = title.trim(),
            content = content.trim(),
            localImagePath = imagePath,
            syncState = SyncState.PENDING_SYNC.name,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertNote(entity)
        dao.insertHistory(
            StudyHistoryEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                moduleId = module?.id,
                activityType = "NOTE_CREATED",
                activityTitle = "Catatan: ${entity.title}",
                detail = module?.title ?: "Catatan umum kuliah"
            )
        )
        Result.success(Unit)
    }

    suspend fun deleteNote(userId: String, note: NoteEntity) {
        if (note.localImagePath.isNotBlank()) {
            File(note.localImagePath).delete()
        }
        dao.deleteNote(note.id, userId)
    }

    // Assignments
    suspend fun saveAssignment(
        userId: String,
        assignmentId: String?,
        title: String,
        courseName: String,
        courseId: String?,
        description: String,
        deadlineMillis: Long,
        status: AssignmentStatus,
        reminderEnabled: Boolean,
        notificationsAllowed: Boolean
    ): Result<Unit> {
        if (title.isBlank() || courseName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama tugas dan mata kuliah wajib diisi."))
        }
        val id = assignmentId ?: UUID.randomUUID().toString()
        val entity = AssignmentEntity(
            id = id,
            userId = userId,
            courseId = courseId,
            courseName = courseName.trim(),
            title = title.trim(),
            description = description.trim(),
            deadlineMillis = deadlineMillis,
            status = status.name,
            reminderEnabled = reminderEnabled,
            syncState = SyncState.PENDING_SYNC.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertAssignment(entity)

        if (reminderEnabled && notificationsAllowed && status != AssignmentStatus.DONE) {
            AssignmentReminderReceiver.scheduleReminder(context, id, entity.title, entity.courseName, deadlineMillis)
        } else {
            AssignmentReminderReceiver.cancelReminder(context, id, entity.title, entity.courseName)
        }
        return Result.success(Unit)
    }

    suspend fun updateAssignmentStatus(
        userId: String,
        assignment: AssignmentEntity,
        nextStatus: AssignmentStatus
    ) {
        val updated = assignment.copy(
            status = nextStatus.name,
            syncState = SyncState.PENDING_SYNC.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertAssignment(updated)
        if (nextStatus == AssignmentStatus.DONE) {
            AssignmentReminderReceiver.cancelReminder(context, assignment.id, assignment.title, assignment.courseName)
            dao.insertHistory(
                StudyHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    activityType = "TASK_DONE",
                    activityTitle = "Selesai: ${assignment.title}",
                    detail = assignment.courseName
                )
            )
        }
    }

    suspend fun deleteAssignment(userId: String, assignment: AssignmentEntity) {
        AssignmentReminderReceiver.cancelReminder(context, assignment.id, assignment.title, assignment.courseName)
        dao.deleteAssignment(assignment.id, userId)
    }

    suspend fun recordAiActivity(userId: String, module: ModuleEntity, taskLabel: String) {
        dao.insertHistory(
            StudyHistoryEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                moduleId = module.id,
                activityType = "AI_QUERY",
                activityTitle = "AI $taskLabel: ${module.title}",
                detail = module.courseName
            )
        )
    }

    // Bidirectional Sync with Supabase
    suspend fun syncWithSupabase(userId: String, accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        val service = SupabaseClientProvider.getService()
            ?: return@withContext Result.failure(
                IllegalStateException("Supabase belum dikonfigurasi. Tambahkan SUPABASE_URL & SUPABASE_ANON_KEY di Secrets panel AI Studio.")
            )
        if (accessToken.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Sesi cloud belum aktif. Login ulang saat online untuk menyinkronkan ke Supabase.")
            )
        }
        if (!NetworkUtils.isOnline(context)) {
            return@withContext Result.failure(IllegalStateException("Tidak ada koneksi internet. Data tetap aman tersimpan secara lokal."))
        }

        val apiKey = SupabaseClientProvider.anonKey
        val bearer = "Bearer $accessToken"

        try {
            // 1. Push local courses
            val localCourses = dao.getCoursesOnce(userId)
            if (localCourses.isNotEmpty()) {
                service.upsertCourses(
                    apiKey, bearer,
                    localCourses.map {
                        SupabaseCourseDto(
                            id = it.id,
                            userId = userId,
                            semesterNumber = it.semesterNumber,
                            courseCode = it.courseCode,
                            courseName = it.courseName,
                            lecturerName = it.lecturerName,
                            academicYear = it.academicYear,
                            folderColor = it.folderColorHex
                        )
                    }
                )
                dao.upsertCourses(localCourses.map { it.copy(syncState = SyncState.SYNCED.name) })
            }

            // 2. Push local modules + upload files to Supabase Storage
            val localModules = dao.getModulesOnce(userId)
            if (localModules.isNotEmpty()) {
                localModules.forEach { mod ->
                    val file = File(mod.localFilePath)
                    if (mod.syncEnum != SyncState.SYNCED && mod.storagePath.isNotBlank() && file.exists()) {
                        val mediaType = mod.formatEnum.mimeType.toMediaTypeOrNull()
                        service.uploadDocument(
                            apiKey = apiKey,
                            bearer = bearer,
                            path = mod.storagePath,
                            fileBody = file.asRequestBody(mediaType)
                        )
                    }
                }
                service.upsertModules(
                    apiKey, bearer,
                    localModules.map {
                        SupabaseModuleDto(
                            id = it.id,
                            userId = userId,
                            courseId = it.courseId,
                            title = it.title,
                            description = it.description,
                            keywords = it.keywords,
                            fileName = it.fileName,
                            fileFormat = it.fileFormat,
                            fileSizeBytes = it.fileSizeBytes,
                            storagePath = it.storagePath,
                            pageCount = it.pageCount,
                            isOfflineSaved = it.isOfflineSaved
                        )
                    }
                )
                dao.upsertModules(localModules.map { it.copy(syncState = SyncState.SYNCED.name) })
            }

            // 3. Push notes & assignments & bookmarks
            val localNotes = dao.getNotesOnce(userId)
            if (localNotes.isNotEmpty()) {
                service.upsertNotes(
                    apiKey, bearer,
                    localNotes.map {
                        SupabaseNoteDto(
                            id = it.id,
                            userId = userId,
                            courseId = it.courseId,
                            moduleId = it.moduleId,
                            title = it.title,
                            content = it.content,
                            imageUrl = it.imageUrl
                        )
                    }
                )
                dao.upsertNotes(localNotes.map { it.copy(syncState = SyncState.SYNCED.name) })
            }

            val localTasks = dao.getAssignmentsOnce(userId)
            if (localTasks.isNotEmpty()) {
                service.upsertAssignments(
                    apiKey, bearer,
                    localTasks.map {
                        SupabaseAssignmentDto(
                            id = it.id,
                            userId = userId,
                            courseId = it.courseId,
                            courseName = it.courseName,
                            title = it.title,
                            description = it.description,
                            deadlineMillis = it.deadlineMillis,
                            status = it.status,
                            reminderEnabled = it.reminderEnabled
                        )
                    }
                )
                dao.upsertAssignments(localTasks.map { it.copy(syncState = SyncState.SYNCED.name) })
            }

            val bookmarked = localModules.filter { it.isBookmarked }
            if (bookmarked.isNotEmpty()) {
                service.upsertBookmarks(
                    apiKey, bearer,
                    bookmarked.map { SupabaseBookmarkDto("${userId}_${it.id}", userId, it.id) }
                )
            }

            // 4. Pull remote courses/modules/notes/assignments if missing locally
            val remoteCourses = service.getCourses(apiKey, bearer, "eq.$userId").body().orEmpty()
            val existingCourseIds = dao.getCoursesOnce(userId).map { it.id }.toSet()
            val newCourses = remoteCourses.filter { it.id !in existingCourseIds }.map {
                CourseEntity(
                    id = it.id,
                    userId = userId,
                    semesterNumber = it.semesterNumber,
                    courseCode = it.courseCode,
                    courseName = it.courseName,
                    lecturerName = it.lecturerName,
                    academicYear = it.academicYear,
                    folderColorHex = it.folderColor,
                    syncState = SyncState.SYNCED.name
                )
            }
            if (newCourses.isNotEmpty()) dao.upsertCourses(newCourses)

            sessionPrefs.updateLastSync(System.currentTimeMillis())
            Result.success("Sinkronisasi cloud Supabase selesai (${localModules.size} modul, ${localNotes.size} catatan, ${localTasks.size} tugas).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Sinkronisasi gagal: ${e.localizedMessage}"))
        }
    }
}
