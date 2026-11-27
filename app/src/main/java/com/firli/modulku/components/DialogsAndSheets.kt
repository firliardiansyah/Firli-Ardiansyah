package com.firli.modulku.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.firli.modulku.data.local.AssignmentEntity
import com.firli.modulku.data.local.CourseEntity
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.data.local.NoteEntity
import com.firli.modulku.domain.AssignmentStatus
import com.firli.modulku.domain.DocumentFormat
import com.firli.modulku.utils.FileValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditCourseSheet(
    initialCourse: CourseEntity?,
    defaultSemester: Int,
    onDismiss: () -> Unit,
    onSave: (semester: Int, code: String, name: String, lecturer: String, year: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var semester by remember(initialCourse) { mutableIntStateOf(initialCourse?.semesterNumber ?: defaultSemester) }
    var code by remember(initialCourse) { mutableStateOf(initialCourse?.courseCode ?: "") }
    var name by remember(initialCourse) { mutableStateOf(initialCourse?.courseName ?: "") }
    var lecturer by remember(initialCourse) { mutableStateOf(initialCourse?.lecturerName ?: "") }
    var academicYear by remember(initialCourse) { mutableStateOf(initialCourse?.academicYear ?: "2026/2027") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialCourse == null) "Tambah Mata Kuliah" else "Ubah Mata Kuliah",
                style = MaterialTheme.typography.headlineSmall
            )
            Text("Pilih Semester (1 – 8)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..8).forEach { sem ->
                    FilterChip(
                        selected = semester == sem,
                        onClick = { semester = sem },
                        label = { Text("Sem $sem") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 20) code = it },
                label = { Text("Kode Mata Kuliah") },
                placeholder = { Text("Contoh: IF301") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Nama Mata Kuliah") },
                placeholder = { Text("Contoh: Kecerdasan Buatan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lecturer,
                onValueChange = { if (it.length <= 80) lecturer = it },
                label = { Text("Nama Dosen") },
                placeholder = { Text("Contoh: Dr. Andi Wijaya, M.Kom.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = academicYear,
                onValueChange = { if (it.length <= 20) academicYear = it },
                label = { Text("Tahun Akademik") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(semester, code, name, lecturer, academicYear) },
                enabled = code.isNotBlank() && name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text("Simpan Mata Kuliah")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddModuleSheet(
    courses: List<CourseEntity>,
    initialCourse: CourseEntity?,
    onDismiss: () -> Unit,
    onImport: (course: CourseEntity, title: String, desc: String, keywords: String, uri: Uri, saveOffline: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCourse by remember(initialCourse, courses) {
        mutableStateOf(initialCourse ?: courses.firstOrNull())
    }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var saveOffline by remember { mutableStateOf(true) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            if (title.isBlank()) {
                title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Modul Kuliah"
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Unggah Modul Perkuliahan", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Format didukung: PDF, DOC, DOCX, PPT, PPTX, JPG, PNG (maks. 20 MB).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (courses.isEmpty()) {
                ErrorStateView("Buat minimal satu mata kuliah terlebih dahulu sebelum mengunggah modul.")
            } else {
                Text("Pilih Mata Kuliah", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourse?.id == course.id,
                            onClick = { selectedCourse = course },
                            label = { Text("${course.courseCode} • ${course.courseName}") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { docPicker.launch(FileValidationUtils.SUPPORTED_MIME_TYPES) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("pick_document_button")
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (pickedUri == null) "Pilih Dokumen dari Perangkat" else "Dokumen Terpilih (Ketuk untuk Ganti)")
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Judul Modul") },
                placeholder = { Text("Contoh: Pertemuan 3 - Normalisasi Database") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 240) description = it },
                label = { Text("Deskripsi Singkat") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = keywords,
                onValueChange = { if (it.length <= 120) keywords = it },
                label = { Text("Kata Kunci Pencarian (pisahkan dengan koma)") },
                placeholder = { Text("normalisasi, 3NF, ERD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Simpan untuk Mode Offline", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Dokumen tetap bisa dibuka & dianalisis tanpa internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = saveOffline, onCheckedChange = { saveOffline = it })
            }

            Button(
                onClick = {
                    val c = selectedCourse
                    val uri = pickedUri
                    if (c != null && uri != null) {
                        onImport(c, title, description, keywords, uri, saveOffline)
                    }
                },
                enabled = selectedCourse != null && pickedUri != null && title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("submit_upload_module")
            ) {
                Text("Simpan Modul")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditModuleSheet(
    module: ModuleEntity,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, keywords: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(module) { mutableStateOf(module.title) }
    var description by remember(module) { mutableStateOf(module.description) }
    var keywords by remember(module) { mutableStateOf(module.keywords) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit Informasi Modul", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Judul Modul") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 240) description = it },
                label = { Text("Deskripsi") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = keywords,
                onValueChange = { if (it.length <= 120) keywords = it },
                label = { Text("Kata Kunci") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(title, description, keywords) },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text("Simpan Perubahan")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditNoteSheet(
    initialNote: NoteEntity?,
    modules: List<ModuleEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, linkedModule: ModuleEntity?, imageUri: Uri?, existingPath: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialNote) { mutableStateOf(initialNote?.title ?: "") }
    var content by remember(initialNote) { mutableStateOf(initialNote?.content ?: "") }
    var linkedModule by remember(initialNote, modules) {
        mutableStateOf(modules.firstOrNull { it.id == initialNote?.moduleId })
    }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialNote == null) "Buat Catatan Kuliah" else "Edit Catatan Kuliah",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Judul Catatan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Isi Catatan / Ringkasan Pribadi") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            if (modules.isNotEmpty()) {
                Text("Hubungkan dengan Modul (opsional)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = linkedModule == null,
                        onClick = { linkedModule = null },
                        label = { Text("Tanpa Modul") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    modules.take(6).forEach { mod ->
                        FilterChip(
                            selected = linkedModule?.id == mod.id,
                            onClick = { linkedModule = mod },
                            label = { Text(mod.title, maxLines = 1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (pickedImageUri != null || initialNote?.localImagePath?.isNotBlank() == true) "Ganti Gambar Pendukung" else "Lampirkan Gambar Pendukung")
            }

            Button(
                onClick = {
                    onSave(title, content, linkedModule, pickedImageUri, initialNote?.localImagePath.orEmpty())
                },
                enabled = title.isNotBlank() && content.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text("Simpan Catatan")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditAssignmentSheet(
    initialAssignment: AssignmentEntity?,
    courses: List<CourseEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, courseName: String, courseId: String?, desc: String, deadlineMillis: Long, status: AssignmentStatus, reminder: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialAssignment) { mutableStateOf(initialAssignment?.title ?: "") }
    var selectedCourse by remember(initialAssignment, courses) {
        mutableStateOf(courses.firstOrNull { it.id == initialAssignment?.courseId })
    }
    var customCourseName by remember(initialAssignment) {
        mutableStateOf(initialAssignment?.courseName ?: courses.firstOrNull()?.courseName.orEmpty())
    }
    var description by remember(initialAssignment) { mutableStateOf(initialAssignment?.description ?: "") }
    var daysFromNow by remember { mutableIntStateOf(3) }
    var deadlineMillis by remember(initialAssignment) {
        mutableLongStateOf(initialAssignment?.deadlineMillis ?: (System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000))
    }
    var status by remember(initialAssignment) {
        mutableStateOf(initialAssignment?.statusEnum ?: AssignmentStatus.TODO)
    }
    var reminder by remember(initialAssignment) {
        mutableStateOf(initialAssignment?.reminderEnabled ?: true)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialAssignment == null) "Tambah Tugas Kuliah" else "Edit Tugas Kuliah",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Nama Tugas") },
                placeholder = { Text("Contoh: Laporan Praktikum Modul 4") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (courses.isNotEmpty()) {
                Text("Pilih Mata Kuliah", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourse?.id == course.id,
                            onClick = {
                                selectedCourse = course
                                customCourseName = course.courseName
                            },
                            label = { Text(course.courseName) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
            OutlinedTextField(
                value = customCourseName,
                onValueChange = { customCourseName = it },
                label = { Text("Nama Mata Kuliah") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Deskripsi Tugas") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Target Deadline", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Besok", 3 to "3 Hari", 7 to "1 Minggu", 14 to "2 Minggu").forEach { (days, label) ->
                    FilterChip(
                        selected = daysFromNow == days,
                        onClick = {
                            daysFromNow = days
                            deadlineMillis = System.currentTimeMillis() + days * 24L * 60 * 60 * 1000
                        },
                        label = { Text(label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Text("Status Pengerjaan", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssignmentStatus.entries.forEach { s ->
                    FilterChip(
                        selected = status == s,
                        onClick = { status = s },
                        label = { Text(s.label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aktifkan Pengingat Deadline", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Kirim notifikasi otomatis sebelum batas waktu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = reminder, onCheckedChange = { reminder = it })
            }

            Button(
                onClick = {
                    onSave(title, customCourseName, selectedCourse?.id, description, deadlineMillis, status, reminder)
                },
                enabled = title.isNotBlank() && customCourseName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Text("Simpan Tugas")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentViewerDialog(
    module: ModuleEntity,
    onDismiss: () -> Unit,
    onAskAi: (ModuleEntity) -> Unit
) {
    val context = LocalContext.current
    val file = remember(module.localFilePath) { File(module.localFilePath) }
    var currentPage by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    LaunchedEffect(module.localFilePath, currentPage) {
        if (module.formatEnum == DocumentFormat.PDF && file.exists()) {
            isRendering = true
            renderedBitmap = withContext(Dispatchers.IO) {
                FileValidationUtils.renderPdfPage(file, currentPage)
            }
            isRendering = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = {
                        Column {
                            Text(module.title, maxLines = 1, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${module.fileFormat} • ${module.courseName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup penampil")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { FileValidationUtils.openExternalDocument(context, module.localFilePath, module.formatEnum) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Buka di aplikasi lain")
                        }
                        IconButton(
                            onClick = { onAskAi(module) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Tanya AI tentang modul ini")
                        }
                    }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!file.exists()) {
                        EmptyStateView(
                            title = "File Belum Tersedia di Perangkat",
                            subtitle = "Unduh modul ke penyimpanan offline terlebih dahulu atau impor ulang dokumen."
                        )
                    } else {
                        when (module.formatEnum) {
                            DocumentFormat.PDF -> {
                                if (isRendering) {
                                    CircularProgressIndicator()
                                } else if (renderedBitmap != null) {
                                    Image(
                                        bitmap = renderedBitmap!!.asImageBitmap(),
                                        contentDescription = "Halaman ${currentPage + 1} dari ${module.pageCount}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    EmptyStateView(
                                        title = "Pratinjau PDF Tidak Tersedia",
                                        subtitle = "Gunakan tombol Buka di Aplikasi Lain pada pojok kanan atas.",
                                        actionLabel = "Buka Eksternal",
                                        onAction = {
                                            FileValidationUtils.openExternalDocument(context, module.localFilePath, module.formatEnum)
                                        }
                                    )
                                }
                            }
                            DocumentFormat.JPG, DocumentFormat.PNG -> {
                                AsyncImage(
                                    model = file,
                                    contentDescription = module.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                EmptyStateView(
                                    title = "Dokumen ${module.fileFormat} Siap Dibuka",
                                    subtitle = "Dokumen Word/PowerPoint dibuka menggunakan aplikasi penampil dokumen yang terpasang di perangkat Anda.",
                                    actionLabel = "Buka dengan Aplikasi Lain",
                                    onAction = {
                                        FileValidationUtils.openExternalDocument(context, module.localFilePath, module.formatEnum)
                                    }
                                )
                            }
                        }
                    }
                }

                if (module.formatEnum == DocumentFormat.PDF && file.exists()) {
                    Surface(
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (currentPage > 0) currentPage-- },
                                enabled = currentPage > 0,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Halaman sebelumnya")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sebelumnya")
                            }
                            Text(
                                text = "Hal ${currentPage + 1} / ${module.pageCount.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            OutlinedButton(
                                onClick = { if (currentPage + 1 < module.pageCount) currentPage++ },
                                enabled = currentPage + 1 < module.pageCount,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Berikutnya")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Halaman berikutnya")
                            }
                        }
                    }
                }
            }
        }
    }
}
