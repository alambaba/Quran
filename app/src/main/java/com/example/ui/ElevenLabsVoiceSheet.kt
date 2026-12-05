package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.sp
import com.example.model.ElevenLabsModelOption
import com.example.model.ElevenLabsVoice

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ElevenLabsVoiceSheet(
  useElevenLabsForSindhi: Boolean,
  hasApiKeyConfigured: Boolean,
  selectedVoiceId: String,
  selectedModel: ElevenLabsModelOption,
  voices: List<ElevenLabsVoice>,
  isTestingVoice: Boolean,
  onToggleUseElevenLabs: (Boolean) -> Unit,
  onSelectVoice: (String) -> Unit,
  onSelectModel: (ElevenLabsModelOption) -> Unit,
  onAddCustomVoice: (name: String, voiceId: String) -> Unit,
  onDeleteCustomVoice: (String) -> Unit,
  onTestVoice: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var customName by remember { mutableStateOf("") }
  var customVoiceId by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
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
            text = "سنڌي ترجمي لاءِ ElevenLabs آواز",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
        }
      }

      if (!hasApiKeyConfigured) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
            )
            Text(
              text =
                "ElevenLabs استعمال ڪرڻ لاءِ AI Studio جي Secrets پينل ۾ ELEVENLABS_API_KEY شامل ڪريو. بنا Key جي فون جو عام سنڌي آواز هلندو.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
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
              text = "ElevenLabs سنڌي آواز فعال ڪريو",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                if (useElevenLabsForSindhi) {
                  "عربي تلاوت کان پوءِ چونڊيل ElevenLabs/ڪلون آواز هلندو"
                } else {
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

      // Model Selection
      Text(
        text = "ElevenLabs ماڊل",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ElevenLabsModelOption.entries.forEach { model ->
          FilterChip(
            selected = selectedModel == model,
            onClick = { onSelectModel(model) },
            label = { Text(model.sindhiLabel, fontSize = 14.sp) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
              ),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Add Custom / Cloned Voice ID section
      Text(
        text = "پنهنجي ڪلون آواز (Clone Voice ID) شامل ڪريو",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      OutlinedTextField(
        value = customName,
        onValueChange = { customName = it },
        label = { Text("آواز جو نالو (مثال: منهنجي آواز)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("elevenlabs_custom_name_input"),
      )
      OutlinedTextField(
        value = customVoiceId,
        onValueChange = { customVoiceId = it },
        label = { Text("ElevenLabs Voice ID لکو") },
        placeholder = { Text("مثال: 21m00Tcm4TlvDq8ikWAM") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("elevenlabs_custom_id_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            if (customVoiceId.isNotBlank()) {
              onAddCustomVoice(customName, customVoiceId)
              customName = ""
              customVoiceId = ""
            }
          },
          enabled = customVoiceId.isNotBlank(),
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("elevenlabs_save_voice_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("آواز محفوظ ڪريو", fontSize = 15.sp)
        }

        FilledTonalButton(
          onClick = {
            val targetId = customVoiceId.trim().ifEmpty { selectedVoiceId }
            onTestVoice(targetId)
          },
          enabled = !isTestingVoice,
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("elevenlabs_test_voice_button"),
        ) {
          if (isTestingVoice) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          }
          Spacer(Modifier.width(6.dp))
          Text("آواز ٽيسٽ", fontSize = 15.sp)
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Voice Library List (Custom Cloned Voices + Built-in ElevenLabs Voices)
      Text(
        text = "موجود ElevenLabs ۽ ڪلون آواز (${voices.size})",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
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
        Spacer(Modifier.height(8.dp))
      }
    }
  }
}
