package com.example.ui

import androidx.compose.material.icons.rounded.Image
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.Dialog
import com.example.data.SurahCatalog
import kotlinx.coroutines.launch
import android.media.AudioManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.SindhiDiacriticHelper
import com.example.model.AyahItem
import com.example.model.PlaybackPhase
import com.example.model.PlaybackUiState
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.AppFontChoice
import com.example.ui.theme.ReaderFontPrefs

/** Social media shapes. Margins are fractions of the frame kept clear of each app's own buttons. */
private enum class MediaRatio(
  val label: String,
  val ratio: Float,
  val start: Float,
  val top: Float,
  val end: Float,
  val bottom: Float,
) {
  TIKTOK("TikTok / Shorts 9:16", 9f / 16f, 0.08f, 0.10f, 0.16f, 0.20f),
  INSTAGRAM("Instagram 4:5", 4f / 5f, 0.08f, 0.08f, 0.08f, 0.10f),
  FACEBOOK("Facebook 1:1", 1f, 0.08f, 0.08f, 0.08f, 0.08f),
  YOUTUBE("YouTube 16:9", 16f / 9f, 0.05f, 0.06f, 0.05f, 0.10f),
}

private enum class MediaFrame(val label: String, val page: Color, val ink: Color, val accent: Color) {
  CREAM("سونهري", Color(0xFFFCF8EE), Color(0xFF10513F), Color(0xFFC9A24D)),
  GREEN("سائو", Color(0xFF0B3D30), Color(0xFFFFF8E7), Color(0xFFE3CB8F)),
  BLACK("ڪارو", Color(0xFF101010), Color(0xFFFFFFFF), Color(0xFFD4AF37)),
  BLUE("نيرو", Color(0xFF0E2744), Color(0xFFF4F8FF), Color(0xFF8FC7E8)),
}

private enum class MediaAction { FRAME, FONT, RATIO }

private const val PREFS = "media_studio"

/** Quiet time after the touch, so the recording starts clean. */
private const val START_DELAY_MS = 3_000L

/** Splits a long ayah into evenly sized screens so the text never becomes tiny or cut off. */
internal fun splitForMedia(text: String, maxWords: Int): List<String> {
  val words = text.trim().split(Regex("\\s+"))
  if (words.size <= maxWords) return listOf(words.joinToString(" "))
  val parts = (words.size + maxWords - 1) / maxWords
  val size = (words.size + parts - 1) / parts
  return words.chunked(size).map { it.joinToString(" ") }
}

