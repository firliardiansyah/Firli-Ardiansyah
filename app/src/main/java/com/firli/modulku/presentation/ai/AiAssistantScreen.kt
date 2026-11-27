package com.firli.modulku.presentation.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.firli.modulku.components.EmptyStateView
import com.firli.modulku.components.ErrorStateView
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.domain.AiChatMessage
import com.firli.modulku.domain.AiTaskType
import com.firli.modulku.domain.QuizQuestion
import com.firli.modulku.viewmodel.AiUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    modules: List<ModuleEntity>,
    selectedModule: ModuleEntity?,
    aiState: AiUiState,
    chatHistory: List<AiChatMessage>,
    onSelectModule: (ModuleEntity) -> Unit,
    onRunTask: (AiTaskType, String) -> Unit,
    onSelectQuizOption: (questionIdx: Int, optionIdx: Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetQuiz: () -> Unit,
    onGoToModules: () -> Unit,
    modifier: Modifier = Modifier
) {
    var questionInput by remember { mutableStateOf("") }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (modules.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Modul untuk Dianalisis",
                subtitle = "Unggah modul PDF atau materi kuliah terlebih dahulu agar AI Academic Assistant dapat membaca dan menjawab berdasarkan isi dokumen Anda.",
                actionLabel = "Buka Daftar Modul",
                onAction = onGoToModules
            )
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "AI Academic Assistant",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Seluruh jawaban, ringkasan, dan kuis dibuat ketat dari dokumen yang Anda pilih beserta referensi halaman.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("1. Pilih Modul Sumber", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(modules, key = { it.id }) { mod ->
                                FilterChip(
                                    selected = selectedModule?.id == mod.id,
                                    onClick = { onSelectModule(mod) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = {
                                        Text(
                                            text = mod.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_module_chip_${mod.id}")
                                )
                            }
                        }
                    }

                    if (selectedModule != null) {
                        item {
                            Text("2. Pilih Mode Analisis AI", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    AiTaskType.SUMMARY,
                                    AiTaskType.QUESTIONS,
                                    AiTaskType.QUIZ,
                                    AiTaskType.EXPLAIN
                                ).forEach { task ->
                                    OutlinedButton(
                                        onClick = { onRunTask(task, "") },
                                        enabled = aiState !is AiUiState.Loading && aiState !is AiUiState.Streaming,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("ai_action_${task.name}")
                                    ) {
                                        Text(task.label)
                                    }
                                }
                            }
                        }

                        item {
                            when (aiState) {
                                is AiUiState.Idle -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Modul \"${selectedModule.title}\" aktif. Tekan salah satu mode analisis di atas atau ketik pertanyaan spesifik di bawah.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                                is AiUiState.Loading -> {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                            Text(aiState.taskLabel, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                                is AiUiState.Streaming -> {
                                    AiMarkdownResultCard(
                                        title = "${aiState.taskType.label} (Menulis...)",
                                        content = aiState.text
                                    )
                                }
                                is AiUiState.Success -> {
                                    AiMarkdownResultCard(
                                        title = aiState.taskType.label,
                                        content = aiState.text
                                    )
                                }
                                is AiUiState.QuizSuccess -> {
                                    QuizSectionHeader(
                                        state = aiState,
                                        onSubmit = onSubmitQuiz,
                                        onReset = onResetQuiz
                                    )
                                }
                                is AiUiState.Error -> {
                                    ErrorStateView(message = aiState.message)
                                }
                            }
                        }

                        if (aiState is AiUiState.QuizSuccess) {
                            itemsIndexed(aiState.questions) { idx, q ->
                                QuizQuestionCard(
                                    index = idx,
                                    question = q,
                                    selectedOption = aiState.selectedAnswers[idx],
                                    submitted = aiState.submitted,
                                    onSelect = { optIdx -> onSelectQuizOption(idx, optIdx) }
                                )
                            }
                        }

                        if (chatHistory.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Riwayat Tanya Jawab Dokumen",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(chatHistory, key = { it.id }) { msg ->
                                ChatBubbleCard(msg)
                            }
                        }
                    }
                }

                // Bottom question input bar
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            placeholder = { Text("Tanya isi modul ini...") },
                            singleLine = true,
                            enabled = selectedModule != null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_question_input")
                        )
                        IconButton(
                            onClick = {
                                val q = questionInput.trim()
                                if (q.isNotEmpty()) {
                                    questionInput = ""
                                    onRunTask(AiTaskType.QA_CHAT, q)
                                }
                            },
                            enabled = selectedModule != null && questionInput.isNotBlank() &&
                                aiState !is AiUiState.Loading && aiState !is AiUiState.Streaming,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim pertanyaan ke AI",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMarkdownResultCard(title: String, content: String) {
    val citations = remember(content) {
        Regex("\\[Hal\\.\\s*[^\\]]+\\]")
            .findAll(content)
            .map { it.value }
            .distinct()
            .toList()
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium
            )
            if (citations.isNotEmpty()) {
                Text(
                    text = "Referensi Halaman Sumber:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    citations.forEach { cite ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = cite,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizSectionHeader(
    state: AiUiState.QuizSuccess,
    onSubmit: () -> Unit,
    onReset: () -> Unit
) {
    val score = state.questions.indices.count { idx ->
        state.selectedAnswers[idx] == state.questions[idx].correctIndex
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.submitted) "Skor Kuis: $score / ${state.questions.size}" else "Kuis Pilihan Ganda (${state.questions.size} Soal)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (state.submitted) "Lihat pembahasan & referensi halaman di bawah." else "Pilih satu jawaban untuk setiap pertanyaan.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (!state.submitted) {
                Button(
                    onClick = onSubmit,
                    enabled = state.selectedAnswers.size == state.questions.size,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Periksa")
                }
            } else {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ulangi")
                }
            }
        }
    }
}

@Composable
private fun QuizQuestionCard(
    index: Int,
    question: QuizQuestion,
    selectedOption: Int?,
    submitted: Boolean,
    onSelect: (Int) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${index + 1}. ${question.question}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            question.options.forEachIndexed { optIdx, optionText ->
                val isSelected = selectedOption == optIdx
                val isCorrect = optIdx == question.correctIndex
                val tint = when {
                    !submitted -> MaterialTheme.colorScheme.onSurface
                    isCorrect -> EmeraldSuccess
                    isSelected && !isCorrect -> RoseError
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !submitted) { onSelect(optIdx) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = if (submitted) null else {
                            { onSelect(optIdx) }
                        }
                    )
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tint,
                        modifier = Modifier.weight(1f)
                    )
                    if (submitted && isCorrect) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Jawaban benar",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (submitted) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Pembahasan (${question.pageReference}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleCard(msg: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
