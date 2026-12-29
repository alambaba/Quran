package com.example.ui

import com.example.BuildConfig
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Home
import com.example.viewmodel.HomeTab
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
  onSelectCombined: (ReaderDisplayMode, TranslationLanguage, AudioTranslationMode) -> Unit,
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
  onDismiss: () -> Unit,
  onNavigateTab: (HomeTab) -> Unit,
  userEmail: String?,
  onSignOut: () -> Unit,
  isAudioMuted: Boolean,
  // These are only offered while the reader is open.
  onToggleAudioMute: (() -> Unit)?,
  onNavigateHome: (() -> Unit)?,
  onOpenMedia: (() -> Unit)?,
) {
  // null is the list of buttons; each button opens its own page.
  var page by rememberSaveable { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = { if (page == null) onDismiss() else page = null },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
      val scroll = remember(page) { ScrollState(0) }
      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (page != null) {
            IconButton(onClick = { page = null }, modifier = Modifier.size(48.dp)) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "واپس")
            }
          }
          Text(
            text =
              when (page) {
                "surah" -> "سورة ۽ قاري"
                "language" -> "ٻولي ۽ ترجمو"
                "voice" -> "آواز"
                "text" -> "اکر ۽ فونٽ"
                "harakat" -> "سنڌي اعراب"
                "screen" -> "اسڪرين"
                else -> "مينيو"
              },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
          }
        }

        if (page == null) {
          MenuRow(Icons.Rounded.MenuBook, "سورة ۽ قاري") { page = "surah" }
          MenuRow(Icons.Rounded.Translate, "ٻولي ۽ ترجمو") { page = "language" }
          MenuRow(Icons.Rounded.RecordVoiceOver, "آواز") { page = "voice" }
          MenuRow(Icons.Rounded.TextFields, "اکر ۽ فونٽ") { page = "text" }
          MenuRow(Icons.Rounded.Tag, "سنڌي اعراب") { page = "harakat" }
          MenuRow(Icons.Rounded.Fullscreen, "اسڪرين") { page = "screen" }
          onOpenMedia?.let { open ->
            MenuRow(Icons.Rounded.Movie, "ميڊيا") {
              onDismiss()
              open()
            }
          }
          if (BuildConfig.AI_ENABLED) {
            MenuRow(Icons.Rounded.AutoAwesome, "Gemini AI تفسير") {
              onDismiss()
              onOpenGeminiAssistant()
            }
          }
          MenuRow(Icons.Rounded.Search, "ڳولا") {
            onDismiss()
            onNavigateTab(HomeTab.SEARCH)
          }
          MenuRow(Icons.Rounded.Favorite, "پسنديده") {
            onDismiss()
            onNavigateTab(HomeTab.FAVORITES)
          }
          MenuRow(Icons.Rounded.DownloadForOffline, "آف لائن") {
            onDismiss()
            onNavigateTab(HomeTab.DOWNLOADS)
          }
          onToggleAudioMute?.let { toggle ->
            MenuRow(
              if (isAudioMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
              if (isAudioMuted) "آواز بند آهي (کولڻ لاءِ دٻايو)" else "آواز کليل آهي (بند ڪرڻ لاءِ دٻايو)",
              onClick = toggle,
            )
          }
          onNavigateHome?.let { home ->
            MenuRow(Icons.Rounded.Home, "هوم پيج") {
              onDismiss()
              home()
            }
          }
          if (!userEmail.isNullOrBlank()) {
            MenuRow(Icons.AutoMirrored.Rounded.Logout, "لاگ آئوٽ ($userEmail)") {
              onDismiss()
              onSignOut()
            }
          }
          UpdateButton(Modifier.fillMaxWidth())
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

        }

        if (page == "surah") {
          // 1. Surah & Arabic Qari Selection
          SectionHeading(icon = Icons.Rounded.MenuBook, title = "سورة ۽ عربي قاري چونڊيو")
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
        }

        if (page == "language") {
          // 2. Language and what to show: one choice changes both text and audio
          SectionHeading(icon = Icons.Rounded.Translate, title = "ترجمي جي ٻولي")
          val arabicOnly = displayMode == ReaderDisplayMode.ARABIC_ONLY
          val translationOnly = displayMode == ReaderDisplayMode.TRANSLATION_ONLY
          val language =
            if (selectedLanguage == TranslationLanguage.NONE) TranslationLanguage.SINDHI
            else selectedLanguage
          fun audioFor(lang: TranslationLanguage, only: Boolean) =
            when (lang) {
              TranslationLanguage.URDU ->
                if (only) AudioTranslationMode.URDU_ONLY else AudioTranslationMode.ARABIC_THEN_URDU
              TranslationLanguage.ENGLISH ->
                if (only) AudioTranslationMode.ENGLISH_ONLY else AudioTranslationMode.ARABIC_THEN_ENGLISH
              else ->
                if (only) AudioTranslationMode.SINDHI_ONLY else AudioTranslationMode.ARABIC_THEN_SINDHI
            }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
              TranslationLanguage.SINDHI to "سنڌي",
              TranslationLanguage.URDU to "اردو",
              TranslationLanguage.ENGLISH to "English",
            ).forEach { (lang, label) ->
              LargeOptionChoiceButton(
                label = label,
                selected = !arabicOnly && language == lang,
                testTag = "option_language_${lang.name}",
                modifier = Modifier.weight(1f),
                onClick = {
                  onSelectCombined(
                    if (translationOnly) ReaderDisplayMode.TRANSLATION_ONLY else ReaderDisplayMode.BOTH,
                    lang,
                    audioFor(lang, translationOnly),
                  )
                },
              )
            }
          }

          SectionHeading(icon = Icons.Rounded.GraphicEq, title = "ڇا پڙهجي ۽ ٻڌجي")
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LargeOptionChoiceButton(
              label = "عربي + ترجمو",
              selected = displayMode == ReaderDisplayMode.BOTH,
              testTag = "option_content_both",
              modifier = Modifier.weight(1f),
              onClick = {
                onSelectCombined(ReaderDisplayMode.BOTH, language, audioFor(language, false))
              },
            )
            LargeOptionChoiceButton(
              label = "صرف ترجمو",
              selected = translationOnly,
              testTag = "option_content_translation",
              modifier = Modifier.weight(1f),
              onClick = {
                onSelectCombined(ReaderDisplayMode.TRANSLATION_ONLY, language, audioFor(language, true))
              },
            )
            LargeOptionChoiceButton(
              label = "صرف عربي",
              selected = arabicOnly,
              testTag = "option_content_arabic",
              modifier = Modifier.weight(1f),
              onClick = {
                onSelectCombined(
                  ReaderDisplayMode.ARABIC_ONLY, language, AudioTranslationMode.ARABIC_ONLY)
              },
            )
          }

        }

        if (page == "voice") {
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
        }

        if (page == "text") {
          // 4. Translation Style: Plain Translation vs Matching Word-by-Word during Tilawat
          SectionHeading(icon = Icons.Rounded.Tag, title = "ترجمي جو انداز")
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

          // 5. Font Size (Optional — Auto Fit or Manual Large/Small for weak eyesight)
          SectionHeading(icon = Icons.Rounded.TextFields, title = "اکرن جي سائيز (كمزور نظر لاءِ)")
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
        }

        if (page == "harakat") {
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
          if (BuildConfig.AI_ENABLED) {
            androidx.compose.material3.Button(
              onClick = onGenerateHarakat,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).testTag("generate_harakat"),
            ) {
              Text("هن سورة ۾ اعراب لڳايو (Gemini)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
          }
          if (harakatProgress != null) {
            Text(harakatProgress, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
          }
          Text(
            "هڪ ڀيرو لڳڻ کان پوءِ فون ۾ محفوظ ٿيندا ۽ نيٽ کانسواءِ به ڏسڻ ۾ ايندا. Gemini جا لڳايل اعراب ڪڏهن غلط ٿي سگهن ٿا، تنهنڪري مهرباني ڪري چيڪ ڪريو.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (page == "screen") {
          // 6. Screen Size (Full / Normal) + Off-Screen Play + ElevenLabs Voice ID
          SectionHeading(icon = Icons.Rounded.Fullscreen, title = "اسڪرين سائيز ۽ ٻيا آپشن")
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
          }
        }

        Spacer(Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
  FilledTonalButton(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
    Spacer(Modifier.width(12.dp))
    Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 56.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
      }
      Text(
        text = label,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
