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
 * High-responsiveness gyroscope/gravity observer using TYPE_GAME_ROTATION_VECTOR
 * (zero magnetometer lag) at SENSOR_DELAY_GAME with unbatched delivery.
 */
class DeviceLevelSensorObserver(
    private val appContext: Context
) {
    fun observeTilt(): Flow<DeviceTiltState> = callbackFlow {
        val sensorManager = appContext.getSystemService(SensorManager::class.java)
        val activeSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || activeSensor == null) {
            trySend(DeviceTiltState())
            awaitClose { }
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var smoothedPitch = 0f
        var smoothedRoll = 0f
        var hasSample = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val rawPitch: Float
                val rawRoll: Float
                when (event.sensor.type) {
                    Sensor.TYPE_GAME_ROTATION_VECTOR,
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat().coerceIn(-45f, 45f)
                        rawRoll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat().coerceIn(-45f, 45f)
                        smoothedPitch = rawPitch
                        smoothedRoll = rawRoll
                    }

                    else -> {
                        val gx = event.values[0]
                        val gy = event.values[1]
                        val gz = event.values[2]
                        val norm = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(0.01f)
                        rawPitch = Math.toDegrees(atan2(gy.toDouble(), gz.toDouble())).toFloat().coerceIn(-45f, 45f)
                        rawRoll = Math.toDegrees(atan2(-gx.toDouble(), norm.toDouble())).toFloat().coerceIn(-45f, 45f)
                        if (!hasSample) {
                            smoothedPitch = rawPitch
                            smoothedRoll = rawRoll
                            hasSample = true
                        } else {
                            // Light smoothing for raw accelerometer without perceptible lag
                            smoothedPitch += 0.55f * (rawPitch - smoothedPitch)
                            smoothedRoll += 0.55f * (rawRoll - smoothedRoll)
                        }
                    }
                }
                trySend(DeviceTiltState(pitchDegrees = smoothedPitch, rollDegrees = smoothedRoll))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(
            listener,
            activeSensor,
            SensorManager.SENSOR_DELAY_GAME,
            0
        )

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
