package `in`.satishyadav.iscanner.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class DeviceTiltState(
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f
) {
    val isLevel: Boolean
        get() = abs(pitchDegrees) <= LEVEL_TOLERANCE_DEGREES &&
            abs(rollDegrees) <= LEVEL_TOLERANCE_DEGREES

    companion object {
        const val LEVEL_TOLERANCE_DEGREES = 3.5f
    }
}

/**
 * Observes pitch and roll relative to horizontal document plane using
 * Sensor.TYPE_ROTATION_VECTOR with Sensor.TYPE_GRAVITY fallback.
 */
class DeviceLevelSensorObserver(
    private val appContext: Context
) {
    fun observeTilt(): Flow<DeviceTiltState> = callbackFlow {
        val sensorManager = appContext.getSystemService(SensorManager::class.java)
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val activeSensor = rotationSensor ?: gravitySensor
        if (sensorManager == null || activeSensor == null) {
            trySend(DeviceTiltState())
            awaitClose { }
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val tilt = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        // orientationAngles[1] = pitch (rad), orientationAngles[2] = roll (rad)
                        val pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                        val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
                        DeviceTiltState(
                            pitchDegrees = pitchDeg.coerceIn(-45f, 45f),
                            rollDegrees = rollDeg.coerceIn(-45f, 45f)
                        )
                    }

                    else -> {
                        val gx = event.values[0]
                        val gy = event.values[1]
                        val gz = event.values[2]
                        val norm = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(0.01f)
                        val pitchDeg = Math.toDegrees(atan2(gy.toDouble(), gz.toDouble())).toFloat()
                        val rollDeg = Math.toDegrees(atan2(-gx.toDouble(), norm.toDouble())).toFloat()
                        DeviceTiltState(
                            pitchDegrees = pitchDeg.coerceIn(-45f, 45f),
                            rollDegrees = rollDeg.coerceIn(-45f, 45f)
                        )
                    }
                }
                trySend(tilt)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, activeSensor, SensorManager.SENSOR_DELAY_UI)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
