package com.firli.modulku.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.firli.modulku.data.local.AssignmentEntity
import com.firli.modulku.data.local.CourseEntity
import com.firli.modulku.data.local.ModulKuDatabase
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.data.local.NoteEntity
import com.firli.modulku.data.local.ProfileEntity
import com.firli.modulku.data.local.SemesterEntity
import com.firli.modulku.data.local.StudyHistoryEntity
import com.firli.modulku.data.preferences.AppSessionSettings
import com.firli.modulku.data.preferences.SessionPreferences
import com.firli.modulku.domain.AssignmentStatus
import com.firli.modulku.domain.SyncState
import com.firli.modulku.repository.AcademicRepository
import com.firli.modulku.repository.AuthRepository
import com.firli.modulku.utils.FileValidationUtils
import com.firli.modulku.utils.NetworkUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoading: Boolean = true,
    val profile: ProfileEntity? = null,
    val session: AppSessionSettings = AppSessionSettings(),
    val semesters: List<SemesterEntity> = emptyList(),
    val courses: List<CourseEntity> = emptyList(),
    val modules: List<ModuleEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val assignments: List<AssignmentEntity> = emptyList(),
    val history: List<StudyHistoryEntity> = emptyList(),
    val selectedSemester: Int? = null,
    val searchQuery: String = "",
    val onlyBookmarked: Boolean = false,
    val onlyOfflineSaved: Boolean = false,
    val isOnline: Boolean = false,
    val isSyncing: Boolean = false,
    val storageUsageBytes: Long = 0L
) {
    val filteredModules: List<ModuleEntity>
        get() = modules.filter { mod ->
            val matchSem = selectedSemester == null || mod.semesterNumber == selectedSemester
            val matchBookmark = !onlyBookmarked || mod.isBookmarked
            val matchOffline = !onlyOfflineSaved || mod.isOfflineSaved
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                mod.title.contains(q, ignoreCase = true) ||
                mod.keywords.contains(q, ignoreCase = true) ||
                mod.courseName.contains(q, ignoreCase = true) ||
                mod.fileName.contains(q, ignoreCase = true)
            matchSem && matchBookmark && matchOffline && matchQuery
        }

    val lastOpenedModule: ModuleEntity?
        get() = modules.filter { it.lastOpenedAt != null }.maxByOrNull { it.lastOpenedAt ?: 0L }
            ?: modules.firstOrNull()

    val pendingTaskCount: Int
        get() = assignments.count { it.statusEnum != AssignmentStatus.DONE }

    val pendingSyncCount: Int
        get() = modules.count { it.syncEnum == SyncState.PENDING_SYNC } +
            notes.count { it.syncEnum == SyncState.PENDING_SYNC } +
            assignments.count { it.syncEnum == SyncState.PENDING_SYNC }
}

