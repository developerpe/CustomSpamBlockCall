package com.example.customspamblockcall.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.customspamblockcall.ui.theme.*

@Composable
fun StatsScreen(viewModel: StatsViewModel = viewModel()) {
    val totalBlocked by viewModel.totalBlocked.collectAsState()
    val totalMissed by viewModel.totalMissed.collectAsState()
    val totalReceived by viewModel.totalReceived.collectAsState()
    val blockReasons by viewModel.blockReasons.collectAsState()
    val weeklyData by viewModel.weeklyData.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Estadísticas",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        // Summary cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Block,
                value = "$totalBlocked",
                label = "Bloqueadas",
                color = BlockedRed
            )
            SummaryCard(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.PhoneMissed,
                value = "$totalMissed",
                label = "Perdidas",
                color = MissedOrange
            )
            SummaryCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Call,
                value = "$totalReceived",
                label = "Recibidas",
                color = AllowedGreen
            )
        }

        // Weekly chart
        Text(
            text = "Últimos 7 días",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            if (weeklyData.isNotEmpty()) {
                WeeklyBarChart(
                    data = weeklyData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(16.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sin datos", color = TextDisabled)
                }
            }
        }

        // Block reasons breakdown
        Text(
            text = "Motivos de bloqueo",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            if (blockReasons.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sin datos de bloqueo", color = TextDisabled)
                }
            } else {
                Column(modifier = Modifier.padding(16.dp)) {
                    val total = blockReasons.sumOf { it.count }.coerceAtLeast(1)

                    // Donut chart
                    DonutChart(
                        data = blockReasons.map { it.count.toFloat() },
                        colors = blockReasons.map { reasonColor(it.blockReason) },
                        modifier = Modifier
                            .size(160.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    blockReasons.forEach { reason ->
                        val percentage = (reason.count * 100) / total
                        val label = when (reason.blockReason) {
                            "unregistered" -> "No registrado"
                            "all_blocked" -> "Bloqueo total"
                            "prefix_match" -> "Prefijo bloqueado"
                            else -> reason.blockReason
                        }
                        val color = reasonColor(reason.blockReason)

                        ReasonRow(
                            label = label,
                            count = reason.count,
                            percentage = percentage,
                            color = color
                        )
                        if (reason != blockReasons.last()) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun WeeklyBarChart(data: List<WeeklyData>, modifier: Modifier = Modifier) {
    val maxCount = data.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1

    Canvas(modifier = modifier) {
        val barWidth = size.width / (data.size * 2f)
        val spacing = barWidth
        val chartHeight = size.height - 30f

        data.forEachIndexed { index, item ->
            val x = index * (barWidth + spacing) + spacing / 2
            val barHeight = if (maxCount > 0) (item.count.toFloat() / maxCount) * chartHeight else 0f

            // Bar
            drawRoundRect(
                color = if (item.count > 0) BlockedRed else DarkSurfaceElevated,
                topLeft = Offset(x, chartHeight - barHeight),
                size = Size(barWidth, barHeight.coerceAtLeast(4f)),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Label
            drawContext.canvas.nativeCanvas.apply {
                drawText(
                    item.dayLabel,
                    x + barWidth / 2,
                    size.height,
                    android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#B0B0B0")
                        textSize = 28f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isAntiAlias = true
                    }
                )
            }

            // Count on top of bar
            if (item.count > 0) {
                drawContext.canvas.nativeCanvas.apply {
                    drawText(
                        "${item.count}",
                        x + barWidth / 2,
                        chartHeight - barHeight - 8f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.parseColor("#E1E1E1")
                            textSize = 24f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isAntiAlias = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutChart(
    data: List<Float>,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val total = data.sum().coerceAtLeast(1f)
        var startAngle = -90f
        val strokeWidth = 32f
        val radius = (minOf(size.width, size.height) - strokeWidth) / 2
        val center = Offset(size.width / 2, size.height / 2)

        data.forEachIndexed { index, value ->
            val sweep = (value / total) * 360f
            drawArc(
                color = colors.getOrElse(index) { Primary },
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun ReasonRow(label: String, count: Int, percentage: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "$percentage%",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

private fun reasonColor(reason: String): Color {
    return when (reason) {
        "unregistered" -> BlockedRed
        "all_blocked" -> MissedOrange
        "prefix_match" -> WarningYellow
        else -> Primary
    }
}
