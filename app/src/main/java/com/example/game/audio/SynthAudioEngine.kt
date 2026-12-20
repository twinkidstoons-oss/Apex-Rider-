package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.physics.GameSoundEvent
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural AudioTrack synthesizer producing real-time RPM-linked engine audio,
 * nitro whoosh, landing thuds, coin chimes, stunt fanfare, and crash impacts.
 */
class SynthAudioEngine {
  private class Voice(
    val type: VoiceType,
    val durationSec: Float,
    val intensity: Float = 1f,
  ) {
    var elapsedSec: Float = 0f
  }

  private enum class VoiceType {
    COIN,
    FUEL,
    CHECKPOINT,
    LANDING,
    STUNT_MINOR,
    STUNT_MAJOR,
    CRASH,
    UPGRADE,
    UNLOCK,
    REV,
  }

  private val sampleRate = 22050
  private val bufferSamples = 512

  @Volatile private var running = false
  @Volatile private var musicEnabled = true
  @Volatile private var sfxEnabled = true
  @Volatile private var engineActive = false
  @Volatile private var targetRpm = 0f // 0..1
  @Volatile private var isBoosting = false
  @Volatile private var isLowFuel = false

  private val voiceLock = Any()
  private val activeVoices = ArrayList<Voice>(16)

  private var audioTrack: AudioTrack? = null
  private var audioThread: Thread? = null

