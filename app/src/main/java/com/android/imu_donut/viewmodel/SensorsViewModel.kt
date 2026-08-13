package com.android.imu_donut.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.imu_donut.data.IMUClient
import com.android.imu_donut.data.MqttManager
import com.android.imu_donut.data.SensorData
import com.android.imu_donut.domain.AlarmState
import com.android.imu_donut.domain.AlarmStateMachine
import com.android.imu_donut.domain.KalmanFilter
import com.android.imu_donut.domain.ViolationMetrics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

class SensorsViewModel : ViewModel() {

    private lateinit var imuClient: IMUClient
    private val alarmStateMachine = AlarmStateMachine()
    private val mqttManager = MqttManager()

    private val pitchKalman = KalmanFilter(Q_angle = 0.001, Q_bias = 0.003, R_angle = 0.1)
    private val rollKalman = KalmanFilter(Q_angle = 0.001, Q_bias = 0.003, R_angle = 0.1)
    private var lastTimestamp = 0L

    // UI Reactive States
    private val _alarmState = MutableStateFlow(AlarmState.DESARMADO)
    val alarmState: StateFlow<AlarmState> = _alarmState.asStateFlow()

    private val _isMqttConnected = MutableStateFlow(false)
    val isMqttConnected: StateFlow<Boolean> = _isMqttConnected.asStateFlow()

    private val _activeBrokerName = MutableStateFlow("hivemq.com")
    val activeBrokerName: StateFlow<String> = _activeBrokerName.asStateFlow()

    private val _isImuConnected = MutableStateFlow(false)
    val isImuConnected: StateFlow<Boolean> = _isImuConnected.asStateFlow()

    private val _lastViolationCause = MutableStateFlow<String?>(null)
    val lastViolationCause: StateFlow<String?> = _lastViolationCause.asStateFlow()

    private val _currentPitch = MutableStateFlow(0f)
    val currentPitch: StateFlow<Float> = _currentPitch.asStateFlow()

    private val _currentRoll = MutableStateFlow(0f)
    val currentRoll: StateFlow<Float> = _currentRoll.asStateFlow()

    private val _currentYaw = MutableStateFlow(0f)
    val currentYaw: StateFlow<Float> = _currentYaw.asStateFlow()

    private val _currentSensorData = MutableStateFlow<SensorData?>(null)
    val currentSensorData: StateFlow<SensorData?> = _currentSensorData.asStateFlow()

    private val _pitchHistory = MutableStateFlow<List<Float>>(emptyList())
    val pitchHistory: StateFlow<List<Float>> = _pitchHistory.asStateFlow()

    private val _rollHistory = MutableStateFlow<List<Float>>(emptyList())
    val rollHistory: StateFlow<List<Float>> = _rollHistory.asStateFlow()

    private val _yawHistory = MutableStateFlow<List<Float>>(emptyList())
    val yawHistory: StateFlow<List<Float>> = _yawHistory.asStateFlow()

    private val maxGraphPoints = 100
    private var latestAx = 0f
    private var latestAy = 0f
    private var latestAz = 1.0f
    private var telemetryTickCounter = 0

    // Callback for UI Toasts
    var onShowToast: ((String) -> Unit)? = null

    fun initialize(context: Context) {
        if (!::imuClient.isInitialized) {
            imuClient = IMUClient(context.applicationContext)
            setupListeners()
            connectToService()
            connectMqtt()
        }
    }

    private fun setupListeners() {
        alarmStateMachine.onStateChangedListener = { newState ->
            _alarmState.value = newState
            mqttManager.publishStatus(newState.name)
        }

        alarmStateMachine.onAlarmTriggeredListener = { metrics ->
            _lastViolationCause.value = metrics.cause
            mqttManager.publishAlert(metrics)
            onShowToast?.invoke("🚨 ALARME DISPARADO: ${metrics.cause}")
        }

        mqttManager.onConnectionStatusChanged = { connected ->
            _isMqttConnected.value = connected
            if (connected) {
                val cleanBroker = mqttManager.activeBrokerUri
                    .replace("tcp://", "")
                    .replace(":1883", "")
                _activeBrokerName.value = cleanBroker
            }
        }

        mqttManager.onCommandReceived = { command ->
            val data = _currentSensorData.value
            val ax = data?.accelX ?: latestAx
            val ay = data?.accelY ?: latestAy
            val az = data?.accelZ ?: if (latestAz != 0f) latestAz else 1.0f

            when (command) {
                "ARM", "ARMADO" -> {
                    alarmStateMachine.arm(
                        _currentPitch.value, _currentRoll.value, _currentYaw.value,
                        ax, ay, az
                    )
                    onShowToast?.invoke("📩 Comando Remoto MQTT: ALARME ARMADO")
                }
                "DISARM", "DESARMADO" -> {
                    alarmStateMachine.disarm()
                    onShowToast?.invoke("📩 Comando Remoto MQTT: ALARME DESARMADO")
                }
            }
        }
    }

