package com.firli.modulku.domain

enum class DocumentFormat(val mimeType: String, val extension: String) {
    PDF("application/pdf", "pdf"),
    DOC("application/msword", "doc"),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx"),
    PPT("application/vnd.ms-powerpoint", "ppt"),
    PPTX("application/vnd.openxmlformats-officedocument.presentationml.presentation", "pptx"),
    JPG("image/jpeg", "jpg"),
    PNG("image/png", "png");

    companion object {
        fun fromName(raw: String?): DocumentFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PDF

        fun fromFileNameOrMime(fileName: String, mimeType: String): DocumentFormat? {
            val lower = fileName.lowercase()
            return when {
                lower.endsWith(".pdf") || mimeType == PDF.mimeType -> PDF
                lower.endsWith(".docx") || mimeType == DOCX.mimeType -> DOCX
                lower.endsWith(".doc") || mimeType == DOC.mimeType -> DOC
                lower.endsWith(".pptx") || mimeType == PPTX.mimeType -> PPTX
                lower.endsWith(".ppt") || mimeType == PPT.mimeType -> PPT
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || mimeType == JPG.mimeType -> JPG
                lower.endsWith(".png") || mimeType == PNG.mimeType -> PNG
                else -> null
            }
        }
    }
}

enum class AssignmentStatus(val label: String) {
    TODO("Belum Dikerjakan"),
    IN_PROGRESS("Sedang Dikerjakan"),
    DONE("Selesai");

    companion object {
        fun fromName(raw: String?): AssignmentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TODO
    }
}

enum class SyncState(val label: String) {
    SYNCED("Tersinkronisasi"),
    PENDING_SYNC("Menunggu Sinkron"),
    LOCAL_ONLY("Lokal Offline");

    companion object {
        fun fromName(raw: String?): SyncState =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOCAL_ONLY
    }
}

enum class AiTaskType(val label: String, val promptHint: String) {
    SUMMARY("Ringkas Modul", "Buat ringkasan terstruktur dari isi dokumen ini."),
    QUESTIONS("Buat Pertanyaan", "Buat daftar pertanyaan latihan pemahaman beserta jawabannya."),
    QUIZ("Kuis Pilihan Ganda", "Buat 5 soal kuis pilihan ganda (A-D) dari dokumen ini."),
    EXPLAIN("Jelaskan Konsep", "Jelaskan konsep paling penting/sulit dengan bahasa sederhana & analogi."),
    QA_CHAT("Tanya Dokumen", "Jawab pertanyaan spesifik mahasiswa berdasarkan dokumen.")
}

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val pageReference: String
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val pageCitations: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)
