package com.tabremote.hid

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.roundToInt

class AirMouseController(
    context: Context,
    private val onPointerDelta: (dx: Int, dy: Int) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    var isEnabled: Boolean = false
        private set

    var sensitivity: Float = 26f

    fun isAvailable(): Boolean = gyroSensor != null

    fun setActive(enable: Boolean): Boolean {
        val sensor = gyroSensor ?: return false
        if (enable && !isEnabled) {
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            isEnabled = true
        } else if (!enable && isEnabled) {
            sensorManager.unregisterListener(this)
            isEnabled = false
        }
        return true
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isEnabled || event.sensor.type != Sensor.TYPE_GYROSCOPE) return

        val rotX = event.values[0]
        val rotZ = event.values[2]

        val filteredZ = if (abs(rotZ) < 0.03f) 0f else rotZ
        val filteredX = if (abs(rotX) < 0.03f) 0f else rotX

        val dx = (-filteredZ * sensitivity).roundToInt()
        val dy = (-filteredX * sensitivity).roundToInt()

        if (dx != 0 || dy != 0) {
            onPointerDelta(dx, dy)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
