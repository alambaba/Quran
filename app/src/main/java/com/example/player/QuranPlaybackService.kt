package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class QuranPlaybackService : MediaSessionService() {
  private var reverbListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null

  private var mediaSession: MediaSession? = null
  @Volatile private var isKeepAliveActive: Boolean = false
  @Volatile private var keepAliveTitle: String = ""
  @Volatile private var keepAliveSubtitle: String = ""
  private var serviceWakeLock: PowerManager.WakeLock? = null
  private var audioManager: AudioManager? = null
  private var audioFocusRequest: AudioFocusRequest? = null
  @Volatile private var hasAudioFocus: Boolean = false
  @Volatile private var pausedForTransientFocusLoss: Boolean = false

  private val audioFocusChangeListener =
    AudioManager.OnAudioFocusChangeListener { focusChange ->
      val player = mediaSession?.player ?: return@OnAudioFocusChangeListener
      when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS -> {
          hasAudioFocus = false
          pausedForTransientFocusLoss = false
          runCatching {
            if (player.isPlaying) {
              player.pause()
            }
          }
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          pausedForTransientFocusLoss = player.isPlaying
          runCatching {
            if (player.isPlaying) {
              player.pause()
            }
          }
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          runCatching { player.volume = 0.25f }
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          hasAudioFocus = true
          runCatching {
            player.volume = 1f
            if (pausedForTransientFocusLoss) {
              pausedForTransientFocusLoss = false
              player.play()
            }
          }
        }
      }
    }

  private val sessionCallback =
    object : MediaSession.Callback {
      @OptIn(UnstableApi::class)
      override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
      ): MediaSession.ConnectionResult {
        val sessionCommands =
          MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
            .buildUpon()
            .add(SessionCommand(CMD_START_KEEP_ALIVE, Bundle.EMPTY))
            .add(SessionCommand(CMD_STOP_KEEP_ALIVE, Bundle.EMPTY))
            .build()
        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
          .setAvailableSessionCommands(sessionCommands)
          .build()
      }

      override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
      ): ListenableFuture<SessionResult> {
        when (customCommand.customAction) {
          CMD_START_KEEP_ALIVE -> {
            isKeepAliveActive = true
            keepAliveTitle =
              args.getString(EXTRA_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: getString(R.string.playback_notification_default_title)
            keepAliveSubtitle = args.getString(EXTRA_SUBTITLE).orEmpty()
            requestStableMediaAudioFocus()
            acquireServiceWakeLock()
            promoteToForegroundWithKeepAliveNotification()
          }

          CMD_STOP_KEEP_ALIVE -> {
            isKeepAliveActive = false
            releaseServiceWakeLock()
            val player = mediaSession?.player
            if (player == null || (!player.isPlaying && !player.playWhenReady)) {
              abandonMediaAudioFocus()
              runCatching {
                ServiceCompat.stopForeground(this@QuranPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
              }
            }
          }
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
      }
    }

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()
    audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    ensureNotificationChannel()

    val notificationProvider =
      DefaultMediaNotificationProvider.Builder(this)
        .setChannelId(CHANNEL_ID)
        .setChannelName(R.string.playback_notification_channel_name)
        .setNotificationId(NOTIFICATION_ID)
        .build()
        .apply {
          setSmallIcon(R.drawable.ic_notification_quran)
        }
    setMediaNotificationProvider(notificationProvider)

    // Keep USAGE_MEDIA + CONTENT_TYPE_MUSIC so Bluetooth A2DP speakers stay locked in high-quality media mode
    val audioAttributes =
      AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        .build()

    val httpDataSourceFactory =
      DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(20_000)
        .setReadTimeoutMs(25_000)
        .setUserAgent("QuranVision/1.0 (Android)")

    val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)
    val mediaSourceFactory = DefaultMediaSourceFactory(this).setDataSourceFactory(dataSourceFactory)

    val renderersFactory =
      object : DefaultRenderersFactory(this) {
          override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
          ): AudioSink =
            DefaultAudioSink.Builder(context)
              .setEnableFloatOutput(false)
              .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
              .setAudioProcessors(arrayOf<AudioProcessor>(ReverbAudioProcessor()))
              .build()
        }
        .setEnableDecoderFallback(true)

    val reversePrefs = getSharedPreferences("quran_reader_prefs", Context.MODE_PRIVATE)
    ReverbSettings.mode = reversePrefs.getInt(ReverbSettings.PREF_KEY, 0)
    reverbListener =
      android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
        if (key == ReverbSettings.PREF_KEY) ReverbSettings.mode = p.getInt(key, 0)
      }
    reversePrefs.registerOnSharedPreferenceChangeListener(reverbListener)

    val player =
      ExoPlayer.Builder(this, renderersFactory)
        .setMediaSourceFactory(mediaSourceFactory)
        .setAudioAttributes(audioAttributes, false)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    player.addListener(
      object : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
          if (playWhenReady) {
            requestStableMediaAudioFocus()
          } else if (!isKeepAliveActive && player.playbackState == Player.STATE_IDLE) {
            abandonMediaAudioFocus()
          }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          if (playbackState == Player.STATE_READY && player.playWhenReady) {
            requestStableMediaAudioFocus()
          } else if (playbackState == Player.STATE_IDLE && !isKeepAliveActive) {
            abandonMediaAudioFocus()
          }
        }
      }
    )

    mediaSession =
      MediaSession.Builder(this, player)
        .setSessionActivity(createMainActivityPendingIntent())
        .setCallback(sessionCallback)
        .build()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START_FOREGROUND_KEEPALIVE -> {
        isKeepAliveActive = true
        keepAliveTitle =
          intent.getStringExtra(EXTRA_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.playback_notification_default_title)
        keepAliveSubtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        requestStableMediaAudioFocus()
        acquireServiceWakeLock()
        val started = promoteToForegroundWithKeepAliveNotification()
        if (!started) {
          isKeepAliveActive = false
          releaseServiceWakeLock()
          runCatching { stopSelf() }
          return START_NOT_STICKY
        }
      }

      ACTION_STOP_FOREGROUND_KEEPALIVE -> {
        isKeepAliveActive = false
        releaseServiceWakeLock()
        val player = mediaSession?.player
        if (player == null || !player.isPlaying) {
          abandonMediaAudioFocus()
          runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
          }
        }
      }
    }
    return super.onStartCommand(intent, flags, startId)
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
    mediaSession

  override fun onUpdateNotification(
    session: MediaSession,
    startInForegroundRequired: Boolean,
  ) {
    runCatching {
      super.onUpdateNotification(session, startInForegroundRequired || isKeepAliveActive)
    }
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = mediaSession?.player
    if (!isKeepAliveActive && (player == null || !player.playWhenReady || player.mediaItemCount == 0)) {
      player?.stop()
      player?.clearMediaItems()
      abandonMediaAudioFocus()
      stopSelf()
    }
    super.onTaskRemoved(rootIntent)
  }

  override fun onDestroy() {
    reverbListener?.let {
      getSharedPreferences("quran_reader_prefs", Context.MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(it)
    }
    isKeepAliveActive = false
    releaseServiceWakeLock()
    abandonMediaAudioFocus()
    mediaSession?.run {
      runCatching {
        player.stop()
        player.clearMediaItems()
        player.release()
      }
      runCatching { release() }
      mediaSession = null
    }
    super.onDestroy()
  }

  private fun requestStableMediaAudioFocus() {
    if (hasAudioFocus) return
    val am = audioManager ?: return
    runCatching {
      val granted =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          val attrs =
            android.media.AudioAttributes.Builder()
              .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
              .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          val req =
            audioFocusRequest
              ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
                .also { audioFocusRequest = it }
          am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
          @Suppress("DEPRECATION")
          am.requestAudioFocus(
            audioFocusChangeListener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN,
          ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
      if (granted) {
        hasAudioFocus = true
      }
    }
  }

  private fun abandonMediaAudioFocus() {
    if (!hasAudioFocus && audioFocusRequest == null) return
    val am = audioManager ?: return
    hasAudioFocus = false
    pausedForTransientFocusLoss = false
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        am.abandonAudioFocus(audioFocusChangeListener)
      }
    }
  }

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            getString(R.string.playback_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  private fun createMainActivityPendingIntent(): PendingIntent {
    val intent =
      Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      }
    return PendingIntent.getActivity(
      this,
      0,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun promoteToForegroundWithKeepAliveNotification(): Boolean {
    ensureNotificationChannel()
    val title = keepAliveTitle.ifBlank { getString(R.string.playback_notification_default_title) }
    val notification =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_quran)
        .setContentTitle(title)
        .apply {
          if (keepAliveSubtitle.isNotBlank()) {
            setContentText(keepAliveSubtitle)
          }
        }
        .setContentIntent(createMainActivityPendingIntent())
        .setOngoing(true)
        .setSilent(true)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
        .build()

    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceCompat.startForeground(
          this,
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
      } else {
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0)
      }
    }.isSuccess
  }

  private fun acquireServiceWakeLock() {
    runCatching {
      if (serviceWakeLock == null) {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        serviceWakeLock =
          pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QuranTilawat:ServiceKeepAlive")
            ?.apply { setReferenceCounted(false) }
      }
      val lock = serviceWakeLock ?: return
      if (!lock.isHeld) {
        lock.acquire(60 * 60 * 1000L)
      }
    }
  }

  private fun releaseServiceWakeLock() {
    runCatching {
      val lock = serviceWakeLock ?: return
      if (lock.isHeld) {
        lock.release()
      }
    }
  }

  companion object {
    const val CHANNEL_ID = "quran_tilawat_playback_channel"
    const val NOTIFICATION_ID = 1001
    const val ACTION_START_FOREGROUND_KEEPALIVE =
      "com.example.player.ACTION_START_FOREGROUND_KEEPALIVE"
    const val ACTION_STOP_FOREGROUND_KEEPALIVE =
      "com.example.player.ACTION_STOP_FOREGROUND_KEEPALIVE"
    const val CMD_START_KEEP_ALIVE = "com.example.player.CMD_START_KEEP_ALIVE"
    const val CMD_STOP_KEEP_ALIVE = "com.example.player.CMD_STOP_KEEP_ALIVE"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBTITLE = "extra_subtitle"
  }
}
