package com.android.imu_donut

import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.android.imu_donut.data.*
import com.android.imu_donut.domain.*
import com.android.imu_donut.ui.MainScreen
import com.android.imu_donut.ui.theme.IMUSafeGuardTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {

    private lateinit var imuClient: IMUClient
    private lateinit var alarmStateMachine: AlarmStateMachine
    private lateinit var mqttManager: MqttManager

    private val pitchKalman = KalmanFilter(Q_angle = 0.001, Q_bias = 0.003, R_angle = 0.1)
    private val rollKalman = KalmanFilter(Q_angle = 0.001, Q_bias = 0.003, R_angle = 0.1)
    private var lastTimestamp = 0L

    // Compose Reactive States
    private val alarmState = mutableStateOf(AlarmState.DESARMADO)
    private val isMqttConnected = mutableStateOf(false)
    private val isImuConnected = mutableStateOf(false)
    private val lastViolationCause = mutableStateOf<String?>(null)

    private val currentPitch = mutableFloatStateOf(0f)
    private val currentRoll = mutableFloatStateOf(0f)
    private val currentYaw = mutableFloatStateOf(0f)

    private val currentSensorData = mutableStateOf<SensorData?>(null)

    private val pitchHistory = mutableStateListOf<Float>()
    private val rollHistory = mutableStateListOf<Float>()
    private val yawHistory = mutableStateListOf<Float>()
    private val maxGraphPoints = 100

    private var latestAx = 0f
    private var latestAy = 0f
    private var latestAz = 0f
    private var telemetryTickCounter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            window.statusBarColor = android.graphics.Color.TRANSPARENT
        }

        alarmStateMachine = AlarmStateMachine()
        mqttManager = MqttManager()
        imuClient = IMUClient(this)

        setupSecurityListeners()

        setContent {
            IMUSafeGuardTheme {
                MainScreen(
                    alarmState = alarmState.value,
                    isMqttConnected = isMqttConnected.value,
                    isImuConnected = isImuConnected.value,
                    lastViolationCause = lastViolationCause.value,
                    pitch = currentPitch.floatValue,
                    roll = currentRoll.floatValue,
                    yaw = currentYaw.floatValue,
                    sensorData = currentSensorData.value,
                    pitchHistory = pitchHistory,
                    rollHistory = rollHistory,
                    yawHistory = yawHistory,
                    onArmDisarmClick = { toggleAlarmState() },
                    onCalibrateAccel = { calibrateAccel() },
                    onCalibrateGyro = { calibrateGyro() },
                    onCalibrateMag = { calibrateMag() },
                    onResetCalibration = { resetCalibration() }
                )
            }
        }

        connectToService()
        connectMqtt()
    }

    private fun setupSecurityListeners() {
        alarmStateMachine.onStateChangedListener = { newState ->
            alarmState.value = newState
            mqttManager.publishStatus(newState.name)
        }

        alarmStateMachine.onAlarmTriggeredListener = { metrics ->
            lastViolationCause.value = metrics.cause
            mqttManager.publishAlert(metrics)
            runOnUiThread {
                Toast.makeText(this, "🚨 ALARME DISPARADO: ${metrics.cause}", Toast.LENGTH_LONG).show()
            }
        }

        mqttManager.onConnectionStatusChanged = { connected ->
            isMqttConnected.value = connected
        }

        mqttManager.onCommandReceived = { command ->
            runOnUiThread {
                when (command) {
                    "ARM", "ARMADO" -> {
                        alarmStateMachine.arm(
                            currentPitch.floatValue, currentRoll.floatValue, currentYaw.floatValue,
                            latestAx, latestAy, latestAz
                        )
                        Toast.makeText(this, "📩 Comando Remoto MQTT: ALARME ARMADO", Toast.LENGTH_SHORT).show()
                    }
                    "DISARM", "DESARMADO" -> {
                        alarmStateMachine.disarm()
                        Toast.makeText(this, "📩 Comando Remoto MQTT: ALARME DESARMADO", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun toggleAlarmState() {
        when (alarmStateMachine.state) {
            AlarmState.DESARMADO -> {
                alarmStateMachine.arm(
                    currentPitch.floatValue, currentRoll.floatValue, currentYaw.floatValue,
                    latestAx, latestAy, latestAz
                )
            }
            AlarmState.ARMADO, AlarmState.ALARMADO -> {
                alarmStateMachine.disarm()
            }
        }
    }

    private fun connectMqtt() {
        mqttManager.connect()
    }

    private fun connectToService() {
        imuClient.bindService()
        startSensorReading()
    }

    private fun startSensorReading() {
        lifecycleScope.launch {
            imuClient.sensorFlow().collect { data ->
                val currentTime = System.currentTimeMillis()
                val dt = if (lastTimestamp == 0L) 0.016f
                else (currentTime - lastTimestamp) / 1000.0f
                lastTimestamp = currentTime

                isImuConnected.value = imuClient.isConnected()
                currentSensorData.value = data

                val (rawPitch, rawRoll) = calculatePitchRoll(data.accelX, data.accelY, data.accelZ)
                val pitch = pitchKalman.update(data.gyroX, rawPitch)
                val roll = rollKalman.update(data.gyroY, rawRoll)
                val yaw = calculateYaw(data.magX, data.magY, data.magZ, pitch, roll)

                currentPitch.floatValue = pitch
                currentRoll.floatValue = roll
                currentYaw.floatValue = yaw

                latestAx = data.accelX
                latestAy = data.accelY
                latestAz = data.accelZ

                // Update Graph History Lists
                pitchHistory.add(pitch)
                if (pitchHistory.size > maxGraphPoints) pitchHistory.removeAt(0)

                rollHistory.add(roll)
                if (rollHistory.size > maxGraphPoints) rollHistory.removeAt(0)

                yawHistory.add(yaw)
                if (yawHistory.size > maxGraphPoints) yawHistory.removeAt(0)

                // Update Security State Machine with 9-axis motion detection (rotation, sliding acceleration, gyro vibration)
                alarmStateMachine.update(
                    pitch, roll, yaw,
                    data.accelX, data.accelY, data.accelZ,
                    data.gyroX, data.gyroY, data.gyroZ
                )

                // Periodic MQTT Telemetry (approx. every 2 seconds = 40 ticks at 50ms)
                telemetryTickCounter++
                if (telemetryTickCounter >= 40) {
                    telemetryTickCounter = 0
                    mqttManager.publishTelemetry(pitch, roll, yaw)
                }
            }
        }
    }

    private fun calculatePitchRoll(ax: Float, ay: Float, az: Float): Pair<Float, Float> {
        val norm = sqrt(ax * ax + ay * ay + az * az)
        if (norm < 0.001f) return Pair(0f, 0f)

        val axN = ax / norm
        val ayN = ay / norm
        val azN = az / norm

        val pitch = atan2(-axN.toDouble(), sqrt(ayN * ayN + azN * azN).toDouble()).toFloat() * 180f / PI.toFloat()
        val roll = atan2(ayN.toDouble(), azN.toDouble()).toFloat() * 180f / PI.toFloat()

        return Pair(pitch, roll)
    }

    private fun calculateYaw(mx: Float, my: Float, mz: Float, pitch: Float, roll: Float): Float {
        val pitchRad = Math.toRadians(pitch.toDouble())
        val rollRad = Math.toRadians(roll.toDouble())

        val magXcomp = (mx * kotlin.math.cos(pitchRad) + mz * kotlin.math.sin(pitchRad)).toFloat()
        val magYcomp = (my * kotlin.math.cos(rollRad) + mz * kotlin.math.sin(rollRad)).toFloat()

        var yaw = Math.toDegrees(atan2(magYcomp.toDouble(), magXcomp.toDouble())).toFloat()
        if (yaw < 0) yaw += 360f

        return yaw
    }

    private fun calibrateGyro() {
        lifecycleScope.launch {
            Toast.makeText(this@MainActivity, "Keep device STILL for 3 seconds...", Toast.LENGTH_LONG).show()
            delay(3000)
            imuClient.calibrateGyroscope()
            pitchKalman.reset()
            rollKalman.reset()
            lastTimestamp = 0L
            pitchHistory.clear()
            rollHistory.clear()
            yawHistory.clear()
            Toast.makeText(this@MainActivity, "Gyroscope calibrated!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun calibrateMag() {
        lifecycleScope.launch {
            Toast.makeText(this@MainActivity, "Rotate device in figure-8 pattern...", Toast.LENGTH_LONG).show()
            imuClient.calibrateMagnetometer()
            delay(5000)
            Toast.makeText(this@MainActivity, "Magnetometer calibrated!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun calibrateAccel() {
        lifecycleScope.launch {
            Toast.makeText(this@MainActivity, "Keep device STILL on a flat surface...", Toast.LENGTH_LONG).show()
            delay(3000)
            imuClient.calibrateAccelerometer()
            Toast.makeText(this@MainActivity, "Accelerometer calibrated!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetCalibration() {
        lifecycleScope.launch {
            Toast.makeText(this@MainActivity, "Resetting all calibration...", Toast.LENGTH_SHORT).show()
            imuClient.resetCalibration()
            pitchKalman.reset()
            rollKalman.reset()
            lastTimestamp = 0L
            pitchHistory.clear()
            rollHistory.clear()
            yawHistory.clear()
            Toast.makeText(this@MainActivity, "All calibration reset!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mqttManager.disconnect()
        imuClient.unbindService()
    }
}