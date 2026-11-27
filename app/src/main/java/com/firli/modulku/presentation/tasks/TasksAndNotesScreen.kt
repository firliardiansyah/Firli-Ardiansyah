package com.firli.modulku.presentation.tasks

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.firli.modulku.components.AssignmentCard
import com.firli.modulku.components.EmptyStateView
import com.firli.modulku.components.NoteCard
import com.firli.modulku.data.local.AssignmentEntity
import com.firli.modulku.data.local.NoteEntity
import com.firli.modulku.domain.AssignmentStatus
import com.firli.modulku.viewmodel.MainUiState

@Composable
fun TasksAndNotesScreen(
    uiState: MainUiState,
    onAddAssignment: () -> Unit,
    onEditAssignment: (AssignmentEntity) -> Unit,
    onCycleAssignmentStatus: (AssignmentEntity, AssignmentStatus) -> Unit,
    onDeleteAssignment: (AssignmentEntity) -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tugas, 1 = Catatan
    var selectedStatusFilter by remember { mutableStateOf<AssignmentStatus?>(null) }
    var assignmentToDelete by remember { mutableStateOf<AssignmentEntity?>(null) }
    var noteToDelete by remember { mutableStateOf<NoteEntity?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Tugas (${uiState.assignments.size})") },
                    modifier = Modifier.testTag("tab_assignments")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Catatan (${uiState.notes.size})") },
                    modifier = Modifier.testTag("tab_notes")
                )
            }

            if (selectedTab == 0) {
                val filteredAssignments = remember(uiState.assignments, selectedStatusFilter) {
                    if (selectedStatusFilter == null) uiState.assignments
                    else uiState.assignments.filter { it.statusEnum == selectedStatusFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Izinkan notifikasi agar pengingat deadline tugas dapat tampil.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    ) {
                                        Text("Izinkan")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daftar Tugas Kuliah", style = MaterialTheme.typography.titleLarge)
                            Button(
                                onClick = onAddAssignment,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_assignment_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tugas")
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedStatusFilter == null,
                                    onClick = { selectedStatusFilter = null },
                                    label = { Text("Semua") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            items(AssignmentStatus.entries) { status ->
                                FilterChip(
                                    selected = selectedStatusFilter == status,
                                    onClick = { selectedStatusFilter = status },
                                    label = { Text(status.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }

                    if (filteredAssignments.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Belum Ada Tugas",
                                subtitle = "Catat tugas kuliah lengkap dengan deadline dan pengingat otomatis.",
                                actionLabel = "Tambah Tugas",
                                onAction = onAddAssignment
                            )
                        }
                    } else {
                        items(filteredAssignments, key = { it.id }) { assignment ->
                            AssignmentCard(
                                assignment = assignment,
                                onCycleStatus = {
                                    val next = when (assignment.statusEnum) {
                                        AssignmentStatus.TODO -> AssignmentStatus.IN_PROGRESS
                                        AssignmentStatus.IN_PROGRESS -> AssignmentStatus.DONE
                                        AssignmentStatus.DONE -> AssignmentStatus.TODO
                                    }
                                    onCycleAssignmentStatus(assignment, next)
                                },
                                onEdit = { onEditAssignment(assignment) },
                                onDelete = { assignmentToDelete = assignment }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Catatan Kuliah", style = MaterialTheme.typography.titleLarge)
                            Button(
                                onClick = onAddNote,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_note_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Catatan")
                            }
                        }
                    }

                    if (uiState.notes.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Belum Ada Catatan",
                                subtitle = "Buat catatan materi, hubungkan dengan modul, dan lampirkan foto papan tulis atau diagram.",
                                actionLabel = "Buat Catatan",
                                onAction = onAddNote
                            )
                        }
                    } else {
                        items(uiState.notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                onEdit = { onEditNote(note) },
                                onDelete = { noteToDelete = note }
                            )
                        }
                    }
                }
            }
        }
    }

    assignmentToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { assignmentToDelete = null },
            title = { Text("Hapus Tugas?") },
            text = { Text("Tugas \"${target.title}\" akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = { onDeleteAssignment(target); assignmentToDelete = null }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { assignmentToDelete = null }) { Text("Batal") }
            }
        )
    }

    noteToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Hapus Catatan?") },
            text = { Text("Catatan \"${target.title}\" akan dihapus.") },
            confirmButton = {
                TextButton(onClick = { onDeleteNote(target); noteToDelete = null }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) { Text("Batal") }
            }
        )
    }
}
