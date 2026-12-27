package com.example.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as AndroidAudioAttributes
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.data.MissingElevenLabsKeyException
import com.example.data.QuranRepository
import com.example.data.SindhiDiacriticHelper
import com.example.data.SurahCatalog
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.ElevenLabsModelOption
import com.example.model.PlaybackPhase
import com.example.model.PlaybackUiState
import com.example.model.Reciter
import com.example.model.ReciterAudioSegment
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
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
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class QuranPlaybackController(
  context: Context,
  private val quranRepository: QuranRepository,
) {
  private val appContext = context.applicationContext
  private val scopeErrorHandler =
    CoroutineExceptionHandler { _, throwable ->
      if (throwable is CancellationException) return@CoroutineExceptionHandler
      Log.e("QuranPlayback", "Uncaught coroutine error in playback controller", throwable)
      releaseTranslationWakeLock()
      stopServiceKeepAlive()
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = "آڊيو هلائڻ ۾ مسئلو آيو: ${throwable.localizedMessage ?: "ٻيهر ڪوشش ڪريو"}",
        )
      }
    }
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + scopeErrorHandler)

  private val _state = MutableStateFlow(PlaybackUiState(isMuted = quranRepository.isAudioMuted()))
  val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

  private var isMutedState: Boolean = quranRepository.isAudioMuted()
  private var wasPausedByMute: Boolean = false

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var positionPollJob: Job? = null
  private var elevenLabsSynthesisJob: Job? = null
  private var preparePlaybackJob: Job? = null
  private var upgradeQueueJob: Job? = null
  private var ttsInitTimeoutJob: Job? = null
  private var pendingAction: ((MediaController) -> Unit)? = null
  private var pendingTtsSpeechAction: (() -> Unit)? = null
  private var playbackGeneration: Long = 0L

  private val speedSteps = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

  // WakeLock used strictly during off-player TTS / synthesis gaps so screen-off doesn't stall audio
  private val powerManager: PowerManager? =
    appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
  private val partialWakeLock: PowerManager.WakeLock? by lazy {
    powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QuranTilawat:TranslationWakeLock")
      ?.apply { setReferenceCounted(false) }
  }

  // Interleaved Arabic -> Translation (ElevenLabs MP3 or Device TTS) state
  private var textToSpeech: TextToSpeech? = null
  private var isTtsReady: Boolean = false
  private var isSindhiInterleavedActive: Boolean = false
  private var isSindhiOnlyActive: Boolean = false
  private var isInTtsPhase: Boolean = false
  private var isPlayingElevenLabsMp3: Boolean = false
  private var isPausedDuringTts: Boolean = false
  private var activeUtteranceId: String = ""
  private var utteranceCounter: Long = 0L
  private var hasAttemptedCodecRecovery: Boolean = false
  private var consecutiveTtsFailures: Int = 0
  private var ttsProgressJob: Job? = null
  private var hasReceivedTtsRange: Boolean = false
  private var ttsSpeechStartMs: Long = 0L
  private var activeTtsTextLength: Int = 0
  private var activeTtsEstimatedDurationMs: Long = 0L
  private var sindhiQueue: List<AyahItem> = emptyList()
  private var sindhiArabicSegments: Map<Int, ReciterAudioSegment> = emptyMap()
  private var sindhiQueueIndex: Int = 0
  private var activeReciter: Reciter? = null
  private var activeSurah: SurahInfo? = null
  private var activeAudioMode: AudioTranslationMode = AudioTranslationMode.ARABIC_ONLY
  private var activeAyahs: List<AyahItem> = emptyList()
  private var activeArabicSegments: Map<Int, ReciterAudioSegment> = emptyMap()
  private val retriedSourceKeys = mutableSetOf<String>()
  private var consecutiveSourceErrors: Int = 0
  private var activeOfflineSurahAyahCount: Int = 0
  private var cumulativeAyahEndFractions: DoubleArray = DoubleArray(0)
  private var pendingInitialSeekAyah: Int = 0
  private var pendingInitialSeekTotalAyahs: Int = 0
  private var activeUseElevenLabs: Boolean = false
  private var activeElevenLabsVoiceId: String = ""
  private var activeElevenLabsVoiceName: String = ""
  private var activeElevenLabsModelId: String = ElevenLabsModelOption.ELEVEN_V4.modelId
  private var activeLoopEnabled: Boolean = false

  private data class ParsedAyahMediaId(
    val surahNumber: Int?,
    val ayahNumber: Int,
    val phase: PlaybackPhase,
  )

  private fun ayahMediaId(surahNumber: Int, ayahNumber: Int, phase: PlaybackPhase): String =
    "ayah:$surahNumber:$ayahNumber:${phase.name}"

  private fun ayahMediaPrefix(surahNumber: Int, ayahNumber: Int): String =
    "ayah:$surahNumber:$ayahNumber:"

  private fun parseAyahMediaId(mediaId: String?): ParsedAyahMediaId? {
    if (mediaId == null || !mediaId.startsWith("ayah:")) return null
    val parts = mediaId.split(":")
    val surahNum: Int?
    val ayahNum: Int?
    val phaseRaw: String
    if (parts.size >= 4) {
      surahNum = parts[1].toIntOrNull()
      ayahNum = parts[2].toIntOrNull()
      phaseRaw = parts[3]
      val expectedSurah = activeSurah?.number
      if (surahNum != null && expectedSurah != null && surahNum != expectedSurah) {
        return null
      }
    } else {
      surahNum = null
      ayahNum = parts.getOrNull(1)?.toIntOrNull()
      phaseRaw = parts.getOrNull(2).orEmpty()
    }
    if (ayahNum == null) return null
    val phase =
      if (phaseRaw == PlaybackPhase.TRANSLATION.name) PlaybackPhase.TRANSLATION
      else PlaybackPhase.ARABIC
    return ParsedAyahMediaId(surahNumber = surahNum, ayahNumber = ayahNum, phase = phase)
  }

  private fun acquireTranslationWakeLock() {
    runCatching {
      val lock = partialWakeLock ?: return
      if (!lock.isHeld) {
        lock.acquire(30 * 60 * 1000L)
      }
    }
  }

  private fun releaseTranslationWakeLock() {
    runCatching {
      val lock = partialWakeLock ?: return
      if (lock.isHeld) {
        lock.release()
      }
    }
  }

  private val ttsMediaAudioAttributes: AndroidAudioAttributes by lazy {
    AndroidAudioAttributes.Builder()
      .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
      .setContentType(AndroidAudioAttributes.CONTENT_TYPE_MUSIC)
      .build()
  }

  private fun startServiceKeepAlive(title: String, subtitle: String) {
    val controller = mediaController
    if (controller != null && controller.isConnected) {
      val args =
        Bundle().apply {
          putString(QuranPlaybackService.EXTRA_TITLE, title)
          putString(QuranPlaybackService.EXTRA_SUBTITLE, subtitle)
        }
      runCatching {
        controller.sendCustomCommand(
          SessionCommand(QuranPlaybackService.CMD_START_KEEP_ALIVE, Bundle.EMPTY),
          args,
        )
        return
      }
    }
    runCatching {
      val intent =
        Intent(appContext, QuranPlaybackService::class.java).apply {
          action = QuranPlaybackService.ACTION_START_FOREGROUND_KEEPALIVE
          putExtra(QuranPlaybackService.EXTRA_TITLE, title)
          putExtra(QuranPlaybackService.EXTRA_SUBTITLE, subtitle)
        }
      ContextCompat.startForegroundService(appContext, intent)
    }.onFailure { err ->
      Log.w("QuranPlayback", "Unable to start foreground keep-alive", err)
    }
  }

  private fun stopServiceKeepAlive() {
    val controller = mediaController
    if (controller != null && controller.isConnected) {
      runCatching {
        controller.sendCustomCommand(
          SessionCommand(QuranPlaybackService.CMD_STOP_KEEP_ALIVE, Bundle.EMPTY),
          Bundle.EMPTY,
        )
      }
    }
  }

  private fun handleTtsUnavailableOrFailed(message: String) {
    ttsInitTimeoutJob?.cancel()
    ttsInitTimeoutJob = null
    pendingTtsSpeechAction = null
    ttsProgressJob?.cancel()
    isInTtsPhase = false
    isPlayingElevenLabsMp3 = false
    isPausedDuringTts = false
    releaseTranslationWakeLock()
    stopServiceKeepAlive()
    _state.update {
      it.copy(
        isPlaying = false,
        isBuffering = false,
        errorMessage = message,
      )
    }
  }

  private fun ensureTtsInitialized() {
    if (textToSpeech != null) return
    textToSpeech =
      TextToSpeech(appContext) { status ->
        scope.launch {
          ttsInitTimeoutJob?.cancel()
          ttsInitTimeoutJob = null
          if (status == TextToSpeech.SUCCESS) {
            val tts = textToSpeech ?: return@launch
            runCatching { tts.setAudioAttributes(ttsMediaAudioAttributes) }
            val preferredLocales =
              listOf(
                Locale("sd", "PK"),
                Locale("sd"),
                Locale("ur", "PK"),
                Locale("ur"),
                Locale("ar"),
                Locale("hi", "IN"),
                Locale.US,
              )
            runCatching {
              for (loc in preferredLocales) {
                val res = tts.isLanguageAvailable(loc)
                if (res >= TextToSpeech.LANG_AVAILABLE) {
                  tts.language = loc
                  break
                }
              }
            }
            val listenerSet =
              runCatching {
                tts.setOnUtteranceProgressListener(
              object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                  scope.launch {
                    if (utteranceId != null && utteranceId == activeUtteranceId && !isPausedDuringTts) {
                      consecutiveTtsFailures = 0
                      ttsSpeechStartMs = System.currentTimeMillis()
                      val estDur = activeTtsEstimatedDurationMs.coerceAtLeast(1200L)
                      _state.update {
                        it.copy(
                          currentPhase = PlaybackPhase.TRANSLATION,
                          isBuffering = false,
                          isPlaying = true,
                          positionMs = 0L,
                          durationMs = estDur,
                          errorMessage = null,
                        )
                      }
                      startTtsFallbackProgress(estDur)
                    }
                  }
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                  scope.launch {
                    if (utteranceId != null && utteranceId == activeUtteranceId && !isPausedDuringTts) {
                      val totalChars = activeTtsTextLength.coerceAtLeast(1)
                      val charFraction = (start.toDouble() / totalChars.toDouble()).coerceIn(0.0, 0.99)
                      val elapsedMs =
                        if (ttsSpeechStartMs > 0L) (System.currentTimeMillis() - ttsSpeechStartMs).coerceAtLeast(0L)
                        else 0L
                      var estDur =
                        _state.value.durationMs.takeIf { it >= 1200L }
                          ?: activeTtsEstimatedDurationMs.coerceAtLeast(1200L)
                      if (charFraction >= 0.08 && elapsedMs >= 250L) {
                        val measuredTotal = (elapsedMs / charFraction).toLong().coerceIn(1200L, 60_000L)
                        estDur = ((estDur * 0.45) + (measuredTotal * 0.55)).toLong().coerceIn(1200L, 60_000L)
                        activeTtsEstimatedDurationMs = estDur
                      }
                      hasReceivedTtsRange = true
                      ttsProgressJob?.cancel()
                      val pos = (charFraction * estDur).toLong().coerceIn(0L, (estDur - 20L).coerceAtLeast(0L))
                      _state.update {
                        it.copy(
                          currentPhase = PlaybackPhase.TRANSLATION,
                          isBuffering = false,
                          positionMs = pos,
                          durationMs = estDur,
                        )
                      }
                    }
                  }
                }

                override fun onDone(utteranceId: String?) {
                  scope.launch {
                    if (utteranceId != null && utteranceId == activeUtteranceId) {
                      consecutiveTtsFailures = 0
                      ttsProgressJob?.cancel()
                      advanceAfterSindhiTts()
                    }
                  }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                  scope.launch {
                    if (utteranceId != null && utteranceId == activeUtteranceId) {
                      ttsProgressJob?.cancel()
                      consecutiveTtsFailures += 1
                      if (consecutiveTtsFailures >= 2) {
                        handleTtsUnavailableOrFailed("فون TTS ترجمو پڙهڻ ۾ ناڪام — ElevenLabs چونڊيو يا فون TTS چيڪ ڪريو")
                      } else {
                        advanceAfterSindhiTts()
                      }
                    }
                  }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                  scope.launch {
                    if (utteranceId != null && utteranceId == activeUtteranceId) {
                      ttsProgressJob?.cancel()
                      consecutiveTtsFailures += 1
                      if (consecutiveTtsFailures >= 2) {
                        handleTtsUnavailableOrFailed("فون TTS ترجمو پڙهڻ ۾ ناڪام — ElevenLabs چونڊيو يا فون TTS چيڪ ڪريو")
                      } else {
                        advanceAfterSindhiTts()
                      }
                    }
                  }
                }
              }
            )
              }.isSuccess
            if (listenerSet) {
              isTtsReady = true
              val queued = pendingTtsSpeechAction
              pendingTtsSpeechAction = null
              queued?.invoke()
            } else {
              isTtsReady = false
              textToSpeech = null
              val hadPending = pendingTtsSpeechAction != null
              pendingTtsSpeechAction = null
              if (hadPending) {
                handleTtsUnavailableOrFailed("فون TTS انجڻ دستياب ناهي — ElevenLabs چونڊيو يا فون سيٽنگز ۾ TTS آن ڪريو")
              }
            }
          } else {
            isTtsReady = false
            val hadPending = pendingTtsSpeechAction != null
            pendingTtsSpeechAction = null
            if (hadPending) {
              handleTtsUnavailableOrFailed("فون TTS انجڻ دستياب ناهي — ElevenLabs چونڊيو يا فون سيٽنگز ۾ TTS آن ڪريو")
            }
          }
        }
      }
  }

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isSindhiInterleavedActive && (isInTtsPhase || isPausedDuringTts)) return
        val player = mediaController
        val isReady = player?.playbackState == Player.STATE_READY
        if (isPlaying && isReady) {
          syncAyahFromMediaItem(player?.currentMediaItem, player = player, allowPhaseSwitch = true)
        }
        _state.update {
          it.copy(
            isPlaying = isPlaying,
            isBuffering = if (isPlaying && isReady) false else it.isBuffering,
          )
        }
        if (isPlaying) startPositionPolling() else stopPositionPolling()
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val player = mediaController
        syncAyahFromMediaItem(
          mediaItem = mediaItem,
          player = player,
          allowPhaseSwitch = true,
        )
      }

      @OptIn(UnstableApi::class)
      override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
      ) {
        val player = mediaController ?: return
        val item = newPosition.mediaItem ?: player.currentMediaItem
        val isReady = player.playbackState == Player.STATE_READY
        val mediaId = item?.mediaId.orEmpty()
        val expectedFullId =
          activeReciter?.let { r -> activeSurah?.let { s -> "${r.id}_${s.number}" } }
        if (mediaId.startsWith("ayah:")) {
          syncAyahFromMediaItem(
            mediaItem = item,
            player = player,
            allowPhaseSwitch = true,
          )
        } else if (isReady && expectedFullId != null && mediaId == expectedFullId) {
          val dur = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
          val pos = newPosition.positionMs.coerceAtLeast(0L)
          val total = activeOfflineSurahAyahCount.coerceAtLeast(1)
          val prog = computeFullStreamProgress(pos, dur, total)
          _state.update { cur ->
            cur.copy(
              positionMs = prog.posMs,
              durationMs = prog.durMs,
              currentAyahNumber = prog.ayah ?: cur.currentAyahNumber,
            )
          }
        }
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (isSindhiInterleavedActive && playbackState == Player.STATE_ENDED) {
          if (isPlayingElevenLabsMp3) {
            isPlayingElevenLabsMp3 = false
            advanceAfterSindhiTts()
            return
          }
          if (!isInTtsPhase) {
            onArabicAyahFinishedInSindhiMode()
            return
          }
        }
        // The player is stopped on purpose while the translation voice is prepared or spoken.
        if (playbackState == Player.STATE_IDLE && isSindhiInterleavedActive && isInTtsPhase) return
        val player = mediaController
        if (playbackState == Player.STATE_READY) {
          hasAttemptedCodecRecovery = false
          consecutiveSourceErrors = 0
          val seekAyah = pendingInitialSeekAyah
          val totalAyahs = pendingInitialSeekTotalAyahs
          val dur = player?.duration?.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
          if (seekAyah > 1 && totalAyahs > 1 && player != null && dur > 0L) {
            pendingInitialSeekAyah = 0
            val targetMs = estimatePositionMsForAyah(seekAyah, totalAyahs, dur)
            player.seekTo(targetMs)
            val seekProg = computeFullStreamProgress(targetMs, dur, totalAyahs.coerceAtLeast(1))
            _state.update {
              it.copy(
                currentAyahNumber = seekAyah,
                positionMs = seekProg.posMs,
                durationMs = seekProg.durMs,
              )
            }
          } else {
            syncAyahFromMediaItem(
              mediaItem = player?.currentMediaItem,
              player = player,
              allowPhaseSwitch = true,
            )
          }
        }
        val buffering = playbackState == Player.STATE_BUFFERING
        val ended = playbackState == Player.STATE_ENDED
        val validDuration = player?.duration?.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
        val readyPos = (player?.currentPosition ?: 0L).coerceAtLeast(0L)
        // A single full-surah stream reports surah-level values; convert to the current ayah's window.
        val fullStreamId =
          activeReciter?.let { r -> activeSurah?.let { sn -> "${r.id}_${sn.number}" } }
        val onFullStream =
          fullStreamId != null && player?.currentMediaItem?.mediaId == fullStreamId
        val fullProg =
          if (playbackState == Player.STATE_READY && onFullStream) {
            computeFullStreamProgress(
              readyPos,
              validDuration,
              activeOfflineSurahAyahCount.coerceAtLeast(1),
            )
          } else {
            null
          }
        _state.update {
          it.copy(
            isBuffering = buffering,
            isPlaying = if (ended) false else it.isPlaying,
            errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage,
            currentAyahNumber = fullProg?.ayah ?: it.currentAyahNumber,
            positionMs =
              if (playbackState == Player.STATE_READY) {
                fullProg?.posMs ?: readyPos
              } else {
                it.positionMs
              },
            durationMs =
              if (playbackState == Player.STATE_READY) {
                fullProg?.durMs ?: validDuration
              } else if (buffering) {
                0L
              } else {
                it.durationMs
              },
          )
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        val player = mediaController
        val isCodecOrResourceError =
          error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
            generateSequence<Throwable>(error) { it.cause }
              .any { t ->
                val msg = t.message?.lowercase().orEmpty()
                "resource manager" in msg || "codec" in msg || "released" in msg
              }

        if (isCodecOrResourceError && !hasAttemptedCodecRecovery && player != null && player.mediaItemCount > 0) {
          hasAttemptedCodecRecovery = true
          val itemIndex = player.currentMediaItemIndex.coerceAtLeast(0)
          val resumePos = player.currentPosition.coerceAtLeast(0L)
          Log.w("QuranPlayback", "Recovering playback after MediaCodec release", error)
          player.stop()
          player.seekTo(itemIndex, resumePos)
          player.prepare()
          player.play()
          return
        }

        Log.e("QuranPlayback", "Playback error (${error.errorCodeName})", error)
        if (isSindhiInterleavedActive) {
          if (isPlayingElevenLabsMp3) {
            isPlayingElevenLabsMp3 = false
            consecutiveSourceErrors += 1
            if (consecutiveSourceErrors >= 3) {
              _state.update {
                it.copy(
                  isPlaying = false,
                  isBuffering = false,
                  errorMessage = "آڊيو هلائڻ ۾ رنڊڪ آئي: ${error.localizedMessage ?: "نيٽورڪ چيڪ ڪريو"}",
                )
              }
            } else {
              advanceAfterSindhiTts()
            }
            return
          }
          if (!isInTtsPhase) {
            val failingItem = player?.currentMediaItem
            val failingUri = failingItem?.localConfiguration?.uri?.toString().orEmpty()
            val curAyah = sindhiQueue.getOrNull(sindhiQueueIndex)
            val reciter = activeReciter
            val surah = activeSurah
            if (failingUri.startsWith("file://") && reciter != null && surah != null && curAyah != null) {
              val seg = sindhiArabicSegments[curAyah.numberInSurah]
              if (seg?.isClipped == true) {
                quranRepository.invalidateAutoCachedAudio(reciter.id, surah.number, null)
              } else {
                quranRepository.invalidateAutoCachedAudio(reciter.id, surah.number, curAyah.numberInSurah)
              }
              val gNum =
                if (curAyah.globalNumber > 0) curAyah.globalNumber
                else SurahCatalog.globalAyahNumber(surah.number, curAyah.numberInSurah)
              val remoteSegment =
                when {
                  seg != null && !seg.url.startsWith("file://") -> seg
                  seg?.isClipped == true && reciter.surahAudioUrl(surah.number).isNotBlank() ->
                    seg.copy(url = reciter.surahAudioUrl(surah.number))
                  else ->
                    SurahCatalog.directAyahAudioUrl(reciter, surah.number, curAyah.numberInSurah, gNum)
                      ?.let { ReciterAudioSegment(url = it) }
                }
              val fallbackKey = "sindhi_fallback_${reciter.id}_${surah.number}_${curAyah.numberInSurah}"
              if (remoteSegment != null && retriedSourceKeys.add(fallbackKey) && player != null) {
                val meta = failingItem!!.mediaMetadata
                val replacement =
                  buildMediaItemForSegment(
                    segment = remoteSegment,
                    mediaId = failingItem.mediaId,
                    metadata = meta,
                  )
                player.setMediaItem(replacement)
                player.volume = if (isMutedState) 0f else 1f
                player.prepare()
                player.play()
                return
              }
            }
            consecutiveSourceErrors += 1
            if (consecutiveSourceErrors >= 3) {
              _state.update {
                it.copy(
                  isPlaying = false,
                  isBuffering = false,
                  errorMessage = "آڊيو هلائڻ ۾ رنڊڪ آئي: ${error.localizedMessage ?: "نيٽورڪ چيڪ ڪريو"}",
                )
              }
            } else {
              onArabicAyahFinishedInSindhiMode()
            }
            return
          }
        }

        // Standard / Playlist playback Source-error automatic recovery (cache purge + same-reciter fallback + next-ayah skip)
        val failingItem = player?.currentMediaItem
        val currentIdx = player?.currentMediaItemIndex?.takeIf { it >= 0 } ?: 0
        val failingUri = failingItem?.localConfiguration?.uri?.toString().orEmpty()
        val mediaId = failingItem?.mediaId.orEmpty()
        val reciter = activeReciter
        val surah = activeSurah

        if (player != null && failingItem != null && surah != null && reciter != null) {
          if (mediaId.startsWith("ayah:")) {
            val parsed = parseAyahMediaId(mediaId)
            val ayahNum = parsed?.ayahNumber
            val phaseName = parsed?.phase?.name.orEmpty()
            val ayah = ayahNum?.let { num -> activeAyahs.firstOrNull { it.numberInSurah == num } }

            if (failingUri.startsWith("file://") && ayahNum != null) {
              val seg = activeArabicSegments[ayahNum]
              if (seg?.isClipped == true) {
                quranRepository.invalidateAutoCachedAudio(reciter.id, surah.number, null)
              } else {
                quranRepository.invalidateAutoCachedAudio(reciter.id, surah.number, ayahNum)
              }
            }

            if (ayah != null) {
              val fallbackSegment: ReciterAudioSegment? =
                if (phaseName == PlaybackPhase.TRANSLATION.name) {
                  val gNum =
                    if (ayah.globalNumber > 0) ayah.globalNumber
                    else SurahCatalog.globalAyahNumber(surah.number, ayah.numberInSurah)
                  val url =
                    if (activeAudioMode == AudioTranslationMode.ARABIC_THEN_ENGLISH ||
                      activeAudioMode == AudioTranslationMode.ENGLISH_ONLY
                    ) {
                      val sPad = surah.number.toString().padStart(3, '0')
                      val aPad = ayah.numberInSurah.toString().padStart(3, '0')
                      "https://everyayah.com/data/English/Sahih_Intnl_Ibrahim_Walk_192kbps/${sPad}${aPad}.mp3"
                    } else {
                      "https://cdn.islamic.network/quran/audio/64/ur.khan/$gNum.mp3"
                    }
                  ReciterAudioSegment(url = url)
                } else {
                  val gNum =
                    if (ayah.globalNumber > 0) ayah.globalNumber
                    else SurahCatalog.globalAyahNumber(surah.number, ayah.numberInSurah)
                  val mapped = activeArabicSegments[ayah.numberInSurah]
                  when {
                    mapped != null && mapped.url != failingUri && !mapped.url.startsWith("file://") -> mapped
                    mapped?.isClipped == true && reciter.surahAudioUrl(surah.number).isNotBlank() ->
                      mapped.copy(url = reciter.surahAudioUrl(surah.number))
                    else ->
                      SurahCatalog.directAyahAudioUrl(reciter, surah.number, ayah.numberInSurah, gNum)
                        ?.takeIf { it != failingUri }
                        ?.let { ReciterAudioSegment(url = it) }
                  }
                }
              val cdnKey = "cdn_${currentIdx}_${fallbackSegment?.url}"
              if (fallbackSegment != null &&
                fallbackSegment.url != failingUri &&
                retriedSourceKeys.add(cdnKey)
              ) {
                val updatedItem =
                  buildMediaItemForSegment(
                    segment = fallbackSegment,
                    mediaId = failingItem.mediaId,
                    metadata = failingItem.mediaMetadata,
                  )
                player.replaceMediaItem(currentIdx, updatedItem)
                player.seekTo(currentIdx, 0L)
                player.volume = if (isMutedState) 0f else 1f
                player.prepare()
                player.play()
                return
              }
            }

            // One transient network retry for the same item before skipping
            val transientKey = "retry_once_${currentIdx}_$failingUri"
            if (failingUri.startsWith("http") && retriedSourceKeys.add(transientKey)) {
              player.seekTo(currentIdx, 0L)
              player.volume = if (isMutedState) 0f else 1f
              player.prepare()
              player.play()
              return
            }

            // If this specific ayah URL is unavailable, advance to the next ayah so playback continues
            if (consecutiveSourceErrors < 3 && currentIdx + 1 < player.mediaItemCount) {
              consecutiveSourceErrors += 1
              player.seekTo(currentIdx + 1, 0L)
              player.volume = if (isMutedState) 0f else 1f
              player.prepare()
              player.play()
              return
            }
          } else {
            // Full-surah stream or cached full-surah file error
            if (failingUri.startsWith("file://")) {
              quranRepository.invalidateAutoCachedAudio(reciter.id, surah.number, null)
              val remoteFull = reciter.surahAudioUrl(surah.number)
              val fullKey = "full_remote_${surah.number}"
              if (remoteFull.isNotBlank() && retriedSourceKeys.add(fullKey)) {
                val updated = failingItem.buildUpon().setUri(remoteFull).build()
                player.setMediaItem(updated)
                player.volume = if (isMutedState) 0f else 1f
                player.prepare()
                player.play()
                return
              }
            }

            val fullRetryKey = "full_retry_${surah.number}_$failingUri"
            if (failingUri.startsWith("http") && retriedSourceKeys.add(fullRetryKey)) {
              player.seekTo(0L)
              player.volume = if (isMutedState) 0f else 1f
              player.prepare()
              player.play()
              return
            }

            // Fallback from failing full-surah server to synced ayah-by-ayah playlist
            val fallbackPlaylistKey = "full_to_ayahs_${surah.number}"
            if (activeAyahs.isNotEmpty() &&
              activeAudioMode == AudioTranslationMode.ARABIC_ONLY &&
              retriedSourceKeys.add(fallbackPlaylistKey)
            ) {
              val gen = playbackGeneration
              val ayahsSnapshot = activeAyahs
              val modeSnapshot = activeAudioMode
              val segmentsSnapshot = activeArabicSegments
              val curAyahNum = _state.value.currentAyahNumber ?: 1
              preparePlaybackJob?.cancel()
              preparePlaybackJob =
                scope.launch {
                  val fallbackItems =
                    withContext(Dispatchers.IO) {
                      buildSyncedPlaylist(
                        reciter = reciter,
                        surah = surah,
                        audioMode = modeSnapshot,
                        ayahs = ayahsSnapshot,
                        arabicAyahSegments = segmentsSnapshot,
                      )
                    }
                  if (!isActive || gen != playbackGeneration || mediaController !== player) return@launch
                  val targetPrefix = ayahMediaPrefix(surah.number, curAyahNum)
                  val startIdx =
                    fallbackItems.indexOfFirst { it.mediaId.startsWith(targetPrefix) }
                      .let { if (it < 0) 0 else it }
                  setPlaylistSafe(player, fallbackItems, startIdx, gen, _state.value.playbackSpeed)
                }
              return
            }
          }
        }

        _state.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            errorMessage = "آڊيو هلائڻ ۾ رنڊڪ آئي: ${error.localizedMessage ?: "نيٽورڪ چيڪ ڪريو"}",
          )
        }
      }
    }

  private fun syncAyahFromMediaItem(
    mediaItem: MediaItem?,
    player: Player? = mediaController,
    allowPhaseSwitch: Boolean = true,
  ) {
    val parsed = parseAyahMediaId(mediaItem?.mediaId) ?: return
    val ayahNum = parsed.ayahNumber
    val phase = parsed.phase
    // Position/duration are only trusted if the player is really on this item. Right after a
    // reciter/surah switch the controller can still report the OLD item's values for a moment.
    val playerOnThisItem =
      player != null && player.currentMediaItem?.mediaId == mediaItem?.mediaId
    _state.update { cur ->
      val ayahChanged = cur.currentAyahNumber != ayahNum
      val nextPhase =
        if (ayahChanged || allowPhaseSwitch) phase else cur.currentPhase
      val phaseChanged = cur.currentPhase != nextPhase
      val dur =
        if (playerOnThisItem && player != null && player.playbackState == Player.STATE_READY) {
          player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
        } else if (ayahChanged || phaseChanged) {
          0L
        } else {
          cur.durationMs
        }
      val pos =
        if (playerOnThisItem && player != null && player.playbackState == Player.STATE_READY && !ayahChanged && !phaseChanged) {
          player.currentPosition.coerceAtLeast(0L)
        } else if (ayahChanged || phaseChanged) {
          0L
        } else {
          cur.positionMs
        }
      cur.copy(
        currentAyahNumber = ayahNum,
        currentPhase = nextPhase,
        positionMs = pos,
        durationMs = dur,
      )
    }
  }

  fun connect() {
    val existing = mediaController
    if (existing != null) {
      if (existing.isConnected) return
      runCatching { existing.removeListener(playerListener) }
      mediaController = null
    }
    if (controllerFuture != null) return
    val token = SessionToken(appContext, ComponentName(appContext, QuranPlaybackService::class.java))
    val builtFuture =
      MediaController.Builder(appContext, token)
        .setListener(
          object : MediaController.Listener {
            override fun onDisconnected(controller: MediaController) {
              scope.launch {
                if (mediaController === controller) {
                  runCatching { controller.removeListener(playerListener) }
                  mediaController = null
                  controllerFuture = null
                  stopPositionPolling()
                  if (!isInTtsPhase) {
                    _state.update { it.copy(isPlaying = false, isBuffering = false) }
                  }
                }
              }
            }
          }
        )
        .buildAsync()
    controllerFuture = builtFuture
    builtFuture.addListener(
      {
        runCatching { builtFuture.get() }
          .onSuccess { controller ->
            if (controllerFuture === builtFuture) {
              controllerFuture = null
            }
            mediaController = controller
            runCatching {
              controller.volume = if (isMutedState) 0f else 1f
              controller.addListener(playerListener)
            }
            val action = pendingAction
            pendingAction = null
            action?.invoke(controller)
          }
          .onFailure { err ->
            Log.e("QuranPlayback", "Failed to connect MediaController", err)
            if (controllerFuture === builtFuture) {
              controllerFuture = null
            }
            pendingAction = null
            _state.update {
              it.copy(
                isBuffering = false,
                isPlaying = false,
                errorMessage = "آڊيو سروس سان رابطو نه ٿي سگهيو: ${err.localizedMessage ?: "ٻيهر ڪوشش ڪريو"}",
              )
            }
          }
      },
      ContextCompat.getMainExecutor(appContext),
    )
  }

  private fun withController(action: (MediaController) -> Unit) {
    val controller = mediaController
    if (controller != null && controller.isConnected) {
      runCatching { action(controller) }
        .onFailure { err ->
          Log.w("QuranPlayback", "Controller action failed, reconnecting", err)
          runCatching { controller.removeListener(playerListener) }
          mediaController = null
          controllerFuture?.let { MediaController.releaseFuture(it) }
          controllerFuture = null
          pendingAction = action
          connect()
        }
    } else {
      if (controller != null) {
        runCatching { controller.removeListener(playerListener) }
        mediaController = null
      }
      pendingAction = action
      connect()
    }
  }

  fun prepareSwitchTransition(
    reciter: Reciter,
    surah: SurahInfo,
    startAyahNumber: Int,
    audioMode: AudioTranslationMode,
    translationLanguage: TranslationLanguage,
  ) {
    playbackGeneration += 1L
    stopPositionPolling()
    preparePlaybackJob?.cancel()
    upgradeQueueJob?.cancel()
    ttsInitTimeoutJob?.cancel()
    pendingTtsSpeechAction = null
    stopTtsOnly()
    elevenLabsSynthesisJob?.cancel()
    isSindhiInterleavedActive = false
    isSindhiOnlyActive = false
    isInTtsPhase = false
    isPlayingElevenLabsMp3 = false
    isPausedDuringTts = false
    activeLoopEnabled = false
    releaseTranslationWakeLock()
    stopServiceKeepAlive()
    mediaController?.let { activePlayer ->
      if (activePlayer.isConnected) {
        runCatching {
          activePlayer.pause()
          activePlayer.repeatMode = Player.REPEAT_MODE_OFF
        }
      }
    }
    activeReciter = reciter
    activeSurah = surah
    activeAudioMode = audioMode
    val isTranslationOnlyMode =
      audioMode == AudioTranslationMode.SINDHI_ONLY ||
        audioMode == AudioTranslationMode.URDU_ONLY ||
        audioMode == AudioTranslationMode.ENGLISH_ONLY
    _state.update {
      it.copy(
        isVisible = true,
        isStopped = false,
        isBuffering = true,
        isLooping = false,
        reciter = reciter,
        surah = surah,
        translationLanguage = translationLanguage,
        audioMode = audioMode,
        currentAyahNumber = startAyahNumber.coerceIn(1, surah.ayahCount),
        currentPhase =
          if (isTranslationOnlyMode) PlaybackPhase.TRANSLATION else PlaybackPhase.ARABIC,
        positionMs = 0L,
        durationMs = 0L,
        errorMessage = null,
      )
    }
  }

  fun playRecitation(
    reciter: Reciter,
    surah: SurahInfo,
    translationLanguage: TranslationLanguage,
    audioMode: AudioTranslationMode = AudioTranslationMode.ARABIC_ONLY,
    ayahs: List<AyahItem> = emptyList(),
    arabicAyahAudioMap: Map<Int, String> = emptyMap(),
    arabicAyahSegments: Map<Int, ReciterAudioSegment> = emptyMap(),
    localAudioPath: String? = null,
    startAyahNumber: Int = 1,
    useElevenLabsForSindhi: Boolean = false,
    elevenLabsVoiceId: String = "",
    elevenLabsVoiceName: String = "",
    elevenLabsModelId: String = ElevenLabsModelOption.ELEVEN_V4.modelId,
    preferCustomClonedVoice: Boolean = false,
    loopEnabled: Boolean = false,
  ) {
    playbackGeneration += 1L
    val gen = playbackGeneration
    stopPositionPolling()
    preparePlaybackJob?.cancel()
    upgradeQueueJob?.cancel()
    ttsInitTimeoutJob?.cancel()
    pendingTtsSpeechAction = null
    stopTtsOnly()
    elevenLabsSynthesisJob?.cancel()
    mediaController?.let { activePlayer ->
      if (activePlayer.isConnected) {
        runCatching {
          activePlayer.pause()
        }
      }
    }
    isPlayingElevenLabsMp3 = false
    hasAttemptedCodecRecovery = false
    consecutiveTtsFailures = 0
    wasPausedByMute = false
    retriedSourceKeys.clear()
    consecutiveSourceErrors = 0
    if (isMutedState) {
      isMutedState = false
      quranRepository.setAudioMuted(false)
      mediaController?.volume = 1f
      _state.update { it.copy(isMuted = false) }
    }
    val resolvedSegments =
      if (arabicAyahSegments.isNotEmpty()) arabicAyahSegments
      else arabicAyahAudioMap.mapValues { (_, u) -> ReciterAudioSegment(url = u) }

    activeReciter = reciter
    activeSurah = surah
    activeAudioMode = audioMode
    activeAyahs = ayahs
    activeArabicSegments = resolvedSegments
    activeOfflineSurahAyahCount = surah.ayahCount
    rebuildFullSurahWeights(surah, ayahs)
    activeUseElevenLabs = useElevenLabsForSindhi && elevenLabsVoiceId.isNotBlank()
    activeElevenLabsVoiceId = elevenLabsVoiceId.trim()
    activeElevenLabsVoiceName = elevenLabsVoiceName
    activeElevenLabsModelId = elevenLabsModelId
    activeLoopEnabled = loopEnabled

    val speed = _state.value.playbackSpeed
    val hasLocalFile = localAudioPath != null && File(localAudioPath).exists()
    val isArabicOnlyMode = audioMode == AudioTranslationMode.ARABIC_ONLY
    val isTranslationOnlyMode =
      audioMode == AudioTranslationMode.SINDHI_ONLY ||
        audioMode == AudioTranslationMode.URDU_ONLY ||
        audioMode == AudioTranslationMode.ENGLISH_ONLY
    val hasUnclippedPerAyahSegments =
      resolvedSegments.isNotEmpty() && resolvedSegments.values.any { !it.isClipped }
    val hasAnyPlayableArabicSegments = resolvedSegments.isNotEmpty()
    val useFullSurahReciterStream =
      isArabicOnlyMode && !hasUnclippedPerAyahSegments && (hasLocalFile || reciter.serverUrl.isNotBlank())
    val useSyncedAyahs =
      ayahs.isNotEmpty() && !useFullSurahReciterStream

    val shouldUseTranslationQueue =
      useSyncedAyahs &&
        when (audioMode) {
          AudioTranslationMode.ARABIC_THEN_SINDHI,
          AudioTranslationMode.SINDHI_ONLY -> true
          AudioTranslationMode.ARABIC_THEN_ENGLISH,
          AudioTranslationMode.ENGLISH_ONLY -> activeUseElevenLabs && preferCustomClonedVoice
          AudioTranslationMode.ARABIC_THEN_URDU,
          AudioTranslationMode.URDU_ONLY -> activeUseElevenLabs && preferCustomClonedVoice
          AudioTranslationMode.ARABIC_ONLY -> false
        }

    isSindhiOnlyActive = useSyncedAyahs && isTranslationOnlyMode
    isSindhiInterleavedActive = shouldUseTranslationQueue
    val isOffline = hasLocalFile && !useSyncedAyahs
    val clampedStartAyah = startAyahNumber.coerceIn(1, surah.ayahCount)

    if ((reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) &&
      !isTranslationOnlyMode &&
      !hasLocalFile &&
      !hasAnyPlayableArabicSegments
    ) {
      isSindhiOnlyActive = false
      isSindhiInterleavedActive = false
      _state.update {
        it.copy(
          isVisible = true,
          isExpanded = false,
          isPlaying = false,
          isStopped = true,
          isBuffering = false,
          reciter = reciter,
          surah = surah,
          errorMessage = "هن مقامي قاريءَ وٽ ${surah.nameArabic} جي رڪارڊنگ ناهي — '+' بٽن سان رڪارڊ ڪريو",
        )
      }
      return
    }

    pendingInitialSeekAyah =
      if (!useSyncedAyahs && clampedStartAyah > 1) clampedStartAyah else 0
    pendingInitialSeekTotalAyahs = surah.ayahCount

    _state.update {
      it.copy(
        isVisible = true,
        isExpanded = true,
        isStopped = false,
        isBuffering = true,
        reciter = reciter,
        surah = surah,
        translationLanguage = translationLanguage,
        audioMode = audioMode,
        useUrduAudioTrack =
          audioMode == AudioTranslationMode.ARABIC_THEN_URDU ||
            audioMode == AudioTranslationMode.URDU_ONLY,
        useElevenLabsForSindhi = activeUseElevenLabs && isSindhiInterleavedActive,
        activeVoiceName =
          if (activeUseElevenLabs && isSindhiInterleavedActive) elevenLabsVoiceName else null,
        currentAyahNumber = clampedStartAyah,
        currentPhase =
          if (isTranslationOnlyMode) {
            PlaybackPhase.TRANSLATION
          } else {
            PlaybackPhase.ARABIC
          },
        isOfflineSource = isOffline,
        isLooping = loopEnabled,
        errorMessage = null,
        positionMs = 0L,
        durationMs = 0L,
      )
    }

    if (isSindhiInterleavedActive) {
      startServiceKeepAlive(
        title = surah.nameArabic,
        subtitle = reciter.name,
      )
      ensureTtsInitialized()
      sindhiQueue = ayahs
      sindhiArabicSegments = resolvedSegments
      val startIdx =
        ayahs.indexOfFirst { it.numberInSurah >= clampedStartAyah }.let { if (it < 0) 0 else it }
      sindhiQueueIndex = startIdx
      playSindhiQueueIndex(startIdx)
      return
    } else {
      stopServiceKeepAlive()
    }

    if (useSyncedAyahs) {
      preparePlaybackJob =
        scope.launch {
          val items =
            withContext(Dispatchers.IO) {
              buildSyncedPlaylist(reciter, surah, audioMode, ayahs, resolvedSegments)
            }
          if (!isActive || gen != playbackGeneration) return@launch
          val targetPrefix = ayahMediaPrefix(surah.number, clampedStartAyah)
          val startIndex =
            items.indexOfFirst { it.mediaId.startsWith(targetPrefix) }.let { if (it < 0) 0 else it }
          withController { player ->
            if (gen != playbackGeneration) return@withController
            setPlaylistSafe(player, items, startIndex, gen, speed)
          }
        }
    } else {
      withController { player ->
        if (gen != playbackGeneration) return@withController
        val metadata =
          MediaMetadata.Builder()
            .setTitle(surah.nameArabic)
            .setArtist(reciter.name)
            .build()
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
        player.repeatMode = if (activeLoopEnabled) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        player.volume = if (isMutedState) 0f else 1f
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.play()
      }
    }
  }

  private fun setPlaylistSafe(
    player: MediaController,
    items: List<MediaItem>,
    startIndex: Int,
    gen: Long,
    speed: Float,
  ) {
    if (gen != playbackGeneration) return
    if (items.isEmpty()) {
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          isStopped = true,
          errorMessage = "هن قاريءَ لاءِ هن سورة جو آڊيو لنڪ موجود ناهي",
        )
      }
      return
    }
    val clampedStart = startIndex.coerceIn(0, items.lastIndex)
    if (items.size <= 60) {
      player.setMediaItems(items, clampedStart, 0L)
      syncAyahFromMediaItem(items.getOrNull(clampedStart), player = null)
      player.repeatMode = if (activeLoopEnabled) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
      player.volume = if (isMutedState) 0f else 1f
      player.setPlaybackSpeed(speed)
      player.prepare()
      player.play()
      return
    }

    // Play the target ayah immediately and chunk remaining MediaItems to avoid Binder TransactionTooLargeException
    val anchorItem = items[clampedStart]
    player.setMediaItems(listOf(anchorItem), 0, 0L)
    syncAyahFromMediaItem(anchorItem, player = null)
    player.repeatMode = if (activeLoopEnabled) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    player.volume = if (isMutedState) 0f else 1f
    player.setPlaybackSpeed(speed)
    player.prepare()
    player.play()

    val beforeItems = items.subList(0, clampedStart)
    val afterItems = items.subList(clampedStart + 1, items.size)
    upgradeQueueJob?.cancel()
    upgradeQueueJob =
      scope.launch {
        var insertOffset = 0
        for (chunk in beforeItems.chunked(60)) {
          if (!isActive || gen != playbackGeneration || mediaController !== player) return@launch
          runCatching {
            player.addMediaItems(insertOffset, chunk)
            insertOffset += chunk.size
          }.onFailure { return@launch }
          delay(12L)
        }
        for (chunk in afterItems.chunked(60)) {
          if (!isActive || gen != playbackGeneration || mediaController !== player) return@launch
          runCatching {
            player.addMediaItems(chunk)
          }.onFailure { return@launch }
          delay(12L)
        }
      }
  }

  fun upgradeSingleAyahQueueToFullSurah(
    reciter: Reciter,
    surah: SurahInfo,
    audioMode: AudioTranslationMode,
    fullAyahs: List<AyahItem>,
    arabicAyahSegments: Map<Int, ReciterAudioSegment>,
  ) {
    if (fullAyahs.size <= 1) return
    val currentState = _state.value
    if (!currentState.isVisible ||
      currentState.isStopped ||
      currentState.surah?.number != surah.number ||
      currentState.reciter?.id != reciter.id ||
      currentState.audioMode != audioMode
    ) {
      return
    }
    activeAyahs = fullAyahs
    activeArabicSegments = arabicAyahSegments
    rebuildFullSurahWeights(surah, fullAyahs)

    if (isSindhiInterleavedActive) {
      val currentAyahNum = sindhiQueue.getOrNull(sindhiQueueIndex)?.numberInSurah
        ?: currentState.currentAyahNumber
        ?: 1
      sindhiQueue = fullAyahs
      sindhiArabicSegments = arabicAyahSegments
      val newIdx = fullAyahs.indexOfFirst { it.numberInSurah == currentAyahNum }
      if (newIdx >= 0) {
        sindhiQueueIndex = newIdx
        if (!currentState.isPlaying && !isInTtsPhase && !isPausedDuringTts && newIdx + 1 < fullAyahs.size) {
          playSindhiQueueIndex(newIdx + 1)
        }
      }
      return
    }

    val player = mediaController ?: return
    val currentMediaId = player.currentMediaItem?.mediaId.orEmpty()
    val parsedCurrent = parseAyahMediaId(currentMediaId) ?: return
    val currentAyahNum = parsedCurrent.ayahNumber

    val gen = playbackGeneration
    upgradeQueueJob?.cancel()
    upgradeQueueJob =
      scope.launch {
        val fullItems =
          withContext(Dispatchers.IO) {
            buildSyncedPlaylist(reciter, surah, audioMode, fullAyahs, arabicAyahSegments)
          }
        if (!isActive || gen != playbackGeneration || mediaController !== player) return@launch
        val anchorPrefix = ayahMediaPrefix(surah.number, currentAyahNum)
        val anchorStart = fullItems.indexOfFirst { it.mediaId.startsWith(anchorPrefix) }
        if (anchorStart < 0) return@launch

        var anchorEnd = anchorStart
        while (anchorEnd < fullItems.size && fullItems[anchorEnd].mediaId.startsWith(anchorPrefix)) {
          anchorEnd++
        }
        val beforeItems = fullItems.subList(0, anchorStart)
        val afterItems = fullItems.subList(anchorEnd, fullItems.size)
        if (beforeItems.isNotEmpty() && player.currentMediaItemIndex == 0) {
          var insertOffset = 0
          for (chunk in beforeItems.chunked(60)) {
            if (!isActive || gen != playbackGeneration || mediaController !== player) return@launch
            runCatching {
              player.addMediaItems(insertOffset, chunk)
              insertOffset += chunk.size
            }.onFailure { break }
            delay(12L)
          }
        }
        if (afterItems.isNotEmpty()) {
          val wasEndedAtAnchor = player.playbackState == Player.STATE_ENDED
          val nextIndexAfterAnchor = player.currentMediaItemIndex + 1
          for (chunk in afterItems.chunked(60)) {
            if (!isActive || gen != playbackGeneration || mediaController !== player) return@launch
            runCatching {
              player.addMediaItems(chunk)
            }.onFailure { break }
            delay(12L)
          }
          if (wasEndedAtAnchor &&
            isActive &&
            gen == playbackGeneration &&
            mediaController === player &&
            nextIndexAfterAnchor < player.mediaItemCount
          ) {
            runCatching {
              player.seekTo(nextIndexAfterAnchor, 0L)
              syncAyahFromMediaItem(player.getMediaItemAt(nextIndexAfterAnchor), player, allowPhaseSwitch = true)
              player.prepare()
              player.play()
            }
          }
        }
      }
  }

  fun playSampleAudioFile(file: File, title: String, subtitle: String) {
    stopPlayback()
    playbackGeneration += 1L
    val gen = playbackGeneration
    hasAttemptedCodecRecovery = false
    _state.update { it.copy(errorMessage = null, isBuffering = true) }
    withController { player ->
      val meta =
        MediaMetadata.Builder()
          .setTitle(title)
          .setArtist(subtitle)
          .build()
      val item =
        MediaItem.Builder()
          .setUri(Uri.fromFile(file))
          .setMediaId("voice_preview_${file.name}")
          .setMediaMetadata(meta)
          .build()
      player.setMediaItem(item)
      player.setPlaybackSpeed(_state.value.playbackSpeed)
      player.prepare()
      player.play()
    }
  }

  private fun buildMediaItemForSegment(
    segment: ReciterAudioSegment,
    mediaId: String,
    metadata: MediaMetadata,
  ): MediaItem {
    val builder =
      MediaItem.Builder()
        .setUri(segment.url)
        .setMediaId(mediaId)
        .setMediaMetadata(metadata)
    if (segment.isClipped) {
      val startMs = (segment.clipStartMs ?: 0L).coerceAtLeast(0L)
      val endMs = segment.clipEndMs ?: C.TIME_END_OF_SOURCE
      builder.setClippingConfiguration(
        MediaItem.ClippingConfiguration.Builder()
          .setStartPositionMs(startMs)
          .setEndPositionMs(endMs)
          .build()
      )
    }
    return builder.build()
  }

  private fun resolveArabicSegmentForAyah(
    reciter: Reciter,
    surah: SurahInfo,
    ayah: AyahItem,
    segmentMap: Map<Int, ReciterAudioSegment>,
  ): ReciterAudioSegment? {
    val gNum =
      if (ayah.globalNumber > 0) ayah.globalNumber
      else SurahCatalog.globalAyahNumber(surah.number, ayah.numberInSurah)
    val base = segmentMap[ayah.numberInSurah]
    if (base != null && base.isClipped) {
      val localSurahFile =
        if (!base.url.startsWith("file://")) {
          quranRepository.getAutoCachedSurahFileIfExists(reciter.id, surah.number)
        } else null
      return if (localSurahFile != null) {
        base.copy(url = Uri.fromFile(localSurahFile).toString())
      } else {
        base
      }
    }
    val cachedAyahUri =
      quranRepository.getAutoCachedAyahFileIfExists(reciter.id, surah.number, ayah.numberInSurah)
        ?.let { Uri.fromFile(it).toString() }
    if (cachedAyahUri != null) {
      return ReciterAudioSegment(url = cachedAyahUri)
    }
    if (base != null && base.url.isNotBlank()) {
      return base
    }
    return SurahCatalog.directAyahAudioUrl(reciter, surah.number, ayah.numberInSurah, gNum)
      ?.let { ReciterAudioSegment(url = it) }
  }

  private suspend fun buildSyncedPlaylist(
    reciter: Reciter,
    surah: SurahInfo,
    audioMode: AudioTranslationMode,
    ayahs: List<AyahItem>,
    arabicAyahSegments: Map<Int, ReciterAudioSegment>,
  ): List<MediaItem> =
    withContext(Dispatchers.IO) {
      val items = mutableListOf<MediaItem>()
      val includeArabic =
        audioMode != AudioTranslationMode.URDU_ONLY &&
          audioMode != AudioTranslationMode.ENGLISH_ONLY &&
          audioMode != AudioTranslationMode.SINDHI_ONLY
      ayahs.forEach { ayah ->
        val gNum =
          if (ayah.globalNumber > 0) ayah.globalNumber
          else SurahCatalog.globalAyahNumber(surah.number, ayah.numberInSurah)
        val urduUrl =
          quranRepository.resolveUrduAudioSource(
            ayah.urduAudioUrl ?: "https://cdn.islamic.network/quran/audio/64/ur.khan/$gNum.mp3",
            gNum,
          )
        val englishUrl =
          "https://cdn.islamic.network/quran/audio/192/en.walk/$gNum.mp3"

        if (includeArabic) {
          val arabicSegment = resolveArabicSegmentForAyah(reciter, surah, ayah, arabicAyahSegments)
          if (arabicSegment != null) {
            val arMeta =
              MediaMetadata.Builder()
                .setTitle("${surah.nameArabic} — آيت ${ayah.numberInSurah}")
                .setArtist(reciter.name)
                .build()
            items +=
              buildMediaItemForSegment(
                segment = arabicSegment,
                mediaId = ayahMediaId(surah.number, ayah.numberInSurah, PlaybackPhase.ARABIC),
                metadata = arMeta,
              )
          }
        }

        if (audioMode == AudioTranslationMode.ARABIC_THEN_URDU ||
          audioMode == AudioTranslationMode.URDU_ONLY
        ) {
          val urMeta =
            MediaMetadata.Builder()
              .setTitle("${surah.nameArabic} — آيت ${ayah.numberInSurah} (اردو ترجمو)")
              .setArtist("اردو آڊيو — شمشاد علي خان")
              .build()
          items +=
            MediaItem.Builder()
              .setUri(urduUrl)
              .setMediaId(ayahMediaId(surah.number, ayah.numberInSurah, PlaybackPhase.TRANSLATION))
              .setMediaMetadata(urMeta)
              .build()
        } else if (audioMode == AudioTranslationMode.ARABIC_THEN_ENGLISH ||
          audioMode == AudioTranslationMode.ENGLISH_ONLY
        ) {
          val enMeta =
            MediaMetadata.Builder()
              .setTitle("${surah.nameArabic} — آيت ${ayah.numberInSurah} (English Audio)")
              .setArtist("English Audio — Ibrahim Walk")
              .build()
          items +=
            MediaItem.Builder()
              .setUri(englishUrl)
              .setMediaId(ayahMediaId(surah.number, ayah.numberInSurah, PlaybackPhase.TRANSLATION))
              .setMediaMetadata(enMeta)
              .build()
        }
      }
      items
    }

  private fun playSindhiQueueIndex(index: Int) {
    val ayah = sindhiQueue.getOrNull(index)
    val surah = activeSurah
    val reciter = activeReciter
    if (ayah == null || surah == null || reciter == null) {
      isSindhiInterleavedActive = false
      isInTtsPhase = false
      isPlayingElevenLabsMp3 = false
      isPausedDuringTts = false
      releaseTranslationWakeLock()
      _state.update { it.copy(isPlaying = false, isBuffering = false) }
      return
    }

    stopPositionPolling()
    stopTtsOnly()
    elevenLabsSynthesisJob?.cancel()
    preparePlaybackJob?.cancel()
    mediaController?.let { activePlayer ->
      if (activePlayer.isConnected) {
        runCatching {
          activePlayer.pause()
        }
      }
    }
    releaseTranslationWakeLock()
    hasAttemptedCodecRecovery = false
    sindhiQueueIndex = index
    isInTtsPhase = false
    isPlayingElevenLabsMp3 = false
    isPausedDuringTts = false

    if (isSindhiOnlyActive) {
      onArabicAyahFinishedInSindhiMode()
      return
    }

    val gen = playbackGeneration
    _state.update {
      it.copy(
        currentAyahNumber = ayah.numberInSurah,
        currentPhase = PlaybackPhase.ARABIC,
        isStopped = false,
        isBuffering = true,
        isPlaying = true,
        positionMs = 0L,
        durationMs = 0L,
      )
    }

    preparePlaybackJob =
      scope.launch {
        val segment =
          withContext(Dispatchers.IO) {
            resolveArabicSegmentForAyah(reciter, surah, ayah, sindhiArabicSegments)
              ?: quranRepository.resolveSingleAyahAudioSegment(
                surahNumber = surah.number,
                ayahNumber = ayah.numberInSurah,
                globalNumber =
                  if (ayah.globalNumber > 0) ayah.globalNumber
                  else SurahCatalog.globalAyahNumber(surah.number, ayah.numberInSurah),
                reciter = reciter,
              )
          }
        if (!isActive || gen != playbackGeneration || !isSindhiInterleavedActive || isPausedDuringTts) {
          return@launch
        }
        if (segment == null || segment.url.isBlank()) {
          // If this specific reciter lacks this ayah audio offline, advance cleanly to translation rather than playing a wrong Qari
          onArabicAyahFinishedInSindhiMode()
          return@launch
        }

        withController { player ->
          if (gen != playbackGeneration || !isSindhiInterleavedActive || isPausedDuringTts) {
            return@withController
          }
          val targetLang = resolveTargetTranslationLanguage()
          val voiceSuffix =
            when {
              activeUseElevenLabs -> "ElevenLabs"
              targetLang == TranslationLanguage.URDU -> "اردو آڊيو"
              targetLang == TranslationLanguage.ENGLISH -> "English Audio"
              else -> "سنڌي آڊيو"
            }
          val meta =
            MediaMetadata.Builder()
              .setTitle("${surah.nameArabic} — آيت ${ayah.numberInSurah}")
              .setArtist("${reciter.name} + $voiceSuffix")
              .build()
          val item =
            buildMediaItemForSegment(
              segment = segment,
              mediaId = ayahMediaId(surah.number, ayah.numberInSurah, PlaybackPhase.ARABIC),
              metadata = meta,
            )
          player.volume = if (isMutedState) 0f else 1f
          player.setMediaItem(item)
          player.setPlaybackSpeed(_state.value.playbackSpeed)
          player.prepare()
          player.play()
        }
      }
  }

  private fun resolveTargetTranslationLanguage(): TranslationLanguage =
    when (activeAudioMode) {
      AudioTranslationMode.ARABIC_THEN_URDU,
      AudioTranslationMode.URDU_ONLY -> TranslationLanguage.URDU
      AudioTranslationMode.ARABIC_THEN_ENGLISH,
      AudioTranslationMode.ENGLISH_ONLY -> TranslationLanguage.ENGLISH
      else -> TranslationLanguage.SINDHI
    }

  private fun playTranslationCdnFallback(
    ayah: AyahItem,
    surah: SurahInfo,
    targetLang: TranslationLanguage,
  ) {
    val gen = playbackGeneration
    val gNum =
      if (ayah.globalNumber > 0) ayah.globalNumber
      else SurahCatalog.globalAyahNumber(surah.number, ayah.numberInSurah)
    val cdnUrl =
      if (targetLang == TranslationLanguage.URDU) {
        quranRepository.resolveUrduAudioSource(
          ayah.urduAudioUrl ?: "https://cdn.islamic.network/quran/audio/64/ur.khan/$gNum.mp3",
          gNum,
        )
      } else {
        "https://cdn.islamic.network/quran/audio/192/en.walk/$gNum.mp3"
      }
    val artist =
      if (targetLang == TranslationLanguage.URDU) "اردو آڊيو — شمشاد علي خان"
      else "English Audio — Ibrahim Walk"

    isInTtsPhase = false
    isPlayingElevenLabsMp3 = true
    isPausedDuringTts = false
    releaseTranslationWakeLock()
    _state.update {
      it.copy(
        currentAyahNumber = ayah.numberInSurah,
        currentPhase = PlaybackPhase.TRANSLATION,
        isBuffering = true,
        isPlaying = true,
        positionMs = 0L,
        durationMs = 0L,
        errorMessage = null,
      )
    }
    withController { player ->
      if (gen != playbackGeneration || !isSindhiInterleavedActive || isPausedDuringTts) {
        return@withController
      }
      val meta =
        MediaMetadata.Builder()
          .setTitle("${surah.nameArabic} — آيت ${ayah.numberInSurah}")
          .setArtist(artist)
          .build()
      val item =
        MediaItem.Builder()
          .setUri(cdnUrl)
          .setMediaId(ayahMediaId(surah.number, ayah.numberInSurah, PlaybackPhase.TRANSLATION))
          .setMediaMetadata(meta)
          .build()
      player.volume = if (isMutedState) 0f else 1f
      player.setMediaItem(item)
      player.setPlaybackSpeed(_state.value.playbackSpeed)
      player.prepare()
      player.play()
    }
  }

  private fun onArabicAyahFinishedInSindhiMode() {
    val ayah = sindhiQueue.getOrNull(sindhiQueueIndex)
    val surah = activeSurah
    if (ayah == null || surah == null) {
      advanceAfterSindhiTts()
      return
    }
    val targetLang = resolveTargetTranslationLanguage()
    val rawTranslationText =
      when (targetLang) {
        TranslationLanguage.URDU -> ayah.urduText?.trim().orEmpty()
        TranslationLanguage.ENGLISH -> ayah.englishText?.trim().orEmpty()
        TranslationLanguage.SINDHI,
        TranslationLanguage.NONE -> ayah.sindhiText?.trim().orEmpty()
      }
    val translationText =
      if (targetLang == TranslationLanguage.SINDHI || targetLang == TranslationLanguage.NONE) {
        // A hand-corrected spoken text for this ayah (saved from the in-player "fix pronunciation"
        // dialog) always wins over the automatic text.
        quranRepository.getSindhiAyahSpeechOverride(surah.number, ayah.numberInSurah)
          ?: SindhiDiacriticHelper.enrichSindhiWithDiacritics(
              SindhiDiacriticHelper.enrichSindhiWithDiacritics(rawTranslationText),
              forSpeech = true,
            )
      } else {
        rawTranslationText
      }
    if (translationText.isBlank()) {
      if (targetLang == TranslationLanguage.URDU || targetLang == TranslationLanguage.ENGLISH) {
        playTranslationCdnFallback(ayah, surah, targetLang)
      } else {
        advanceAfterSindhiTts()
      }
      return
    }

    val langBadge =
      when (targetLang) {
        TranslationLanguage.URDU -> "اردو ترجمو"
        TranslationLanguage.ENGLISH -> "English Translation"
        TranslationLanguage.SINDHI,
        TranslationLanguage.NONE -> "سنڌي ترجمو"
      }

    if (activeUseElevenLabs && activeElevenLabsVoiceId.isNotBlank()) {
      releaseIdleExoPlayerCodec()
      acquireTranslationWakeLock()
      isInTtsPhase = true
      isPausedDuringTts = false
      stopPositionPolling()
      _state.update {
        it.copy(
          currentAyahNumber = ayah.numberInSurah,
          currentPhase = PlaybackPhase.TRANSLATION,
          isBuffering = true,
          isPlaying = true,
          positionMs = 0L,
          durationMs = 0L,
        )
      }

      val gen = playbackGeneration
      elevenLabsSynthesisJob?.cancel()
      elevenLabsSynthesisJob =
        scope.launch {
          val cacheKey = "${surah.number}_${ayah.numberInSurah}_${targetLang.code}"
          var result =
            quranRepository.synthesizeSindhiElevenLabsAudio(
              cacheKey = cacheKey,
              text = translationText,
              voiceId = activeElevenLabsVoiceId,
              modelId = activeElevenLabsModelId,
            )
          val firstErr = result.exceptionOrNull()
          val canRetryTransient =
            firstErr != null &&
              firstErr !is CancellationException &&
              firstErr !is MissingElevenLabsKeyException &&
              !firstErr.message.orEmpty().let { msg ->
                "401" in msg || "403" in msg || "402" in msg || "quota" in msg.lowercase() || "invalid_api_key" in msg.lowercase()
              }
          if (canRetryTransient && isActive && gen == playbackGeneration && isSindhiInterleavedActive && !isPausedDuringTts) {
            delay(1200L)
            if (isActive && gen == playbackGeneration && isSindhiInterleavedActive && !isPausedDuringTts) {
              result =
                quranRepository.synthesizeSindhiElevenLabsAudio(
                  cacheKey = cacheKey,
                  text = translationText,
                  voiceId = activeElevenLabsVoiceId,
                  modelId = activeElevenLabsModelId,
                )
            }
          }
          if (!isActive || gen != playbackGeneration || !isSindhiInterleavedActive || isPausedDuringTts) {
            return@launch
          }

          result
            .onSuccess { audioFile ->
              isInTtsPhase = false
              isPlayingElevenLabsMp3 = true
              releaseTranslationWakeLock()
              _state.update {
                it.copy(
                  currentAyahNumber = ayah.numberInSurah,
                  isBuffering = true,
                  isPlaying = true,
                  positionMs = 0L,
                  durationMs = 0L,
                  errorMessage = null,
                )
              }
              withController { player ->
                if (gen != playbackGeneration || !isSindhiInterleavedActive || isPausedDuringTts) {
                  return@withController
                }
                val meta =
                  MediaMetadata.Builder()
                    .setTitle("${surah.nameArabic} — آيت ${ayah.numberInSurah} ($langBadge)")
                    .setArtist("ElevenLabs: ${activeElevenLabsVoiceName.ifBlank { activeElevenLabsVoiceId }}")
                    .build()
                val item =
                  MediaItem.Builder()
                    .setUri(Uri.fromFile(audioFile))
                    .setMediaId(ayahMediaId(surah.number, ayah.numberInSurah, PlaybackPhase.TRANSLATION))
                    .setMediaMetadata(meta)
                    .build()
                player.volume = if (isMutedState) 0f else 1f
                player.setMediaItem(item)
                player.setPlaybackSpeed(_state.value.playbackSpeed)
                player.prepare()
                player.play()
              }
            }
            .onFailure { err ->
              if (err is CancellationException) throw err
              isInTtsPhase = false
              isPlayingElevenLabsMp3 = false
              isPausedDuringTts = false
              releaseTranslationWakeLock()
              val rawMsg = err.localizedMessage.orEmpty()
              val isPermanentFailure =
                err is MissingElevenLabsKeyException ||
                  "401" in rawMsg ||
                  "403" in rawMsg ||
                  "402" in rawMsg ||
                  "429" in rawMsg ||
                  "invalid_api_key" in rawMsg.lowercase() ||
                  "quota" in rawMsg.lowercase() ||
                  "voice_not_found" in rawMsg.lowercase()
              if (isPermanentFailure) {
                activeUseElevenLabs = false
                _state.update {
                  it.copy(
                    useElevenLabsForSindhi = false,
                    activeVoiceName = null,
                    errorMessage = null,
                  )
                }
              }
              // Seamlessly continue translation audio via CDN track (Urdu/English) or Device TTS (Sindhi)
              if (targetLang == TranslationLanguage.URDU || targetLang == TranslationLanguage.ENGLISH) {
                playTranslationCdnFallback(ayah, surah, targetLang)
              } else {
                speakWithDeviceTts(ayah, translationText, targetLang)
              }
            }
        }
      return
    }

    speakWithDeviceTts(ayah, translationText, targetLang)
  }

  private fun speakWithDeviceTts(
    ayah: AyahItem,
    translationText: String,
    targetLang: TranslationLanguage = TranslationLanguage.SINDHI,
  ) {
    releaseIdleExoPlayerCodec()
    if (textToSpeech == null) {
      ensureTtsInitialized()
    }
    val tts = textToSpeech
    if (tts == null || !isTtsReady) {
      isInTtsPhase = true
      isPlayingElevenLabsMp3 = false
      isPausedDuringTts = false
      _state.update {
        it.copy(
          currentAyahNumber = ayah.numberInSurah,
          currentPhase = PlaybackPhase.TRANSLATION,
          isBuffering = true,
          isPlaying = true,
          positionMs = 0L,
          durationMs = 0L,
          errorMessage = null,
        )
      }
      val gen = playbackGeneration
      pendingTtsSpeechAction = {
        if (gen == playbackGeneration && isSindhiInterleavedActive && !isPausedDuringTts) {
          speakWithDeviceTts(ayah, translationText, targetLang)
        }
      }
      ttsInitTimeoutJob?.cancel()
      ttsInitTimeoutJob =
        scope.launch {
          delay(5000L)
          if (gen == playbackGeneration && !isTtsReady && pendingTtsSpeechAction != null) {
            handleTtsUnavailableOrFailed("فون TTS تيار نه ٿي سگهيو — ElevenLabs چونڊيو يا فون TTS چيڪ ڪريو")
          }
        }
      return
    }

    val preferredLocales =
      when (targetLang) {
        TranslationLanguage.ENGLISH -> listOf(Locale.US, Locale.ENGLISH, Locale.UK)
        TranslationLanguage.URDU ->
          listOf(Locale("ur", "PK"), Locale("ur"), Locale("hi", "IN"), Locale("ar"))
        TranslationLanguage.SINDHI,
        TranslationLanguage.NONE ->
          listOf(
            Locale("sd", "PK"),
            Locale("sd"),
            Locale("ur", "PK"),
            Locale("ur"),
            Locale("ar"),
            Locale("hi", "IN"),
          )
      }
    runCatching {
      for (loc in preferredLocales) {
        if (tts.isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE) {
          tts.language = loc
          break
        }
      }
    }

    acquireTranslationWakeLock()
    isInTtsPhase = true
    isPlayingElevenLabsMp3 = false
    isPausedDuringTts = false
    hasReceivedTtsRange = false
    ttsProgressJob?.cancel()
    stopPositionPolling()

    val wordCount = translationText.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
    val speed = _state.value.playbackSpeed.coerceAtLeast(0.5f)
    activeTtsTextLength = translationText.length.coerceAtLeast(1)
    ttsSpeechStartMs = 0L
    activeTtsEstimatedDurationMs =
      (((wordCount * 420L) + (translationText.length * 16L)) / speed)
        .toLong()
        .coerceIn(1200L, 45_000L)

    _state.update {
      it.copy(
        currentAyahNumber = ayah.numberInSurah,
        currentPhase = PlaybackPhase.TRANSLATION,
        isBuffering = true,
        isPlaying = true,
        positionMs = 0L,
        durationMs = 0L,
        errorMessage = null,
      )
    }

    utteranceCounter += 1L
    val uttId = "${targetLang.code}_utt_${ayah.numberInSurah}_$utteranceCounter"
    activeUtteranceId = uttId
    val speakOutcome =
      runCatching {
        tts.setAudioAttributes(ttsMediaAudioAttributes)
        tts.setSpeechRate(_state.value.playbackSpeed)
        tts.speak(translationText, TextToSpeech.QUEUE_FLUSH, null, uttId)
      }
    val result = speakOutcome.getOrNull() ?: TextToSpeech.ERROR
    if (speakOutcome.isFailure) {
      Log.w("QuranPlayback", "Device TTS speak failed, resetting engine", speakOutcome.exceptionOrNull())
      runCatching { tts.shutdown() }
      textToSpeech = null
      isTtsReady = false
    }
    if (result != TextToSpeech.SUCCESS) {
      releaseTranslationWakeLock()
      consecutiveTtsFailures += 1
      if (consecutiveTtsFailures >= 2) {
        handleTtsUnavailableOrFailed("فون TTS هلائڻ ۾ ناڪام — ElevenLabs چونڊيو يا فون TTS سيٽنگز چيڪ ڪريو")
      } else {
        advanceAfterSindhiTts()
      }
    }
  }

  private fun startTtsFallbackProgress(estimatedDurationMs: Long) {
    ttsProgressJob?.cancel()
    ttsProgressJob =
      scope.launch {
        val startMs = System.currentTimeMillis()
        while (isActive && isInTtsPhase && !isPausedDuringTts && !hasReceivedTtsRange) {
          val elapsed = (System.currentTimeMillis() - startMs).coerceIn(0L, estimatedDurationMs - 50L)
          _state.update {
            it.copy(positionMs = elapsed, durationMs = estimatedDurationMs)
          }
          delay(160L)
        }
      }
  }

  private fun advanceAfterSindhiTts() {
    releaseTranslationWakeLock()
    if (!isSindhiInterleavedActive || isPausedDuringTts) return
    val nextIdx = sindhiQueueIndex + 1
    if (nextIdx < sindhiQueue.size) {
      val gen = playbackGeneration
      scope.launch {
        delay(24L)
        if (isActive && gen == playbackGeneration && isSindhiInterleavedActive && !isPausedDuringTts) {
          playSindhiQueueIndex(nextIdx)
        }
      }
    } else if (activeLoopEnabled && sindhiQueue.isNotEmpty()) {
      val gen = playbackGeneration
      scope.launch {
        delay(24L)
        if (isActive && gen == playbackGeneration && isSindhiInterleavedActive && !isPausedDuringTts) {
          playSindhiQueueIndex(0)
        }
      }
    } else {
      isInTtsPhase = false
      isPlayingElevenLabsMp3 = false
      isPausedDuringTts = false
      activeLoopEnabled = false
      stopServiceKeepAlive()
      _state.update { it.copy(isPlaying = false, isBuffering = false, isLooping = false) }
    }
  }

  fun setLoopEnabled(enabled: Boolean) {
    activeLoopEnabled = enabled
    mediaController?.let { player ->
      if (player.isConnected) {
        player.repeatMode = if (enabled) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
      }
    }
    _state.update { it.copy(isLooping = enabled) }
  }

  fun jumpToAyah(ayahNumber: Int) {
    wasPausedByMute = false
    if (isMutedState) {
      isMutedState = false
      quranRepository.setAudioMuted(false)
      _state.update { it.copy(isMuted = false) }
    }
    _state.update { it.copy(isStopped = false) }
    if (isSindhiInterleavedActive && sindhiQueue.isNotEmpty()) {
      val idx =
        sindhiQueue.indexOfFirst { it.numberInSurah >= ayahNumber }.let { if (it < 0) 0 else it }
      playSindhiQueueIndex(idx)
      return
    }

    withController { player ->
      player.volume = 1f
      val count = player.mediaItemCount
      if (count > 0) {
        val surahNum = activeSurah?.number
        val targetPrefix =
          if (surahNum != null) ayahMediaPrefix(surahNum, ayahNumber)
          else "ayah:$ayahNumber:"
        var matchIdx = -1
        val liveCount = player.mediaItemCount.coerceAtMost(count)
        for (i in 0 until liveCount) {
          val id = runCatching { player.getMediaItemAt(i).mediaId }.getOrNull().orEmpty()
          if (id.startsWith(targetPrefix) || id.startsWith("ayah:$ayahNumber:")) {
            matchIdx = i
            break
          }
        }
        if (matchIdx in 0 until player.mediaItemCount) {
          player.seekTo(matchIdx, 0L)
          runCatching {
            syncAyahFromMediaItem(player.getMediaItemAt(matchIdx), player, allowPhaseSwitch = true)
          }
          player.play()
        } else {
          val dur = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
          if (activeOfflineSurahAyahCount > 1 && dur > 0L) {
            val targetMs = estimatePositionMsForAyah(ayahNumber, activeOfflineSurahAyahCount, dur)
            player.seekTo(targetMs)
            val jumpProg = computeFullStreamProgress(targetMs, dur, activeOfflineSurahAyahCount.coerceAtLeast(1))
            _state.update {
              it.copy(
                currentAyahNumber = ayahNumber,
                positionMs = jumpProg.posMs,
                durationMs = jumpProg.durMs,
              )
            }
            player.play()
          }
        }
      }
    }
  }

  fun forwardOrNext() {
    _state.update { it.copy(isStopped = false) }
    if (isSindhiInterleavedActive && sindhiQueue.isNotEmpty()) {
      val nextIdx = (sindhiQueueIndex + 1).coerceAtMost(sindhiQueue.lastIndex)
      playSindhiQueueIndex(nextIdx)
      return
    }
    val hasAyahPlaylist =
      parseAyahMediaId(mediaController?.currentMediaItem?.mediaId) != null
    val currentAyah = _state.value.currentAyahNumber
    val totalAyahs = _state.value.surah?.ayahCount ?: Int.MAX_VALUE
    if (hasAyahPlaylist && currentAyah != null && currentAyah < totalAyahs && !_state.value.isOfflineSource) {
      jumpToAyah(currentAyah + 1)
      return
    }
    withController { player ->
      val dur = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: Long.MAX_VALUE
      val newPos = (player.currentPosition + 10_000L).coerceAtMost(dur)
      player.seekTo(newPos)
      val total = activeOfflineSurahAyahCount.coerceAtLeast(1)
      val prog =
        if (dur in 1L until Long.MAX_VALUE) computeFullStreamProgress(newPos, dur, total)
        else FullStreamProgress(null, newPos, 0L)
      _state.update {
        it.copy(
          positionMs = prog.posMs,
          durationMs = prog.durMs,
          currentAyahNumber = prog.ayah ?: it.currentAyahNumber,
        )
      }
      if (!player.isPlaying) {
        player.play()
      }
    }
  }

  fun reverseOrPrevious() {
    _state.update { it.copy(isStopped = false) }
    if (isSindhiInterleavedActive && sindhiQueue.isNotEmpty()) {
      val prevIdx = (sindhiQueueIndex - 1).coerceAtLeast(0)
      playSindhiQueueIndex(prevIdx)
      return
    }
    val hasAyahPlaylist =
      parseAyahMediaId(mediaController?.currentMediaItem?.mediaId) != null
    val currentAyah = _state.value.currentAyahNumber
    if (hasAyahPlaylist && currentAyah != null && currentAyah > 1 && !_state.value.isOfflineSource) {
      jumpToAyah(currentAyah - 1)
      return
    }
    withController { player ->
      val dur = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
      val newPos = (player.currentPosition - 10_000L).coerceAtLeast(0L)
      player.seekTo(newPos)
      val total = activeOfflineSurahAyahCount.coerceAtLeast(1)
      val prog =
        if (dur > 0L) computeFullStreamProgress(newPos, dur, total)
        else FullStreamProgress(null, newPos, 0L)
      _state.update {
        it.copy(
          positionMs = prog.posMs,
          durationMs = prog.durMs,
          currentAyahNumber = prog.ayah ?: it.currentAyahNumber,
        )
      }
      if (!player.isPlaying) {
        player.play()
      }
    }
  }

  fun pausePlayback() {
    pausePlaybackInternal(fromMute = false)
  }

  private fun pausePlaybackInternal(fromMute: Boolean) {
    if (!fromMute) {
      wasPausedByMute = false
    }
    elevenLabsSynthesisJob?.cancel()
    releaseTranslationWakeLock()
    stopServiceKeepAlive()
    if (isSindhiInterleavedActive && isInTtsPhase) {
      isPausedDuringTts = true
      stopTtsOnly()
      _state.update { it.copy(isPlaying = false, isBuffering = false) }
      return
    }
    mediaController?.pause()
    _state.update { it.copy(isPlaying = false, isBuffering = false) }
  }

  fun resumePlayback() {
    wasPausedByMute = false
    if (isMutedState) {
      isMutedState = false
      quranRepository.setAudioMuted(false)
      _state.update { it.copy(isMuted = false) }
    }
    _state.update { it.copy(isStopped = false) }
    if (isSindhiInterleavedActive) {
      startServiceKeepAlive(
        title = activeSurah?.nameArabic.orEmpty(),
        subtitle = activeReciter?.name.orEmpty(),
      )
    }
    if (isSindhiInterleavedActive && isPausedDuringTts) {
      isPausedDuringTts = false
      onArabicAyahFinishedInSindhiMode()
      return
    }
    withController { player ->
      player.volume = 1f
      if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
        if (isSindhiInterleavedActive) {
          playSindhiQueueIndex(sindhiQueueIndex)
          return@withController
        }
        player.prepare()
        val savedAyah = _state.value.currentAyahNumber
        if (savedAyah != null && !_state.value.isOfflineSource) {
          jumpToAyah(savedAyah)
          return@withController
        }
        player.seekTo(0L)
      }
      player.play()
    }
  }

  fun setMuted(muted: Boolean, resumeIfAvailable: Boolean = true): Boolean {
    isMutedState = muted
    quranRepository.setAudioMuted(muted)
    mediaController?.volume = if (muted) 0f else 1f
    if (muted) {
      val wasActive = _state.value.isPlaying || _state.value.isBuffering || isInTtsPhase
      if (wasActive) {
        wasPausedByMute = true
        pausePlaybackInternal(fromMute = true)
      }
      _state.update { it.copy(isMuted = true) }
      return false
    } else {
      _state.update { it.copy(isMuted = false) }
      val hasPlayableQueue =
        isSindhiInterleavedActive || (mediaController?.mediaItemCount ?: 0) > 0
      val shouldResume =
        resumeIfAvailable &&
          (wasPausedByMute || (_state.value.isVisible && !_state.value.isStopped)) &&
          hasPlayableQueue
      wasPausedByMute = false
      if (shouldResume) {
        resumePlayback()
        return true
      }
      return false
    }
  }

  fun togglePlayPause() {
    if (_state.value.isPlaying) {
      pausePlayback()
    } else {
      if (isMutedState) {
        val resumed = setMuted(false)
        if (!resumed) {
          resumePlayback()
        }
      } else {
        resumePlayback()
      }
    }
  }

  fun updateReciterWhenIdle(reciter: Reciter) {
    stopPlayback()
    activeReciter = reciter
    _state.update { it.copy(reciter = reciter, errorMessage = null) }
  }

  fun stopPlayback() {
    playbackGeneration += 1L
    preparePlaybackJob?.cancel()
    upgradeQueueJob?.cancel()
    ttsInitTimeoutJob?.cancel()
    pendingTtsSpeechAction = null
    wasPausedByMute = false
    isSindhiInterleavedActive = false
    isSindhiOnlyActive = false
    isInTtsPhase = false
    isPlayingElevenLabsMp3 = false
    isPausedDuringTts = false
    hasAttemptedCodecRecovery = false
    consecutiveTtsFailures = 0
    pendingInitialSeekAyah = 0
    activeLoopEnabled = false
    elevenLabsSynthesisJob?.cancel()
    releaseTranslationWakeLock()
    stopServiceKeepAlive()
    stopTtsOnly()
    withController { player ->
      player.repeatMode = Player.REPEAT_MODE_OFF
      player.stop()
      player.clearMediaItems()
    }
    stopPositionPolling()
    _state.update {
      it.copy(
        isPlaying = false,
        isStopped = true,
        isBuffering = false,
        isLooping = false,
        positionMs = 0L,
        durationMs = 0L,
      )
    }
  }

  private fun releaseIdleExoPlayerCodec() {
    mediaController?.let { player ->
      // Pausing alone leaves the finished ayah and its audio buffer loaded, and it can be heard
      // again while the translation voice is being prepared. stop() frees the decoder and buffer.
      runCatching {
        player.pause()
        player.stop()
      }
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
    runCatching { textToSpeech?.setSpeechRate(speed) }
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
    _state.update {
      it.copy(
        isVisible = false,
        isExpanded = false,
        currentAyahNumber = null,
        errorMessage = null,
      )
    }
  }

  private fun stopTtsOnly() {
    activeUtteranceId = ""
    ttsProgressJob?.cancel()
    ttsProgressJob = null
    hasReceivedTtsRange = false
    runCatching { textToSpeech?.stop() }
  }

  fun updateSurahAyahsMetadata(surahNumber: Int, ayahs: List<AyahItem>) {
    val curSurah = activeSurah ?: return
    if (curSurah.number != surahNumber || ayahs.isEmpty()) return
    activeAyahs = ayahs
    activeOfflineSurahAyahCount = ayahs.size.coerceAtLeast(curSurah.ayahCount)
    rebuildFullSurahWeights(curSurah, ayahs)
  }

  private fun rebuildFullSurahWeights(surah: SurahInfo, ayahs: List<AyahItem>) {
    if (ayahs.isEmpty()) {
      cumulativeAyahEndFractions = DoubleArray(0)
      return
    }
    val ordered = ayahs.sortedBy { it.numberInSurah }
    val weights = DoubleArray(ordered.size)
    var totalWeight = 0.0
    ordered.forEachIndexed { idx, ayah ->
      val letterWeight = computeArabicRecitationWeight(ayah.arabicText)
      // Account for Isti'adha + Bismillah opening before Ayah 1 in full-surah MP3 recitations
      val openingWeight =
        when {
          idx == 0 && surah.number == 1 -> 16.0
          idx == 0 && surah.number != 9 -> 34.0
          else -> 0.0
        }
      val w = (letterWeight + 12.0 + openingWeight).coerceAtLeast(14.0)
      weights[idx] = w
      totalWeight += w
    }
    if (totalWeight <= 0.0) {
      cumulativeAyahEndFractions = DoubleArray(0)
      return
    }
    val cumulative = DoubleArray(ordered.size)
    var running = 0.0
    for (i in weights.indices) {
      running += weights[i]
      cumulative[i] = (running / totalWeight).coerceIn(0.0, 1.0)
    }
    cumulative[cumulative.lastIndex] = 1.0
    cumulativeAyahEndFractions = cumulative
  }

  private fun computeArabicRecitationWeight(text: String): Double {
    var weight = 0.0
    for (ch in text) {
      when {
        ch.isWhitespace() -> weight += 0.35
        ch == '\u0651' || ch == '\u0653' || ch == '\u0670' -> weight += 1.6 // shaddah / maddah / dagger alif
        ch == '\u0627' || ch == '\u0648' || ch == '\u064A' || ch == '\u0649' -> weight += 1.25 // elongation letters
        ch in '\u0621'..'\u064A' -> weight += 1.0
      }
    }
    return weight.coerceAtLeast(4.0)
  }

  private data class FullStreamProgress(val ayah: Int?, val posMs: Long, val durMs: Long)

  /**
   * Full-surah MP3s play as ONE item, so player position/duration belong to the whole surah.
   * The word highlighter needs position/duration of the CURRENT AYAH only, otherwise the
   * highlight is wrong (this showed up when switching to a reciter that has only a full-surah file).
   */
  private fun computeFullStreamProgress(posMs: Long, durMs: Long, total: Int): FullStreamProgress {
    if (durMs <= 0L) return FullStreamProgress(null, posMs, durMs)
    val ayah = estimateAyahFromFullSurahPosition(posMs, durMs, total)
    val seg = activeArabicSegments[ayah]
    val startMs: Long
    val endMs: Long
    if (seg != null && seg.isClipped) {
      startMs = seg.clipStartMs ?: 0L
      endMs = (seg.clipEndMs ?: durMs).coerceAtMost(durMs)
    } else {
      val cumulative = cumulativeAyahEndFractions
      val idx = (ayah - 1).coerceAtLeast(0)
      if (cumulative.size == total && idx < cumulative.size) {
        startMs = if (idx > 0) (cumulative[idx - 1] * durMs).toLong() else 0L
        endMs = (cumulative[idx] * durMs).toLong()
      } else {
        startMs = (idx.toDouble() / total.toDouble() * durMs).toLong()
        endMs = ((idx + 1).toDouble() / total.toDouble() * durMs).toLong()
      }
    }
    if (endMs <= startMs) return FullStreamProgress(ayah, posMs, durMs)
    val windowMs = endMs - startMs
    return FullStreamProgress(ayah, (posMs - startMs).coerceIn(0L, windowMs), windowMs)
  }

  private fun estimateAyahFromFullSurahPosition(
    posMs: Long,
    durMs: Long,
    totalAyahs: Int,
  ): Int {
    if (totalAyahs <= 1) return 1
    val segments = activeArabicSegments
    if (segments.isNotEmpty() && segments.values.any { it.isClipped }) {
      val exact =
        segments.entries
          .sortedBy { it.key }
          .firstOrNull { (_, seg) ->
            val start = seg.clipStartMs ?: 0L
            val end = seg.clipEndMs ?: Long.MAX_VALUE
            posMs in start until end
          }?.key
      if (exact != null) return exact.coerceIn(1, totalAyahs)
      val firstStart = segments.values.mapNotNull { it.clipStartMs }.minOrNull()
      if (firstStart != null && posMs < firstStart) return 1
    }
    if (durMs <= 0L) return 1
    val frac = (posMs.toDouble() / durMs.toDouble()).coerceIn(0.0, 0.999999)
    val cumulative = cumulativeAyahEndFractions
    if (cumulative.size == totalAyahs) {
      for (i in cumulative.indices) {
        if (frac < cumulative[i]) {
          return (i + 1).coerceIn(1, totalAyahs)
        }
      }
      return totalAyahs
    }
    return ((frac * totalAyahs).toInt() + 1).coerceIn(1, totalAyahs)
  }

  private fun estimatePositionMsForAyah(
    ayahNumber: Int,
    totalAyahs: Int,
    durMs: Long,
  ): Long {
    val seg = activeArabicSegments[ayahNumber]
    if (seg?.clipStartMs != null) {
      return seg.clipStartMs.coerceIn(0L, (durMs - 200L).coerceAtLeast(0L))
    }
    if (durMs <= 0L || ayahNumber <= 1 || totalAyahs <= 1) return 0L
    val idx = (ayahNumber - 1).coerceIn(0, totalAyahs - 1)
    val cumulative = cumulativeAyahEndFractions
    val startFraction =
      if (cumulative.size == totalAyahs && idx > 0) {
        cumulative[idx - 1]
      } else {
        idx.toDouble() / totalAyahs.toDouble()
      }
    return (startFraction * durMs).toLong().coerceIn(0L, (durMs - 1000L).coerceAtLeast(0L))
  }

  private fun startPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob =
      scope.launch {
        while (isActive) {
          val player = mediaController
          if (player != null) {
            val isReady = player.playbackState == Player.STATE_READY
            val pos = if (isReady) player.currentPosition.coerceAtLeast(0L) else 0L
            val dur =
              if (isReady) player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
              else 0L
            val currentItem = player.currentMediaItem
            val mediaId = currentItem?.mediaId
            val expectedFullId =
              activeReciter?.let { r -> activeSurah?.let { s -> "${r.id}_${s.number}" } }
            if (mediaId != null && mediaId.startsWith("ayah:")) {
              val parsed = parseAyahMediaId(mediaId)
              if (isReady && parsed != null) {
                val ayahNum = parsed.ayahNumber
                val phase = parsed.phase
                _state.update { cur ->
                  if (cur.currentAyahNumber == ayahNum &&
                    cur.currentPhase == phase &&
                    cur.positionMs == pos &&
                    cur.durationMs == dur &&
                    !cur.isBuffering
                  ) {
                    cur
                  } else {
                    cur.copy(
                      currentAyahNumber = ayahNum,
                      currentPhase = phase,
                      positionMs = pos,
                      durationMs = dur,
                      isBuffering = false,
                    )
                  }
                }
              }
            } else if (mediaId != null && expectedFullId != null && mediaId == expectedFullId) {
              // Full-Surah offline/stream MP3 weighted Ayah tracking for accurate auto-scroll
              val total = activeOfflineSurahAyahCount.coerceAtLeast(1)
              val prog = computeFullStreamProgress(pos, dur, total)
              _state.update { cur ->
                val nextAyah = prog.ayah ?: cur.currentAyahNumber
                if (cur.positionMs == prog.posMs &&
                  cur.durationMs == prog.durMs &&
                  cur.currentAyahNumber == nextAyah
                ) {
                  cur
                } else {
                  cur.copy(
                    positionMs = prog.posMs,
                    durationMs = prog.durMs,
                    currentAyahNumber = nextAyah,
                  )
                }
              }
            }
          }
          delay(40L)
        }
      }
  }

  private fun stopPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob = null
  }

  fun release() {
    playbackGeneration += 1L
    stopPositionPolling()
    preparePlaybackJob?.cancel()
    upgradeQueueJob?.cancel()
    ttsInitTimeoutJob?.cancel()
    pendingTtsSpeechAction = null
    ttsProgressJob?.cancel()
    elevenLabsSynthesisJob?.cancel()
    releaseTranslationWakeLock()
    stopServiceKeepAlive()
    stopTtsOnly()
    runCatching { textToSpeech?.shutdown() }
    textToSpeech = null
    runCatching {
      mediaController?.stop()
      mediaController?.clearMediaItems()
    }
    mediaController?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    controllerFuture = null
    mediaController = null
    scope.cancel()
  }
}
