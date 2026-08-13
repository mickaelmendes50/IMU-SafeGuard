package com.android.imu_donut.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.android.imu_donut.data.SensorData
import com.android.imu_donut.domain.AlarmState
import com.android.imu_donut.ui.screens.*
import com.android.imu_donut.ui.theme.*

enum class AppScreen {
    SECURITY_HOME,
    TELEMETRY_MONITOR,
    ORIENTATION_MONITOR,
    RAW_SENSORS,
    CALIBRATION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    alarmState: AlarmState,
    isMqttConnected: Boolean,
    brokerName: String = "hivemq.com",
    isImuConnected: Boolean,
    lastViolationCause: String?,
    pitch: Float,
    roll: Float,
    yaw: Float,
    sensorData: SensorData?,
    pitchHistory: List<Float>,
    rollHistory: List<Float>,
    yawHistory: List<Float>,
    onArmDisarmClick: () -> Unit,
    onCalibrateAccel: () -> Unit,
    onCalibrateGyro: () -> Unit,
    onCalibrateMag: () -> Unit,
    onResetCalibration: () -> Unit
) {
    var currentScreen by remember { mutableStateOf(AppScreen.SECURITY_HOME) }

    // Intercept physical / system back button gestures to return to SECURITY_HOME instead of exiting app
    BackHandler(enabled = currentScreen != AppScreen.SECURITY_HOME) {
        currentScreen = AppScreen.SECURITY_HOME
    }

    val topBarTitle = when (currentScreen) {
        AppScreen.SECURITY_HOME -> "IMU SAFEGUARD"
        AppScreen.TELEMETRY_MONITOR -> "MONITOR DE TELEMETRIA"
        AppScreen.ORIENTATION_MONITOR -> "MONITOR DE ORIENTAÇÃO"
        AppScreen.RAW_SENSORS -> "SENSORES BRUTOS (9-DOF)"
        AppScreen.CALIBRATION -> "CALIBRAÇÃO DE SENSORES"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = topBarTitle,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Slate100
                    )
                },
                navigationIcon = {
                    if (currentScreen != AppScreen.SECURITY_HOME) {
                        IconButton(onClick = { currentScreen = AppScreen.SECURITY_HOME }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar para tela inicial",
                                tint = Slate100
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Slate900
                )
            )
        },
        containerColor = Slate900
    ) { innerPadding ->
        when (currentScreen) {
            AppScreen.SECURITY_HOME -> {
                HomeScreen(
                    alarmState = alarmState,
                    isMqttConnected = isMqttConnected,
                    brokerName = brokerName,
                    isImuConnected = isImuConnected,
                    lastViolationCause = lastViolationCause,
                    onArmDisarmClick = onArmDisarmClick,
                    onOpenTelemetryClick = { currentScreen = AppScreen.TELEMETRY_MONITOR },
                    onOpenOrientationClick = { currentScreen = AppScreen.ORIENTATION_MONITOR },
                    onOpenSensorsClick = { currentScreen = AppScreen.RAW_SENSORS },
                    onOpenCalibrationClick = { currentScreen = AppScreen.CALIBRATION },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AppScreen.TELEMETRY_MONITOR -> {
                TelemetryMonitorScreen(
                    pitch = pitch,
                    roll = roll,
                    yaw = yaw,
                    pitchHistory = pitchHistory,
                    rollHistory = rollHistory,
                    yawHistory = yawHistory,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AppScreen.ORIENTATION_MONITOR -> {
                OrientationMonitorScreen(
                    pitch = pitch,
                    roll = roll,
                    yaw = yaw,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AppScreen.RAW_SENSORS -> {
                RawSensorsScreen(
                    sensorData = sensorData,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AppScreen.CALIBRATION -> {
                CalibrationScreen(
                    onCalibrateAccel = onCalibrateAccel,
                    onCalibrateGyro = onCalibrateGyro,
                    onCalibrateMag = onCalibrateMag,
                    onResetCalibration = onResetCalibration,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
