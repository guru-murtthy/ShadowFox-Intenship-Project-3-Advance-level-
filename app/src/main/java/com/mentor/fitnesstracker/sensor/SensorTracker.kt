package com.mentor.fitnesstracker.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SensorTracker(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val stepCounter: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val _accelerometerData = MutableStateFlow(floatArrayOf(0f, 0f, 0f))
    val accelerometerData: StateFlow<FloatArray> = _accelerometerData

    private val _gyroscopeData = MutableStateFlow(floatArrayOf(0f, 0f, 0f))
    val gyroscopeData: StateFlow<FloatArray> = _gyroscopeData

    private val _stepCountData = MutableStateFlow(0)
    val stepCountData: StateFlow<Int> = _stepCountData

    // Sensor availability check flags
    val isAccelerometerAvailable = accelerometer != null
    val isGyroscopeAvailable = gyroscope != null
    val isStepCounterAvailable = stepCounter != null

    private var initialStepCount = -1

    /**
     * Start listening to available sensors.
     * Resets session steps tracker.
     */
    fun startTracking() {
        initialStepCount = -1
        
        if (isAccelerometerAvailable) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        } else {
            Log.w("SensorTracker", "Accelerometer not available.")
        }

        if (isGyroscopeAvailable) {
            sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_UI)
        } else {
            Log.w("SensorTracker", "Gyroscope not available.")
        }

        if (isStepCounterAvailable) {
            sensorManager.registerListener(this, stepCounter, SensorManager.SENSOR_DELAY_UI)
        } else {
            Log.w("SensorTracker", "Step Counter not available.")
        }
    }

    /**
     * Stop listening to all sensors to prevent battery drain.
     */
    fun stopTracking() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                _accelerometerData.value = event.values.clone()
            }
            Sensor.TYPE_GYROSCOPE -> {
                _gyroscopeData.value = event.values.clone()
            }
            Sensor.TYPE_STEP_COUNTER -> {
                val totalSteps = event.values[0].toInt()
                if (initialStepCount == -1) {
                    initialStepCount = totalSteps
                }
                // Steps taken in this tracking session
                val sessionSteps = totalSteps - initialStepCount
                _stepCountData.value = maxOf(0, sessionSteps)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not required for basic tracking
    }
}
