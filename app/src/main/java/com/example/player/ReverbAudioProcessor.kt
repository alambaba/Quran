package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

/** 0 = off, 1 = room, 2 = cave/hall. Shared between settings and the player. */
object ReverbSettings {
  const val PREF_KEY = "reverb_mode"
  @Volatile var mode: Int = 0
}

/**
 * Small software reverb (Freeverb-style: parallel combs + series all-passes) for 16-bit PCM.
 * Works on every device because it runs inside ExoPlayer's audio pipeline.
 */
@OptIn(UnstableApi::class)
class ReverbAudioProcessor : BaseAudioProcessor() {
  private class Comb(size: Int) {
    val buf = FloatArray(size)
    var idx = 0
    var store = 0f
  }

  private class AllPass(size: Int) {
    val buf = FloatArray(size)
    var idx = 0
  }

  private var combs: Array<Array<Comb>> = emptyArray()
  private var allPasses: Array<Array<AllPass>> = emptyArray()
  private var channels = 0
  private var appliedMode = -1
  private var feedback = 0.8f
  private var damp = 0.3f
  private var wet = 0.2f

  override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
    if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT ||
      inputAudioFormat.channelCount !in 1..2) {
      return AudioProcessor.AudioFormat.NOT_SET
    }
    channels = inputAudioFormat.channelCount
    appliedMode = -1
    return inputAudioFormat
  }

  private fun rebuild(mode: Int) {
    val sr = inputAudioFormat.sampleRate
    val scale = if (mode == 2) 2.4f else 1f
    val combMs = floatArrayOf(29.7f, 37.1f, 41.1f, 43.7f, 50.3f, 56.1f)
    val apMs = floatArrayOf(5.0f, 1.7f)
    combs =
      Array(channels) { ch ->
        Array(combMs.size) { i ->
          Comb(((combMs[i] * scale + ch * 0.5f) * sr / 1000f).toInt().coerceAtLeast(8))
        }
      }
    allPasses = Array(channels) { Array(apMs.size) { i -> AllPass((apMs[i] * sr / 1000f).toInt().coerceAtLeast(8)) } }
    if (mode == 2) {
      feedback = 0.90f; damp = 0.35f; wet = 0.34f
    } else {
      feedback = 0.80f; damp = 0.30f; wet = 0.20f
    }
    appliedMode = mode
  }

  override fun queueInput(inputBuffer: ByteBuffer) {
    val remaining = inputBuffer.remaining()
    if (remaining == 0) return
    val out = replaceOutputBuffer(remaining)
    val mode = ReverbSettings.mode
    if (mode == 0) {
      out.put(inputBuffer)
      out.flip()
      return
    }
    if (mode != appliedMode) rebuild(mode)

    val frames = remaining / (2 * channels)
    val dry = 1f - wet * 0.5f
    for (f in 0 until frames) {
      for (ch in 0 until channels) {
        val x = inputBuffer.short.toFloat() / 32768f
        val inp = x * 0.03f
        var acc = 0f
        for (c in combs[ch]) {
          val y = c.buf[c.idx]
          c.store = y * (1f - damp) + c.store * damp
          c.buf[c.idx] = inp + c.store * feedback
          c.idx = (c.idx + 1) % c.buf.size
          acc += y
        }
        for (a in allPasses[ch]) {
          val b = a.buf[a.idx]
          val y = -acc + b
          a.buf[a.idx] = acc + b * 0.5f
          a.idx = (a.idx + 1) % a.buf.size
          acc = y
        }
        val mixed = (x * dry + acc * wet * 8f).coerceIn(-1f, 1f)
        out.putShort((mixed * 32767f).toInt().toShort())
      }
    }
    out.flip()
  }

  override fun onFlush() {
    appliedMode = -1
  }

  override fun onReset() {
    combs = emptyArray()
    allPasses = emptyArray()
    appliedMode = -1
  }
}
