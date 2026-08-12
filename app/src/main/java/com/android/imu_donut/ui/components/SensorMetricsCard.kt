package com.android.imu_donut.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.imu_donut.data.SensorData
import com.android.imu_donut.ui.theme.*
import java.util.Locale

@Composable
fun SensorMetricsCard(
    sensorData: SensorData?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Slate800)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = "📡 SENSORES EMBARCADOS (AIDL 9-DOF)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorColumn(
                    title = "ACCEL (g)",
                    x = sensorData?.accelX ?: 0f,
                    y = sensorData?.accelY ?: 0f,
                    z = sensorData?.accelZ ?: 0f,
                    modifier = Modifier.weight(1f)
                )

                SensorColumn(
                    title = "GYRO (°/s)",
                    x = sensorData?.gyroX ?: 0f,
                    y = sensorData?.gyroY ?: 0f,
                    z = sensorData?.gyroZ ?: 0f,
                    modifier = Modifier.weight(1f)
                )

                SensorColumn(
                    title = "MAG (Gauss)",
                    x = sensorData?.magX ?: 0f,
                    y = sensorData?.magY ?: 0f,
                    z = sensorData?.magZ ?: 0f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SensorColumn(
    title: String,
    x: Float,
    y: Float,
    z: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Slate900, shape = RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Slate300
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = String.format(Locale.US, "X: %.3f", x), fontSize = 10.sp, color = Slate400)
        Text(text = String.format(Locale.US, "Y: %.3f", y), fontSize = 10.sp, color = Slate400)
        Text(text = String.format(Locale.US, "Z: %.3f", z), fontSize = 10.sp, color = Slate400)
    }
}
