package com.example.ui

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import android.view.Surface
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private const val TAG = "CarCamera"

/**
 * Back camera video with microphone sound, without a preview, for a phone on a car dashboard.
 * Stopping saves the video to the gallery.
 */
@RequiresApi(Build.VERSION_CODES.Q)
class CarCameraRecorder(private val context: Context) {
  var isRecording by mutableStateOf(false)
    private set

  private val main = Handler(Looper.getMainLooper())
  private var camera: CameraDevice? = null
  private var session: CameraCaptureSession? = null
  private var recorder: MediaRecorder? = null
  private var surface: Surface? = null
  private var file: ParcelFileDescriptor? = null
  private var uri: Uri? = null
  private var capturing = false
  // Callbacks from a recording that was already stopped are ignored.
  private var attempt = 0

  /** [displayDegrees] is how far the screen is turned from upright. */
  @SuppressLint("MissingPermission")
  fun start(displayDegrees: Int) {
    if (isRecording) return
    isRecording = true
    val current = ++attempt
    runCatching {
        val manager = context.getSystemService(CameraManager::class.java)
        val id =
          manager.cameraIdList.first {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
              CameraCharacteristics.LENS_FACING_BACK
          }
        val info = manager.getCameraCharacteristics(id)
        val sizes =
          info.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)!!
            .getOutputSizes(MediaRecorder::class.java)
        val size =
          sizes.firstOrNull { it.width == 1920 && it.height == 1080 }
            ?: sizes.filter { it.width <= 1920 && it.height <= 1080 }.maxByOrNull { it.width * it.height }
            ?: sizes.first()
        val sensor = info.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        prepare(size, (sensor - displayDegrees + 360) % 360)

        manager.openCamera(
          id,
          object : CameraDevice.StateCallback() {
            override fun onOpened(device: CameraDevice) {
              if (current != attempt) {
                device.close()
                return
              }
              camera = device
              runCatching { record(device, current) }.onFailure { fail(it) }
            }

            override fun onDisconnected(device: CameraDevice) {
              device.close()
              if (current == attempt) stop()
            }

            override fun onError(device: CameraDevice, error: Int) {
              device.close()
              if (current == attempt) fail(IllegalStateException("Camera error $error"))
            }
          },
          main,
        )
      }
      .onFailure { fail(it) }
  }

  private fun prepare(size: Size, rotation: Int) {
    val values =
      ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "Car_${System.currentTimeMillis()}.mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/QuranVision")
        put(MediaStore.Video.Media.IS_PENDING, 1)
      }
    uri = checkNotNull(context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values))
    file = checkNotNull(context.contentResolver.openFileDescriptor(uri!!, "rw"))
    @Suppress("DEPRECATION")
    val media = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
    recorder = media
    media.apply {
      setAudioSource(MediaRecorder.AudioSource.CAMCORDER)
      setVideoSource(MediaRecorder.VideoSource.SURFACE)
      setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      setOutputFile(file!!.fileDescriptor)
      setVideoEncoder(MediaRecorder.VideoEncoder.H264)
      setVideoSize(size.width, size.height)
      setVideoFrameRate(30)
      setVideoEncodingBitRate(10_000_000)
      setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      setAudioSamplingRate(44_100)
      setAudioEncodingBitRate(128_000)
      setOrientationHint(rotation)
      setOnErrorListener { _, _, _ -> stop() }
      prepare()
    }
    surface = media.surface
  }

  @Suppress("DEPRECATION")
  private fun record(device: CameraDevice, current: Int) {
    val target = checkNotNull(surface)
    device.createCaptureSession(
      listOf(target),
      object : CameraCaptureSession.StateCallback() {
        override fun onConfigured(configured: CameraCaptureSession) {
          if (current != attempt) return
          runCatching {
              session = configured
              val request =
                device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                  addTarget(target)
                  set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
                }
              configured.setRepeatingRequest(request.build(), null, main)
              recorder?.start()
              capturing = true
            }
            .onFailure { fail(it) }
        }

        override fun onConfigureFailed(configured: CameraCaptureSession) {
          if (current == attempt) fail(IllegalStateException("Camera session failed"))
        }
      },
      main,
    )
  }

  private fun fail(error: Throwable) {
    Log.e(TAG, "Camera recording failed", error)
    Toast.makeText(context, "ڪيمرا رڪارڊنگ شروع نه ٿي سگهي", Toast.LENGTH_LONG).show()
    stop()
  }

  fun stop() {
    if (!isRecording) return
    attempt++
    isRecording = false
    val saved = capturing && runCatching { recorder?.stop() }.isSuccess
    val started = capturing
    capturing = false
    runCatching { session?.close() }
    runCatching { camera?.close() }
    runCatching { recorder?.release() }
    runCatching { surface?.release() }
    runCatching { file?.close() }
    uri?.let { target ->
      runCatching {
        if (saved) {
          context.contentResolver.update(
            target,
            ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) },
            null,
            null,
          )
        } else {
          context.contentResolver.delete(target, null, null)
        }
      }
    }
    session = null
    camera = null
    recorder = null
    surface = null
    file = null
    uri = null
    if (started) {
      Toast.makeText(
          context,
          if (saved) "ڪيمرا وڊيو گيلري ۾ محفوظ ٿي" else "ڪيمرا وڊيو محفوظ نه ٿي سگهي",
          Toast.LENGTH_LONG,
        )
        .show()
    }
  }
}
