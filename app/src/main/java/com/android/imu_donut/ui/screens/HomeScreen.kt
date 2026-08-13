package com.android.imu_donut.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.imu_donut.domain.AlarmState
import com.android.imu_donut.ui.components.SecurityHeaderCard
import com.android.imu_donut.ui.theme.*

@Composable
fun HomeScreen(
    alarmState: AlarmState,
    isMqttConnected: Boolean,
    brokerName: String = "hivemq.com",
    isImuConnected: Boolean,
    lastViolationCause: String?,
    onArmDisarmClick: () -> Unit,
    onOpenTelemetryClick: () -> Unit,
    onOpenOrientationClick: () -> Unit,
    onOpenSensorsClick: () -> Unit,
    onOpenCalibrationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Service status indicator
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

        // Side-by-Side Row: SafeGuard Card (Left) + Monitoring Central Card (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left Card: IMU SafeGuard Security System
            SecurityHeaderCard(
                alarmState = alarmState,
                isMqttConnected = isMqttConnected,
                brokerName = brokerName,
                lastViolationCause = lastViolationCause,
                onArmDisarmClick = onArmDisarmClick,
                modifier = Modifier.weight(1f)
            )

            // Right Card: Monitoring & Utility Central
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Slate800)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "📊 CENTRAL DE MONITORAMENTO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate400,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    NavMenuButton(
                        text = "📈 Telemetria (Gráfico)",
                        onClick = onOpenTelemetryClick,
                        color = CyanActive
                    )

                    NavMenuButton(
                        text = "🧭 Orientação Spacial",
                        onClick = onOpenOrientationClick,
                        color = PitchOrange
                    )

                    NavMenuButton(
                        text = "📡 Sensores 9-DOF",
                        onClick = onOpenSensorsClick,
                        color = RollGreen
                    )

                    NavMenuButton(
                        text = "⚙️ Calibração de Eixos",
                        onClick = onOpenCalibrationClick,
                        color = Slate300
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun NavMenuButton(
    text: String,
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
