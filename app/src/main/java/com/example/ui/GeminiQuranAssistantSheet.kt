package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.GeminiChatMessage
import com.example.ai.GeminiUiState
import com.example.model.AyahItem
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.AmiriFontFamily

private fun detectContentLayoutDirection(text: String): LayoutDirection {
  var latinCount = 0
  var arabicScriptCount = 0
  for (ch in text) {
    val code = ch.code
    if (code in 0x0600..0x06FF || code in 0x0750..0x077F || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF) {
      arabicScriptCount++
    } else if (ch in 'A'..'Z' || ch in 'a'..'z') {
      latinCount++
    }
  }
  return if (latinCount > arabicScriptCount) LayoutDirection.Ltr else LayoutDirection.Rtl
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiQuranAssistantSheet(
  surah: SurahInfo,
  targetAyah: AyahItem?,
  selectedLanguage: TranslationLanguage,
  messages: List<GeminiChatMessage>,
  geminiState: GeminiUiState,
  onAskQuestion: (question: String, displayLabel: String) -> Unit,
  onClearConversation: () -> Unit,
  onDismiss: () -> Unit,
) {
  var promptInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val isBusy = geminiState is GeminiUiState.Loading || geminiState is GeminiUiState.Streaming

  LaunchedEffect(messages.size, geminiState) {
    val targetIndex = (messages.size - 1).coerceAtLeast(0)
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(targetIndex)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = 10.dp, vertical = 18.dp)
          .imePadding()
          .navigationBarsPadding(),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 10.dp,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
              Column {
                Text(
                  text = "Gemini AI قرآن راهنما",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (targetAyah != null) {
                      "${surah.nameArabic} • آيت ${targetAyah.numberInSurah}"
                    } else {
                      "${surah.number}. ${surah.nameArabic}"
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontFamily = AmiriFontFamily,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              if (messages.isNotEmpty()) {
                IconButton(
                  onClick = onClearConversation,
                  modifier =
                    Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("gemini_clear_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "گفتگو صاف ڪريو",
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
              IconButton(
                onClick = onDismiss,
                modifier =
                  Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("gemini_close_button"),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
              }
            }
          }

          // Quick one-tap question chips
          val quickPrompts =
            if (targetAyah != null) {
              listOf(
                "آسان تفسير ۽ مطلب" to
                  "Explain the tafsir, core message, and historical/spiritual context of this Ayah clearly and respectfully.",
                "اهم لفظن جي معنيٰ" to
                  "Break down the important Arabic words in this Ayah and explain their meanings simply.",
                "عملي نصيحت" to
                  "What practical lessons and daily guidance can a believer take from this Ayah?",
              )
            } else {
              listOf(
                "سورة جو خلاصو" to
                  "Provide a clear summary of Surah ${surah.nameArabic} (${surah.englishName}), its main themes, and key lessons.",
                "سورة جي فضيلت" to
                  "Share the main spiritual message and key lessons of Surah ${surah.nameArabic}.",
                "زبان: ${selectedLanguage.sindhiLabel}" to
                  "Introduce Surah ${surah.nameArabic} (${surah.englishName}) simply so an everyday reader can understand its themes.",
              )
            }

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            quickPrompts.forEachIndexed { idx, (label, promptText) ->
              AssistChip(
                onClick = { if (!isBusy) onAskQuestion(promptText, label) },
                label = { Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("gemini_quick_chip_$idx"),
              )
            }
          }

          // Messages List
          LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (messages.isEmpty() && geminiState is GeminiUiState.Idle) {
              item(key = "gemini_empty_state") {
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors =
                    CardDefaults.cardColors(
                      containerColor = MaterialTheme.colorScheme.background,
                    ),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "قرآن پاڪ جي آيتن بابت پڇو",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text =
                        "توهان سورة يا آيت جو آسان تفسير، لفظن جي معنيٰ، يا ڪو به سوال سنڌي، اردو يا English ۾ پڇي سگهو ٿا.",
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            items(messages, key = { it.id }) { msg ->
              val isUser = msg.isUser
              val msgDirection = detectContentLayoutDirection(msg.text)
              Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
              ) {
                Surface(
                  color =
                    if (isUser) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.background,
                  shape = RoundedCornerShape(16.dp),
                  border =
                    BorderStroke(
                      1.dp,
                      if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                      else MaterialTheme.colorScheme.outline,
                    ),
                  modifier = Modifier.fillMaxWidth(0.92f),
                ) {
                  CompositionLocalProvider(LocalLayoutDirection provides msgDirection) {
                    Text(
                      text = msg.text,
                      style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                  }
                }
              }
            }

            if (geminiState is GeminiUiState.Loading) {
              item(key = "gemini_loading_bubble") {
                Surface(
                  color = MaterialTheme.colorScheme.background,
                  shape = RoundedCornerShape(16.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                      text = "جواب تيار ٿي رهيو آهي...",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            if (geminiState is GeminiUiState.Streaming) {
              item(key = "gemini_streaming_bubble") {
                val streamDir = detectContentLayoutDirection(geminiState.text)
                Surface(
                  color = MaterialTheme.colorScheme.background,
                  shape = RoundedCornerShape(16.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                  modifier = Modifier.fillMaxWidth(0.94f),
                ) {
                  CompositionLocalProvider(LocalLayoutDirection provides streamDir) {
                    Text(
                      text = geminiState.text,
                      style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                  }
                }
              }
            }

            if (geminiState is GeminiUiState.Error) {
              item(key = "gemini_error_bubble") {
                val errorDir = detectContentLayoutDirection(geminiState.message)
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  CompositionLocalProvider(LocalLayoutDirection provides errorDir) {
                    Text(
                      text = geminiState.message,
                      style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                  }
                }
              }
            }
          }

          // Input Bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = promptInput,
              onValueChange = { promptInput = it },
              placeholder = {
                Text(
                  text = "سوال لکو (سنڌي، اردو، انگلش)",
                  style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
              shape = RoundedCornerShape(16.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.background,
                  unfocusedContainerColor = MaterialTheme.colorScheme.background,
                ),
              maxLines = 3,
              modifier = Modifier.weight(1f).testTag("gemini_question_input"),
            )

            Surface(
              onClick = {
                val q = promptInput.trim()
                if (q.isNotEmpty() && !isBusy) {
                  promptInput = ""
                  onAskQuestion(q, q)
                }
              },
              enabled = promptInput.isNotBlank() && !isBusy,
              shape = RoundedCornerShape(16.dp),
              color =
                if (promptInput.isNotBlank() && !isBusy) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
              contentColor =
                if (promptInput.isNotBlank() && !isBusy) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(56.dp).testTag("gemini_send_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Send,
                  contentDescription = "موڪليو",
                )
              }
            }
          }
        }
      }
    }
  }
}
