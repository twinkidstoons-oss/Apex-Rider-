package com.example.game.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import com.example.game.physics.LiveInputState

/**
 * Low-pass filtered accelerometer controller for landscape Tilt steering.
 * Maps lateral phone tilt to Gas (right/forward) and Brake (left/back) while
 * supporting instant zero-point recalibration and sensorLandscape 90°/270° rotation.
 */
class TiltControlController(
  private val context: Context,
  private val inputState: LiveInputState,
) : SensorEventListener {
  private val sensorManager =
    context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelerometer: Sensor? =
    sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

  private var registered = false
  private var filteredAxis = 0f
  private var baselineAxis = 0f
  private var calibrated = false

  val isAvailable: Boolean get() = accelerometer != null

  fun start() {
    if (registered || accelerometer == null || sensorManager == null) return
    calibrated = false
    sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
    registered = true
  }

  fun stop() {
    if (!registered || sensorManager == null) return
    sensorManager.unregisterListener(this)
    registered = false
    inputState.tiltGas = false
    inputState.tiltBrake = false
    inputState.tiltValue = 0f
  }

  fun recalibrate() {
    baselineAxis = filteredAxis
    calibrated = true
    inputState.tiltGas = false
    inputState.tiltBrake = false
    inputState.tiltValue = 0f
  }

  private fun currentDisplayRotation(): Int {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.display?.rotation ?: Surface.ROTATION_90
      } else {
        @Suppress("DEPRECATION")
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        @Suppress("DEPRECATION")
        wm?.defaultDisplay?.rotation ?: Surface.ROTATION_90
      }
    } catch (_: Throwable) {
      Surface.ROTATION_90
    }
  }

  override fun onSensorChanged(event: SensorEvent?) {
    val ev = event ?: return
    if (ev.sensor.type != Sensor.TYPE_ACCELEROMETER || ev.values.size < 3) return

    // In landscape, event.values[1] measures left-right tilt along the long edge of the device
    val rotation = currentDisplayRotation()
    val rawLateral =
      when (rotation) {
        Surface.ROTATION_270 -> -ev.values[1]
        Surface.ROTATION_0 -> ev.values[0]
        Surface.ROTATION_180 -> -ev.values[0]
        else -> ev.values[1]
      }

    // Smooth low-pass filter to remove vibration/hand jitter
    val alpha = 0.22f
    if (!calibrated) {
      filteredAxis = rawLateral
      baselineAxis = rawLateral
      calibrated = true
    } else {
      filteredAxis += (rawLateral - filteredAxis) * alpha
    }

    val delta = filteredAxis - baselineAxis
    val normalized = (delta / MAX_TILT_DELTA).coerceIn(-1f, 1f)
    inputState.tiltValue = normalized
    inputState.tiltGas = delta > DEADZONE
    inputState.tiltBrake = delta < -DEADZONE
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

  companion object {
    const val DEADZONE = 1.05f // ~6 degrees tilt deadzone
    const val MAX_TILT_DELTA = 4.5f // ~26 degrees full tilt
  }
}
