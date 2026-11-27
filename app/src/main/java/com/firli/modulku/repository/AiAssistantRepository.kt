package com.firli.modulku.repository

import android.graphics.BitmapFactory
import android.util.Log
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.domain.AiTaskType
import com.firli.modulku.domain.DocumentFormat
import com.firli.modulku.domain.QuizQuestion
import com.firli.modulku.utils.FileValidationUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

class AiAssistantRepository {
    private val generalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "Kamu adalah ModulKu Academic Assistant untuk mahasiswa Indonesia. " +
                        "ATURAN KETAT: Jawab HANYA berdasarkan dokumen/modul yang diberikan pengguna. " +
                        "DILARANG mengarang fakta atau materi di luar dokumen. " +
                        "Selalu sertakan referensi nomor halaman sumber jawaban dengan format [Hal. X] (atau [Hal. 1] untuk dokumen 1 halaman / gambar). " +
                        "Jika informasi yang ditanyakan tidak ditemukan di dalam dokumen, nyatakan secara eksplisit bahwa materi tersebut tidak ada dalam dokumen yang dipilih."
                )
            }
        )
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Pertanyaan pilihan ganda berbasis dokumen"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Tepat 4 pilihan jawaban (A, B, C, D tanpa prefix huruf)"
                        ),
                        "correctIndex" to Schema.integer(description = "Indeks jawaban benar 0 sampai 3"),
                        "explanation" to Schema.string(description = "Penjelasan singkat mengapa jawaban tersebut benar"),
                        "pageReference" to Schema.string(description = "Referensi halaman sumber, misal: Hal. 3")
                    )
                ),
                description = "Daftar 5 soal pilihan ganda berbasis materi dokumen"
            )
        )
    )

    private val quizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
            },
            systemInstruction = content {
                text(
                    "Kamu adalah pembuat soal kuis akademik ModulKu. Buat tepat 5 soal pilihan ganda " +
                        "HANYA berdasarkan isi dokumen terlampir. Sertakan nomor halaman sumber yang akurat pada setiap soal."
                )
            }
        )
    }

    fun streamDocumentAssistant(
        module: ModuleEntity,
        taskType: AiTaskType,
        userQuestion: String = ""
    ): Flow<String> = flow {
        val requestContent = withContext(Dispatchers.IO) {
            buildGroundedContent(module, taskType, userQuestion)
        }
        val sb = StringBuilder()
        withTimeout(60_000L) {
            generalModel.generateContentStream(requestContent).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) {
            throw IllegalStateException("AI tidak mengembalikan jawaban. Pastikan dokumen tidak kosong atau coba lagi.")
        }
    }

    suspend fun generateQuiz(module: ModuleEntity): Result<List<QuizQuestion>> {
        return try {
            val requestContent = withContext(Dispatchers.IO) {
                buildGroundedContent(module, AiTaskType.QUIZ, "")
            }
            val response = withTimeout(60_000L) {
                quizModel.generateContent(requestContent)
            }
            val jsonString = response.text ?: throw IllegalStateException("Respons kuis kosong.")
            val root = JSONObject(jsonString)
            val arr = root.getJSONArray("questions")
            val list = (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val optsArr = obj.getJSONArray("options")
                val options = (0 until optsArr.length()).map { optsArr.getString(it) }
                QuizQuestion(
                    question = obj.getString("question"),
                    options = options,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                    explanation = obj.optString("explanation", ""),
                    pageReference = obj.optString("pageReference", "Hal. 1")
                )
            }
            Result.success(list)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out", e)
            Result.failure(IllegalStateException("Pembuatan kuis melebihi batas waktu 60 detik. Silakan coba lagi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal membuat kuis dari dokumen."))
        }
    }

    private fun buildGroundedContent(
        module: ModuleEntity,
        taskType: AiTaskType,
        userQuestion: String
    ): Content {
        val file = File(module.localFilePath)
        val hasLocalFile = module.localFilePath.isNotBlank() && file.exists()
        val taskInstruction = when (taskType) {
            AiTaskType.SUMMARY -> "Ringkas seluruh isi dokumen '${module.title}' secara terstruktur (poin utama per bagian) beserta referensi halaman [Hal. X] pada tiap poin."
            AiTaskType.QUESTIONS -> "Buat 6 pertanyaan latihan pemahaman dari dokumen '${module.title}' lengkap dengan poin jawaban singkat dan referensi halaman [Hal. X]."
            AiTaskType.QUIZ -> "Buat 5 soal pilihan ganda dengan 4 opsi jawaban berdasarkan dokumen '${module.title}', lengkap dengan penjelasan dan referensi halaman."
            AiTaskType.EXPLAIN -> "Jelaskan konsep atau materi tersulit dalam dokumen '${module.title}' dengan bahasa mahasiswa yang mudah dipahami, analogi praktis, dan sitasi [Hal. X]."
            AiTaskType.QA_CHAT -> "Pertanyaan mahasiswa: \"$userQuestion\". Jawab secara akurat HANYA berdasarkan dokumen '${module.title}' dan cantumkan referensi [Hal. X]. Jika tidak ada di dokumen, katakan dengan jujur."
        }

        return content {
            text(
                "Metadata Modul:\n" +
                    "- Judul: ${module.title}\n" +
                    "- Mata Kuliah: ${module.courseName} (Semester ${module.semesterNumber})\n" +
                    "- Deskripsi: ${module.description.ifBlank { "-" }}\n" +
                    "- Kata Kunci: ${module.keywords.ifBlank { "-" }}\n" +
                    "- Format: ${module.fileFormat}, Jumlah Halaman: ${module.pageCount}\n\n" +
                    "Instruksi: $taskInstruction"
            )

            if (hasLocalFile && file.length() <= FileValidationUtils.MAX_FILE_SIZE_BYTES) {
                when (module.formatEnum) {
                    DocumentFormat.PDF -> {
                        val bytes = file.readBytes()
                        inlineData(bytes, "application/pdf")
                    }
                    DocumentFormat.JPG, DocumentFormat.PNG -> {
                        val bmp = BitmapFactory.decodeFile(file.absolutePath)
                        if (bmp != null) {
                            image(bmp)
                        }
                    }
                    else -> {
                        text(
                            "Catatan format: File lokal bertipe ${module.fileFormat} (${module.fileName}). " +
                                "Gunakan metadata dan teks pratinjau berikut: ${module.extractedTextPreview.ifBlank { module.description }}"
                        )
                    }
                }
            } else {
                text(
                    "Catatan: File dokumen biner belum diunduh ke penyimpanan lokal perangkat. " +
                        "Beritahu pengguna jika detail halaman spesifik tidak dapat dibaca tanpa file PDF lokal."
                )
            }
        }
    }

    private companion object {
        const val TAG = "AiAssistantRepo"
    }
}
