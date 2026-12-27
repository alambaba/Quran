package com.example.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AudioTranslationMode
import com.example.model.ReaderDisplayMode
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.FontScript
import com.example.ui.theme.ReaderFontPrefs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SimpleOptionsSheet(
  selectedSurah: SurahInfo,
  selectedReciter: Reciter,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  wordByWordEnabled: Boolean,
  autoFitFontEnabled: Boolean,
  fontSizeSp: Int,
  isFullScreenActive: Boolean,
  autoPhaseFullScreenEnabled: Boolean,
  offScreenPlayEnabled: Boolean,
  useElevenLabsForSindhi: Boolean,
  activeVoiceLabel: String,
  onSelectSurah: (SurahInfo) -> Unit,
  onOpenArabicQariPicker: () -> Unit,
  onSelectScreenTextMode: (ReaderDisplayMode, TranslationLanguage?) -> Unit,
  onSelectAudioMode: (AudioTranslationMode) -> Unit,
  onSetWordByWordEnabled: (Boolean) -> Unit,
  onSetAutoFitFontEnabled: (Boolean) -> Unit,
  onSelectFont: (FontScript, AppFontChoice) -> Unit,
  reverbMode: Int,
  harakatEnabled: Boolean,
  onSetHarakatEnabled: (Boolean) -> Unit,
  harakatProgress: String?,
  onGenerateHarakat: () -> Unit,
  sindhiSpeechMode: Int,
  onSetSindhiSpeechMode: (Int) -> Unit,
  sindhiSpeechOverrides: String,
  onSetSindhiSpeechOverrides: (String) -> Unit,
  onSetReverbMode: (Int) -> Unit,
  onIncreaseFont: () -> Unit,
  onDecreaseFont: () -> Unit,
  onSetFontSize: (Int) -> Unit,
  onSetFullScreenActive: (Boolean) -> Unit,
  onSetAutoPhaseFullScreen: (Boolean) -> Unit,
  onToggleOffScreenPlay: (Boolean) -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onOpenGeminiAssistant: () -> Unit,
  onPlayNow: () -> Unit,
  onOpenReader: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Sheet Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = "تلاوت ۽ اسڪرين جا سڀ آپشن",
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

      UpdateButton()

      // 1. Surah & Arabic Qari Selection
      SectionHeading(icon = Icons.Rounded.MenuBook, title = "1. سورة ۽ عربي قاري چونڊيو")
      SurahSelectionDropdownButton(
        selectedSurah = selectedSurah,
        onSelectSurah = onSelectSurah,
        modifier = Modifier.fillMaxWidth(),
        testTag = "options_surah_dropdown_button",
      )

      FilledTonalButton(
        onClick = {
          onDismiss()
          onOpenArabicQariPicker()
        },
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minWidth = 48.dp, minHeight = 54.dp)
            .testTag("options_arabic_qari_button"),
      ) {
        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text = "عربي قاري آواز: ${selectedReciter.name}",
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(24.dp))
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 2. Screen Text & Language Display Modes (Balanced 2-column grid)
      SectionHeading(icon = Icons.Rounded.Translate, title = "2. اسڪرين تي لکت جو طريقو")
      val isArabicSindhi =
        displayMode == ReaderDisplayMode.BOTH &&
          selectedLanguage != TranslationLanguage.URDU &&
          selectedLanguage != TranslationLanguage.ENGLISH
      val isArabicUrdu =
        displayMode == ReaderDisplayMode.BOTH && selectedLanguage == TranslationLanguage.URDU
      val isArabicEnglish =
        displayMode == ReaderDisplayMode.BOTH && selectedLanguage == TranslationLanguage.ENGLISH
      val isOnlySindhi =
        displayMode == ReaderDisplayMode.TRANSLATION_ONLY &&
          selectedLanguage != TranslationLanguage.URDU &&
          selectedLanguage != TranslationLanguage.ENGLISH
      val isOnlyUrdu =
        displayMode == ReaderDisplayMode.TRANSLATION_ONLY &&
          selectedLanguage == TranslationLanguage.URDU
      val isOnlyEnglish =
        displayMode == ReaderDisplayMode.TRANSLATION_ONLY &&
          selectedLanguage == TranslationLanguage.ENGLISH
      val isOnlyArabic = displayMode == ReaderDisplayMode.ARABIC_ONLY

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LargeOptionChoiceButton(
            label = "عربي + سنڌي",
            selected = isArabicSindhi,
            testTag = "option_screen_arabic_sindhi",
            modifier = Modifier.weight(1f),
            onClick = { onSelectScreenTextMode(ReaderDisplayMode.BOTH, TranslationLanguage.SINDHI) },
          )
          LargeOptionChoiceButton(
            label = "عربي + اردو",
            selected = isArabicUrdu,
            testTag = "option_screen_arabic_urdu",
            modifier = Modifier.weight(1f),
            onClick = { onSelectScreenTextMode(ReaderDisplayMode.BOTH, TranslationLanguage.URDU) },
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LargeOptionChoiceButton(
            label = "عربي + English",
            selected = isArabicEnglish,
            testTag = "option_screen_arabic_english",
            modifier = Modifier.weight(1f),
            onClick = { onSelectScreenTextMode(ReaderDisplayMode.BOTH, TranslationLanguage.ENGLISH) },
          )
          LargeOptionChoiceButton(
            label = "صرف سنڌي",
            selected = isOnlySindhi,
            testTag = "option_screen_only_sindhi",
            modifier = Modifier.weight(1f),
            onClick = {
              onSelectScreenTextMode(ReaderDisplayMode.TRANSLATION_ONLY, TranslationLanguage.SINDHI)
            },
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LargeOptionChoiceButton(
            label = "صرف اردو",
            selected = isOnlyUrdu,
            testTag = "option_screen_only_urdu",
            modifier = Modifier.weight(1f),
            onClick = {
              onSelectScreenTextMode(ReaderDisplayMode.TRANSLATION_ONLY, TranslationLanguage.URDU)
            },
          )
          LargeOptionChoiceButton(
            label = "صرف English",
            selected = isOnlyEnglish,
            testTag = "option_screen_only_english",
            modifier = Modifier.weight(1f),
            onClick = {
              onSelectScreenTextMode(ReaderDisplayMode.TRANSLATION_ONLY, TranslationLanguage.ENGLISH)
            },
          )
        }
        LargeOptionChoiceButton(
          label = "صرف عربي",
          selected = isOnlyArabic,
          testTag = "option_screen_only_arabic",
          modifier = Modifier.fillMaxWidth(),
          onClick = { onSelectScreenTextMode(ReaderDisplayMode.ARABIC_ONLY, null) },
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 3. Audio Modes + ElevenLabs Voice ID Addition (Balanced 2-column grid)
      SectionHeading(icon = Icons.Rounded.GraphicEq, title = "3. آواز (آڊيو) ۽ ElevenLabs ID")
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AudioTranslationMode.entries.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            pair.forEach { mode ->
              LargeOptionChoiceButton(
                label = mode.shortLabel,
                selected = audioMode == mode,
                testTag = "option_audio_${mode.code}",
                modifier = Modifier.weight(1f),
                onClick = { onSelectAudioMode(mode) },
              )
            }
          }
        }
      }

      Button(
        onClick = {
          onDismiss()
          onOpenVoiceSettings()
        },
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minWidth = 48.dp, minHeight = 54.dp)
            .testTag("options_elevenlabs_add_button"),
      ) {
        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          text =
            if (useElevenLabsForSindhi) "ElevenLabs ID شامل / تبديل ($activeVoiceLabel)"
            else "نئون ElevenLabs آواز ID شامل ڪريو",
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 4. Translation Style: Plain Translation vs Matching Word-by-Word during Tilawat
      SectionHeading(icon = Icons.Rounded.Tag, title = "4. ترجمي جو انداز")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LargeOptionChoiceButton(
          label = "لفظ بہ لفظ ملائڻ",
          selected = wordByWordEnabled,
          testTag = "option_style_word_by_word",
          modifier = Modifier.weight(1f),
          onClick = { onSetWordByWordEnabled(true) },
        )
        LargeOptionChoiceButton(
          label = "سادو ترجمو",
          selected = !wordByWordEnabled,
          testTag = "option_style_plain",
          modifier = Modifier.weight(1f),
          onClick = { onSetWordByWordEnabled(false) },
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 5. Font Size (Optional — Auto Fit or Manual Large/Small for weak eyesight)
      SectionHeading(icon = Icons.Rounded.TextFields, title = "5. اکرن جي سائيز (كمزور نظر لاءِ)")
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LargeOptionChoiceButton(
          label = "آٽو فٽ سائيز",
          selected = autoFitFontEnabled,
          icon = Icons.Rounded.ZoomOutMap,
          testTag = "option_font_autofit",
          modifier = Modifier.fillMaxWidth(),
          onClick = { onSetAutoFitFontEnabled(!autoFitFontEnabled) },
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalButton(
            onClick = {
              onSetAutoFitFontEnabled(false)
              onDecreaseFont()
            },
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.weight(1f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                .testTag("option_font_smaller"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "ننڍو")
            Spacer(Modifier.width(4.dp))
            Text("ننڍو", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
          }

          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.defaultMinSize(minWidth = 76.dp, minHeight = 52.dp),
          ) {
            Text(
              text = if (autoFitFontEnabled) "آٽو" else "$fontSizeSp",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
          }

          FilledTonalButton(
            onClick = {
              onSetAutoFitFontEnabled(false)
              onIncreaseFont()
            },
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.weight(1f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                .testTag("option_font_larger"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "وڏو")
            Spacer(Modifier.width(4.dp))
            Text("وڏو", fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
      }

      Slider(
        value = fontSizeSp.toFloat(),
        onValueChange = {
          onSetAutoFitFontEnabled(false)
          onSetFontSize(it.toInt())
        },
        valueRange = 20f..48f,
        colors =
          SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("option_font_slider"),
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Font choice per script
      val fontContext = LocalContext.current
      var uploadScript by rememberSaveable { mutableStateOf(FontScript.ARABIC) }
      val fontPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
          if (uri != null) {
            if (ReaderFontPrefs.importFont(fontContext, uploadScript, uri)) {
              onSelectFont(uploadScript, uploadScript.customChoice)
            } else {
              Toast.makeText(fontContext, "هي فونٽ فائيل ناهي. TTF يا OTF چونڊيو", Toast.LENGTH_LONG)
                .show()
            }
          }
        }
      SectionHeading(icon = Icons.Rounded.TextFields, title = "فونٽ جي چونڊ (عربي / اردو / سنڌي / English)")
      listOf(
        FontScript.ARABIC to "عربي فونٽ",
        FontScript.URDU to "اردو فونٽ",
        FontScript.SINDHI to "سنڌي فونٽ",
        FontScript.ENGLISH to "English Font",
      ).forEach { (script, title) ->
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          script.choices().forEach { choice ->
            val selected = ReaderFontPrefs.get(script) == choice
            FilledTonalButton(
              onClick = { onSelectFont(script, choice) },
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.filledTonalButtonColors(
                  containerColor =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                  contentColor =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              modifier =
                Modifier.defaultMinSize(minHeight = 48.dp)
                  .testTag("font_${script.name}_${choice.key}"),
            ) {
              Text(choice.label, fontFamily = choice.family(), fontSize = 16.sp, maxLines = 1)
            }
          }
          OutlinedButton(
            onClick = {
              uploadScript = script
              runCatching { fontPicker.launch(arrayOf("*/*")) }
            },
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.defaultMinSize(minHeight = 48.dp).testTag("font_upload_${script.name}"),
          ) {
            Text("+ فونٽ اپلوڊ", fontSize = 15.sp, maxLines = 1)
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      SectionHeading(icon = Icons.Rounded.TextFields, title = "سنڌي ترجمو اعراب سان")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LargeOptionChoiceButton(
          label = "اعراب ڏيکاريو",
          selected = harakatEnabled,
          testTag = "option_harakat_on",
          modifier = Modifier.weight(1f),
          onClick = { onSetHarakatEnabled(true) },
        )
        LargeOptionChoiceButton(
          label = "اعراب لڪايو",
          selected = !harakatEnabled,
          testTag = "option_harakat_off",
          modifier = Modifier.weight(1f),
          onClick = { onSetHarakatEnabled(false) },
        )
      }
      androidx.compose.material3.Button(
        onClick = onGenerateHarakat,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).testTag("generate_harakat"),
      ) {
        Text("هن سورة ۾ اعراب لڳايو (Gemini)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
      }
      if (harakatProgress != null) {
        Text(harakatProgress, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
      }
      Text(
        "هڪ ڀيرو لڳڻ کان پوءِ فون ۾ محفوظ ٿيندا ۽ نيٽ کانسواءِ به ڏسڻ ۾ ايندا. Gemini جا لڳايل اعراب ڪڏهن غلط ٿي سگهن ٿا، تنهنڪري مهرباني ڪري چيڪ ڪريو.",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      SectionHeading(icon = Icons.Rounded.TextFields, title = "سنڌي آواز جو تلفظ (ElevenLabs)")
      Text(
        "زير زبر پيش جي ڪري اُچار غلط نڪري ته ”سادو متن“ چونڊيو.",
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        listOf(0 to "سادو متن", 1 to "جيئن آهي", 2 to "خودڪار اعراب").forEach { (m, label) ->
          LargeOptionChoiceButton(
            label = label,
            selected = sindhiSpeechMode == m,
            testTag = "option_sindhi_speech_$m",
            modifier = Modifier.weight(1f),
            onClick = { onSetSindhiSpeechMode(m) },
          )
        }
      }
      var overridesDraft by remember(sindhiSpeechOverrides) { mutableStateOf(sindhiSpeechOverrides) }
      OutlinedTextField(
        value = overridesDraft,
        onValueChange = {
          overridesDraft = it
          onSetSindhiSpeechOverrides(it)
        },
        label = { Text("لفظ درست ڪريو (هر سٽ ۾: غلط=صحيح)", fontSize = 13.sp) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("sindhi_speech_overrides"),
      )
      Text(
        "نوٽ: ٽيڪسٽ بدلجڻ تي آواز نئون ٺهندو (ElevenLabs ڪريڊٽ خرچ ٿيندا).",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      SectionHeading(icon = Icons.Rounded.TextFields, title = "آواز جو اثر (غار / ڪمرو)")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        listOf(0 to "بند", 1 to "ڪمرو", 2 to "غار").forEach { (m, label) ->
          LargeOptionChoiceButton(
            label = label,
            selected = reverbMode == m,
            testTag = "option_reverb_$m",
            modifier = Modifier.weight(1f),
            onClick = { onSetReverbMode(m) },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // 6. Screen Size (Full / Normal) + Off-Screen Play + ElevenLabs Voice ID
      SectionHeading(icon = Icons.Rounded.Fullscreen, title = "6. اسڪرين سائيز ۽ ٻيا آپشن")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LargeOptionChoiceButton(
          label = "نارمل اسڪرين",
          selected = !isFullScreenActive,
          icon = Icons.Rounded.FullscreenExit,
          testTag = "option_screen_normal",
          modifier = Modifier.weight(1f),
          onClick = { onSetFullScreenActive(false) },
        )
        LargeOptionChoiceButton(
          label = "فل اسڪرين",
          selected = isFullScreenActive,
          icon = Icons.Rounded.Fullscreen,
          testTag = "option_screen_full",
          modifier = Modifier.weight(1f),
          onClick = { onSetFullScreenActive(true) },
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LargeOptionChoiceButton(
          label = if (offScreenPlayEnabled) "اسڪرين آف پلي" else "اسڪرين آن پلي",
          selected = offScreenPlayEnabled,
          icon = if (offScreenPlayEnabled) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
          testTag = "option_off_screen_play",
          modifier = Modifier.weight(1f),
          onClick = { onToggleOffScreenPlay(!offScreenPlayEnabled) },
        )

        FilledTonalButton(
          onClick = {
            onDismiss()
            onOpenVoiceSettings()
          },
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
              .testTag("option_elevenlabs_button"),
        ) {
          Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              if (useElevenLabsForSindhi) "ID: $activeVoiceLabel"
              else "ElevenLabs ID",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LargeOptionChoiceButton(
          label = "عربي ⇄ ترجمو فُل",
          selected = autoPhaseFullScreenEnabled,
          icon = Icons.Rounded.SwapHoriz,
          testTag = "option_auto_phase_fullscreen",
          modifier = Modifier.weight(1f),
          onClick = { onSetAutoPhaseFullScreen(!autoPhaseFullScreenEnabled) },
        )

        FilledTonalButton(
          onClick = {
            onDismiss()
            onOpenGeminiAssistant()
          },
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
              .testTag("option_gemini_button"),
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Gemini AI تفسير",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Bottom Play / Read / Close Quick Actions
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            onPlayNow()
            onDismiss()
          },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 54.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("تلاوت هلايو", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        FilledTonalButton(
          onClick = {
            onOpenReader()
            onDismiss()
          },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 54.dp),
        ) {
          Icon(Icons.Rounded.MenuBook, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("سورة پڙهو", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("developer_credits_options"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.developer_credits),
            style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(Modifier.height(8.dp))
    }
  }
}

@Composable
private fun SectionHeading(
  icon: ImageVector,
  title: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(22.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontSize = 17.sp,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun LargeOptionChoiceButton(
  label: String,
  selected: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primary
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    contentColor =
      if (selected) MaterialTheme.colorScheme.onPrimary
      else MaterialTheme.colorScheme.onSurface,
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.outline,
      ),
    shadowElevation = if (selected) 3.dp else 0.dp,
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 52.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
      } else if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
      }
      Text(
        text = label,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
