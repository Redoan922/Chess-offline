package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight offline PCM audio synthesizer for tactile wooden chess piece sounds.
 */
class ChessSoundPlayer {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sampleRate = 22_050

  fun playMove() = playSamples(buildWoodClick(freq = 210.0, durationMs = 55, gain = 0.55))

  fun playCapture() = playSamples(buildCaptureThud())

  fun playCastle() = playSamples(buildDoubleTap())

  fun playCheck() = playSamples(buildCheckTone())

  fun playGameOver() = playSamples(buildEndChord())

  private fun buildWoodClick(freq: Double, durationMs: Int, gain: Double): ShortArray {
    val count = sampleRate * durationMs / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = exp(-t * 68.0)
      val body = sin(2.0 * PI * freq * t) * 0.7 +
        sin(2.0 * PI * (freq * 2.4) * t) * 0.25 +
        sin(2.0 * PI * (freq * 4.8) * t) * 0.05
      val v = (body * env * gain).coerceIn(-1.0, 1.0)
      out[i] = (v * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun buildCaptureThud(): ShortArray {
    val count = sampleRate * 95 / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env1 = exp(-t * 48.0)
      val thud = sin(2.0 * PI * 145.0 * t) * 0.65 + sin(2.0 * PI * 320.0 * t) * 0.35
      val snapT = (t - 0.012).coerceAtLeast(0.0)
      val snap = if (t >= 0.012) exp(-snapT * 95.0) * sin(2.0 * PI * 620.0 * snapT) * 0.35 else 0.0
      val v = ((thud * env1 * 0.7) + snap).coerceIn(-1.0, 1.0)
      out[i] = (v * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun buildDoubleTap(): ShortArray {
    val first = buildWoodClick(freq = 195.0, durationMs = 55, gain = 0.45)
    val second = buildWoodClick(freq = 250.0, durationMs = 60, gain = 0.5)
    val gap = sampleRate * 45 / 1000
    val out = ShortArray(first.size + gap + second.size)
    first.copyInto(out, 0)
    second.copyInto(out, first.size + gap)
    return out
  }

  private fun buildCheckTone(): ShortArray {
    val count = sampleRate * 160 / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = exp(-t * 18.0)
      val tone = sin(2.0 * PI * 587.33 * t) * 0.5 + sin(2.0 * PI * 880.0 * t) * 0.25
      val v = (tone * env * 0.42).coerceIn(-1.0, 1.0)
      out[i] = (v * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun buildEndChord(): ShortArray {
    val count = sampleRate * 420 / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val env = exp(-t * 6.5)
      val tone = sin(2.0 * PI * 392.0 * t) * 0.34 +
        sin(2.0 * PI * 493.88 * t) * 0.3 +
        sin(2.0 * PI * 587.33 * t) * 0.25
      val v = (tone * env * 0.42).coerceIn(-1.0, 1.0)
      out[i] = (v * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun playSamples(samples: ShortArray) {
    scope.launch {
      try {
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(samples, 0, samples.size)
        track.play()
        // Wait roughly duration + slack then release cleanly
        val ms = (samples.size * 1000L) / sampleRate + 60L
        Thread.sleep(ms)
        track.release()
      } catch (_: Throwable) {
        // Ignore audio errors on headless/muted devices
      }
    }
  }
}
