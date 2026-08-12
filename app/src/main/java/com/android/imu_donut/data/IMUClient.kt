package com.android.imu_donut.data

import android.content.Context
import android.os.IBinder
import android.os.RemoteException
import android.util.Log
import com.android.imu_donut.IIMU
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class IMUClient(private val context: Context) {
    private var imuService: IIMU? = null
    private var isBound = false

    fun bindService() {
        try {
            val serviceManagerClass = Class.forName("android.os.ServiceManager")
            val getServiceMethod = serviceManagerClass.getMethod("getService", String::class.java)
            val binder = getServiceMethod.invoke(null, "imu_donut") as IBinder
            imuService = IIMU.Stub.asInterface(binder)
            isBound = true
            Log.d("IMUClient", "Connected to IMU service via reflection")
        } catch (e: Exception) {
            Log.e("IMUClient", "Failed to connect: ${e.message}")
        }
    }

    fun unbindService() {
        isBound = false
        imuService = null
    }

    fun isConnected(): Boolean = isBound && imuService != null

    fun sensorFlow(): Flow<SensorData> = flow {
        while (true) {
            try {
                imuService?.let { service ->
                    emit(SensorData(
                        accelX = service.accelX,
                        accelY = service.accelY,
                        accelZ = service.accelZ,
                        gyroX = service.gyroX,
                        gyroY = service.gyroY,
                        gyroZ = service.gyroZ,
                        magX = service.magX,
                        magY = service.magY,
                        magZ = service.magZ,
                        timestamp = System.currentTimeMillis()
                    ))
                }
            } catch (e: Exception) {
                Log.e("IMUClient", "Error reading sensors", e)
            }
            delay(50)
        }
    }

    suspend fun calibrateGyroscope() {
        try {
            imuService?.calibrateGyroscope()
            Log.d("IMUClient", "Gyroscope calibrated")
        } catch (e: RemoteException) {
            Log.e("IMUClient", "Failed to calibrate gyroscope", e)
        }
    }

    suspend fun calibrateMagnetometer() {
        try {
            imuService?.calibrateMagnetometer()
            Log.d("IMUClient", "Magnetometer calibrated")
        } catch (e: RemoteException) {
            Log.e("IMUClient", "Failed to calibrate magnetometer", e)
        }
    }

    suspend fun calibrateAccelerometer() {
        try {
            imuService?.calibrateAccelerometer()
            Log.d("IMUClient", "Accelerometer calibrated")
        } catch (e: RemoteException) {
            Log.e("IMUClient", "Failed to calibrate accelerometer", e)
        }
    }

    suspend fun resetCalibration() {
        try {
            imuService?.resetCalibration()
            Log.d("IMUClient", "All calibration reset")
        } catch (e: RemoteException) {
            Log.e("IMUClient", "Failed to reset calibration", e)
        }
    }
}

data class SensorData(
    val accelX: Float, val accelY: Float, val accelZ: Float,
    val gyroX: Float, val gyroY: Float, val gyroZ: Float,
    val magX: Float, val magY: Float, val magZ: Float,
    val timestamp: Long
)
