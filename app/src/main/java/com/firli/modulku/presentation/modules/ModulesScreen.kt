package com.firli.modulku.presentation.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.firli.modulku.components.CourseFolderCard
import com.firli.modulku.components.EmptyStateView
import com.firli.modulku.components.ModuleItemCard
import com.firli.modulku.data.local.CourseEntity
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.viewmodel.MainUiState

@Composable
fun ModulesScreen(
    uiState: MainUiState,
    onSelectSemester: (Int?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleBookmarkedFilter: () -> Unit,
    onToggleOfflineFilter: () -> Unit,
    onAddCourse: () -> Unit,
    onEditCourse: (CourseEntity) -> Unit,
    onAddModule: (CourseEntity?) -> Unit,
    onOpenModule: (ModuleEntity) -> Unit,
    onToggleBookmark: (ModuleEntity) -> Unit,
    onToggleOffline: (ModuleEntity) -> Unit,
    onAskAi: (ModuleEntity) -> Unit,
    onEditModule: (ModuleEntity) -> Unit,
    onDeleteModule: (ModuleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCourseFilter by remember { mutableStateOf<CourseEntity?>(null) }
    var moduleToDelete by remember { mutableStateOf<ModuleEntity?>(null) }

    val displayedCourses = remember(uiState.courses, uiState.selectedSemester) {
        if (uiState.selectedSemester == null) uiState.courses
        else uiState.courses.filter { it.semesterNumber == uiState.selectedSemester }
    }

    val displayedModules = remember(uiState.filteredModules, selectedCourseFilter) {
        val cf = selectedCourseFilter
        if (cf == null) uiState.filteredModules
        else uiState.filteredModules.filter { it.courseId == cf.id }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    label = { Text("Cari judul modul, mata kuliah, atau kata kunci") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari") },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("module_search_input")
                )
            }

            item {
                // Quick action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddCourse,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("add_course_button")
                    ) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mata Kuliah")
                    }
                    Button(
                        onClick = { onAddModule(selectedCourseFilter) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("add_module_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Modul")
                    }
                }
            }

            item {
                // Filter chips: Bookmarked, Offline
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.onlyBookmarked,
                        onClick = onToggleBookmarkedFilter,
                        leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bookmark") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_bookmarked")
                    )
                    FilterChip(
                        selected = uiState.onlyOfflineSaved,
                        onClick = onToggleOfflineFilter,
                        leadingIcon = { Icon(Icons.Filled.DownloadDone, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Tersedia Offline") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_offline")
                    )
                }
            }

            item {
                Text("Semester 1 – 8", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = uiState.selectedSemester == null,
                            onClick = {
                                selectedCourseFilter = null
                                onSelectSemester(null)
                            },
                            label = { Text("Semua") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    items((1..8).toList()) { sem ->
                        FilterChip(
                            selected = uiState.selectedSemester == sem,
                            onClick = {
                                selectedCourseFilter = null
                                onSelectSemester(sem)
                            },
                            label = { Text("Sem $sem") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedCourseFilter == null) "Folder Mata Kuliah" else "Folder: ${selectedCourseFilter?.courseName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (selectedCourseFilter != null) {
                        TextButton(onClick = { selectedCourseFilter = null }) {
                            Text("Tampilkan Semua")
                        }
                    }
                }
            }

            if (displayedCourses.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada mata kuliah pada semester ini. Tekan \"Mata Kuliah\" untuk membuat folder baru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (selectedCourseFilter == null) {
                items(displayedCourses, key = { "course_${it.id}" }) { course ->
                    val count = uiState.modules.count { it.courseId == course.id }
                    CourseFolderCard(
                        course = course,
                        moduleCount = count,
                        onClick = { selectedCourseFilter = course },
                        onEdit = { onEditCourse(course) }
                    )
                }
            }

            item {
                Text(
                    text = "Daftar Modul (${displayedModules.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (displayedModules.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Belum Ada Modul Ditemukan",
                        subtitle = "Unggah PDF, DOC/DOCX, PPT/PPTX, atau gambar kuliah atau ubah filter pencarian Anda.",
                        actionLabel = "Upload Modul",
                        onAction = { onAddModule(selectedCourseFilter) }
                    )
                }
            } else {
                items(displayedModules, key = { "mod_${it.id}" }) { module ->
                    ModuleItemCard(
                        module = module,
                        onOpen = { onOpenModule(module) },
                        onToggleBookmark = { onToggleBookmark(module) },
                        onToggleOffline = { onToggleOffline(module) },
                        onAskAi = { onAskAi(module) },
                        onEdit = { onEditModule(module) },
                        onDelete = { moduleToDelete = module }
                    )
                }
            }
        }
    }

    moduleToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { moduleToDelete = null },
            title = { Text("Hapus Modul?") },
            text = { Text("Dokumen \"${target.title}\" akan dihapus dari daftar Anda.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteModule(target)
                        moduleToDelete = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { moduleToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
