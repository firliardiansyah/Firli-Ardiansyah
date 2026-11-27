package com.firli.modulku.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.firli.modulku.data.local.ModulKuDatabase
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.data.preferences.SessionPreferences
import com.firli.modulku.domain.AiChatMessage
import com.firli.modulku.domain.AiTaskType
import com.firli.modulku.domain.QuizQuestion
import com.firli.modulku.repository.AcademicRepository
import com.firli.modulku.repository.AiAssistantRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Loading(val taskLabel: String) : AiUiState
    data class Streaming(val text: String, val taskType: AiTaskType) : AiUiState
    data class Success(val text: String, val taskType: AiTaskType) : AiUiState
    data class QuizSuccess(
        val questions: List<QuizQuestion>,
        val selectedAnswers: Map<Int, Int> = emptyMap(),
        val submitted: Boolean = false
    ) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiAssistantViewModel(
    private val userId: String,
    private val aiRepo: AiAssistantRepository,
    private val academicRepo: AcademicRepository
) : ViewModel() {

    private val _selectedModule = MutableStateFlow<ModuleEntity?>(null)
    val selectedModule: StateFlow<ModuleEntity?> = _selectedModule.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _chatHistory = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatHistory: StateFlow<List<AiChatMessage>> = _chatHistory.asStateFlow()

    fun selectModule(module: ModuleEntity?) {
        if (_selectedModule.value?.id != module?.id) {
            _selectedModule.value = module
            _aiState.value = AiUiState.Idle
            _chatHistory.value = emptyList()
        }
    }

    fun runAiTask(taskType: AiTaskType, customQuestion: String = "") {
        val module = _selectedModule.value ?: run {
            _aiState.value = AiUiState.Error("Pilih modul terlebih dahulu sebelum menjalankan AI Assistant.")
            return
        }

        if (taskType == AiTaskType.QA_CHAT && customQuestion.isBlank()) {
            _aiState.value = AiUiState.Error("Tuliskan pertanyaan Anda tentang isi modul.")
            return
        }

        viewModelScope.launch {
            academicRepo.recordAiActivity(userId, module, taskType.label)

            if (taskType == AiTaskType.QUIZ) {
                _aiState.value = AiUiState.Loading("Menyusun kuis pilihan ganda berbasis dokumen...")
                val res = aiRepo.generateQuiz(module)
                _aiState.value = res.fold(
                    onSuccess = { AiUiState.QuizSuccess(questions = it) },
                    onFailure = { AiUiState.Error(it.localizedMessage ?: "Gagal membuat kuis.") }
                )
                return@launch
            }

            if (taskType == AiTaskType.QA_CHAT) {
                _chatHistory.value = _chatHistory.value + AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = true,
                    text = customQuestion.trim()
                )
            }

            _aiState.value = AiUiState.Loading("Menganalisis dokumen \"${module.title}\"...")
            var latestText = ""
            aiRepo.streamDocumentAssistant(module, taskType, customQuestion.trim())
                .catch { error ->
                    if (error is CancellationException && error !is TimeoutCancellationException) throw error
                    Log.e(TAG, "AI Assistant stream failed", error)
                    val msg = when (error) {
                        is TimeoutCancellationException -> "Permintaan AI melebihi batas waktu 60 detik. Silakan coba lagi."
                        else -> error.localizedMessage ?: "Gagal memproses dokumen dengan AI."
                    }
                    _aiState.value = AiUiState.Error(msg)
                }
                .onCompletion { cause ->
                    if (cause == null && latestText.isNotBlank()) {
                        _aiState.value = AiUiState.Success(latestText, taskType)
                        if (taskType == AiTaskType.QA_CHAT) {
                            val citations = Regex("\\[Hal\\.\\s*[^\\]]+\\]")
                                .findAll(latestText)
                                .map { it.value }
                                .distinct()
                                .toList()
                            _chatHistory.value = _chatHistory.value + AiChatMessage(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = latestText,
                                pageCitations = citations
                            )
                        }
                    }
                }
                .collect { partial ->
                    latestText = partial
                    _aiState.value = AiUiState.Streaming(partial, taskType)
                }
        }
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        val current = _aiState.value as? AiUiState.QuizSuccess ?: return
        if (current.submitted) return
        _aiState.value = current.copy(
            selectedAnswers = current.selectedAnswers + (questionIndex to optionIndex)
        )
    }

    fun submitQuiz() {
        val current = _aiState.value as? AiUiState.QuizSuccess ?: return
        _aiState.value = current.copy(submitted = true)
    }

    fun resetQuiz() {
        val current = _aiState.value as? AiUiState.QuizSuccess ?: return
        _aiState.value = current.copy(selectedAnswers = emptyMap(), submitted = false)
    }

    companion object {
        private const val TAG = "AiAssistantVM"

        fun factory(userId: String) = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = ModulKuDatabase.getInstance(app)
                val prefs = SessionPreferences(app)
                AiAssistantViewModel(
                    userId = userId,
                    aiRepo = AiAssistantRepository(),
                    academicRepo = AcademicRepository(app, db.modulKuDao(), prefs)
                )
            }
        }
    }
}
