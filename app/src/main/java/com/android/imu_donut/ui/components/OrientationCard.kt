package com.android.imu_donut.ui.components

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
import com.android.imu_donut.ui.theme.*
import java.util.Locale

@Composable
fun OrientationCard(
    pitch: Float,
    roll: Float,
    yaw: Float,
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
                text = "🧭 ORIENTAÇÃO ESPACIAL (FUSÃO FUSÃO KALMAN)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                AngleMetric(label = "PITCH", value = pitch, color = PitchOrange)
                AngleMetric(label = "ROLL", value = roll, color = RollGreen)
                AngleMetric(label = "YAW", value = yaw, color = YawBlue)
            }
        }
    }
}

@Composable
private fun AngleMetric(label: String, value: Float, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
        Text(
            text = String.format(Locale.US, "%.1f°", value),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Slate100
        )
    }
}
