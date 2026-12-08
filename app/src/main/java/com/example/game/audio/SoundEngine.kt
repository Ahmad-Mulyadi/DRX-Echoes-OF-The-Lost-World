package com.example.game.audio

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

enum class SfxType {
  ATTACK,
  HIT,
  PICKUP,
  CRAFT,
  LEVEL_UP,
  DODGE,
  UI_CLICK,
  QUEST_DONE,
  SPLASH,
}

class SoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  @Volatile var enabled: Boolean = true
  @Volatile var volume: Float = 0.7f

  fun play(type: SfxType) {
    if (!enabled || volume <= 0.02f) return
    scope.launch {
      runCatching {
        val sampleRate = 22050
        val durationSec = when (type) {
          SfxType.LEVEL_UP, SfxType.QUEST_DONE -> 0.42f
          SfxType.CRAFT, SfxType.SPLASH -> 0.22f
          else -> 0.11f
        }
        val count = (sampleRate * durationSec).toInt()
        val samples = ShortArray(count)
        val vol = volume.coerceIn(0f, 1f)

        for (i in 0 until count) {
          val t = i.toFloat() / sampleRate
          val env = exp(-t * when (type) {
            SfxType.LEVEL_UP, SfxType.QUEST_DONE -> 4.5f
            else -> 18f
          })
          val freq = when (type) {
            SfxType.ATTACK -> 420f - t * 1800f
            SfxType.HIT -> 160f - t * 600f
            SfxType.PICKUP -> if (t < 0.05f) 660f else 880f
            SfxType.CRAFT -> 520f + sin(t * 40f) * 90f
            SfxType.LEVEL_UP -> when {
              t < 0.12f -> 523.25f
              t < 0.24f -> 659.25f
              else -> 783.99f
            }
            SfxType.QUEST_DONE -> when {
              t < 0.14f -> 440f
              t < 0.28f -> 554.37f
              else -> 659.25f
            }
            SfxType.DODGE -> 280f + t * 900f
            SfxType.UI_CLICK -> 740f
            SfxType.SPLASH -> 310f + sin(t * 70f) * 180f
          }.coerceAtLeast(60f)

          // Retro square/triangle blend
          val phase = 2.0 * PI * freq * t
          val wave = if (type == SfxType.HIT || type == SfxType.ATTACK) {
            if (sin(phase) >= 0) 0.7f else -0.7f
          } else {
            sin(phase).toFloat()
          }
          val value = (wave * env * vol * Short.MAX_VALUE * 0.35f).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
          samples[i] = value.toShort()
        }

        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        track.write(samples, 0, samples.size)
        track.play()
        Thread.sleep((durationSec * 1000).toLong() + 40L)
        track.release()
      }
    }
  }
}
