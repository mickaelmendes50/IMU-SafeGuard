package com.android.imu_donut.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.imu_donut.ui.theme.*

@Composable
fun CalibrationCard(
    onCalibrateAccel: () -> Unit,
    onCalibrateGyro: () -> Unit,
    onCalibrateMag: () -> Unit,
    onResetCalibration: () -> Unit,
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
                text = "⚙️ CALIBRAÇÃO NATIVA DOS SENSORES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalibButton(text = "Accel", onClick = onCalibrateAccel, modifier = Modifier.weight(1f))
                CalibButton(text = "Gyro", onClick = onCalibrateGyro, modifier = Modifier.weight(1f))
                CalibButton(text = "Mag", onClick = onCalibrateMag, modifier = Modifier.weight(1f))
                CalibButton(text = "Reset", onClick = onResetCalibration, modifier = Modifier.weight(1f), isReset = true)
            }
        }
    }
}

@Composable
private fun CalibButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isReset: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (isReset) RedAlarm else Slate100
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
