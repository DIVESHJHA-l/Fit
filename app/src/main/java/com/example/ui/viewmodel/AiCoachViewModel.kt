package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiCoachRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CoachMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Error(val message: String) : CoachUiState
}

class AiCoachViewModel(
    private val aiRepository: AiCoachRepository = AiCoachRepository(),
) : ViewModel() {

    private val _messages = MutableStateFlow(
        listOf(
            CoachMessage(
                id = "welcome",
                fromUser = false,
                text = "Lock in, athlete. I'm your BEAST MODE AI Coach. Ask me for a beginner workout, push-up form cues, recovery guidance, or a breakdown of your stats. (Not medical advice.)"
            )
        )
    )
    val messages: StateFlow<List<CoachMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val uiState: StateFlow<CoachUiState> = _uiState.asStateFlow()

    private val history = mutableListOf<Content>()

    fun askCoach(question: String, statsContext: String = "") {
        val clean = question.trim()
        if (clean.isBlank() || _uiState.value is CoachUiState.Loading) return

        val prompt = if (statsContext.isNotBlank()) {
            "User Stats: $statsContext\n\nQuestion: $clean"
        } else {
            clean
        }

        val userMsgId = "u_${System.currentTimeMillis()}"
        val botMsgId = "b_${System.currentTimeMillis() + 1}"
        _messages.value = _messages.value +
            CoachMessage(id = userMsgId, fromUser = true, text = clean) +
            CoachMessage(id = botMsgId, fromUser = false, text = "", isStreaming = true)
        _uiState.value = CoachUiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamCoachReply(
                    userMessage = prompt,
                    history = history.toList(),
                    onDelta = { partial ->
                        _messages.value = _messages.value.map { msg ->
                            if (msg.id == botMsgId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                )
                if (reply.isNotBlank()) {
                    history.add(content("user") { text(prompt) })
                    history.add(content("model") { text(reply) })
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == botMsgId) msg.copy(text = reply, isStreaming = false) else msg
                    }
                    _uiState.value = CoachUiState.Idle
                } else {
                    _messages.value = _messages.value.filterNot { it.id == botMsgId }
                    _uiState.value = CoachUiState.Error("Coach returned an empty response. Try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("AiCoachVM", "Coach timed out", e)
                _messages.value = _messages.value.filterNot { it.id == botMsgId }
                _uiState.value = CoachUiState.Error("Request timed out. Check connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiCoachVM", "Coach generation error", e)
                _messages.value = _messages.value.filterNot { it.id == botMsgId }
                _uiState.value = CoachUiState.Error(e.localizedMessage ?: "AI Coach is unavailable right now.")
            }
        }
    }
}
