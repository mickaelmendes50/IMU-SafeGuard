package com.android.imu_donut.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.imu_donut.ui.components.OrientationCard

@Composable
fun OrientationMonitorScreen(
    pitch: Float,
    roll: Float,
    yaw: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OrientationCard(
            pitch = pitch,
            roll = roll,
            yaw = yaw
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
