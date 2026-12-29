package com.example.ai

import android.content.Context
import com.example.model.AyahItem
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage

private const val UNAVAILABLE = "AI is not available in this build."

/** F-Droid build: Gemini is not included. */
@Suppress("UNUSED_PARAMETER")
class QuranAiAssistant(context: Context) {
  fun describeFailure(e: Throwable): String = UNAVAILABLE

  suspend fun addSindhiHarakat(lines: List<String>): List<String?> =
    throw UnsupportedOperationException(UNAVAILABLE)

  suspend fun streamChatTurn(
    history: List<GeminiChatMessage>,
    userPrompt: String,
    onDelta: (accumulatedText: String) -> Unit,
  ): String = throw UnsupportedOperationException(UNAVAILABLE)

  fun buildAyahPrompt(
    surah: SurahInfo,
    ayah: AyahItem?,
    language: TranslationLanguage,
    question: String,
  ): String = question
}
