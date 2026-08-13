package com.android.imu_donut

import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.imu_donut.ui.MainScreen
import com.android.imu_donut.ui.theme.IMUSafeGuardTheme
import com.android.imu_donut.viewmodel.SensorsViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SensorsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            window.statusBarColor = android.graphics.Color.TRANSPARENT
        }

        viewModel.onShowToast = { msg ->
            runOnUiThread {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.initialize(this)

        setContent {
            val alarmState by viewModel.alarmState.collectAsStateWithLifecycle()
            val isMqttConnected by viewModel.isMqttConnected.collectAsStateWithLifecycle()
            val activeBrokerName by viewModel.activeBrokerName.collectAsStateWithLifecycle()
            val isImuConnected by viewModel.isImuConnected.collectAsStateWithLifecycle()
            val lastViolationCause by viewModel.lastViolationCause.collectAsStateWithLifecycle()

            val pitch by viewModel.currentPitch.collectAsStateWithLifecycle()
            val roll by viewModel.currentRoll.collectAsStateWithLifecycle()
            val yaw by viewModel.currentYaw.collectAsStateWithLifecycle()

            val sensorData by viewModel.currentSensorData.collectAsStateWithLifecycle()

            val pitchHistory by viewModel.pitchHistory.collectAsStateWithLifecycle()
            val rollHistory by viewModel.rollHistory.collectAsStateWithLifecycle()
            val yawHistory by viewModel.yawHistory.collectAsStateWithLifecycle()

            IMUSafeGuardTheme {
                MainScreen(
                    alarmState = alarmState,
                    isMqttConnected = isMqttConnected,
                    brokerName = activeBrokerName,
                    isImuConnected = isImuConnected,
                    lastViolationCause = lastViolationCause,
                    pitch = pitch,
                    roll = roll,
                    yaw = yaw,
                    sensorData = sensorData,
                    pitchHistory = pitchHistory,
                    rollHistory = rollHistory,
                    yawHistory = yawHistory,
                    onArmDisarmClick = { viewModel.toggleAlarmState() },
                    onCalibrateAccel = { viewModel.calibrateAccel() },
                    onCalibrateGyro = { viewModel.calibrateGyro() },
                    onCalibrateMag = { viewModel.calibrateMag() },
                    onResetCalibration = { viewModel.resetCalibration() }
                )
            }
        }
    }
}
