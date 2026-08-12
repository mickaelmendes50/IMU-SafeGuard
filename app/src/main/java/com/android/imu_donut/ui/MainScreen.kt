package com.android.imu_donut.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.imu_donut.AlarmState
import com.android.imu_donut.SensorData
import com.android.imu_donut.ui.components.*
import com.android.imu_donut.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    alarmState: AlarmState,
    isMqttConnected: Boolean,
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
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "IMU SAFEGUARD",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Slate100
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Slate900
                )
            )
        },
        containerColor = Slate900
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Service status pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isImuConnected) "✅ Conectado ao Serviço AOSP imu_donut" else "⚠️ Desconectado do Serviço AOSP",
                    fontSize = 11.sp,
                    color = if (isImuConnected) GreenSafe else Color(0xFFF59E0B),
                    fontWeight = FontWeight.Bold
                )
            }

            // Security Header Card
            SecurityHeaderCard(
                alarmState = alarmState,
                isMqttConnected = isMqttConnected,
                lastViolationCause = lastViolationCause,
                onArmDisarmClick = onArmDisarmClick
            )

            // Realtime Telemetry Graph (Compose Canvas)
            RealtimeGraphCanvas(
                pitchData = pitchHistory,
                rollData = rollHistory,
                yawData = yawHistory
            )

            // Orientation Readout Card
            OrientationCard(
                pitch = pitch,
                roll = roll,
                yaw = yaw
            )

            // Raw Sensor Metrics Card
            SensorMetricsCard(sensorData = sensorData)

            // Calibration Actions Card
            CalibrationCard(
                onCalibrateAccel = onCalibrateAccel,
                onCalibrateGyro = onCalibrateGyro,
                onCalibrateMag = onCalibrateMag,
                onResetCalibration = onResetCalibration
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
