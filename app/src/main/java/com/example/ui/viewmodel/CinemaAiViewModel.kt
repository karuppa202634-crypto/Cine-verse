package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CinemaAiService
import com.example.data.firebase.ChatMessageRecord
import com.example.data.firebase.ChatRepository
import com.example.ui.state.ChatDisplayMessage
import com.example.ui.state.CinemaAiUiState
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CinemaAiViewModel"

class CinemaAiViewModel(
    private val chatRepository: ChatRepository,
    private val aiService: CinemaAiService = CinemaAiService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CinemaAiUiState())
    val uiState: StateFlow<CinemaAiUiState> = _uiState.asStateFlow()

    private var persistedRecords: List<ChatMessageRecord> = emptyList()
    private var lastFailedPrompt: String? = null

    init {
        observeChatHistory()
    }

    private fun observeChatHistory() {
        viewModelScope.launch {
            chatRepository.observeMessages()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.e(TAG, "Failed to observe chat history", rootError)
                    _uiState.update {
                        it.copy(errorMessage = rootError.message ?: "Unable to sync chat history.")
                    }
                }
                .collect { records ->
                    persistedRecords = records
                    val display = records.map {
                        ChatDisplayMessage(
                            id = it.id.ifBlank { "seq_${it.sequence}" },
                            fromUser = it.fromUser,
                            text = it.text
                        )
                    }
                    _uiState.update { it.copy(messages = display) }
                }
        }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.isGenerating) return

        viewModelScope.launch {
            lastFailedPrompt = prompt
            val historySnapshot = persistedRecords.takeLast(20).map { record ->
                content(role = if (record.fromUser) "user" else "model") {
                    text(record.text)
                }
            }
            val nextSeq = (persistedRecords.maxOfOrNull { it.sequence } ?: 0L) + 1L

            // Immediately display user message in UI while persisting
            val optimisticUser = ChatDisplayMessage(
                id = "temp_user_$nextSeq",
                fromUser = true,
                text = prompt
            )
            _uiState.update { state ->
                val alreadyPresent = state.messages.any { it.id == optimisticUser.id }
                state.copy(
                    messages = if (alreadyPresent) state.messages else state.messages + optimisticUser,
                    isGenerating = true,
                    streamingText = "",
                    errorMessage = null
                )
            }

            // Persist user message (non-blocking error reported gently if offline)
            chatRepository.addMessage(role = "user", text = prompt, sequence = nextSeq)

            try {
                val reply = aiService.streamReply(
                    history = historySnapshot,
                    userMessage = prompt,
                    onDelta = { partial ->
                        _uiState.update { it.copy(streamingText = partial) }
                    }
                )
                if (reply.isNotBlank()) {
                    lastFailedPrompt = null
                    val modelSeq = nextSeq + 1L
                    val saveResult = chatRepository.addMessage(
                        role = "model",
                        text = reply,
                        sequence = modelSeq
                    )
                    _uiState.update { state ->
                        val fallbackAdd = if (saveResult.isFailure) {
                            state.messages + ChatDisplayMessage(
                                id = "local_model_$modelSeq",
                                fromUser = false,
                                text = reply
                            )
                        } else {
                            state.messages
                        }
                        state.copy(
                            messages = fallbackAdd,
                            isGenerating = false,
                            streamingText = "",
                            errorMessage = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            streamingText = "",
                            errorMessage = "Cinema AI returned an empty response. Please try again."
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini streaming timed out", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        streamingText = "",
                        errorMessage = "Cinema AI took too long to respond. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cinema AI generation failed", e)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        streamingText = "",
                        errorMessage = e.localizedMessage
                            ?: "Could not reach Google Gemini right now. Please try again."
                    )
                }
            }
        }
    }

    fun retryLastMessage() {
        val prompt = lastFailedPrompt ?: return
        sendMessage(prompt)
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearChat() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearing = true, errorMessage = null) }
            chatRepository.clearAllMessages().fold(
                onSuccess = {
                    persistedRecords = emptyList()
                    lastFailedPrompt = null
                    _uiState.update {
                        it.copy(
                            messages = emptyList(),
                            streamingText = "",
                            isGenerating = false,
                            isClearing = false
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isClearing = false,
                            errorMessage = e.localizedMessage ?: "Failed to clear chat history."
                        )
                    }
                }
            )
        }
    }
}