    fun toggleAlarmState() {
        val data = _currentSensorData.value
        val ax = data?.accelX ?: latestAx
        val ay = data?.accelY ?: latestAy
        val az = data?.accelZ ?: if (latestAz != 0f) latestAz else 1.0f

        when (alarmStateMachine.state) {
            AlarmState.DESARMADO -> {
                alarmStateMachine.arm(
                    _currentPitch.value, _currentRoll.value, _currentYaw.value,
                    ax, ay, az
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
        viewModelScope.launch {
            imuClient.sensorFlow().collect { data ->
                val currentTime = System.currentTimeMillis()
                val dt = if (lastTimestamp == 0L) 0.016f
                else (currentTime - lastTimestamp) / 1000.0f
                lastTimestamp = currentTime

                _isImuConnected.value = imuClient.isConnected()
                _currentSensorData.value = data

                val (rawPitch, rawRoll) = calculatePitchRoll(data.accelX, data.accelY, data.accelZ)
                val pitch = pitchKalman.update(data.gyroX, rawPitch)
                val roll = rollKalman.update(data.gyroY, rawRoll)
                val yaw = calculateYaw(data.magX, data.magY, data.magZ, pitch, roll)

                _currentPitch.value = pitch
                _currentRoll.value = roll
                _currentYaw.value = yaw

                latestAx = data.accelX
                latestAy = data.accelY
                latestAz = data.accelZ

                // Update Graph History State Lists
                _pitchHistory.value = (_pitchHistory.value + pitch).takeLast(maxGraphPoints)
                _rollHistory.value = (_rollHistory.value + roll).takeLast(maxGraphPoints)
                _yawHistory.value = (_yawHistory.value + yaw).takeLast(maxGraphPoints)

                // Update Security State Machine
                alarmStateMachine.update(
                    pitch, roll, yaw,
                    data.accelX, data.accelY, data.accelZ,
                    data.gyroX, data.gyroY, data.gyroZ
                )

                // Periodic MQTT Telemetry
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

    private var filteredYaw = 0f

    private fun calculateYaw(mx: Float, my: Float, mz: Float, pitch: Float, roll: Float): Float {
        val pitchRad = Math.toRadians(pitch.toDouble())
        val rollRad = Math.toRadians(roll.toDouble())

        val magXcomp = (mx * kotlin.math.cos(pitchRad) + mz * kotlin.math.sin(pitchRad)).toFloat()
        val magYcomp = (my * kotlin.math.cos(rollRad) + mz * kotlin.math.sin(rollRad)).toFloat()

        var rawYaw = Math.toDegrees(atan2(magYcomp.toDouble(), magXcomp.toDouble())).toFloat()
        if (rawYaw < 0) rawYaw += 360f

        // Smooth low-pass filter on Yaw to eliminate indoor electromagnetic jitter
        filteredYaw = if (filteredYaw == 0f) rawYaw else (filteredYaw * 0.90f + rawYaw * 0.10f)
        return filteredYaw
    }

    fun calibrateGyro() {
        viewModelScope.launch {
            onShowToast?.invoke("Mantenha o dispositivo PARADO por 3 segundos...")
            delay(3000)
            imuClient.calibrateGyroscope()
            pitchKalman.reset()
            rollKalman.reset()
            lastTimestamp = 0L
            _pitchHistory.value = emptyList()
            _rollHistory.value = emptyList()
            _yawHistory.value = emptyList()
            onShowToast?.invoke("Giroscópio calibrado!")
        }
    }

    fun calibrateMag() {
        viewModelScope.launch {
            onShowToast?.invoke("Gire o dispositivo em formato de 8...")
            imuClient.calibrateMagnetometer()
            delay(5000)
            onShowToast?.invoke("Magnetômetro calibrado!")
        }
    }

    fun calibrateAccel() {
        viewModelScope.launch {
            onShowToast?.invoke("Mantenha o dispositivo PARADO em uma superfície plana...")
            delay(3000)
            imuClient.calibrateAccelerometer()
            onShowToast?.invoke("Acelerômetro calibrado!")
        }
    }

    fun resetCalibration() {
        viewModelScope.launch {
            onShowToast?.invoke("Resetando todas as calibrações...")
            imuClient.resetCalibration()
            pitchKalman.reset()
            rollKalman.reset()
            lastTimestamp = 0L
            _pitchHistory.value = emptyList()
            _rollHistory.value = emptyList()
            _yawHistory.value = emptyList()
            onShowToast?.invoke("Todas as calibrações resetadas!")
        }
    }

    override fun onCleared() {
        super.onCleared()
        mqttManager.disconnect()
        if (::imuClient.isInitialized) {
            imuClient.unbindService()
        }
    }
}
