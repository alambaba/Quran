package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ElevenLabsModelOption
import com.example.model.ElevenLabsVoice

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ElevenLabsVoiceSheet(
  useElevenLabsForSindhi: Boolean,
  hasApiKeyConfigured: Boolean,
  hasBundledApiKey: Boolean = false,
  maskedUserApiKey: String = "",
  selectedVoiceId: String,
  selectedModel: ElevenLabsModelOption,
  voices: List<ElevenLabsVoice>,
  isTestingVoice: Boolean,
  voiceTestFeedback: Pair<Boolean, String>? = null,
  onClearVoiceTestFeedback: () -> Unit = {},
  onSaveApiKey: (String) -> Unit = {},
  onClearApiKey: () -> Unit = {},
  onToggleUseElevenLabs: (Boolean) -> Unit,
  onSelectVoice: (String) -> Unit,
  onSelectModel: (ElevenLabsModelOption) -> Unit,
  onAddCustomVoice: (name: String, voiceId: String) -> Unit,
  onDeleteCustomVoice: (String) -> Unit,
  onTestVoice: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val composeClipboard = LocalClipboardManager.current
  var customName by remember { mutableStateOf("") }
  var customVoiceId by remember { mutableStateOf("") }
  var pasteFeedback by remember { mutableStateOf<String?>(null) }
  var apiKeyInput by remember { mutableStateOf("") }
  var showApiKey by remember { mutableStateOf(false) }
  var showApiKeyEditor by remember(hasApiKeyConfigured) { mutableStateOf(!hasApiKeyConfigured) }

  fun readClipboardClean(): String {
    val systemClipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val systemText =
      runCatching {
        val clip = systemClipboard?.primaryClip
        if (clip != null && clip.itemCount > 0) {
          clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
        } else {
          ""
        }
      }.getOrDefault("")

    val composeText = composeClipboard.getText()?.text?.trim().orEmpty()
    return systemText.ifEmpty { composeText }.replace("\n", "").replace("\r", "").trim()
  }

  fun pasteVoiceIdFromClipboard() {
    val cleaned = readClipboardClean()
    if (cleaned.isNotEmpty()) {
      customVoiceId = cleaned
      pasteFeedback = "پيسٽ ٿي ويو: $cleaned"
    } else {
      pasteFeedback = "ڪلپ بورڊ خالي آهي — مهرباني ڪري پهرين Voice ID ڪاپي ڪريو يا هٿ سان لکو"
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = 12.dp, vertical = 20.dp)
          .imePadding()
          .navigationBarsPadding(),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 10.dp,
        modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                imageVector = Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "منهنجو ElevenLabs ڪلون آواز (سنڌي، اردو، English)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
            }
          }

          // ElevenLabs API Key status & in-app configuration (supports exported APKs without .env)
          Card(
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (hasApiKeyConfigured) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                  else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
              ),
            border =
              BorderStroke(
                width = 1.2.dp,
                color =
                  if (hasApiKeyConfigured) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.error,
              ),
            modifier = Modifier.fillMaxWidth().testTag("elevenlabs_api_key_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
                    imageVector = if (hasApiKeyConfigured) Icons.Rounded.Key else Icons.Rounded.Info,
                    contentDescription = null,
                    tint =
                      if (hasApiKeyConfigured) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.error,
                  )
                  Column {
                    Text(
                      text =
                        when {
                          maskedUserApiKey.isNotEmpty() ->
                            "ElevenLabs API Key فعال آهي ($maskedUserApiKey)"
                          hasBundledApiKey ->
                            "Secrets مان ElevenLabs API Key فعال آهي"
                          else ->
                            "ElevenLabs API Key شامل ناهي"
                        },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color =
                        if (hasApiKeyConfigured) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                    if (!hasApiKeyConfigured) {
                      Text(
                        text =
                          "Exported APK ۾ Secrets شامل نه هوندا آهن؛ هيٺ پنهنجي ElevenLabs API Key (sk_...) پيسٽ ڪري محفوظ ڪريو.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                      )
                    }
                  }
                }
                if (hasApiKeyConfigured) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (maskedUserApiKey.isNotEmpty()) {
                      TextButton(
                        onClick = {
                          onClearApiKey()
                          apiKeyInput = ""
                        },
                      ) {
                        Text("هٽايو", color = MaterialTheme.colorScheme.error)
                      }
                    }
                    TextButton(onClick = { showApiKeyEditor = !showApiKeyEditor }) {
                      Text(if (showApiKeyEditor) "لڪايو" else "تبديل")
                    }
                  }
                }
              }

              if (showApiKeyEditor) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedTextField(
                      value = apiKeyInput,
                      onValueChange = {
                        apiKeyInput = it
                        onClearVoiceTestFeedback()
                      },
                      label = { Text("ElevenLabs API Key") },
                      placeholder = { Text("sk_...") },
                      visualTransformation =
                        if (showApiKey) VisualTransformation.None
                        else PasswordVisualTransformation(),
                      textStyle =
                        LocalTextStyle.current.copy(
                          fontSize = 14.sp,
                          textDirection = TextDirection.Ltr,
                        ),
                      keyboardOptions =
                        KeyboardOptions(
                          keyboardType = KeyboardType.Ascii,
                          autoCorrectEnabled = false,
                          imeAction = ImeAction.Done,
                        ),
                      trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                          Icon(
                            imageVector =
                              if (showApiKey) Icons.Rounded.VisibilityOff
                              else Icons.Rounded.Visibility,
                            contentDescription = "ڏيکاريو يا لڪايو",
                          )
                        }
                      },
                      singleLine = true,
                      shape = RoundedCornerShape(12.dp),
                      colors =
                        OutlinedTextFieldDefaults.colors(
                          focusedContainerColor = MaterialTheme.colorScheme.surface,
                          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                      modifier = Modifier.weight(1f).testTag("elevenlabs_api_key_input"),
                    )

                    FilledTonalButton(
                      onClick = {
                        val cleaned = readClipboardClean()
                        if (cleaned.isNotEmpty()) {
                          apiKeyInput = cleaned
                        }
                      },
                      shape = RoundedCornerShape(12.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                      modifier =
                        Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                          .testTag("elevenlabs_paste_api_key_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "پيسٽ",
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }

                Button(
                  onClick = {
                    if (apiKeyInput.isNotBlank()) {
                      onSaveApiKey(apiKeyInput)
                      apiKeyInput = ""
                      showApiKeyEditor = false
                    }
                  },
                  enabled = apiKeyInput.isNotBlank(),
                  shape = RoundedCornerShape(12.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("elevenlabs_save_api_key_button"),
                ) {
                  Text("API Key محفوظ ڪريو", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          // Master toggle: ElevenLabs vs Device TTS
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "ElevenLabs منهنجو ڪلون آواز فعال ڪريو",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    when {
                      useElevenLabsForSindhi && selectedVoiceId.isNotBlank() ->
                        "سنڌي، اردو ۽ English لاءِ فعال Voice ID: $selectedVoiceId"
                      selectedVoiceId.isBlank() ->
                        "اڃا ڪو Voice ID شامل ناهي — هيٺ پنهنجو Voice ID شامل ڪريو"
                      else ->
                        "هن وقت فون جو عام TTS آواز چونڊيل آهي"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = useElevenLabsForSindhi,
                onCheckedChange = onToggleUseElevenLabs,
                modifier = Modifier.testTag("elevenlabs_enable_switch"),
              )
            }
          }

          // Highlighted Card: Add Custom / Cloned ElevenLabs Voice ID
          Card(
            shape = RoundedCornerShape(18.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
              ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "نئون ElevenLabs / ڪلون آواز ID شامل ڪريو",
                style = MaterialTheme.typography.titleMedium,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )

              OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text("آواز جو نالو (مثال: منهنجي آواز)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("elevenlabs_custom_name_input"),
              )

              // Force LTR inside Voice ID input so English alphanumeric IDs type, select, and paste cleanly
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = customVoiceId,
                    onValueChange = {
                      customVoiceId = it
                      pasteFeedback = null
                      onClearVoiceTestFeedback()
                    },
                    label = { Text("ElevenLabs Voice ID") },
                    placeholder = {
                      Text(
                        text = "Paste Voice ID here...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                      )
                    },
                    textStyle =
                      LocalTextStyle.current.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        textDirection = TextDirection.Ltr,
                      ),
                    keyboardOptions =
                      KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                      ),
                    trailingIcon = {
                      if (customVoiceId.isNotEmpty()) {
                        IconButton(
                          onClick = {
                            customVoiceId = ""
                            pasteFeedback = null
                          },
                          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "صاف ڪريو",
                          )
                        }
                      }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors =
                      OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                      ),
                    modifier = Modifier.weight(1f).testTag("elevenlabs_custom_id_input"),
                  )

                  FilledTonalButton(
                    onClick = ::pasteVoiceIdFromClipboard,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier =
                      Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
                        .testTag("elevenlabs_paste_voice_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ContentPaste,
                      contentDescription = "پيسٽ ڪريو",
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("پيسٽ", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }

              if (pasteFeedback != null) {
                Text(
                  text = pasteFeedback.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color =
                    if (customVoiceId.isNotBlank()) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    if (customVoiceId.isNotBlank()) {
                      onAddCustomVoice(customName, customVoiceId)
                      customName = ""
                      customVoiceId = ""
                      pasteFeedback = "نئون Voice ID محفوظ ۽ فعال ٿي ويو"
                    }
                  },
                  enabled = customVoiceId.isNotBlank(),
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                      .testTag("elevenlabs_save_voice_button"),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "آواز ID شامل",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                FilledTonalButton(
                  onClick = {
                    val targetId = customVoiceId.trim().ifEmpty { selectedVoiceId }
                    onTestVoice(targetId)
                  },
                  enabled = !isTestingVoice,
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                      .testTag("elevenlabs_test_voice_button"),
                ) {
                  if (isTestingVoice) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  }
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "آواز ٽيسٽ",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (voiceTestFeedback != null) {
                val (isOk, feedbackMsg) = voiceTestFeedback
                Surface(
                  color =
                    if (isOk) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(12.dp),
                  border =
                    BorderStroke(
                      1.dp,
                      if (isOk) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.error,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("elevenlabs_test_feedback_banner"),
                ) {
                  Text(
                    text = feedbackMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color =
                      if (isOk) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }
            }
          }

          // Model Selection (Clean 2x2 balanced button grid)
          Text(
            text = "ElevenLabs ماڊل",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ElevenLabsModelOption.entries.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                pair.forEach { model ->
                  val isModelSelected = selectedModel == model
                  Surface(
                    onClick = { onSelectModel(model) },
                    shape = RoundedCornerShape(12.dp),
                    color =
                      if (isModelSelected) MaterialTheme.colorScheme.secondary
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    contentColor =
                      if (isModelSelected) MaterialTheme.colorScheme.onSecondary
                      else MaterialTheme.colorScheme.onSurface,
                    border =
                      BorderStroke(
                        width = if (isModelSelected) 1.5.dp else 1.dp,
                        color =
                          if (isModelSelected) MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.outline,
                      ),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                      Text(
                        text = model.sindhiLabel,
                        fontSize = 13.sp,
                        fontWeight = if (isModelSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          // Voice Library List (User's Custom Cloned Voices Only)
          Text(
            text = "منهنجا محفوظ ڪلون آواز (${voices.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )

          if (voices.isEmpty()) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
              Text(
                text =
                  "اڃا ڪو ڪلون Voice ID شامل ناهي. مٿي پنهنجو ElevenLabs Voice ID لکي یا پيسٽ ڪري شامل ڪريو — پوءِ اهائي توهان جي آواز سنڌي، اردو ۽ English ترجمي ۾ هلندي.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp),
              )
            }
          } else {
            Column(
              modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              voices.forEach { voice ->
              val isSelected = voice.voiceId == selectedVoiceId
              Card(
                onClick = { onSelectVoice(voice.voiceId) },
                shape = RoundedCornerShape(16.dp),
                colors =
                  CardDefaults.cardColors(
                    containerColor =
                      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                      else MaterialTheme.colorScheme.background,
                  ),
                border =
                  BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("elevenlabs_voice_card_${voice.voiceId}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector =
                        if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.GraphicEq,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = voice.name,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (voice.isCustom) {
                          Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp),
                          ) {
                            Text(
                              text = "ڪلون",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSecondaryContainer,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                          }
                        }
                      }
                      Text(
                        text = "ID: ${voice.voiceId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { onTestVoice(voice.voiceId) },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "ٽيسٽ ڪريو",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    if (voice.isCustom) {
                      IconButton(
                        onClick = { onDeleteCustomVoice(voice.voiceId) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.DeleteOutline,
                          contentDescription = "هٽايو",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                }
              }
            }
            Spacer(Modifier.height(4.dp))
          }
          }
        }
      }
    }
  }
}
