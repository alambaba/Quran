package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.Color
import java.io.File

/** Text colors to choose from when the user's own picture is the frame. */
internal enum class MediaInk(val label: String, val color: Color?) {
  AUTO("رنگ: پاڻمرادو", null),
  WHITE("اڇو", Color.White),
  BLACK("ڪارو", Color.Black),
  GOLD("سونهري", Color(0xFFFFD54F)),
  GREEN("سائو", Color(0xFF0B5D43)),
}

/** A dark outline under light text, and a light one under dark text. The picture is not changed. */
internal fun mediaOutlineFor(ink: Color): Color =
  if (0.299f * ink.red + 0.587f * ink.green + 0.114f * ink.blue > 0.55f) Color.Black else Color.White

/** The picture chosen for one social media shape, kept inside the app. */
internal fun mediaBackgroundFile(context: Context, shape: String): File =
  File(context.filesDir, "media_background_$shape")

/** Copies the chosen picture into the app. The old one stays if this fails. */
internal fun saveMediaBackground(context: Context, source: Uri, shape: String): Boolean =
  runCatching {
      val target = mediaBackgroundFile(context, shape)
      val temporary = File(context.filesDir, "${target.name}.new")
      checkNotNull(context.contentResolver.openInputStream(source)).use { input ->
        temporary.outputStream().use { input.copyTo(it) }
      }
      check(loadMediaBackground(temporary) != null)
      check(temporary.renameTo(target))
    }
    .isSuccess

/** Decodes at no more than about 2048 pixels, so large photos do not run out of memory. */
internal fun loadMediaBackground(file: File): Bitmap? =
  runCatching {
      if (!file.exists()) return null
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // ImageDecoder also turns camera photos the right way up.
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
          val largest = maxOf(info.size.width, info.size.height)
          if (largest > 2048) {
            decoder.setTargetSize(info.size.width * 2048 / largest, info.size.height * 2048 / largest)
          }
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
      } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
      }
    }
    .getOrNull()

/** White or black, whichever stands out more on the middle of the picture, where the text is. */
internal fun mediaAutoInk(picture: Bitmap): Color {
  var total = 0f
  val steps = 24
  for (x in 0 until steps) {
    for (y in 0 until steps) {
      val pixel =
        picture.getPixel(
          picture.width / 5 + picture.width * 3 / 5 * x / steps,
          picture.height / 5 + picture.height * 3 / 5 * y / steps,
        )
      total +=
        (0.299f * android.graphics.Color.red(pixel) +
          0.587f * android.graphics.Color.green(pixel) +
          0.114f * android.graphics.Color.blue(pixel)) / 255f
    }
  }
  return if (total / (steps * steps) > 0.55f) Color.Black else Color.White
}
