package com.firli.modulku.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.firli.modulku.domain.DocumentFormat
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedDocumentResult(
    val fileName: String,
    val localPath: String,
    val format: DocumentFormat,
    val sizeBytes: Long,
    val pageCount: Int
)

object FileValidationUtils {
    const val MAX_FILE_SIZE_BYTES = 20L * 1024L * 1024L // 20 MB

    val SUPPORTED_MIME_TYPES = arrayOf(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-powerpoint",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "image/jpeg",
        "image/png"
    )

    fun importDocumentSafely(context: Context, uri: Uri): Result<ImportedDocumentResult> {
        return try {
            val resolver = context.contentResolver
            var displayName = "dokumen_${System.currentTimeMillis()}"
            var reportedSize = -1L

            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx != -1) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                    if (sizeIdx != -1) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            if (reportedSize > MAX_FILE_SIZE_BYTES) {
                return Result.failure(IllegalArgumentException("Ukuran file melebihi batas maksimum 20 MB."))
            }

            val mimeType = resolver.getType(uri).orEmpty()
            val format = DocumentFormat.fromFileNameOrMime(displayName, mimeType)
                ?: return Result.failure(
                    IllegalArgumentException("Format file tidak didukung. Gunakan PDF, DOC, DOCX, PPT, PPTX, JPG, atau PNG.")
                )

            val modulesDir = File(context.filesDir, "modules").apply { mkdirs() }
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetFile = File(modulesDir, "${UUID.randomUUID().toString().take(8)}_$safeName")

            var totalBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_FILE_SIZE_BYTES) {
                            targetFile.delete()
                            return Result.failure(IllegalArgumentException("Ukuran file melebihi batas 20 MB."))
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return Result.failure(IllegalStateException("Gagal membaca berkas dari perangkat."))

            if (totalBytes <= 0L) {
                targetFile.delete()
                return Result.failure(IllegalArgumentException("File kosong atau tidak dapat dibaca."))
            }

            val pageCount = if (format == DocumentFormat.PDF) {
                countPdfPages(targetFile)
            } else {
                1
            }

            Result.success(
                ImportedDocumentResult(
                    fileName = displayName,
                    localPath = targetFile.absolutePath,
                    format = format,
                    sizeBytes = totalBytes,
                    pageCount = pageCount
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyNoteImageSafely(context: Context, uri: Uri): Result<String> {
        return try {
            val dir = File(context.filesDir, "note_images").apply { mkdirs() }
            val target = File(dir, "note_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Gagal membuka gambar."))
            Result.success(target.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun countPdfPages(file: File): Int {
        if (!file.exists()) return 1
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { renderer ->
                    renderer.pageCount.coerceAtLeast(1)
                }
            }
        } catch (_: Exception) {
            1
        }
    }

    fun renderPdfPage(file: File, pageIndex: Int, targetWidth: Int = 1080): Bitmap? {
        if (!file.exists()) return null
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openExternalDocument(context: Context, localPath: String, format: DocumentFormat): Result<Unit> {
        return try {
            val file = File(localPath)
            if (!file.exists()) {
                return Result.failure(IllegalStateException("File lokal belum tersedia. Unduh atau impor ulang dokumen."))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, format.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Buka dokumen dengan"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Tidak ada aplikasi penampil untuk format ${format.name}."))
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.2f MB", mb)
    }

    fun calculateLocalStorageBytes(context: Context): Long {
        val modulesSize = File(context.filesDir, "modules").walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val notesSize = File(context.filesDir, "note_images").walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val cacheSize = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return modulesSize + notesSize + cacheSize
    }

    fun clearAppCache(context: Context): Long {
        val before = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return before
    }
}