/** Which part is being recited, estimated from the length of each part. */
internal fun mediaPartAt(parts: List<String>, progress: Float): Int {
  val target = progress.coerceIn(0f, 1f) * parts.sumOf { it.length }
  var total = 0
  parts.forEachIndexed { index, part ->
    total += part.length
    if (target < total) return index
  }
  return parts.lastIndex
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
fun MediaStudioScreen(
  surah: SurahInfo,
  ayahs: List<AyahItem>,
  startAyah: Int,
  selectedLanguage: TranslationLanguage,
  playback: PlaybackUiState,
  onPlayFromAyah: (Int) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onSelectSurah: (SurahInfo) -> Unit,
  isLoading: Boolean,
  loadFailed: Boolean,
  onRetryLoad: () -> Unit,
  onClose: () -> Unit,
) {
  val context = LocalContext.current
  val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
  var ratio by remember {
    mutableStateOf(MediaRatio.entries.getOrElse(prefs.getInt("ratio", 0)) { MediaRatio.TIKTOK })
  }
  var frame by remember {
    mutableStateOf(MediaFrame.entries.getOrElse(prefs.getInt("frame", 0)) { MediaFrame.CREAM })
  }
  var textScale by remember { mutableStateOf(prefs.getFloat("scale", 1f)) }
  var fontKey by remember { mutableStateOf(prefs.getString("font", null)) }
  var action by remember { mutableStateOf<MediaAction?>(null) }
  var controlsVisible by remember { mutableStateOf(true) }
  var ayahNumber by remember(surah.number) { mutableStateOf(startAyah) }
  var wheelOpen by remember { mutableStateOf(false) }
  val previousSurah = SurahCatalog.allSurahs.firstOrNull { it.number == surah.number - 1 }
  val nextSurah = SurahCatalog.allSurahs.firstOrNull { it.number == surah.number + 1 }
  var manualArabic by remember { mutableStateOf(false) }
  var manualPart by remember { mutableStateOf(0) }

  val isThisSurah = playback.isVisible && !playback.isStopped && playback.surah?.number == surah.number
  LaunchedEffect(isThisSurah, playback.currentAyahNumber) {
    val playing = playback.currentAyahNumber
    if (isThisSurah && playing != null) ayahNumber = playing
  }
  val ayah = ayahs.firstOrNull { it.numberInSurah == ayahNumber } ?: ayahs.firstOrNull() ?: return
  val following = isThisSurah && playback.currentAyahNumber == ayah.numberInSurah
  val arabic = if (following) playback.currentPhase == PlaybackPhase.ARABIC else manualArabic
  val language =
    if (following && playback.translationLanguage != TranslationLanguage.NONE &&
      playback.currentPhase == PlaybackPhase.TRANSLATION
    ) playback.translationLanguage
    else selectedLanguage

  val text =
    remember(ayah, arabic, language) {
      if (arabic) {
        ayah.arabicText
      } else {
        when (language) {
          TranslationLanguage.URDU -> ayah.urduText.orEmpty()
          TranslationLanguage.ENGLISH -> ayah.englishText.orEmpty()
          TranslationLanguage.SINDHI,
          TranslationLanguage.NONE ->
            ayah.sindhiText
              ?.let { SindhiDiacriticHelper.enrichSindhiWithDiacritics(it, forSpeech = false) }
              .orEmpty()
        }.ifBlank { ayah.sindhiText ?: ayah.urduText.orEmpty() }
      }
    }
  val parts = remember(text) { splitForMedia(text, if (arabic) 14 else 18) }
  LaunchedEffect(surah.number, ayah.numberInSurah, arabic) { manualPart = 0 }
  val partIndex =
    if (following && playback.durationMs > 0L) {
      mediaPartAt(parts, playback.positionMs.toFloat() / playback.durationMs)
    } else {
      manualPart.coerceIn(0, parts.lastIndex)
    }

  val chosenFont = fontKey?.let { AppFontChoice.fromKey(it, AppFontChoice.NASKH) }
  val family =
    when {
      arabic -> ReaderFontPrefs.arabic.family()
      chosenFont != null -> chosenFont.family()
      language == TranslationLanguage.URDU -> ReaderFontPrefs.urdu.family()
      language == TranslationLanguage.ENGLISH -> ReaderFontPrefs.english.family()
      else -> ReaderFontPrefs.sindhi.family()
    }

  val isSounding = isThisSurah && (playback.isPlaying || playback.isBuffering)
  var startPending by remember { mutableStateOf(false) }
  var pendingCapture by remember { mutableStateOf<Pair<Int, Intent>?>(null) }
  var loopAyah by remember(surah.number) { mutableStateOf<Int?>(null) }
  var loopSurah by remember { mutableStateOf(false) }
  // Ayah loop: go back when recitation moves on, or ends. Surah loop: start again at the end.
  LaunchedEffect(loopAyah, loopSurah, isSounding, playback.currentAyahNumber, controlsVisible, startPending) {
    if (controlsVisible || startPending || isLoading || !isThisSurah) return@LaunchedEffect
    val again = loopAyah
    if (again != null && isSounding && playback.currentAyahNumber != again) {
      onPlayFromAyah(again)
    } else if (!isSounding) {
      val target = again ?: if (loopSurah && playback.currentAyahNumber == ayahs.size) 1 else null
      if (target != null) {
        delay(900L) // Short gaps between clips are not the end.
        onPlayFromAyah(target)
      }
    }
  }
  val startNow by rememberUpdatedState {
    if (!following) onPlayFromAyah(ayah.numberInSurah)
    else if (!playback.isPlaying && !playback.isBuffering) onResume()
  }
  LaunchedEffect(startPending) {
    if (startPending) {
      delay(START_DELAY_MS)
      startPending = false
      startNow()
    }
  }
  fun showControls() {
    startPending = false
    pendingCapture = null
    if (MediaRecordService.isRecording) MediaRecordService.stop(context)
    if (isThisSurah) onPause()
    controlsVisible = true
  }
  fun onFrameTap() {
    if (isSounding || !controlsVisible) showControls()
    else {
      controlsVisible = false
      startPending = !isLoading
    }
  }

  val frameBounds = remember { android.graphics.Rect() }
  val hostView = LocalView.current
  val captureLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val data = result.data
      if (result.resultCode == Activity.RESULT_OK && data != null) {
        if (isThisSurah) onPause()
        pendingCapture = result.resultCode to data
        controlsVisible = false
      }
    }
  fun askForCapture() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    val manager = context.getSystemService(MediaProjectionManager::class.java)
    captureLauncher.launch(
      if (Build.VERSION.SDK_INT >= 34) {
        manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
      } else {
        manager.createScreenCaptureIntent()
      }
    )
  }
  // Android asks for this permission before any app may capture sound, even without the mic.
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) askForCapture()
      else Toast.makeText(context, "رڪارڊنگ لاءِ اجازت گهرجي", Toast.LENGTH_LONG).show()
    }
  fun onRecordClick() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      Toast.makeText(context, "رڪارڊنگ لاءِ Android 10 يا نئون گهرجي", Toast.LENGTH_LONG).show()
    } else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
      askForCapture()
    } else {
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }
  // Recording begins once the buttons are gone and the frame has settled, then the audio starts.
  LaunchedEffect(pendingCapture) {
    val (code, data) = pendingCapture ?: return@LaunchedEffect
    delay(1_200L)
    val size = android.graphics.Point()
    @Suppress("DEPRECATION")
    hostView.display.getRealSize(size)
    MediaRecordService.start(context, code, data, android.graphics.Rect(frameBounds), size.x, size.y)
    pendingCapture = null
    startPending = true
  }

  // Back camera for the car dashboard. It is separate from the ayah recording above.
  val carCamera =
    remember {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) CarCameraRecorder(context.applicationContext) else null
    }
  val cameraOn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && carCamera?.isRecording == true
  fun startCarCamera() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      @Suppress("DEPRECATION")
      carCamera?.start(hostView.display.rotation * 90)
    }
  }
  fun stopCarCamera() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) carCamera?.stop()
  }
  val cameraPermissions =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
      if (results.values.all { it }) startCarCamera()
      else Toast.makeText(context, "ڪيمرا ۽ مائيڪ جي اجازت گهرجي", Toast.LENGTH_LONG).show()
    }
  fun onCameraClick() {
    val needed = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    when {
      cameraOn -> stopCarCamera()
      Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ->
        Toast.makeText(context, "رڪارڊنگ لاءِ Android 10 يا نئون گهرجي", Toast.LENGTH_LONG).show()
      needed.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } -> startCarCamera()
      else -> cameraPermissions.launch(needed)
    }
  }
  DisposableEffect(cameraOn) {
    if (cameraOn) hostView.keepScreenOn = true
    onDispose {}
  }

  // The user's own picture as the frame, one for each social media shape.
  var pictureVersion by remember { mutableStateOf(0) }
  var ink by remember { mutableStateOf(MediaInk.entries.getOrElse(prefs.getInt("ink", 0)) { MediaInk.AUTO }) }
  val picture by
    produceState<android.graphics.Bitmap?>(null, ratio, pictureVersion) {
      value = null
      value = withContext(Dispatchers.IO) { loadMediaBackground(mediaBackgroundFile(context, ratio.name)) }
    }
  val scope = rememberCoroutineScope()
  // Saved, because the picture app may cause this screen to be rebuilt.
  var pickingShape by rememberSaveable { mutableStateOf("") }
  // True from opening the gallery until we are back; leaving for it must not end the recording.
  var pickingPicture by remember { mutableStateOf(false) }
  val picturePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
      pickingPicture = false
      val shape = pickingShape
      scope.launch {
        if (uri != null && shape.isNotEmpty()) {
          val saved = withContext(Dispatchers.IO) { saveMediaBackground(context, uri, shape) }
          if (saved) pictureVersion++
          else Toast.makeText(context, "هي تصوير کلي نه سگهي", Toast.LENGTH_LONG).show()
        }
        // Give the gallery time to close and the new picture time to appear.
        delay(1_000L)
        MediaRecordService.holdPicture = false
      }
    }
  fun choosePicture() {
    pickingShape = ratio.name
    pickingPicture = true
    MediaRecordService.holdPicture = true
    picturePicker.launch("image/*")
  }
  val pictureInk = picture?.let { chosen -> ink.color ?: remember(chosen) { mediaAutoInk(chosen) } }
  val textColor = pictureInk ?: frame.ink
  val accentColor = pictureInk ?: frame.accent
  val outline = pictureInk?.let { Shadow(color = mediaOutlineFor(it), offset = Offset.Zero, blurRadius = 12f) }

  // Block notification pop-ups while media mode is on screen.
  var quietAllowed by remember { mutableStateOf(MediaQuiet.hasAccess(context)) }
  DisposableEffect(Unit) {
    val lifecycle = (context.findActivity() as? ComponentActivity)?.lifecycle
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        quietAllowed = MediaQuiet.hasAccess(context)
        MediaQuiet.start(context)
      } else if (event == Lifecycle.Event.ON_STOP) {
        MediaQuiet.stop(context)
        if (!pickingPicture) MediaRecordService.stop(context)
        // Android does not let an app use the camera in the background.
        stopCarCamera()
      }
    }
    lifecycle?.addObserver(observer)
    onDispose {
      lifecycle?.removeObserver(observer)
      MediaRecordService.stop(context)
      stopCarCamera()
      MediaQuiet.stop(context)
    }
  }
  val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

  // Hide the status and navigation bars so they do not appear in the screen recording.
  val view = LocalView.current
  DisposableEffect(controlsVisible) {
    val window = view.context.findActivity()?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    if (!controlsVisible) {
      controller?.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller?.hide(WindowInsetsCompat.Type.systemBars())
      view.keepScreenOn = true
    }
    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
      view.keepScreenOn = cameraOn
    }
  }

  // A 16:9 frame needs the phone turned sideways to fill the screen.
  val activity = view.context.findActivity()
  DisposableEffect(activity, ratio) {
    if (ratio == MediaRatio.YOUTUBE) {
      activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
    onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
  }

  BackHandler { if (controlsVisible) onClose() else showControls() }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .then(if (controlsVisible) Modifier.safeDrawingPadding() else Modifier)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
          onFrameTap()
        }
        .testTag("media_studio"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          // Invisible volume control: slide up or down. No slider appears in the recording.
          .pointerInput(Unit) {
            val step = 24.dp.toPx()
            var dragged = 0f
            detectVerticalDragGestures(onDragStart = { dragged = 0f }) { change, amount ->
              change.consume()
              dragged += amount
              while (dragged <= -step || dragged >= step) {
                val up = dragged < 0
                runCatching {
                  audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                    0,
                  )
                }
                dragged += if (up) step else -step
              }
            }
          }
          .clickable { onFrameTap() },
      contentAlignment = Alignment.Center,
    ) {
      BoxWithConstraints(
        modifier =
          Modifier.aspectRatio(ratio.ratio)
            .onGloballyPositioned { coordinates ->
              val origin = IntArray(2)
              hostView.getLocationOnScreen(origin)
              val at = coordinates.positionInRoot()
              val left = origin[0] + at.x.toInt()
              val top = origin[1] + at.y.toInt()
              frameBounds.set(left, top, left + coordinates.size.width, top + coordinates.size.height)
            }
            .background(frame.page),
      ) {
        val width = maxWidth
        val height = maxHeight
        picture?.let {
          Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Column(
          modifier =
            Modifier.fillMaxSize()
              .padding(
                start = width * ratio.start,
                top = height * ratio.top,
                end = width * ratio.end,
                bottom = height * ratio.bottom,
              )
              // A picture brings its own design, so the gold border is left out.
              .then(
                if (picture == null) Modifier.border(BorderStroke(2.dp, frame.accent), RoundedCornerShape(18.dp))
                else Modifier
              )
              .padding(10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "${surah.nameArabic} • ${surah.number}:${ayah.numberInSurah}",
            color = accentColor,
            style = TextStyle(shadow = outline),
            fontFamily = ReaderFontPrefs.arabic.family(),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
          )
          FittedText(
            text = parts[partIndex.coerceIn(0, parts.lastIndex)],
            family = family,
            color = textColor,
            shadow = outline,
            rtl = arabic || language != TranslationLanguage.ENGLISH,
            scale = textScale,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
          if (parts.size > 1) {
            Text(text = "${partIndex + 1}/${parts.size}", color = accentColor, style = TextStyle(shadow = outline), fontSize = 11.sp)
          }
        }
      }
    }

    if (controlsVisible) {
      Column(
        modifier =
          Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.55f).dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
      ChipRow {
        when (action) {
          MediaAction.FRAME -> {
            MediaChip("+ پنهنجي تصوير", picture != null) { choosePicture() }
            if (picture != null) {
              MediaChip("تصوير هٽايو", false) {
                mediaBackgroundFile(context, ratio.name).delete()
                pictureVersion++
              }
              MediaInk.entries.forEach { option ->
                MediaChip(option.label, option == ink) {
                  ink = option
                  prefs.edit().putInt("ink", option.ordinal).apply()
                }
              }
            } else {
              MediaFrame.entries.forEach { option ->
                MediaChip(option.label, option == frame) {
                  frame = option
                  prefs.edit().putInt("frame", option.ordinal).apply()
                }
              }
            }
          }
          MediaAction.FONT -> {
            MediaChip("−", false) {
              textScale = (textScale - 0.1f).coerceAtLeast(0.5f)
              prefs.edit().putFloat("scale", textScale).apply()
            }
            MediaChip("+", false) {
              textScale = (textScale + 0.1f).coerceAtMost(1f)
              prefs.edit().putFloat("scale", textScale).apply()
            }
            MediaChip("اصل", chosenFont == null) {
              fontKey = null
              prefs.edit().remove("font").apply()
            }
            AppFontChoice.entries.filter { it.isAvailable }.forEach { option ->
              MediaChip(option.label, option == chosenFont) {
                fontKey = option.key
                prefs.edit().putString("font", option.key).apply()
              }
            }
          }
          MediaAction.RATIO ->
            MediaRatio.entries.forEach { option ->
              MediaChip(option.label, option == ratio) {
                ratio = option
                prefs.edit().putInt("ratio", option.ordinal).apply()
              }
            }
          null ->
            Text(
              "فريم تي ٽچ: هلائڻ • ٻيهر ٽچ: روڪڻ",
              color = Color.White,
              fontSize = 12.sp,
              modifier = Modifier.padding(vertical = 14.dp),
            )
        }
      }
      ChipRow {
        MediaChip("فريم ڊزائين", action == MediaAction.FRAME) { action = MediaAction.FRAME }
        MediaChip("فونٽ", action == MediaAction.FONT) { action = MediaAction.FONT }
        MediaChip("سوشل ميڊيا ريشو", action == MediaAction.RATIO) { action = MediaAction.RATIO }
        MediaChip(
          if (quietAllowed) "نوٽيفڪيشن بند ✓" else "نوٽيفڪيشن بند ڪريو",
          quietAllowed,
        ) {
          MediaQuiet.openAccessSettings(context)
        }
      }
      if (isLoading && !loadFailed) {
        Text("سورة لوڊ ٿي رهي آهي…", color = Color.White, fontSize = 13.sp)
      }
      if (loadFailed) MediaButton("ٻيهر ڪوشش") { onRetryLoad() }
      // Left arrow goes forward, as in an Arabic book.
      NavPill(
        label = surah.nameArabic,
        double = true,
        looping = loopSurah,
        onLoop = {
          loopSurah = !loopSurah
          loopAyah = null
        },
        onLabel = { wheelOpen = true },
        onNext = nextSurah?.let { next -> { onSelectSurah(next) } },
        onPrevious = previousSurah?.let { previous -> { onSelectSurah(previous) } },
      )
      fun goToAyah(number: Int) {
        ayahNumber = number
        if (loopAyah != null) loopAyah = number
        if (isSounding) onPlayFromAyah(number)
      }
      NavPill(
        label = "آيت ${ayah.numberInSurah}",
        double = false,
        looping = loopAyah != null,
        onLoop = {
          loopAyah = if (loopAyah == null) ayah.numberInSurah else null
          loopSurah = false
        },
        onLabel = null,
        onNext = {
          if (!isLoading) {
            if (ayah.numberInSurah >= ayahs.size) nextSurah?.let(onSelectSurah)
            else goToAyah(ayah.numberInSurah + 1)
          }
        },
        onPrevious = {
          if (!isLoading) {
            if (ayah.numberInSurah == 1) previousSurah?.let(onSelectSurah)
            else goToAyah(ayah.numberInSurah - 1)
          }
        },
      )
      ChipRow {
        MediaButton("✕ بند") { onClose() }
        if (!following) MediaButton(if (manualArabic) "ترجمو" else "عربي") { manualArabic = !manualArabic }
      }
      }
    }

    // Always the same height, so the frame does not move. It is outside the frame, so never recorded.
    val ayahRecording = MediaRecordService.isRecording || pendingCapture != null
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Box(modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 12.dp)) {
        if (!ayahRecording && (!controlsVisible || cameraOn)) {
          IconButton(
            onClick = { onCameraClick() },
            modifier =
              Modifier.align(Alignment.Center)
                .size(64.dp)
                .background(if (cameraOn) Color(0xFFC62828) else Color.Transparent, CircleShape)
                .border(BorderStroke(3.dp, Color.White), CircleShape),
          ) {
            Icon(
              if (cameraOn) Icons.Rounded.Stop else Icons.Rounded.Videocam,
              contentDescription = if (cameraOn) "ڪيمرا رڪارڊنگ بند ڪريو" else "ڪيمرا رڪارڊ ڪريو",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }
        }
        // Change the picture while the recitation and the recording carry on.
        if (!controlsVisible) {
          IconButton(
            onClick = { choosePicture() },
            modifier = Modifier.align(Alignment.CenterStart).size(48.dp),
          ) {
            Icon(
              Icons.Rounded.Image,
              contentDescription = "تصوير بدلايو",
              tint = Color(0xFFE3CB8F),
              modifier = Modifier.size(26.dp),
            )
          }
        }
        if (controlsVisible) {
          IconButton(
            onClick = { onRecordClick() },
            modifier = Modifier.align(Alignment.CenterEnd).size(48.dp),
          ) {
            Icon(
              Icons.Rounded.RadioButtonChecked,
              contentDescription = "آيت رڪارڊ ڪريو",
              tint = Color(0xFFE8A0A0),
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }

  if (wheelOpen) {
    SurahWheelDialog(
      current = surah.number,
      onPick = {
        wheelOpen = false
        if (it.number != surah.number) onSelectSurah(it)
      },
      onDismiss = { wheelOpen = false },
    )
  }
}

private val WHEEL_ROW = 52.dp

/** A scroll wheel of all surahs; the one in the middle band is selected. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SurahWheelDialog(current: Int, onPick: (SurahInfo) -> Unit, onDismiss: () -> Unit) {
  val surahs = SurahCatalog.allSurahs
  val state = rememberLazyListState(initialFirstVisibleItemIndex = (current - 1).coerceIn(0, surahs.lastIndex))
  val scope = rememberCoroutineScope()
  val rowPx = with(LocalDensity.current) { WHEEL_ROW.toPx() }
  val centered by remember {
    derivedStateOf {
      (state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0)
        .coerceIn(0, surahs.lastIndex)
    }
  }
  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.background(Color(0xFF0B3D30), RoundedCornerShape(18.dp)).padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Three rows high: fits a sideways phone too.
      LazyColumn(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = state),
        contentPadding = PaddingValues(vertical = WHEEL_ROW),
        modifier = Modifier.fillMaxWidth().height(WHEEL_ROW * 3),
      ) {
        items(surahs.size) { index ->
          val selected = index == centered
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(WHEEL_ROW)
                .clickable { scope.launch { state.animateScrollToItem(index) } },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              "${surahs[index].number}. ${surahs[index].nameArabic}",
              color = if (selected) Color(0xFFE3CB8F) else Color.White.copy(alpha = 0.45f),
              fontFamily = ReaderFontPrefs.arabic.family(),
              fontSize = if (selected) 22.sp else 16.sp,
            )
          }
        }
      }
      ChipRow {
        MediaButton("بند") { onDismiss() }
        MediaButton("کوليو") { onPick(surahs[centered]) }
      }
    }
  }
}

/** Draws the text at the largest size that fits the frame, then applies the user's scale. */
@Composable
private fun FittedText(
  text: String,
  family: FontFamily,
  color: Color,
  shadow: Shadow?,
  rtl: Boolean,
  scale: Float,
  modifier: Modifier,
) {
  val measurer = rememberTextMeasurer()
  val density = LocalDensity.current
  BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
    val widthPx = with(density) { maxWidth.roundToPx() }
    val heightPx = with(density) { maxHeight.roundToPx() }
    fun style(size: Int) =
      TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = (size * 1.8f).sp,
        textAlign = TextAlign.Center,
        textDirection = if (rtl) TextDirection.Rtl else TextDirection.Ltr,
      )
    val fitted =
      remember(text, family, widthPx, heightPx, density.fontScale) {
        var low = 8
        var high = 44
        while (low < high) {
          val middle = (low + high + 1) / 2
          val result =
            measurer.measure(text, style(middle), constraints = Constraints(maxWidth = widthPx))
          if (result.size.height <= heightPx) low = middle else high = middle - 1
        }
        low
      }
    Text(
      text = text,
      style = style((fitted * scale).toInt().coerceAtLeast(8)).copy(shadow = shadow),
      color = color,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

/** One rounded bar: forward arrow, name, back arrow. */
@Composable
private fun NavPill(
  label: String,
  double: Boolean,
  looping: Boolean,
  onLoop: () -> Unit,
  onLabel: (() -> Unit)?,
  onNext: (() -> Unit)?,
  onPrevious: (() -> Unit)?,
) {
  val gold = Color(0xFFE3CB8F)
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      label,
      color = Color(0xFFC9A24D),
      fontSize = 16.sp,
      modifier =
        Modifier.then(if (onLabel != null) Modifier.clickable(onClick = onLabel) else Modifier)
          .padding(horizontal = 24.dp, vertical = 4.dp),
    )
    Row(
      modifier =
        Modifier.padding(horizontal = 16.dp)
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .background(Color(0xFF1C1C1C), RoundedCornerShape(30.dp)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = { onNext?.invoke() }, enabled = onNext != null, modifier = Modifier.weight(1f).height(64.dp)) {
        Icon(
          if (double) Icons.Rounded.KeyboardDoubleArrowLeft else Icons.Rounded.ChevronLeft,
          contentDescription = "اڳيون",
          tint = if (onNext != null) gold else Color.DarkGray,
          modifier = Modifier.size(40.dp),
        )
      }
      IconButton(
        onClick = onLoop,
        modifier =
          Modifier.weight(1f)
            .height(64.dp)
            .background(if (looping) Color(0xFFC9A24D) else Color.Transparent, RoundedCornerShape(24.dp)),
      ) {
        Icon(
          Icons.Rounded.Repeat,
          contentDescription = if (looping) "لوپ آن" else "لوپ",
          tint = if (looping) Color.Black else gold,
          modifier = Modifier.size(34.dp),
        )
      }
      IconButton(onClick = { onPrevious?.invoke() }, enabled = onPrevious != null, modifier = Modifier.weight(1f).height(64.dp)) {
        Icon(
          if (double) Icons.Rounded.KeyboardDoubleArrowRight else Icons.Rounded.ChevronRight,
          contentDescription = "پوئين",
          tint = if (onPrevious != null) gold else Color.DarkGray,
          modifier = Modifier.size(40.dp),
        )
      }
    }
    }
  }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
  Row(
    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    content()
  }
}

@Composable
private fun MediaChip(label: String, selected: Boolean, onClick: () -> Unit) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, fontSize = 13.sp) },
    colors =
      FilterChipDefaults.filterChipColors(
        labelColor = Color.White,
        selectedContainerColor = Color(0xFFC9A24D),
        selectedLabelColor = Color.Black,
      ),
  )
}

@Composable
private fun MediaButton(label: String, onClick: () -> Unit) {
  TextButton(onClick = onClick) { Text(label, color = Color(0xFFE3CB8F), fontSize = 14.sp) }
}
