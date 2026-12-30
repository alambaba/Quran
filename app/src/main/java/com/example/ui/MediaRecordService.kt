package com.example.ui

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLExt
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import android.view.Surface
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

private const val TAG = "MediaRecord"
private const val EXTRA_CODE = "code"
private const val EXTRA_DATA = "data"
private const val EXTRA_CROP = "crop"
private const val EXTRA_WIDTH = "width"
private const val EXTRA_HEIGHT = "height"
private const val CHANNEL = "media_record"
private const val SAMPLE_RATE = 44_100

/** Records only the media frame, with the sound the phone is playing. The microphone is not used. */
class MediaRecordService : Service() {
  private var recorder: FrameRecorder? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || intent == null || recorder != null) {
      return START_NOT_STICKY
    }
    getSystemService(NotificationManager::class.java)
      .createNotificationChannel(
        NotificationChannel(CHANNEL, "Recording", NotificationManager.IMPORTANCE_LOW)
      )
    val notification =
      Notification.Builder(this, CHANNEL)
        .setSmallIcon(com.example.R.drawable.ic_notification_quran)
        .setContentTitle("رڪارڊنگ جاري آهي")
        .build()
    startForeground(77, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)

    runCatching {
        @Suppress("DEPRECATION")
        val data = checkNotNull(intent.getParcelableExtra<Intent>(EXTRA_DATA))
        val projection =
          checkNotNull(
            getSystemService(MediaProjectionManager::class.java)
              .getMediaProjection(intent.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED), data)
          )
        projection.registerCallback(
          object : MediaProjection.Callback() {
            override fun onStop() {
              stopSelf()
            }
          },
          Handler(Looper.getMainLooper()),
        )
        @Suppress("DEPRECATION")
        val crop = checkNotNull(intent.getParcelableExtra<Rect>(EXTRA_CROP))
        recorder =
          FrameRecorder(
              this,
              projection,
              crop,
              intent.getIntExtra(EXTRA_WIDTH, 0),
              intent.getIntExtra(EXTRA_HEIGHT, 0),
            )
            .also { it.start() }
        isRecording = true
      }
      .onFailure {
        Log.e(TAG, "Could not start recording", it)
        Toast.makeText(this, "رڪارڊنگ شروع نه ٿي سگهي", Toast.LENGTH_LONG).show()
        stopSelf()
      }
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    val active = recorder
    recorder = null
    isRecording = false
    if (active != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val saved = active.stop()
      Toast.makeText(
          this,
          if (saved) "وڊيو گيلري ۾ محفوظ ٿي (Movies/QuranVision)" else "وڊيو محفوظ نه ٿي سگهي",
          Toast.LENGTH_LONG,
        )
        .show()
    }
    super.onDestroy()
  }

  companion object {
    /** While true the video keeps showing its last picture. The sound is still recorded. */
    @Volatile var holdPicture = false

    var isRecording by mutableStateOf(false)
      private set

    fun start(context: Context, code: Int, data: Intent, crop: Rect, width: Int, height: Int) {
      val intent =
        Intent(context, MediaRecordService::class.java)
          .putExtra(EXTRA_CODE, code)
          .putExtra(EXTRA_DATA, data)
          .putExtra(EXTRA_CROP, crop)
          .putExtra(EXTRA_WIDTH, width)
          .putExtra(EXTRA_HEIGHT, height)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
    }

    fun stop(context: Context) {
      holdPicture = false
      context.stopService(Intent(context, MediaRecordService::class.java))
    }
  }
}

