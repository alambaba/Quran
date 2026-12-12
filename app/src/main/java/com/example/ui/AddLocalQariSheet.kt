package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.SurahCatalog
import com.example.model.SurahInfo
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepForestEmerald
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.IvoryCardSurface
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.MutedUmberInk
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.SoftRoseButtonBg
import com.example.ui.theme.SoftRoseButtonInk
import com.example.ui.theme.WarmParchmentBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLocalQariSheet(
  initialSurah: SurahInfo,
  initialAyahNumber: Int,
  onCreateTempFile: () -> File,
  onImportAudioUri: suspend (Uri) -> Result<File>,
  onSaveLocalQari: (
    qariName: String,
    countryOrCity: String,
    surahNumber: Int,
    ayahNumber: Int?,
    audioFile: File,
    onCompleted: (Boolean) -> Unit,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var qariName by remember { mutableStateOf("") }
  var cityOrCountry by remember { mutableStateOf("سنڌ") }
  var selectedSurah by remember(initialSurah.number) { mutableStateOf(initialSurah) }
  var isFullSurahTrack by remember { mutableStateOf(true) }
  var pickedAyah by remember(initialSurah.number, initialAyahNumber) {
    mutableIntStateOf(initialAyahNumber.coerceIn(1, initialSurah.ayahCount))
  }
  var showSurahMenu by remember { mutableStateOf(false) }

  var isRecording by remember { mutableStateOf(false) }
  var recordingSeconds by remember { mutableIntStateOf(0) }
  var recordedFile by remember { mutableStateOf<File?>(null) }
  var isPlayingPreview by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var isSaving by remember { mutableStateOf(false) }

  var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
  var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

  fun stopPreviewPlayback() {
    runCatching {
      previewPlayer?.stop()
      previewPlayer?.release()
    }
    previewPlayer = null
    isPlayingPreview = false
  }

  fun startActualRecording() {
    stopPreviewPlayback()
    errorMsg = null
    runCatching {
      val destFile = onCreateTempFile()
      val recorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MediaRecorder(context)
        } else {
          @Suppress("DEPRECATION")
          MediaRecorder()
        }
      recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
      recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      recorder.setAudioEncodingBitRate(128_000)
      recorder.setAudioSamplingRate(44_100)
      recorder.setOutputFile(destFile.absolutePath)
      recorder.prepare()
      recorder.start()
      mediaRecorder = recorder
      recordedFile = destFile
      recordingSeconds = 0
      isRecording = true
    }.onFailure { err ->
      runCatching { mediaRecorder?.release() }
      mediaRecorder = null
      isRecording = false
      errorMsg = "رڪارڊنگ شروع نه ٿي سگهي: ${err.localizedMessage ?: "مائڪروفون چيڪ ڪريو"}"
    }
  }

  fun stopActualRecording() {
    val rec = mediaRecorder ?: return
    mediaRecorder = null
    isRecording = false
    runCatching {
      rec.stop()
      rec.release()
    }.onFailure {
      runCatching { rec.release() }
    }
    val f = recordedFile
    if (f == null || !f.exists() || f.length() <= 0L) {
      recordedFile = null
      errorMsg = "رڪارڊنگ محفوظ نه ٿي، مھرباني ڪري ٻيهر رڪارڊ ڪريو"
    }
  }

  LaunchedEffect(isRecording) {
    while (isRecording) {
      delay(1000L)
      recordingSeconds += 1
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching {
        if (isRecording) {
          mediaRecorder?.stop()
        }
        mediaRecorder?.release()
      }
      mediaRecorder = null
      runCatching {
        previewPlayer?.stop()
        previewPlayer?.release()
      }
      previewPlayer = null
    }
  }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        startActualRecording()
      } else {
        errorMsg = "آواز رڪارڊ ڪرڻ لاءِ مائڪروفون جي اجازت ضروري آهي"
      }
    }

  val importAudioLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        stopPreviewPlayback()
        if (isRecording) stopActualRecording()
        scope.launch {
          onImportAudioUri(uri)
            .onSuccess { file ->
              recordedFile = file
              errorMsg = null
            }
            .onFailure { err ->
              errorMsg = err.localizedMessage ?: "آڊيو فائل درآمد نه ٿي سگهي"
            }
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = {
      if (isRecording) stopActualRecording()
      stopPreviewPlayback()
      onDismiss()
    },
    sheetState = sheetState,
    containerColor = IvoryCardSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "مقامي قاري جو آواز شامل ڪريو",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DeepForestEmerald,
          )
          Text(
            text = "تلاوت رڪارڊ ڪريو يا فون مان آڊيو فائل چونڊي قاري فھرست ۾ شامل ڪريو",
            fontSize = 12.5.sp,
            color = MutedUmberInk,
          )
        }
        IconButton(
          onClick = {
            if (isRecording) stopActualRecording()
            stopPreviewPlayback()
            onDismiss()
          },
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
        }
      }

      OutlinedTextField(
        value = qariName,
        onValueChange = {
          qariName = it
          errorMsg = null
        },
        label = { Text("قاري جو نالو") },
        placeholder = { Text("مثال: قاري محمد سليمان") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("local_qari_name_input"),
      )

      OutlinedTextField(
        value = cityOrCountry,
        onValueChange = { cityOrCountry = it },
        label = { Text("شھر يا ملڪ") },
        placeholder = { Text("مثال: حيدرآباد، سنڌ") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("local_qari_city_input"),
      )

      // Surah & Ayah selection for this local Qari recording
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmParchmentBg),
        border = BorderStroke(1.dp, LightGoldenBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "ڪھڙي سورة يا آيت جي رڪارڊنگ آهي؟",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = DeepForestEmerald,
          )

          Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { showSurahMenu = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
              Text(
                text = "${selectedSurah.number}. ${selectedSurah.nameArabic}",
                fontFamily = AmiriFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            DropdownMenu(
              expanded = showSurahMenu,
              onDismissRequest = { showSurahMenu = false },
            ) {
              SurahCatalog.allSurahs.forEach { surah ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = "${surah.number}. ${surah.nameArabic}",
                      fontFamily = AmiriFontFamily,
                      fontSize = 17.sp,
                    )
                  },
                  onClick = {
                    selectedSurah = surah
                    pickedAyah = pickedAyah.coerceIn(1, surah.ayahCount)
                    showSurahMenu = false
                  },
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = isFullSurahTrack,
              onClick = { isFullSurahTrack = true },
              label = { Text("مڪمل سورة", fontWeight = FontWeight.Bold) },
              modifier = Modifier.defaultMinSize(minHeight = 44.dp),
            )
            FilterChip(
              selected = !isFullSurahTrack,
              onClick = { isFullSurahTrack = false },
              label = { Text("مخصوص آيت", fontWeight = FontWeight.Bold) },
              modifier = Modifier.defaultMinSize(minHeight = 44.dp),
            )
          }

          if (!isFullSurahTrack) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalIconButton(
                onClick = { if (pickedAyah > 1) pickedAyah-- },
                enabled = pickedAyah > 1,
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.Remove, contentDescription = "آيت گهٽايو")
              }
              Surface(
                color = SoftGoldContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LightGoldenBorder),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = "آيت $pickedAyah / ${selectedSurah.ayahCount}",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = OnGoldContainer,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                )
              }
              FilledTonalIconButton(
                onClick = { if (pickedAyah < selectedSurah.ayahCount) pickedAyah++ },
                enabled = pickedAyah < selectedSurah.ayahCount,
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "آيت وڌايو")
              }
            }
          }
        }
      }

      // Voice Recorder + File Import Card
      Card(
        shape = RoundedCornerShape(16.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = if (isRecording) SoftRoseButtonBg else SoftMintButtonBg,
          ),
        border =
          BorderStroke(
            width = 1.5.dp,
            color =
              if (isRecording) SoftRoseButtonInk.copy(alpha = 0.65f)
              else DeepForestEmerald.copy(alpha = 0.45f),
          ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val mm = (recordingSeconds / 60).toString().padStart(2, '0')
          val ss = (recordingSeconds % 60).toString().padStart(2, '0')

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(44.dp)
                  .clip(CircleShape)
                  .background(if (isRecording) SoftRoseButtonInk else DeepForestEmerald),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isRecording) "رڪارڊنگ بند ڪريو" else "آواز رڪارڊ ڪريو",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text =
                  when {
                    isRecording -> "رڪارڊنگ هلي رهي آهي..."
                    recordedFile != null -> "آواز تيار آهي (${recordedFile?.name})"
                    else -> "تلاوت رڪارڊ ڪريو يا فائل چونڊيو"
                  },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isRecording) SoftRoseButtonInk else DeepSepiaInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (isRecording || recordingSeconds > 0) {
                Text(
                  text = "$mm:$ss",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.ExtraBold,
                  style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                  color = if (isRecording) SoftRoseButtonInk else SoftMintButtonInk,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                if (isRecording) {
                  stopActualRecording()
                } else {
                  val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                      PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    startActualRecording()
                  } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                }
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = if (isRecording) SoftRoseButtonInk else DeepForestEmerald,
                ),
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("record_local_qari_button"),
            ) {
              Icon(
                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isRecording) "روڪيو" else "رڪارڊ ڪريو",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }

            FilledTonalButton(
              onClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("import_local_qari_audio_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AudioFile,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("فائل چونڊيو", fontWeight = FontWeight.Bold, maxLines = 1)
            }
          }

          val readyFile = recordedFile
          if (!isRecording && readyFile != null && readyFile.exists() && readyFile.length() > 0L) {
            OutlinedButton(
              onClick = {
                if (isPlayingPreview) {
                  stopPreviewPlayback()
                } else {
                  runCatching {
                    val player = MediaPlayer()
                    player.setDataSource(readyFile.absolutePath)
                    player.setOnCompletionListener {
                      isPlayingPreview = false
                      runCatching { it.release() }
                      previewPlayer = null
                    }
                    player.prepare()
                    player.start()
                    previewPlayer = player
                    isPlayingPreview = true
                  }.onFailure {
                    errorMsg = "آڊيو ٻڌڻ ۾ رنڊڪ آئي"
                    stopPreviewPlayback()
                  }
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("preview_local_qari_button"),
            ) {
              Icon(
                imageVector = if (isPlayingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isPlayingPreview) "پريويو بند ڪريو" else "رڪارڊ ٿيل آواز ٻڌو",
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      if (!errorMsg.isNullOrBlank()) {
        Text(
          text = errorMsg.orEmpty(),
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          if (isRecording) stopActualRecording()
          stopPreviewPlayback()
          val cleanName = qariName.trim()
          val readyFile = recordedFile
          when {
            cleanName.isEmpty() -> errorMsg = "مھرباني ڪري قاري جو نالو لکو"
            readyFile == null || !readyFile.exists() || readyFile.length() <= 0L ->
              errorMsg = "پھرين آواز رڪارڊ ڪريو يا آڊيو فائل چونڊيو"
            else -> {
              isSaving = true
              onSaveLocalQari(
                cleanName,
                cityOrCountry.trim().ifBlank { "سنڌ / مقامي" },
                selectedSurah.number,
                if (isFullSurahTrack) null else pickedAyah,
                readyFile,
              ) { success ->
                isSaving = false
                if (success) onDismiss()
              }
            }
          }
        },
        enabled = !isSaving && !isRecording,
        colors = ButtonDefaults.buttonColors(containerColor = DeepForestEmerald),
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .testTag("save_local_qari_button"),
      ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (isSaving) "محفوظ ٿي رھيو آھي..." else "محفوظ ڪريو ۽ قاري فھرست ۾ رکو",
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        )
      }

      Spacer(Modifier.height(6.dp))
    }
  }
}
