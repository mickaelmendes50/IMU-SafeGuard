package com.android.imu_donut.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.imu_donut.ui.theme.*

@Composable
fun RealtimeGraphCanvas(
    pitchData: List<Float>,
    rollData: List<Float>,
    yawData: List<Float>,
    maxPoints: Int = 100,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Slate800)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📈 TELEMETRIA EM TEMPO REAL",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate400
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendItem(label = "Pitch", color = PitchOrange)
                    LegendItem(label = "Roll", color = RollGreen)
                    LegendItem(label = "Yaw", color = YawBlue)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Slate900, shape = RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                val w = size.width
                val h = size.height

                // Draw Horizontal Grid lines (-180, -90, 0, 90, 180, 360)
                val gridColor = Color(0xFF334155)
                for (angle in -180..360 step 90) {
                    val y = h - ((angle + 180f) / 540f * h)
                    if (y in 0f..h) {
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                    }
                }

                // Draw Data Lines
                val xStep = w / maxPoints

                fun drawPathForData(data: List<Float>, color: Color) {
                    if (data.size < 2) return
                    val path = Path()
                    val startX = w - ((data.size - 1) * xStep)
                    val startY = h - ((data.first() + 180f) / 540f * h)
                    path.moveTo(startX, startY.coerceIn(0f, h))

                    for (i in 1 until data.size) {
                        val x = w - ((data.size - 1 - i) * xStep)
                        val y = (h - ((data[i] + 180f) / 540f * h)).coerceIn(0f, h)
                        path.lineTo(x, y)
                    }

                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = 3f)
                    )
                }

                drawPathForData(pitchData, PitchOrange)
                drawPathForData(rollData, RollGreen)
                drawPathForData(yawData, YawBlue)
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, shape = RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 10.sp, color = Slate300, fontWeight = FontWeight.Bold)
    }
}
