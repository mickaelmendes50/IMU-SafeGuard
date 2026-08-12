package com.android.imu_donut

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import kotlinx.coroutines.delay
import kotlin.math.*

class MainActivity : AppCompatActivity() {

    private lateinit var imuClient: IMUClient
    private val df = DecimalFormat("0.0")
    private val df3 = DecimalFormat("0.000")

    // Using YOUR Kalman filters instead of Complementary Filter
    private val pitchKalman = KalmanFilter(Q_angle = 0.001, Q_bias = 0.003, R_angle = 0.1)
    private val rollKalman = KalmanFilter(Q_angle = 0.001, Q_bias = 0.003, R_angle = 0.1)

    private var lastTimestamp = 0L

    // Graph views
    private lateinit var simpleGraph: SimpleGraphView
    private lateinit var graphContainer: FrameLayout
    private lateinit var sensorContainer: LinearLayout
    private lateinit var mainScrollView: ScrollView
    private lateinit var toggleGraphBtn: Button
    private lateinit var exitFullscreenBtn: Button

    private var isGraphShowing = false
    private var isFullscreen = false

    private lateinit var accelXText: TextView
    private lateinit var accelYText: TextView
    private lateinit var accelZText: TextView
    private lateinit var gyroXText: TextView
    private lateinit var gyroYText: TextView
    private lateinit var gyroZText: TextView
    private lateinit var magXText: TextView
    private lateinit var magYText: TextView
    private lateinit var magZText: TextView
    private lateinit var pitchText: TextView
    private lateinit var rollText: TextView
    private lateinit var yawText: TextView
   // private lateinit var compassText: TextView
    private lateinit var statusText: TextView
    private lateinit var calibrateGyroBtn: Button
    private lateinit var calibrateMagBtn: Button
    private lateinit var calibrateAccelBtn: Button
    private lateinit var resetCalibrationBtn: Button

    private lateinit var alarmStateMachine: AlarmStateMachine
    private lateinit var mqttManager: MqttManager

    private lateinit var tvAlarmState: TextView
    private lateinit var tvMqttStatus: TextView
    private lateinit var tvLastViolation: TextView
    private lateinit var btnArmDisarm: Button

    private var latestPitch = 0f
    private var latestRoll = 0f
    private var latestYaw = 0f
    private var latestAx = 0f
    private var latestAy = 0f
    private var latestAz = 0f

