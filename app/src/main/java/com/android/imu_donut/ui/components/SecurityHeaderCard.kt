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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.imu_donut.domain.AlarmState
import com.android.imu_donut.ui.theme.*

@Composable
fun SecurityHeaderCard(
    alarmState: AlarmState,
    isMqttConnected: Boolean,
    brokerName: String = "hivemq.com",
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
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "🛡️ IMU SAFEGUARD",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate400
            )

            // Large Status Icon (shield / lock / siren) placed ON TOP
            val (iconEmoji, statusText, statusColor) = when (alarmState) {
                AlarmState.DESARMADO -> Triple("🛡️", "DESARMADO", GreenSafe)
                AlarmState.ARMADO -> Triple("🔒", "ARMADO", CyanActive)
                AlarmState.ALARMADO -> Triple("🚨", "ALERTA!", RedAlarm)
            }

            Text(
                text = iconEmoji,
                fontSize = 38.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )

            Text(
                text = statusText,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = statusColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // MQTT Connection Status with active broker name
            val mqttText = if (isMqttConnected) "🌐 MQTT: Conectado ($brokerName)" else "⚠️ MQTT: Desconectado"
            val mqttColor = if (isMqttConnected) GreenSafe else Color(0xFFF59E0B)

            Text(
                text = mqttText,
                fontSize = 10.sp,
                color = mqttColor,
                textAlign = TextAlign.Center
            )

            // Intrusion Alert Banner if ALARMED
            if (alarmState == AlarmState.ALARMADO && !lastViolationCause.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RedAlarmDark, shape = RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚠️ $lastViolationCause",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Button
            val (btnText, btnColor) = when (alarmState) {
                AlarmState.DESARMADO -> "🔒 ARMAR" to BlueArm
                AlarmState.ARMADO -> "🔓 DESARMAR" to Slate700
                AlarmState.ALARMADO -> "🔕 SILENCIAR" to RedAlarmDark
            }

            Button(
                onClick = onArmDisarmClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = btnColor)
            ) {
                Text(
                    text = btnText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
