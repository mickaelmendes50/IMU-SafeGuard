package com.android.imu_donut.ui.components

import androidx.compose.foundation.background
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
import com.android.imu_donut.AlarmState
import com.android.imu_donut.ui.theme.*

@Composable
fun SecurityHeaderCard(
    alarmState: AlarmState,
    isMqttConnected: Boolean,
    lastViolationCause: String?,
    onArmDisarmClick: () -> Unit,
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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🛡️ IMU SAFEGUARD - SEGURANÇA DE ATIVOS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Alarm Status Badge
            val (statusText, statusColor) = when (alarmState) {
                AlarmState.DESARMADO -> "🛡️ DESARMADO" to GreenSafe
                AlarmState.ARMADO -> "🔒 ARMADO (VIGILÂNCIA ATIVA)" to CyanActive
                AlarmState.ALARMADO -> "🚨 ALARME DISPARADO!" to RedAlarm
            }

            Text(
                text = statusText,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = statusColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            // MQTT Connection Status
            val mqttText = if (isMqttConnected) "🌐 MQTT: Conectado (broker.hivemq.com)" else "⚠️ MQTT: Desconectado"
            val mqttColor = if (isMqttConnected) GreenSafe else Color(0xFFF59E0B)

            Text(
                text = mqttText,
                fontSize = 11.sp,
                color = mqttColor
            )

            // Intrusion Alert Banner if ALARMED
            if (alarmState == AlarmState.ALARMADO && !lastViolationCause.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RedAlarmDark, shape = RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚠️ VIOLAÇÃO: $lastViolationCause",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Button
            val (btnText, btnColor) = when (alarmState) {
                AlarmState.DESARMADO -> "🔒 ARMAR ALARME" to BlueArm
                AlarmState.ARMADO -> "🔓 DESARMAR ALARME" to Slate700
                AlarmState.ALARMADO -> "🔕 SILENCIAR / DESARMAR" to RedAlarmDark
            }

            Button(
                onClick = onArmDisarmClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = btnColor)
            ) {
                Text(
                    text = btnText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
