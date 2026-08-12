package com.android.imu_donut.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.imu_donut.ui.components.CalibrationCard

@Composable
fun CalibrationScreen(
    onCalibrateAccel: () -> Unit,
    onCalibrateGyro: () -> Unit,
    onCalibrateMag: () -> Unit,
    onResetCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CalibrationCard(
            onCalibrateAccel = onCalibrateAccel,
            onCalibrateGyro = onCalibrateGyro,
            onCalibrateMag = onCalibrateMag,
            onResetCalibration = onResetCalibration
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