@RequiresApi(Build.VERSION_CODES.Q)
private class FrameRecorder(
  private val context: Context,
  private val projection: MediaProjection,
  private val crop: Rect,
  private val screenWidth: Int,
  private val screenHeight: Int,
) {
  // Encoders need even sizes; multiples of 16 are the safest. Longest side is capped at 1920.
  private val scale = minOf(1f, 1920f / maxOf(crop.width(), crop.height()))
  private val width = ((crop.width() * scale).toInt() / 16 * 16).coerceAtLeast(160)
  private val height = ((crop.height() * scale).toInt() / 16 * 16).coerceAtLeast(160)

  private lateinit var uri: Uri
  private lateinit var file: ParcelFileDescriptor
  private lateinit var muxer: MediaMuxer
  private val video = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
  private val audio = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
  private var microphoneFreeCapture: AudioRecord? = null
  private var videoTrack = -1
  private var audioTrack = -1
  private var muxing = false
  private var wroteVideo = false
  @Volatile private var running = true

  private val glThread = HandlerThread("record-video")
  private lateinit var gl: Handler
  private var audioThread: Thread? = null
  private var display: VirtualDisplay? = null
  private var eglDisplay = EGL14.EGL_NO_DISPLAY
  private var eglContext = EGL14.EGL_NO_CONTEXT
  private var eglSurface = EGL14.EGL_NO_SURFACE
  private var texture: SurfaceTexture? = null
  private var textureSurface: Surface? = null
  @Volatile private var newFrames = 0
  private var hasFrame = false
  private var program = 0
  private val matrix = FloatArray(16)

  fun start() {
    val values =
      ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "Quran_${System.currentTimeMillis()}.mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/QuranVision")
        put(MediaStore.Video.Media.IS_PENDING, 1)
      }
    uri = checkNotNull(context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values))
    file = checkNotNull(context.contentResolver.openFileDescriptor(uri, "rw"))
    muxer = MediaMuxer(file.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

    video.configure(
      MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
        setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
        setInteger(MediaFormat.KEY_FRAME_RATE, 30)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
      },
      null,
      null,
      MediaCodec.CONFIGURE_FLAG_ENCODE,
    )
    val input = video.createInputSurface()
    video.start()
    audio.configure(
      MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 2).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        setInteger(MediaFormat.KEY_BIT_RATE, 160_000)
        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
      },
      null,
      null,
      MediaCodec.CONFIGURE_FLAG_ENCODE,
    )
    audio.start()
    startAudio()

    glThread.start()
    gl = Handler(glThread.looper)
    gl.post {
      runCatching {
          setUpGl(input)
          display =
            projection.createVirtualDisplay(
              "quran-record",
              screenWidth,
              screenHeight,
              context.resources.displayMetrics.densityDpi,
              DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
              textureSurface,
              null,
              null,
            )
          drawLoop.run()
        }
        .onFailure { Log.e(TAG, "Video capture failed", it) }
    }
  }

  /** Captures what the phone plays (media audio), never the microphone. */
  @Suppress("MissingPermission")
  private fun startAudio() {
    val capture =
      AudioPlaybackCaptureConfiguration.Builder(projection)
        .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
        .build()
    val format =
      AudioFormat.Builder()
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setSampleRate(SAMPLE_RATE)
        .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
        .build()
    val record =
      AudioRecord.Builder()
        .setAudioFormat(format)
        .setBufferSizeInBytes(64 * 1024)
        .setAudioPlaybackCaptureConfig(capture)
        .build()
    microphoneFreeCapture = record
    record.startRecording()
    audioThread =
      thread(name = "record-audio") {
        runCatching {
            val buffer = ByteArray(4096)
            val info = MediaCodec.BufferInfo()
            var startUs = 0L
            var frames = 0L
            while (running) {
              val read = record.read(buffer, 0, buffer.size)
              if (read <= 0) continue
              if (startUs == 0L) startUs = System.nanoTime() / 1000 - read / 4 * 1_000_000L / SAMPLE_RATE
              val index = audio.dequeueInputBuffer(10_000)
              if (index >= 0) {
                audio.getInputBuffer(index)?.apply {
                  clear()
                  put(buffer, 0, read)
                }
                audio.queueInputBuffer(index, 0, read, startUs + frames * 1_000_000L / SAMPLE_RATE, 0)
              }
              frames += read / 4
              drain(audio, info, isVideo = false)
            }
          }
          .onFailure { Log.e(TAG, "Audio capture failed", it) }
      }
  }

  private val videoInfo = MediaCodec.BufferInfo()

  private val drawLoop: Runnable =
    object : Runnable {
      override fun run() {
        if (!running) return
        val surfaceTexture = texture ?: return
        // Held while the gallery is open, so it never appears in the video.
        while (!MediaRecordService.holdPicture && newFrames > 0) {
          surfaceTexture.updateTexImage()
          surfaceTexture.getTransformMatrix(matrix)
          synchronized(this@FrameRecorder) { newFrames-- }
          hasFrame = true
        }
        // The last frame is drawn again while the screen is still, so the video keeps its length.
        if (hasFrame) {
          draw()
          EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, System.nanoTime())
          EGL14.eglSwapBuffers(eglDisplay, eglSurface)
        }
        drain(video, videoInfo, isVideo = true)
        gl.postDelayed(this, 33)
      }
    }

  private fun setUpGl(input: Surface) {
    eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    val version = IntArray(2)
    EGL14.eglInitialize(eglDisplay, version, 0, version, 1)
    val configs = arrayOfNulls<android.opengl.EGLConfig>(1)
    val attributes =
      intArrayOf(
        EGL14.EGL_RED_SIZE, 8,
        EGL14.EGL_GREEN_SIZE, 8,
        EGL14.EGL_BLUE_SIZE, 8,
        EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        0x3142, 1, // EGL_RECORDABLE_ANDROID
        EGL14.EGL_NONE,
      )
    EGL14.eglChooseConfig(eglDisplay, attributes, 0, configs, 0, 1, IntArray(1), 0)
    eglContext =
      EGL14.eglCreateContext(
        eglDisplay,
        configs[0],
        EGL14.EGL_NO_CONTEXT,
        intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
        0,
      )
    eglSurface =
      EGL14.eglCreateWindowSurface(eglDisplay, configs[0], input, intArrayOf(EGL14.EGL_NONE), 0)
    check(EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext))

    fun shader(type: Int, source: String) =
      GLES20.glCreateShader(type).also {
        GLES20.glShaderSource(it, source)
        GLES20.glCompileShader(it)
      }
    program = GLES20.glCreateProgram()
    GLES20.glAttachShader(
      program,
      shader(
        GLES20.GL_VERTEX_SHADER,
        "attribute vec4 p; attribute vec4 t; uniform mat4 m; varying vec2 v;" +
          "void main(){ gl_Position = p; v = (m * t).xy; }",
      ),
    )
    GLES20.glAttachShader(
      program,
      shader(
        GLES20.GL_FRAGMENT_SHADER,
        "#extension GL_OES_EGL_image_external : require\n" +
          "precision mediump float; varying vec2 v; uniform samplerExternalOES s;" +
          "void main(){ gl_FragColor = texture2D(s, v); }",
      ),
    )
    GLES20.glLinkProgram(program)

    val id = IntArray(1)
    GLES20.glGenTextures(1, id, 0)
    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, id[0])
    GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    texture =
      SurfaceTexture(id[0]).also {
        it.setDefaultBufferSize(screenWidth, screenHeight)
        it.setOnFrameAvailableListener { synchronized(this) { newFrames++ } }
        textureSurface = Surface(it)
      }
  }

  private fun floats(vararg values: Float) =
    ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
      put(values)
      position(0)
    }

  private val corners = floats(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
  private val cropped by lazy {
    // Texture coordinates start at the bottom left, screen coordinates at the top left.
    val left = crop.left.toFloat() / screenWidth
    val right = crop.right.toFloat() / screenWidth
    val top = 1f - crop.top.toFloat() / screenHeight
    val bottom = 1f - crop.bottom.toFloat() / screenHeight
    floats(left, bottom, right, bottom, left, top, right, top)
  }

  private fun draw() {
    GLES20.glViewport(0, 0, width, height)
    GLES20.glUseProgram(program)
    val p = GLES20.glGetAttribLocation(program, "p")
    val t = GLES20.glGetAttribLocation(program, "t")
    GLES20.glEnableVertexAttribArray(p)
    GLES20.glVertexAttribPointer(p, 2, GLES20.GL_FLOAT, false, 0, corners)
    GLES20.glEnableVertexAttribArray(t)
    GLES20.glVertexAttribPointer(t, 2, GLES20.GL_FLOAT, false, 0, cropped)
    GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "m"), 1, false, matrix, 0)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
  }

  /** Moves finished data from an encoder into the file, once both tracks are known. */
  private fun drain(codec: MediaCodec, info: MediaCodec.BufferInfo, isVideo: Boolean) {
    while (true) {
      val index = codec.dequeueOutputBuffer(info, 0)
      if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        synchronized(muxer) {
          if (isVideo) videoTrack = muxer.addTrack(codec.outputFormat)
          else audioTrack = muxer.addTrack(codec.outputFormat)
          if (videoTrack >= 0 && audioTrack >= 0) {
            muxer.start()
            muxing = true
            // Frames made before the file was ready are dropped, so ask for a fresh key frame.
            video.setParameters(Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0) })
          }
        }
      } else if (index >= 0) {
        val data = codec.getOutputBuffer(index)
        val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
        synchronized(muxer) {
          if (muxing && data != null && info.size > 0 && !isConfig) {
            muxer.writeSampleData(if (isVideo) videoTrack else audioTrack, data, info)
            if (isVideo) wroteVideo = true
          }
        }
        codec.releaseOutputBuffer(index, false)
      } else {
        return
      }
    }
  }

  /** Returns true when a playable video was saved. */
  fun stop(): Boolean {
    running = false
    runCatching { audioThread?.join(2_000) }
    runCatching { glThread.quitSafely(); glThread.join(2_000) }
    runCatching { microphoneFreeCapture?.stop() }
    runCatching { microphoneFreeCapture?.release() }
    runCatching { display?.release() }
    runCatching { projection.stop() }
    val saved = wroteVideo && runCatching { muxer.stop() }.isSuccess
    runCatching { muxer.release() }
    runCatching { video.stop(); video.release() }
    runCatching { audio.stop(); audio.release() }
    runCatching { textureSurface?.release(); texture?.release() }
    runCatching { EGL14.eglTerminate(eglDisplay) }
    runCatching { file.close() }
    runCatching {
      if (saved) {
        context.contentResolver.update(
          uri,
          ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) },
          null,
          null,
        )
      } else {
        context.contentResolver.delete(uri, null, null)
      }
    }
    return saved
  }
}
