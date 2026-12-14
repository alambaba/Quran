package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R

class QuranPlaybackService : MediaSessionService() {
  private var mediaSession: MediaSession? = null
  @Volatile private var isKeepAliveActive: Boolean = false
  @Volatile private var keepAliveTitle: String = ""
  @Volatile private var keepAliveSubtitle: String = ""
  private var serviceWakeLock: PowerManager.WakeLock? = null

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()
    ensureNotificationChannel()

    val notificationProvider =
      DefaultMediaNotificationProvider.Builder(this)
        .setChannelId(CHANNEL_ID)
        .setChannelName(R.string.playback_notification_channel_name)
        .setNotificationId(NOTIFICATION_ID)
        .build()
    setMediaNotificationProvider(notificationProvider)

    val audioAttributes =
      AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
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
      DefaultRenderersFactory(this)
        .setEnableDecoderFallback(true)

    val player =
      ExoPlayer.Builder(this, renderersFactory)
        .setMediaSourceFactory(mediaSourceFactory)
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    mediaSession =
      MediaSession.Builder(this, player)
        .setSessionActivity(createMainActivityPendingIntent())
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
        acquireServiceWakeLock()
        promoteToForegroundWithKeepAliveNotification()
      }

      ACTION_STOP_FOREGROUND_KEEPALIVE -> {
        isKeepAliveActive = false
        releaseServiceWakeLock()
        val player = mediaSession?.player
        if (player == null || !player.isPlaying) {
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
    super.onUpdateNotification(session, startInForegroundRequired || isKeepAliveActive)
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = mediaSession?.player
    if (!isKeepAliveActive && (player == null || !player.playWhenReady || player.mediaItemCount == 0)) {
      player?.stop()
      player?.clearMediaItems()
      stopSelf()
    }
    super.onTaskRemoved(rootIntent)
  }

  override fun onDestroy() {
    isKeepAliveActive = false
    releaseServiceWakeLock()
    mediaSession?.run {
      player.stop()
      player.clearMediaItems()
      player.release()
      release()
      mediaSession = null
    }
    super.onDestroy()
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

  private fun promoteToForegroundWithKeepAliveNotification() {
    ensureNotificationChannel()
    val title = keepAliveTitle.ifBlank { getString(R.string.playback_notification_default_title) }
    val notification =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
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

    runCatching {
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
    }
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
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBTITLE = "extra_subtitle"
  }
}
