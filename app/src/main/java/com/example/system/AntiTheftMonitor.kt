package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Optional accelerometer motion monitor for configurable Anti-Theft Mode.
 * Only logs/alerts on significant sustained movement when armed — NEVER fires
 * annoying alarms on simple screen touches.
 */
class AntiTheftMonitor(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _motionDelta = MutableStateFlow(0f)
    val motionDelta: StateFlow<Float> = _motionDelta.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private var lastMagnitude = SensorManager.GRAVITY_EARTH
    private var lastAlertTime = 0L
    private var sensitivity = 0.65f
    private var onAlertCallback: ((Float) -> Unit)? = null

    fun start(sensitivityValue: Float, onAlert: (Float) -> Unit) {
        sensitivity = sensitivityValue.coerceIn(0.2f, 1.0f)
        onAlertCallback = onAlert
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            _isMonitoring.value = true
        }
    }

    fun updateSensitivity(value: Float) {
        sensitivity = value.coerceIn(0.2f, 1.0f)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        _isMonitoring.value = false
        _motionDelta.value = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt(x * x + y * y + z * z)
        val delta = abs(magnitude - lastMagnitude)
        lastMagnitude = magnitude
        _motionDelta.value = delta

        // Higher sensitivity = lower threshold (min 4.0 m/s^2 to avoid touch false-alarms)
        val threshold = 11.5f - (sensitivity * 7.0f)
        val now = System.currentTimeMillis()
        if (delta > threshold && (now - lastAlertTime) > 12_000L) {
            lastAlertTime = now
            onAlertCallback?.invoke(delta)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