    private var telemetryTickCounter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            window.statusBarColor = android.graphics.Color.TRANSPARENT
        }

        alarmStateMachine = AlarmStateMachine()
        mqttManager = MqttManager()

        initializeViews()
        setupSecuritySystem()
        setupButtons()

        imuClient = IMUClient(this)
        connectToService()
        connectMqtt()
    }

    private fun initializeViews() {
        accelXText = findViewById(R.id.accel_x)
        accelYText = findViewById(R.id.accel_y)
        accelZText = findViewById(R.id.accel_z)
        gyroXText = findViewById(R.id.gyro_x)
        gyroYText = findViewById(R.id.gyro_y)
        gyroZText = findViewById(R.id.gyro_z)
        magXText = findViewById(R.id.mag_x)
        magYText = findViewById(R.id.mag_y)
        magZText = findViewById(R.id.mag_z)
        pitchText = findViewById(R.id.pitch_text)
        rollText = findViewById(R.id.roll_text)
        yawText = findViewById(R.id.yaw_text)
        statusText = findViewById(R.id.status)

        tvAlarmState = findViewById(R.id.tv_alarm_state)
        tvMqttStatus = findViewById(R.id.tv_mqtt_status)
        tvLastViolation = findViewById(R.id.tv_last_violation)
        btnArmDisarm = findViewById(R.id.btn_arm_disarm)

        calibrateGyroBtn = findViewById(R.id.btn_calibrate_gyro)
        calibrateMagBtn = findViewById(R.id.btn_calibrate_mag)
        calibrateAccelBtn = findViewById(R.id.btn_calibrate_accel)
        resetCalibrationBtn = findViewById(R.id.btn_reset_calibration)

        simpleGraph = findViewById(R.id.simple_graph)
        graphContainer = findViewById(R.id.graph_container)
        sensorContainer = findViewById(R.id.sensor_container)
        mainScrollView = findViewById(R.id.main_scrollview)
        toggleGraphBtn = findViewById(R.id.btn_toggle_graph)
        exitFullscreenBtn = findViewById(R.id.btn_exit_fullscreen)

        setupGraphToggle()
    }

    private fun setupSecuritySystem() {
        btnArmDisarm.setOnClickListener {
            when (alarmStateMachine.state) {
                AlarmState.DESARMADO -> {
                    alarmStateMachine.arm(
                        latestPitch, latestRoll, latestYaw,
                        latestAx, latestAy, latestAz
                    )
                }
                AlarmState.ARMADO, AlarmState.ALARMADO -> {
                    alarmStateMachine.disarm()
                }
            }
        }

        alarmStateMachine.onStateChangedListener = { newState ->
            runOnUiThread {
                mqttManager.publishStatus(newState.name)
                updateSecurityUI(newState)
            }
        }

        alarmStateMachine.onAlarmTriggeredListener = { metrics ->
            runOnUiThread {
                mqttManager.publishAlert(metrics)
                tvLastViolation.visibility = View.VISIBLE
                tvLastViolation.text = "⚠️ VIOLAÇÃO: ${metrics.cause}"
                Toast.makeText(this, "🚨 ALARME DISPARADO: ${metrics.cause}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateSecurityUI(state: AlarmState) {
        when (state) {
            AlarmState.DESARMADO -> {
                tvAlarmState.text = "🛡️ DESARMADO"
                tvAlarmState.setTextColor(android.graphics.Color.parseColor("#22C55E")) // Green
                btnArmDisarm.text = "🔒 ARMAR ALARME"
                btnArmDisarm.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#3B82F6") // Blue
                )
                tvLastViolation.visibility = View.GONE
            }
            AlarmState.ARMADO -> {
                tvAlarmState.text = "🔒 ARMADO (VIGILÂNCIA ATIVA)"
                tvAlarmState.setTextColor(android.graphics.Color.parseColor("#38BDF8")) // Light Blue
                btnArmDisarm.text = "🔓 DESARMAR ALARME"
                btnArmDisarm.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#64748B") // Slate Gray
                )
                tvLastViolation.visibility = View.GONE
            }
            AlarmState.ALARMADO -> {
                tvAlarmState.text = "🚨 ALARME DISPARADO!"
                tvAlarmState.setTextColor(android.graphics.Color.parseColor("#EF4444")) // Red
                btnArmDisarm.text = "🔕 SILENCIAR / DESARMAR"
                btnArmDisarm.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#DC2626") // Dark Red
                )
            }
        }
    }

    private fun connectMqtt() {
        mqttManager.onConnectionStatusChanged = { connected ->
            runOnUiThread {
                if (connected) {
                    tvMqttStatus.text = "🌐 MQTT: Conectado (broker.hivemq.com)"
                    tvMqttStatus.setTextColor(android.graphics.Color.parseColor("#22C55E"))
                } else {
                    tvMqttStatus.text = "⚠️ MQTT: Desconectado"
                    tvMqttStatus.setTextColor(android.graphics.Color.parseColor("#F59E0B"))
                }
            }
        }

        mqttManager.onCommandReceived = { command ->
            runOnUiThread {
                when (command) {
                    "ARM", "ARMADO" -> {
                        alarmStateMachine.arm(
                            latestPitch, latestRoll, latestYaw,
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

        mqttManager.connect()
    }

    private fun setupGraphToggle() {
        toggleGraphBtn.setOnClickListener {
            if (isFullscreen) {
                exitFullscreen()
            } else if (isGraphShowing) {
                hideGraph()
            } else {
                showGraph()
            }
        }

        exitFullscreenBtn.setOnClickListener {
            exitFullscreen()
        }
    }

    private fun showGraph() {
        isGraphShowing = true
        graphContainer.visibility = View.VISIBLE
        sensorContainer.visibility = View.GONE
        toggleGraphBtn.text = "📉 Hide Graph"
        statusText.visibility = View.GONE
        mainScrollView.post { mainScrollView.fullScroll(ScrollView.FOCUS_UP) }
    }

    private fun hideGraph() {
        isGraphShowing = false
        graphContainer.visibility = View.GONE
        sensorContainer.visibility = View.VISIBLE
        toggleGraphBtn.text = "📈 Show Graph"
        statusText.visibility = View.VISIBLE
    }

    private fun enterFullscreen() {
        isFullscreen = true
        graphContainer.layoutParams.height = FrameLayout.LayoutParams.MATCH_PARENT
        graphContainer.requestLayout()
        exitFullscreenBtn.visibility = View.VISIBLE
        toggleGraphBtn.text = "🔲 Exit Fullscreen"

        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
    }

    private fun exitFullscreen() {
        isFullscreen = false
        graphContainer.layoutParams.height = 500
        graphContainer.requestLayout()
        exitFullscreenBtn.visibility = View.GONE
        toggleGraphBtn.text = "📉 Hide Graph"
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
    }

    private fun setupButtons() {
        calibrateGyroBtn.setOnClickListener { calibrateGyro() }
        calibrateMagBtn.setOnClickListener { calibrateMag() }
        calibrateAccelBtn.setOnClickListener { calibrateAccel() }
        resetCalibrationBtn.setOnClickListener { resetCalibration() }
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

                val clampedDt = dt.coerceIn(0.005f, 0.05f)

                updateSensorDisplays(data)

                // Calculate raw pitch and roll from accelerometer
                val (rawPitch, rawRoll) = calculatePitchRoll(data.accelX, data.accelY, data.accelZ)

                val pitch = pitchKalman.update(data.gyroX, rawPitch)
                val roll = rollKalman.update(data.gyroY, rawRoll)

                // Calculate yaw using magnetometer with tilt compensation
                val yaw = calculateYaw(data.magX, data.magY, data.magZ, pitch, roll)

                latestPitch = pitch
                latestRoll = roll
                latestYaw = yaw
                latestAx = data.accelX
                latestAy = data.accelY
                latestAz = data.accelZ

                // Update Security State Machine
                alarmStateMachine.update(pitch, roll, yaw, data.accelX, data.accelY, data.accelZ)

                // Periodic MQTT Telemetry (approx. every 2 seconds = 40 ticks at 50ms)
                telemetryTickCounter++
                if (telemetryTickCounter >= 40) {
                    telemetryTickCounter = 0
                    mqttManager.publishTelemetry(pitch, roll, yaw)
                }

                updateOrientationDisplays(pitch, roll, yaw)

                // Update graph with all three values
                simpleGraph.addDataPoint(pitch, roll, yaw)

                statusText.text = if (imuClient.isConnected()) "✅ Connected (Kalman)" else "⚠️ Disconnected"
                statusText.setTextColor(android.graphics.Color.GREEN)
            }
        }
    }

    private fun calculatePitchRoll(ax: Float, ay: Float, az: Float): Pair<Float, Float> {
        val norm = sqrt(ax*ax + ay*ay + az*az)
        if (norm < 0.001f) return Pair(0f, 0f)

        val axN = ax / norm
        val ayN = ay / norm
        val azN = az / norm

        val pitch = atan2(-axN.toDouble(), sqrt(ayN*ayN + azN*azN).toDouble()).toFloat() * 180f / PI.toFloat()
        val roll = atan2(ayN.toDouble(), azN.toDouble()).toFloat() * 180f / PI.toFloat()

        return Pair(pitch, roll)
    }

    private fun updateSensorDisplays(data: SensorData) {
        accelXText.text = "X: ${df3.format(data.accelX)} g"
        accelYText.text = "Y: ${df3.format(data.accelY)} g"
        accelZText.text = "Z: ${df3.format(data.accelZ)} g"

        gyroXText.text = "X: ${df3.format(data.gyroX)} °/s"
        gyroYText.text = "Y: ${df3.format(data.gyroY)} °/s"
        gyroZText.text = "Z: ${df3.format(data.gyroZ)} °/s"

        magXText.text = "X: ${df3.format(data.magX)} G"
        magYText.text = "Y: ${df3.format(data.magY)} G"
        magZText.text = "Z: ${df3.format(data.magZ)} G"
    }

    private fun updateOrientationDisplays(pitch: Float, roll: Float, yaw: Float) {
        pitchText.text = "${df.format(pitch)}°"
        rollText.text = "${df.format(roll)}°"
        yawText.text = "${df.format(yaw)}°"
      //  compassText.text = getCompassDirection(yaw)
    }

    private fun calculateYaw(mx: Float, my: Float, mz: Float, pitch: Float, roll: Float): Float {
        val pitchRad = Math.toRadians(pitch.toDouble())
        val rollRad = Math.toRadians(roll.toDouble())

        val magXcomp = (mx * cos(pitchRad) + mz * sin(pitchRad)).toFloat()
        val magYcomp = (my * cos(rollRad) + mz * sin(rollRad)).toFloat()

        var yaw = Math.toDegrees(atan2(magYcomp.toDouble(), magXcomp.toDouble())).toFloat()
        if (yaw < 0) yaw += 360f

        return yaw
    }

//    private fun getCompassDirection(yaw: Float): String {
//        return when {
//            yaw >= 337.5f || yaw < 22.5f -> "N"
//            yaw >= 22.5f && yaw < 67.5f -> "NE"
//            yaw >= 67.5f && yaw < 112.5f -> "E"
//            yaw >= 112.5f && yaw < 157.5f -> "SE"
//            yaw >= 157.5f && yaw < 202.5f -> "S"
//            yaw >= 202.5f && yaw < 247.5f -> "SW"
//            yaw >= 247.5f && yaw < 292.5f -> "W"
//            yaw >= 292.5f && yaw < 337.5f -> "NW"
//            else -> "N"
//        }
//    }

    private fun calibrateGyro() {
        lifecycleScope.launch {
            Toast.makeText(this@MainActivity, "Keep device STILL for 3 seconds...", Toast.LENGTH_LONG).show()
            delay(3000)
            imuClient.calibrateGyroscope()
            // Reset Kalman filters
            pitchKalman.reset()
            rollKalman.reset()
            lastTimestamp = 0L
            simpleGraph.clear()
            Toast.makeText(this@MainActivity, "Gyroscope calibrated! Kalman filters reset.", Toast.LENGTH_SHORT).show()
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
            simpleGraph.clear()
            Toast.makeText(this@MainActivity, "All calibration reset! Kalman filters reset.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mqttManager.disconnect()
        imuClient.unbindService()
    }
}



//
//package com.android.imu_donut
//
//import android.Manifest
//import android.content.pm.PackageManager
//import android.os.Build
//import android.os.Bundle
//import android.view.View
//import android.widget.Button
//import android.widget.FrameLayout
//import android.widget.LinearLayout
//import android.widget.ScrollView
//import android.widget.TextView
//import android.widget.Toast
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import androidx.lifecycle.lifecycleScope
//import kotlinx.coroutines.launch
//import java.text.DecimalFormat
//import kotlinx.coroutines.delay
//import kotlin.math.*
//
//class MainActivity : AppCompatActivity() {
//
//    private lateinit var imuClient: IMUClient
//    private val df = DecimalFormat("0.0")
//    private val df3 = DecimalFormat("0.000")
//
//    private val complementaryFilter = ComplementaryFilter()
//    private var lastTimestamp = 0L
//
//    // Graph views
//    private lateinit var simpleGraph: SimpleGraphView
//    private lateinit var graphContainer: FrameLayout
//    private lateinit var sensorContainer: LinearLayout
//    private lateinit var mainScrollView: ScrollView
//    private lateinit var toggleGraphBtn: Button
//    private lateinit var exitFullscreenBtn: Button
//
//    private var isGraphShowing = false
//    private var isFullscreen = false
//
//    private lateinit var accelXText: TextView
//    private lateinit var accelYText: TextView
//    private lateinit var accelZText: TextView
//    private lateinit var gyroXText: TextView
//    private lateinit var gyroYText: TextView
//    private lateinit var gyroZText: TextView
//    private lateinit var magXText: TextView
//    private lateinit var magYText: TextView
//    private lateinit var magZText: TextView
//    private lateinit var pitchText: TextView
//    private lateinit var rollText: TextView
//    private lateinit var yawText: TextView
//    //private lateinit var compassText: TextView
//    private lateinit var statusText: TextView
//    private lateinit var calibrateGyroBtn: Button
//    private lateinit var calibrateMagBtn: Button
//    private lateinit var calibrateAccelBtn: Button
//    private lateinit var resetCalibrationBtn: Button
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_main)
//
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
//            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
//            window.statusBarColor = android.graphics.Color.TRANSPARENT
//        }
//
//        initializeViews()
//        setupButtons()
//
//        imuClient = IMUClient(this)
//
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
//            if (ContextCompat.checkSelfPermission(this, Manifest.permission.QUERY_ALL_PACKAGES)
//                != PackageManager.PERMISSION_GRANTED) {
//                ActivityCompat.requestPermissions(
//                    this,
//                    arrayOf(Manifest.permission.QUERY_ALL_PACKAGES),
//                    1
//                )
//            } else {
//                connectToService()
//            }
//        } else {
//            connectToService()
//        }
//    }
//
//    private fun initializeViews() {
//        accelXText = findViewById(R.id.accel_x)
//        accelYText = findViewById(R.id.accel_y)
//        accelZText = findViewById(R.id.accel_z)
//        gyroXText = findViewById(R.id.gyro_x)
//        gyroYText = findViewById(R.id.gyro_y)
//        gyroZText = findViewById(R.id.gyro_z)
//        magXText = findViewById(R.id.mag_x)
//        magYText = findViewById(R.id.mag_y)
//        magZText = findViewById(R.id.mag_z)
//        pitchText = findViewById(R.id.pitch_text)
//        rollText = findViewById(R.id.roll_text)
//        yawText = findViewById(R.id.yaw_text)
//       // compassText = findViewById(R.id.compass_text)
//        statusText = findViewById(R.id.status)
//        calibrateGyroBtn = findViewById(R.id.btn_calibrate_gyro)
//        calibrateMagBtn = findViewById(R.id.btn_calibrate_mag)
//        calibrateAccelBtn = findViewById(R.id.btn_calibrate_accel)
//        resetCalibrationBtn = findViewById(R.id.btn_reset_calibration)
//
//        simpleGraph = findViewById(R.id.simple_graph)
//        graphContainer = findViewById(R.id.graph_container)
//        toggleGraphBtn = findViewById(R.id.btn_toggle_graph)
//        exitFullscreenBtn = findViewById(R.id.btn_exit_fullscreen)
//        sensorContainer = findViewById(R.id.sensor_container)
//        mainScrollView = findViewById(R.id.main_scrollview)
//
//        setupGraphToggle()
//    }
//
//    private fun setupGraphToggle() {
//        toggleGraphBtn.setOnClickListener {
//            if (isFullscreen) {
//                // If in fullscreen, exit fullscreen first
//                exitFullscreen()
//            } else if (isGraphShowing) {
//                // Hide graph, show sensor data
//                hideGraph()
//            } else {
//                // Show graph, hide sensor data
//                showGraph()
//            }
//        }
//
//        exitFullscreenBtn.setOnClickListener {
//            exitFullscreen()
//        }
//    }
//
//    private fun showGraph() {
//        isGraphShowing = true
//        graphContainer.visibility = View.VISIBLE
//        sensorContainer.visibility = View.GONE
//        toggleGraphBtn.text = "📉 Hide Graph"
//        statusText.visibility = View.GONE // Hide status too
//
//        // Scroll to top
//        mainScrollView.post {
//            mainScrollView.fullScroll(ScrollView.FOCUS_UP)
//        }
//    }
//
//    private fun hideGraph() {
//        isGraphShowing = false
//        graphContainer.visibility = View.GONE
//        sensorContainer.visibility = View.VISIBLE
//        toggleGraphBtn.text = "📈 Show Graph"
//        statusText.visibility = View.VISIBLE
//    }
//
//    private fun enterFullscreen() {
//        isFullscreen = true
//
//        // Make graph fullscreen
//        graphContainer.layoutParams.height = FrameLayout.LayoutParams.MATCH_PARENT
//        graphContainer.requestLayout()
//
//        // Show exit button
//        exitFullscreenBtn.visibility = View.VISIBLE
//
//        // Change button text
//        toggleGraphBtn.text = "🔲 Exit Fullscreen"
//
//        // Hide system UI for immersive mode
//        window.decorView.systemUiVisibility = (
//                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
//                        or View.SYSTEM_UI_FLAG_FULLSCREEN
//                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
//                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
//                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
//                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
//                )
//    }
//
//    private fun exitFullscreen() {
//        isFullscreen = false
//
//        // Restore graph size
//        graphContainer.layoutParams.height = 500
//        graphContainer.requestLayout()
//
//        // Hide exit button
//        exitFullscreenBtn.visibility = View.GONE
//
//        // Change button text back
//        toggleGraphBtn.text = "📉 Hide Graph"
//
//        // Restore system UI
//        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
//    }
//
//    private fun setupButtons() {
//        calibrateGyroBtn.setOnClickListener { calibrateGyro() }
//        calibrateMagBtn.setOnClickListener { calibrateMag() }
//        calibrateAccelBtn.setOnClickListener { calibrateAccel() }
//        resetCalibrationBtn.setOnClickListener { resetCalibration() }
//    }
//
//    override fun onRequestPermissionsResult(
//        requestCode: Int,
//        permissions: Array<out String>,
//        grantResults: IntArray
//    ) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
//        if (requestCode == 1 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
//            connectToService()
//        } else {
//            Toast.makeText(this, "Permission needed", Toast.LENGTH_LONG).show()
//        }
//    }
//
//    private fun connectToService() {
//        imuClient.bindService()
//        startSensorReading()
//    }
//
//    private fun startSensorReading() {
//        lifecycleScope.launch {
//            imuClient.sensorFlow().collect { data ->
//                val currentTime = System.currentTimeMillis()
//                val dt = if (lastTimestamp == 0L) 0.016f
//                else (currentTime - lastTimestamp) / 1000.0f
//                lastTimestamp = currentTime
//
//                val clampedDt = dt.coerceIn(0.005f, 0.05f)
//
//                updateSensorDisplays(data)
//
//                val (pitch, roll) = complementaryFilter.update(
//                    data.gyroX, data.gyroY,
//                    data.accelX, data.accelY, data.accelZ,
//                    clampedDt
//                )
//
//                val yaw = calculateYaw(data.magX, data.magY, data.magZ, pitch, roll)
//
//                updateOrientationDisplays(pitch, roll, yaw)
//
//                // Update graph with all three values
//                simpleGraph.addDataPoint(pitch, roll, yaw)
//
//                statusText.text = if (imuClient.isConnected()) "✅ Connected" else "⚠️ Disconnected"
//                statusText.setTextColor(android.graphics.Color.GREEN)
//            }
//        }
//    }
//
//    private fun updateSensorDisplays(data: SensorData) {
//        accelXText.text = "X: ${df3.format(data.accelX)} g"
//        accelYText.text = "Y: ${df3.format(data.accelY)} g"
//        accelZText.text = "Z: ${df3.format(data.accelZ)} g"
//
//        gyroXText.text = "X: ${df3.format(data.gyroX)} °/s"
//        gyroYText.text = "Y: ${df3.format(data.gyroY)} °/s"
//        gyroZText.text = "Z: ${df3.format(data.gyroZ)} °/s"
//
//        magXText.text = "X: ${df3.format(data.magX)} G"
//        magYText.text = "Y: ${df3.format(data.magY)} G"
//        magZText.text = "Z: ${df3.format(data.magZ)} G"
//    }
//
//    private fun updateOrientationDisplays(pitch: Float, roll: Float, yaw: Float) {
//        pitchText.text = "${df.format(pitch)}°"
//        rollText.text = "${df.format(roll)}°"
//        yawText.text = "${df.format(yaw)}°"
//     //   compassText.text = getCompassDirection(yaw)
//    }
//
//    private fun calculateYaw(mx: Float, my: Float, mz: Float, pitch: Float, roll: Float): Float {
//        val pitchRad = Math.toRadians(pitch.toDouble())
//        val rollRad = Math.toRadians(roll.toDouble())
//
//        val magXcomp = (mx * cos(pitchRad) + mz * sin(pitchRad)).toFloat()
//        val magYcomp = (my * cos(rollRad) + mz * sin(rollRad)).toFloat()
//
//        var yaw = Math.toDegrees(atan2(magYcomp.toDouble(), magXcomp.toDouble())).toFloat()
//        if (yaw < 0) yaw += 360f
//
//        return yaw
//    }
//
////    private fun getCompassDirection(yaw: Float): String {
////        return when {
////            yaw >= 337.5f || yaw < 22.5f -> "N"
////            yaw >= 22.5f && yaw < 67.5f -> "NE"
////            yaw >= 67.5f && yaw < 112.5f -> "E"
////            yaw >= 112.5f && yaw < 157.5f -> "SE"
////            yaw >= 157.5f && yaw < 202.5f -> "S"
////            yaw >= 202.5f && yaw < 247.5f -> "SW"
////            yaw >= 247.5f && yaw < 292.5f -> "W"
////            yaw >= 292.5f && yaw < 337.5f -> "NW"
////            else -> "N"
////        }
////    }
//
//    private fun calibrateGyro() {
//        lifecycleScope.launch {
//            Toast.makeText(this@MainActivity, "Keep device STILL for 3 seconds...", Toast.LENGTH_LONG).show()
//            delay(3000)
//            imuClient.calibrateGyroscope()
//            complementaryFilter.reset()
//            lastTimestamp = 0L
//            simpleGraph.clear()
//            Toast.makeText(this@MainActivity, "Gyroscope calibrated!", Toast.LENGTH_SHORT).show()
//        }
//    }
//
//    private fun calibrateMag() {
//        lifecycleScope.launch {
//            Toast.makeText(this@MainActivity, "Rotate device in figure-8 pattern...", Toast.LENGTH_LONG).show()
//            imuClient.calibrateMagnetometer()
//            delay(5000)
//            Toast.makeText(this@MainActivity, "Magnetometer calibrated!", Toast.LENGTH_SHORT).show()
//        }
//    }
//
//    private fun calibrateAccel() {
//        lifecycleScope.launch {
//            Toast.makeText(this@MainActivity, "Keep device STILL on a flat surface...", Toast.LENGTH_LONG).show()
//            delay(3000)
//            imuClient.calibrateAccelerometer()
//            Toast.makeText(this@MainActivity, "Accelerometer calibrated!", Toast.LENGTH_SHORT).show()
//        }
//    }
//
//    private fun resetCalibration() {
//        lifecycleScope.launch {
//            Toast.makeText(this@MainActivity, "Resetting all calibration...", Toast.LENGTH_SHORT).show()
//            imuClient.resetCalibration()
//            complementaryFilter.reset()
//            lastTimestamp = 0L
//            simpleGraph.clear()
//            Toast.makeText(this@MainActivity, "All calibration reset!", Toast.LENGTH_SHORT).show()
//        }
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        imuClient.unbindService()
//    }
//}
//
//// Complementary Filter Class
//class ComplementaryFilter {
//    private var pitch = 0.0
//    private var roll = 0.0
//    private val alpha = 0.95
//
//    fun update(gyroX: Float, gyroY: Float,
//               accelX: Float, accelY: Float, accelZ: Float,
//               dt: Float): Pair<Float, Float> {
//
//        pitch += gyroX * dt
//        roll += gyroY * dt
//
//        val norm = sqrt(accelX * accelX + accelY * accelY + accelZ * accelZ)
//        if (norm > 0.001f) {
//            val ax = accelX / norm
//            val ay = accelY / norm
//            val az = accelZ / norm
//
//            val accelPitchRad = atan2(-ax.toDouble(), sqrt((ay * ay + az * az).toDouble()))
//            val accelPitch = (accelPitchRad * 180.0 / PI).toFloat()
//
//            val accelRollRad = atan2(ay.toDouble(), az.toDouble())
//            val accelRoll = (accelRollRad * 180.0 / PI).toFloat()
//
//            pitch = alpha * pitch + (1 - alpha) * accelPitch
//            roll = alpha * roll + (1 - alpha) * accelRoll
//        }
//
//        return Pair(pitch.toFloat(), roll.toFloat())
//    }
//
//    fun reset() {
//        pitch = 0.0
//        roll = 0.0
//    }
//}