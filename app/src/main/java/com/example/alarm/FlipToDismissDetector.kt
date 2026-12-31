package com.example.alarm

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Pure state machine that triggers dismiss ONLY after a genuine flip motion
 * from face-up (or tilted upward) to flat face-down.
 *
 * Starting while already face-down leaves the state machine disarmed indefinitely,
 * so the alarm keeps ringing until the user actually turns it face-up and back down
 * (or uses another dismiss control).
 */
internal class FlipMotionStateMachine(
    private val armCosZThreshold: Float = 0.30f,
    private val faceDownCosZThreshold: Float = -0.72f,
    private val armHoldMs: Long = 200L,
    private val faceDownHoldMs: Long = 300L,
    private val minRingDurationMs: Long = 800L
) {
    private var startedAtMs: Long = 0L
    private var armed: Boolean = false
    private var armStartMs: Long? = null
    private var faceDownStartMs: Long? = null
    private var triggered: Boolean = false

    fun reset(nowMs: Long) {
        startedAtMs = nowMs
        armed = false
        armStartMs = null
        faceDownStartMs = null
        triggered = false
    }

    /**
     * Feeds a normalized gravity Z component ([cosZ] in -1f..1f, where +1 is face-up
     * and -1 is face-down). Returns true exactly once when a valid flip-to-face-down
     * motion completes.
     */
    fun onSample(cosZ: Float, nowMs: Long): Boolean {
        if (triggered) return false

        if (!armed) {
            if (cosZ >= armCosZThreshold) {
                val start = armStartMs ?: nowMs.also { armStartMs = it }
                if (nowMs - start >= armHoldMs) {
                    armed = true
                    faceDownStartMs = null
                }
            } else {
                armStartMs = null
            }
            return false
        }

        if (nowMs - startedAtMs < minRingDurationMs) {
            faceDownStartMs = null
            return false
        }

        if (cosZ <= faceDownCosZThreshold) {
            val start = faceDownStartMs ?: nowMs.also { faceDownStartMs = it }
            if (nowMs - start >= faceDownHoldMs) {
                triggered = true
                return true
            }
        } else {
            faceDownStartMs = null
        }
        return false
    }
}

/**
 * Monitors device orientation relative to gravity while an alarm is ringing.
 * Prefers [Sensor.TYPE_GRAVITY] (rejects motor vibration noise) and falls back to
 * [Sensor.TYPE_ACCELEROMETER] with a time-constant low-pass filter.
 */
class FlipToDismissDetector(context: Context) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gravitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelerometerSensor: Sensor? =
        if (gravitySensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
    private val activeSensor: Sensor? = gravitySensor ?: accelerometerSensor
    private val isGravitySensor: Boolean = gravitySensor != null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val stateMachine = FlipMotionStateMachine()

    private var isListening = false
    private var onFlipFaceDown: (() -> Unit)? = null

    // Low-pass filter state used only for raw accelerometer fallback
    private var hasFilteredSample = false
    private var filteredX = 0f
    private var filteredY = 0f
    private var filteredZ = 0f
    private var lastEventMs = 0L

    fun start(onFlipFaceDown: () -> Unit): Boolean {
        stop()
        val sensor = activeSensor ?: return false
        val sm = sensorManager ?: return false

        this.onFlipFaceDown = onFlipFaceDown
        hasFilteredSample = false
        lastEventMs = 0L
        stateMachine.reset(SystemClock.elapsedRealtime())

        val registered = runCatching {
            sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI, mainHandler)
        }.getOrDefault(false)

        isListening = registered
        if (!registered) {
            this.onFlipFaceDown = null
        }
        return registered
    }

    fun stop() {
        if (isListening) {
            runCatching { sensorManager?.unregisterListener(this) }
            isListening = false
        }
        onFlipFaceDown = null
        hasFilteredSample = false
        lastEventMs = 0L
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isListening || event == null || event.values.size < 3) return

        val nowMs = SystemClock.elapsedRealtime()
        val rawX = event.values[0]
        val rawY = event.values[1]
        val rawZ = event.values[2]

        val gx: Float
        val gy: Float
        val gz: Float
        if (isGravitySensor) {
            gx = rawX
            gy = rawY
            gz = rawZ
        } else {
            if (!hasFilteredSample) {
                filteredX = rawX
                filteredY = rawY
                filteredZ = rawZ
                hasFilteredSample = true
                lastEventMs = nowMs
            } else {
                val dtSec = ((nowMs - lastEventMs).coerceIn(1L, 500L)) / 1000f
                val alpha = exp(-dtSec / FILTER_TAU_SEC)
                filteredX = alpha * filteredX + (1f - alpha) * rawX
                filteredY = alpha * filteredY + (1f - alpha) * rawY
                filteredZ = alpha * filteredZ + (1f - alpha) * rawZ
                lastEventMs = nowMs
            }
            gx = filteredX
            gy = filteredY
            gz = filteredZ
        }

        val norm = sqrt(gx * gx + gy * gy + gz * gz)
        // Ignore transient free-fall or violent shakes where total vector deviates far from 1g
        if (norm < MIN_GRAVITY_NORM || norm > MAX_GRAVITY_NORM) return

        val cosZ = (gz / norm).coerceIn(-1f, 1f)
        if (stateMachine.onSample(cosZ, nowMs)) {
            val callback = onFlipFaceDown
            stop()
            callback?.invoke()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val FILTER_TAU_SEC = 0.12f
        private const val MIN_GRAVITY_NORM = 6.5f
        private const val MAX_GRAVITY_NORM = 13.5f
    }
}
