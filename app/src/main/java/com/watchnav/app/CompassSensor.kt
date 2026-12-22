package com.watchnav.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/** Magnetic heading in degrees, adjusted for the current display rotation. */
class CompassSensor(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val mutableHeading = MutableStateFlow<Int?>(null)
    val heading = mutableHeading.asStateFlow()
    val available get() = sensor != null
    var displayRotation = Surface.ROTATION_0
    private val rotation = FloatArray(9)
    private val adjusted = FloatArray(9)
    private val orientation = FloatArray(3)

    fun start() {
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }
    fun stop() {
        manager.unregisterListener(this)
        mutableHeading.value = null
    }
    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(rotation, event.values)
        val axes = when (displayRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        if (!SensorManager.remapCoordinateSystem(rotation, axes.first, axes.second, adjusted)) return
        SensorManager.getOrientation(adjusted, orientation)
        val degrees = (Math.toDegrees(orientation[0].toDouble()).roundToInt() + 360) % 360
        mutableHeading.value = degrees
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) { }
}