  fun start() {
    if (running) return
    running = true
    audioThread =
      thread(name = "ApexSynthAudio", isDaemon = true) {
        val minBuf =
          AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
          )
        val track =
          try {
            AudioTrack.Builder()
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
              .setBufferSizeInBytes(maxOf(minBuf, bufferSamples * 4))
              .setTransferMode(AudioTrack.MODE_STREAM)
              .build()
          } catch (_: Throwable) {
            running = false
            return@thread
          }

        audioTrack = track
        try {
          track.play()
        } catch (_: Throwable) {
          running = false
          return@thread
        }

        val pcm = ShortArray(bufferSamples)
        var enginePhase = 0.0
        var subPhase = 0.0
        var boostPhase = 0.0
        var smoothRpm = 0f
        var sputterPhase = 0.0
        val dt = 1f / sampleRate

        while (running) {
          val active = engineActive && musicEnabled
          val boostNow = active && isBoosting
          val lowFuelNow = active && isLowFuel

          for (i in 0 until bufferSamples) {
            smoothRpm += (targetRpm - smoothRpm) * 0.0022f
            var sample = 0f

            if (active) {
              // Base engine oscillator: 52Hz idle -> 175Hz redline
              val freq = 52.0 + smoothRpm * 124.0 + (if (boostNow) 38.0 else 0.0)
              enginePhase = (enginePhase + freq / sampleRate) % 1.0
              subPhase = (subPhase + (freq * 0.5) / sampleRate) % 1.0

              val saw = (enginePhase * 2.0 - 1.0).toFloat()
              val sub = sin(subPhase * 2.0 * PI).toFloat()
              var sputterGain = 1f
              if (lowFuelNow) {
                sputterPhase = (sputterPhase + 7.5 / sampleRate) % 1.0
                sputterGain = if (sputterPhase < 0.22) 0.35f else 1f
              }
              val engineVol = (0.10f + smoothRpm * 0.09f) * sputterGain
              sample += (saw * 0.55f + sub * 0.45f) * engineVol

              if (boostNow) {
                boostPhase = (boostPhase + 340.0 / sampleRate) % 1.0
                val noise = Random.nextFloat() * 2f - 1f
                val turbine = sin(boostPhase * 2.0 * PI).toFloat()
                sample += (noise * 0.14f + turbine * 0.09f)
              }
            }

            if (sfxEnabled) {
              synchronized(voiceLock) {
                val iter = activeVoices.iterator()
                while (iter.hasNext()) {
                  val v = iter.next()
                  val t = v.elapsedSec
                  if (t >= v.durationSec) {
                    iter.remove()
                    continue
                  }
                  sample += synthesizeVoiceSample(v.type, t, v.durationSec, v.intensity)
                  v.elapsedSec += dt
                }
              }
            }

            val clamped = (sample * 0.9f).coerceIn(-0.95f, 0.95f)
            pcm[i] = (clamped * 32767f).toInt().toShort()
          }

          try {
            track.write(pcm, 0, bufferSamples)
          } catch (_: Throwable) {
            break
          }
        }

        try {
          track.stop()
          track.release()
        } catch (_: Throwable) {}
        audioTrack = null
      }
  }

  private fun synthesizeVoiceSample(
    type: VoiceType,
    t: Float,
    duration: Float,
    intensity: Float,
  ): Float {
    val norm = (t / duration).coerceIn(0f, 1f)
    return when (type) {
      VoiceType.COIN -> {
        val freq = if (t < 0.07f) 987.77f else 1318.51f // B5 -> E6
        val env = exp(-norm * 4.5f)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.30f
      }
      VoiceType.FUEL -> {
        val freq = 420f + norm * 560f
        val env = (1f - norm)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.28f
      }
      VoiceType.CHECKPOINT -> {
        val freq =
          when {
            t < 0.08f -> 587.33f
            t < 0.16f -> 739.99f
            t < 0.24f -> 880.00f
            else -> 1174.66f
          }
        val env = exp(-norm * 2.4f)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.30f
      }
      VoiceType.LANDING -> {
        val freq = 110f * exp(-norm * 3.2f) + 36f
        val env = exp(-norm * 6.5f) * intensity
        val thud = sin(2.0 * PI * freq * t).toFloat()
        val grit = (Random.nextFloat() * 2f - 1f) * 0.25f * exp(-norm * 9f)
        (thud + grit) * env * 0.48f
      }
      VoiceType.STUNT_MINOR -> {
        val freq = if (t < 0.09f) 523.25f else 659.25f
        val env = exp(-norm * 3.8f)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.26f
      }
      VoiceType.STUNT_MAJOR -> {
        val freq =
          when {
            t < 0.08f -> 523.25f
            t < 0.16f -> 659.25f
            else -> 783.99f
          }
        val env = exp(-norm * 3.0f)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.32f
      }
      VoiceType.CRASH -> {
        val env = exp(-norm * 4.2f)
        val noise = Random.nextFloat() * 2f - 1f
        val boom = sin(2.0 * PI * (75f * exp(-norm * 2.5f) + 28f) * t).toFloat()
        (noise * 0.65f + boom * 0.55f) * env * 0.55f
      }
      VoiceType.UPGRADE -> {
        val freq =
          when {
            t < 0.06f -> 587.33f
            t < 0.13f -> 880.00f
            else -> 1174.66f
          }
        val env = exp(-norm * 2.8f)
        val chime = sin(2.0 * PI * freq * t).toFloat()
        val ratchet = if (t < 0.05f) (Random.nextFloat() * 2f - 1f) * 0.25f * (1f - t / 0.05f) else 0f
        (chime * 0.34f + ratchet) * env
      }
      VoiceType.UNLOCK -> {
        val freq =
          when {
            t < 0.08f -> 523.25f
            t < 0.16f -> 659.25f
            t < 0.24f -> 783.99f
            else -> 1046.50f
          }
        val env = exp(-norm * 2.0f)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.36f
      }
      VoiceType.REV -> {
        val env = sin(norm * PI).toFloat()
        val freq = 72f + sin(norm * PI).toFloat() * 145f
        val saw = ((freq * t) % 1f) * 2f - 1f
        val sub = sin(2.0 * PI * (freq * 0.5f) * t).toFloat()
        (saw * 0.45f + sub * 0.55f) * env * 0.24f
      }
    }
  }

  fun setMuted(isMuted: Boolean) {
    setAudioSettings(music = !isMuted, sfx = !isMuted)
  }

  fun setAudioSettings(music: Boolean, sfx: Boolean) {
    musicEnabled = music
    sfxEnabled = sfx
    if (!sfx) {
      synchronized(voiceLock) { activeVoices.clear() }
    }
  }

  fun updateEngineState(active: Boolean, rpmNormalized: Float, boosting: Boolean, lowFuel: Boolean) {
    engineActive = active
    targetRpm = rpmNormalized.coerceIn(0f, 1f)
    isBoosting = boosting
    isLowFuel = lowFuel
  }

  fun emitEvent(ev: GameSoundEvent) {
    if (!sfxEnabled) return
    synchronized(voiceLock) {
      if (activeVoices.size >= 14) activeVoices.removeAt(0)
      when (ev) {
        GameSoundEvent.Coin -> activeVoices.add(Voice(VoiceType.COIN, 0.19f))
        GameSoundEvent.FuelPickup -> activeVoices.add(Voice(VoiceType.FUEL, 0.26f))
        GameSoundEvent.Checkpoint -> activeVoices.add(Voice(VoiceType.CHECKPOINT, 0.36f))
        is GameSoundEvent.Landing ->
          activeVoices.add(Voice(VoiceType.LANDING, 0.20f, ev.intensity))
        is GameSoundEvent.Stunt ->
          activeVoices.add(
            Voice(if (ev.isMajor) VoiceType.STUNT_MAJOR else VoiceType.STUNT_MINOR, 0.28f)
          )
        GameSoundEvent.Crash -> activeVoices.add(Voice(VoiceType.CRASH, 0.45f))
      }
    }
  }

  fun playUpgradeFx() {
    if (!sfxEnabled) return
    synchronized(voiceLock) {
      if (activeVoices.size >= 14) activeVoices.removeAt(0)
      activeVoices.add(Voice(VoiceType.UPGRADE, 0.26f))
    }
  }

  fun playUnlockFx() {
    if (!sfxEnabled) return
    synchronized(voiceLock) {
      if (activeVoices.size >= 14) activeVoices.removeAt(0)
      activeVoices.add(Voice(VoiceType.UNLOCK, 0.42f))
    }
  }

  fun playRevFx() {
    if (!musicEnabled && !sfxEnabled) return
    synchronized(voiceLock) {
      if (activeVoices.size >= 14) activeVoices.removeAt(0)
      activeVoices.add(Voice(VoiceType.REV, 0.28f))
    }
  }

  fun emitEvents(events: List<GameSoundEvent>) {
    if (!sfxEnabled || events.isEmpty()) return
    for (i in events.indices) {
      emitEvent(events[i])
    }
  }

  fun release() {
    running = false
    engineActive = false
    audioThread?.interrupt()
    audioThread = null
  }
}
