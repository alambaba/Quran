package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.PlaybackUiState
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class QuranPlaybackController(context: Context) {
  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _state = MutableStateFlow(PlaybackUiState())
  val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var positionPollJob: Job? = null
  private var pendingAction: ((MediaController) -> Unit)? = null

  private val speedSteps = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _state.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) startPositionPolling() else stopPositionPolling()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val buffering = playbackState == Player.STATE_BUFFERING
        val ended = playbackState == Player.STATE_ENDED
        _state.update {
          it.copy(
            isBuffering = buffering,
            isPlaying = if (ended) false else it.isPlaying,
            durationMs = (mediaController?.duration ?: 0L).coerceAtLeast(0L),
          )
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        _state.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            errorMessage = "آڊيو هلائڻ ۾ رنڊڪ آئي: ${error.localizedMessage ?: "نيٽورڪ چيڪ ڪريو"}",
          )
        }
      }
    }

  fun connect() {
    if (controllerFuture != null) return
    val token = SessionToken(appContext, ComponentName(appContext, QuranPlaybackService::class.java))
    val future = MediaController.Builder(appContext, token).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching { future.get() }
          .onSuccess { controller ->
            mediaController = controller
            controller.addListener(playerListener)
            pendingAction?.invoke(controller)
            pendingAction = null
          }
      },
      ContextCompat.getMainExecutor(appContext),
    )
  }

  private fun withController(action: (MediaController) -> Unit) {
    val controller = mediaController
    if (controller != null) {
      action(controller)
    } else {
      pendingAction = action
      connect()
    }
  }

  fun playRecitation(
    reciter: Reciter,
    surah: SurahInfo,
    translationLanguage: TranslationLanguage,
    localAudioPath: String? = null,
    urduAudioUrls: List<String> = emptyList(),
    useUrduAudioTrack: Boolean = false,
  ) {
    val speed = _state.value.playbackSpeed
    val isOffline = localAudioPath != null && File(localAudioPath).exists()

    _state.update {
      it.copy(
        isVisible = true,
        isExpanded = true,
        isBuffering = true,
        reciter = reciter,
        surah = surah,
        translationLanguage = translationLanguage,
        useUrduAudioTrack = useUrduAudioTrack && urduAudioUrls.isNotEmpty() && !isOffline,
        isOfflineSource = isOffline,
        errorMessage = null,
        positionMs = 0L,
      )
    }

    withController { player ->
      val metadata =
        MediaMetadata.Builder()
          .setTitle(surah.nameArabic)
          .setArtist(
            if (useUrduAudioTrack && urduAudioUrls.isNotEmpty() && !isOffline) {
              "اردو آڊيو ترجمو — شمشاد علي خان"
            } else {
              reciter.name
            }
          )
          .build()

      if (useUrduAudioTrack && urduAudioUrls.isNotEmpty() && !isOffline) {
        val items =
          urduAudioUrls.mapIndexed { index, url ->
            MediaItem.Builder()
              .setUri(url)
              .setMediaId("${surah.number}_ur_${index + 1}")
              .setMediaMetadata(metadata)
              .build()
          }
        player.setMediaItems(items)
      } else {
        val uri =
          if (isOffline) {
            Uri.fromFile(File(localAudioPath!!))
          } else {
            Uri.parse(reciter.surahAudioUrl(surah.number))
          }
        val item =
          MediaItem.Builder()
            .setUri(uri)
            .setMediaId("${reciter.id}_${surah.number}")
            .setMediaMetadata(metadata)
            .build()
        player.setMediaItem(item)
      }

      player.setPlaybackSpeed(speed)
      player.prepare()
      player.play()
    }
  }

  fun togglePlayPause() {
    withController { player ->
      if (player.isPlaying) {
        player.pause()
      } else {
        if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
          player.seekTo(0L)
          player.prepare()
        }
        player.play()
      }
    }
  }

  fun stopPlayback() {
    withController { player ->
      player.stop()
      player.seekTo(0L)
    }
    stopPositionPolling()
    _state.update {
      it.copy(
        isPlaying = false,
        isBuffering = false,
        positionMs = 0L,
      )
    }
  }

  fun stepSpeedSlower() {
    val current = _state.value.playbackSpeed
    val idx = speedSteps.indexOfFirst { it >= current - 0.01f }.let { if (it == -1) 2 else it }
    val nextSpeed = speedSteps[(idx - 1).coerceAtLeast(0)]
    applySpeed(nextSpeed)
  }

  fun stepSpeedFaster() {
    val current = _state.value.playbackSpeed
    val idx = speedSteps.indexOfFirst { it >= current - 0.01f }.let { if (it == -1) 2 else it }
    val nextSpeed = speedSteps[(idx + 1).coerceAtMost(speedSteps.lastIndex)]
    applySpeed(nextSpeed)
  }

  private fun applySpeed(speed: Float) {
    _state.update { it.copy(playbackSpeed = speed) }
    mediaController?.setPlaybackSpeed(speed)
  }

  fun seekTo(positionMs: Long) {
    withController { player ->
      player.seekTo(positionMs.coerceAtLeast(0L))
      _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }
  }

  fun setExpanded(expanded: Boolean) {
    _state.update { it.copy(isExpanded = expanded) }
  }

  fun closePlayer() {
    stopPlayback()
    _state.update { it.copy(isVisible = false, isExpanded = false, errorMessage = null) }
  }

  private fun startPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob =
      scope.launch {
        while (isActive) {
          val player = mediaController
          if (player != null) {
            _state.update {
              it.copy(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
              )
            }
          }
          delay(350L)
        }
      }
  }

  private fun stopPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob = null
  }

  fun release() {
    stopPositionPolling()
    mediaController?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    controllerFuture = null
    mediaController = null
    scope.cancel()
  }
}
