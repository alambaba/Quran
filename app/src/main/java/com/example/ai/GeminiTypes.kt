package com.example.ai

data class GeminiChatMessage(
  val id: String,
  val isUser: Boolean,
  val text: String,
)

sealed interface GeminiUiState {
  data object Idle : GeminiUiState

  data object Loading : GeminiUiState

  data class Streaming(val text: String) : GeminiUiState

  data class Success(val text: String) : GeminiUiState

  data class Error(val message: String) : GeminiUiState
}