class MainViewModel(
    private val appContext: Application,
    private val userId: String,
    private val academicRepo: AcademicRepository,
    private val authRepo: AuthRepository,
    private val sessionPrefs: SessionPreferences
) : ViewModel() {

    private val _selectedSemester = MutableStateFlow<Int?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _onlyBookmarked = MutableStateFlow(false)
    private val _onlyOffline = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _storageBytes = MutableStateFlow(FileValidationUtils.calculateLocalStorageBytes(appContext))

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val filterFlow = combine(
        _selectedSemester,
        _searchQuery,
        _onlyBookmarked,
        _onlyOffline
    ) { sem, q, bm, off ->
        FilterParams(sem, q, bm, off)
    }

    val uiState: StateFlow<MainUiState> = combine(
        authRepo.observeProfile(userId),
        sessionPrefs.settingsFlow,
        academicRepo.observeSemesters(userId),
        academicRepo.observeCourses(userId),
        academicRepo.observeModules(userId),
        academicRepo.observeNotes(userId),
        academicRepo.observeAssignments(userId),
        academicRepo.observeHistory(userId),
        filterFlow,
        NetworkUtils.observeConnectivity(appContext),
        _isSyncing,
        _storageBytes
    ) { arr ->
        val profile = arr[0] as ProfileEntity?
        val session = arr[1] as AppSessionSettings
        @Suppress("UNCHECKED_CAST")
        val semesters = arr[2] as List<SemesterEntity>
        @Suppress("UNCHECKED_CAST")
        val courses = arr[3] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val modules = arr[4] as List<ModuleEntity>
        @Suppress("UNCHECKED_CAST")
        val notes = arr[5] as List<NoteEntity>
        @Suppress("UNCHECKED_CAST")
        val assignments = arr[6] as List<AssignmentEntity>
        @Suppress("UNCHECKED_CAST")
        val history = arr[7] as List<StudyHistoryEntity>
        val filters = arr[8] as FilterParams
        val online = arr[9] as Boolean
        val syncing = arr[10] as Boolean
        val bytes = arr[11] as Long

        MainUiState(
            isLoading = false,
            profile = profile,
            session = session,
            semesters = semesters,
            courses = courses,
            modules = modules,
            notes = notes,
            assignments = assignments,
            history = history,
            selectedSemester = filters.semester,
            searchQuery = filters.query,
            onlyBookmarked = filters.onlyBookmarked,
            onlyOfflineSaved = filters.onlyOffline,
            isOnline = online,
            isSyncing = syncing,
            storageUsageBytes = bytes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState()
    )

    init {
        // Automatic background sync when connectivity returns and cloud session is active
        viewModelScope.launch {
            NetworkUtils.observeConnectivity(appContext)
                .distinctUntilChanged()
                .collect { online ->
                    val currentSession = uiState.value.session
                    if (online && currentSession.isSupabaseSession && currentSession.accessToken.isNotBlank()) {
                        if (uiState.value.pendingSyncCount > 0) {
                            syncNow(silent = true)
                        }
                    }
                }
        }
    }

    fun selectSemester(semester: Int?) {
        _selectedSemester.value = semester
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleBookmarkedFilter() {
        _onlyBookmarked.value = !_onlyBookmarked.value
    }

    fun toggleOfflineFilter() {
        _onlyOffline.value = !_onlyOffline.value
    }

    fun saveCourse(
        courseId: String?,
        semester: Int,
        code: String,
        name: String,
        lecturer: String,
        academicYear: String
    ) {
        viewModelScope.launch {
            academicRepo.saveCourse(userId, courseId, semester, code, name, lecturer, academicYear)
                .onSuccess { _events.tryEmit("Mata kuliah \"$name\" tersimpan.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menyimpan mata kuliah.") }
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch {
            academicRepo.deleteCourse(userId, course.id)
            _events.tryEmit("Mata kuliah \"${course.courseName}\" dihapus.")
        }
    }

    fun importModule(
        course: CourseEntity,
        title: String,
        description: String,
        keywords: String,
        uri: Uri,
        saveOffline: Boolean
    ) {
        viewModelScope.launch {
            academicRepo.importAndSaveModule(userId, course, title, description, keywords, uri, saveOffline)
                .onSuccess {
                    refreshStorageUsage()
                    _events.tryEmit("Modul \"${it.title}\" berhasil ditambahkan.")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal mengunggah dokumen.") }
        }
    }

    fun updateModuleMetadata(
        module: ModuleEntity,
        title: String,
        description: String,
        keywords: String
    ) {
        viewModelScope.launch {
            academicRepo.updateModuleMetadata(userId, module, title, description, keywords)
                .onSuccess { _events.tryEmit("Informasi modul diperbarui.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal memperbarui modul.") }
        }
    }

    fun deleteModule(module: ModuleEntity) {
        viewModelScope.launch {
            academicRepo.deleteModule(userId, module, uiState.value.session.accessToken)
            refreshStorageUsage()
            _events.tryEmit("Modul \"${module.title}\" dihapus.")
        }
    }

    fun toggleBookmark(module: ModuleEntity) {
        viewModelScope.launch {
            academicRepo.toggleBookmark(userId, module)
        }
    }

    fun toggleOfflineSaved(module: ModuleEntity) {
        viewModelScope.launch {
            if (!module.isOfflineSaved && module.localFilePath.isBlank()) {
                academicRepo.downloadModuleFromSupabase(module, uiState.value.session.accessToken)
                    .onSuccess {
                        refreshStorageUsage()
                        _events.tryEmit("Dokumen \"${it.title}\" diunduh untuk mode offline.")
                    }
                    .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal mengunduh dokumen.") }
            } else {
                academicRepo.toggleOfflineSaved(module)
                val msg = if (!module.isOfflineSaved) "Ditandai tersedia offline." else "Status offline dilepas."
                _events.tryEmit(msg)
            }
        }
    }

    fun markModuleOpened(module: ModuleEntity) {
        viewModelScope.launch {
            academicRepo.markModuleOpened(userId, module)
        }
    }

    fun saveNote(
        noteId: String?,
        title: String,
        content: String,
        module: ModuleEntity?,
        imageUri: Uri?,
        existingImagePath: String
    ) {
        viewModelScope.launch {
            academicRepo.saveNote(userId, noteId, title, content, module, imageUri, existingImagePath)
                .onSuccess {
                    refreshStorageUsage()
                    _events.tryEmit("Catatan tersimpan.")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menyimpan catatan.") }
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            academicRepo.deleteNote(userId, note)
            refreshStorageUsage()
            _events.tryEmit("Catatan dihapus.")
        }
    }

    fun saveAssignment(
        assignmentId: String?,
        title: String,
        courseName: String,
        courseId: String?,
        description: String,
        deadlineMillis: Long,
        status: AssignmentStatus,
        reminderEnabled: Boolean,
        notificationsAllowed: Boolean
    ) {
        viewModelScope.launch {
            academicRepo.saveAssignment(
                userId, assignmentId, title, courseName, courseId,
                description, deadlineMillis, status, reminderEnabled, notificationsAllowed
            )
                .onSuccess { _events.tryEmit("Tugas \"$title\" tersimpan.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menyimpan tugas.") }
        }
    }

    fun updateAssignmentStatus(assignment: AssignmentEntity, nextStatus: AssignmentStatus) {
        viewModelScope.launch {
            academicRepo.updateAssignmentStatus(userId, assignment, nextStatus)
        }
    }

    fun deleteAssignment(assignment: AssignmentEntity) {
        viewModelScope.launch {
            academicRepo.deleteAssignment(userId, assignment)
            _events.tryEmit("Tugas dihapus.")
        }
    }

    fun updateProfile(fullName: String, university: String, major: String, semester: Int) {
        viewModelScope.launch {
            authRepo.updateProfile(
                userId = userId,
                fullName = fullName,
                university = university,
                major = major,
                semester = semester,
                accessToken = uiState.value.session.accessToken
            )
                .onSuccess { _events.tryEmit("Profil diperbarui.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal memperbarui profil.") }
        }
    }

    fun setThemeMode(darkOverride: Boolean?) {
        viewModelScope.launch { sessionPrefs.setThemeMode(darkOverride) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { sessionPrefs.setNotificationsEnabled(enabled) }
    }

    fun clearCache() {
        val cleared = FileValidationUtils.clearAppCache(appContext)
        refreshStorageUsage()
        _events.tryEmit("Cache dibersihkan (${FileValidationUtils.formatFileSize(cleared)}).")
    }

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            val res = academicRepo.syncWithSupabase(userId, uiState.value.session.accessToken)
            _isSyncing.value = false
            res.onSuccess { if (!silent) _events.tryEmit(it) }
                .onFailure { if (!silent) _events.tryEmit(it.localizedMessage ?: "Sinkronisasi gagal.") }
        }
    }

    private fun refreshStorageUsage() {
        _storageBytes.value = FileValidationUtils.calculateLocalStorageBytes(appContext)
    }

    private data class FilterParams(
        val semester: Int?,
        val query: String,
        val onlyBookmarked: Boolean,
        val onlyOffline: Boolean
    )

    companion object {
        fun factory(userId: String) = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = ModulKuDatabase.getInstance(app)
                val prefs = SessionPreferences(app)
                val dao = db.modulKuDao()
                MainViewModel(
                    appContext = app,
                    userId = userId,
                    academicRepo = AcademicRepository(app, dao, prefs),
                    authRepo = AuthRepository(app, dao, prefs),
                    sessionPrefs = prefs
                )
            }
        }
    }
}
