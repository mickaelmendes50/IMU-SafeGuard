package com.android.imu_donut.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.imu_donut.ui.components.OrientationCard
import com.android.imu_donut.ui.components.RealtimeGraphCanvas

@Composable
fun TelemetryMonitorScreen(
    pitch: Float,
    roll: Float,
    yaw: Float,
    pitchHistory: List<Float>,
    rollHistory: List<Float>,
    yawHistory: List<Float>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Expanded Realtime Telemetry Graph Canvas (takes maximum height)
        RealtimeGraphCanvas(
            pitchData = pitchHistory,
            rollData = rollHistory,
            yawData = yawHistory,
            maxPoints = 120,
            modifier = Modifier.weight(1f)
        )

        // Live Orientation Angles Summary at bottom
        OrientationCard(
            pitch = pitch,
            roll = roll,
            yaw = yaw
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}
