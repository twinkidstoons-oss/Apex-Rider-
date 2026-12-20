package com.example.game.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.physics.GameSoundEvent

/**
 * Lightweight, allocation-free haptic feedback helper for bumps, coins, fuel pickups,
 * checkpoints, and crashes. Gracefully no-ops on devices without a vibrator.
 */
class HapticFeedbackHelper(context: Context) {
  private val vibrator: Vibrator? =
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    } catch (_: Throwable) {
      null
    }

  private val hasVibrator: Boolean =
    try {
      vibrator?.hasVibrator() == true
    } catch (_: Throwable) {
      false
    }

  @Volatile var enabled: Boolean = true

  private var lastBumpAtMs: Long = 0L

  fun onGameEvent(event: GameSoundEvent) {
    if (!enabled || !hasVibrator) return
    when (event) {
      GameSoundEvent.Coin -> vibrateOneShot(10L, 48)
      GameSoundEvent.FuelPickup -> vibrateOneShot(26L, 115)
      GameSoundEvent.Checkpoint -> vibrateOneShot(34L, 145)
      is GameSoundEvent.Landing -> {
        val now = System.currentTimeMillis()
        if (now - lastBumpAtMs >= 160L) {
          lastBumpAtMs = now
          val ms = (14f + event.intensity * 18f).toLong().coerceIn(14L, 34L)
          val amp = (55f + event.intensity * 95f).toInt().coerceIn(55, 160)
          vibrateOneShot(ms, amp)
        }
      }
      is GameSoundEvent.Stunt -> vibrateOneShot(16L, 80)
      GameSoundEvent.Crash -> vibrateOneShot(60L, 210)
    }
  }

  fun onUpgradeFx() {
    if (!enabled || !hasVibrator) return
    vibrateOneShot(22L, 120)
  }

  fun onUnlockFx() {
    if (!enabled || !hasVibrator) return
    vibrateOneShot(38L, 165)
  }

  fun onLightTap() {
    if (!enabled || !hasVibrator) return
    vibrateOneShot(12L, 55)
  }

  private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
    val vib = vibrator ?: return
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(durationMs)
      }
    } catch (_: Throwable) {}
  }
}
