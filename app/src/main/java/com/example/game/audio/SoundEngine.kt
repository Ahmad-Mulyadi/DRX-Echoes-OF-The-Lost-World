package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
  ATTACK,
  HEAVY_ATTACK,
  MAGIC_CAST,
  FIRE_CAST,
  HIT,
  PICKUP,
  CRAFT,
  LEVEL_UP,
  DODGE,
  UI_CLICK,
  QUEST_DONE,
  SPLASH,
  STEP_GRASS,
  STEP_STONE,
  STEP_SAND,
  STEP_SNOW,
  THUNDER,
}

class SoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile var enabled: Boolean = true
  @Volatile var volume: Float = 0.7f
  @Volatile var bgmVolume: Float = 0.55f

  private var appContext: Context? = null
  private var bgmPlayer: MediaPlayer? = null
  private var bgmPausedForLifecycle = false

  fun initBgm(context: Context) {
    appContext = context.applicationContext
    ensureBgmStarted()
  }

  fun updateVolumes(soundOn: Boolean, sfxVol: Float, musicVol: Float) {
    enabled = soundOn
    volume = sfxVol.coerceIn(0f, 1f)
    bgmVolume = musicVol.coerceIn(0f, 1f)
    runCatching {
      val effective = if (enabled) bgmVolume else 0f
      bgmPlayer?.setVolume(effective, effective)
      if (enabled && bgmVolume > 0.01f) {
        if (bgmPlayer == null && appContext != null) {
          ensureBgmStarted()
        } else if (bgmPlayer?.isPlaying == false && !bgmPausedForLifecycle) {
          bgmPlayer?.start()
        }
      } else if (bgmPlayer?.isPlaying == true) {
        bgmPlayer?.pause()
      }
    }
  }

  private fun ensureBgmStarted() {
    val ctx = appContext ?: return
    if (!enabled || bgmVolume <= 0.01f) return
    runCatching {
      if (bgmPlayer == null) {
        val player = MediaPlayer.create(ctx, R.raw.bgm_elarion) ?: return
        player.isLooping = true
        player.setVolume(bgmVolume, bgmVolume)
        player.setOnErrorListener { mp, _, _ ->
          runCatching { mp.release() }
          if (bgmPlayer === mp) bgmPlayer = null
          true
        }
        bgmPlayer = player
        if (!bgmPausedForLifecycle) player.start()
      } else if (bgmPlayer?.isPlaying == false && !bgmPausedForLifecycle) {
        bgmPlayer?.setVolume(bgmVolume, bgmVolume)
        bgmPlayer?.start()
      }
    }
  }

  fun onLifecyclePause() {
    bgmPausedForLifecycle = true
    runCatching {
      if (bgmPlayer?.isPlaying == true) bgmPlayer?.pause()
    }
  }

  fun onLifecycleResume() {
    bgmPausedForLifecycle = false
    ensureBgmStarted()
  }

  fun release() {
    runCatching {
      bgmPlayer?.stop()
      bgmPlayer?.release()
    }
    bgmPlayer = null
  }

  fun play(type: SfxType) {
    if (!enabled || volume <= 0.02f) return
    scope.launch {
      runCatching {
        val sampleRate = 22050
        val durationSec = when (type) {
          SfxType.LEVEL_UP, SfxType.QUEST_DONE -> 0.44f
          SfxType.THUNDER -> 0.55f
          SfxType.HEAVY_ATTACK -> 0.24f
          SfxType.CRAFT, SfxType.SPLASH, SfxType.MAGIC_CAST, SfxType.FIRE_CAST -> 0.20f
          SfxType.STEP_GRASS, SfxType.STEP_STONE, SfxType.STEP_SAND, SfxType.STEP_SNOW -> 0.065f
          else -> 0.11f
        }
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(256)
        val samples = ShortArray(count)
        val isStep = type == SfxType.STEP_GRASS || type == SfxType.STEP_STONE ||
          type == SfxType.STEP_SAND || type == SfxType.STEP_SNOW
        val vol = (volume * if (isStep) 0.34f else 1f).coerceIn(0f, 1f)

        for (i in 0 until count) {
          val t = i.toFloat() / sampleRate
          val env = exp(-t * when (type) {
            SfxType.LEVEL_UP, SfxType.QUEST_DONE -> 4.2f
            SfxType.THUNDER -> 3.6f
            SfxType.HEAVY_ATTACK -> 11f
            SfxType.STEP_GRASS, SfxType.STEP_SAND, SfxType.STEP_SNOW, SfxType.STEP_STONE -> 38f
            else -> 18f
          })
          val freq = when (type) {
            SfxType.ATTACK -> 440f - t * 1850f
            SfxType.HEAVY_ATTACK -> 220f - t * 680f
            SfxType.MAGIC_CAST -> 680f + sin(t * 55f) * 140f + t * 420f
            SfxType.FIRE_CAST -> 290f - t * 720f + sin(t * 95f) * 80f
            SfxType.HIT -> 165f - t * 620f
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
            SfxType.STEP_GRASS -> 220f
            SfxType.STEP_STONE -> 480f - t * 1900f
            SfxType.STEP_SAND -> 300f
            SfxType.STEP_SNOW -> 540f
            SfxType.THUNDER -> 82f - t * 40f
          }.coerceAtLeast(52f)

          val phase = 2.0 * PI * freq * t
          val noise = (Random.nextFloat() * 2f - 1f)
          val wave = when (type) {
            SfxType.STEP_GRASS, SfxType.STEP_SAND, SfxType.STEP_SNOW -> noise * 0.55f + sin(phase).toFloat() * 0.2f
            SfxType.THUNDER, SfxType.FIRE_CAST -> noise * 0.45f + sin(phase).toFloat() * 0.55f
            SfxType.HIT, SfxType.ATTACK, SfxType.HEAVY_ATTACK ->
              (if (sin(phase) >= 0) 0.65f else -0.65f) + noise * 0.18f
            SfxType.SPLASH -> noise * 0.35f + sin(phase).toFloat() * 0.45f
            else -> sin(phase).toFloat()
          }
          val value = (wave * env * vol * Short.MAX_VALUE * 0.36f).toInt()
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
