package com.example.customspamblockcall.ui.screens.monitor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.customspamblockcall.data.db.entity.BlockedNumberStats
import com.example.customspamblockcall.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MonitorScreen(viewModel: MonitorViewModel = viewModel()) {
    val blockedStats by viewModel.blockedStats.collectAsState()
    val persistenceEnabled by viewModel.persistenceEnabled.collectAsState()
    val persistenceCallCount by viewModel.persistenceCallCount.collectAsState()
    val persistenceTimeWindow by viewModel.persistenceTimeWindow.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Persistence rule config
        item(key = "persistence_header") {
            Text(
                text = "Regla de persistencia",
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary
            )
        }

        item(key = "persistence_card") {
            PersistenceRuleCard(
                enabled = persistenceEnabled,
                callCount = persistenceCallCount,
                timeWindow = persistenceTimeWindow,
                onEnabledChange = viewModel::setPersistenceEnabled,
                onCallCountChange = viewModel::setPersistenceCallCount,
                onTimeWindowChange = viewModel::setPersistenceTimeWindow
            )
        }

        item(key = "numbers_header") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Números bloqueados",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
                Text(
                    text = "${blockedStats.size} números",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextDisabled
                )
            }
        }

        if (blockedStats.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = TextDisabled
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Sin llamadas bloqueadas",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextDisabled
                        )
                    }
                }
            }
        }

        items(
            items = blockedStats,
            key = { it.phoneNumber }
        ) { stat ->
            BlockedNumberCard(stat = stat)
        }
    }
}

@Composable
private fun PersistenceRuleCard(
    enabled: Boolean,
    callCount: Int,
    timeWindow: Int,
    onEnabledChange: (Boolean) -> Unit,
    onCallCountChange: (Int) -> Unit,
    onTimeWindowChange: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) AllowedGreen.copy(alpha = 0.08f) else DarkSurface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Permitir llamadas persistentes",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Si un número llama $callCount veces en $timeWindow min, permitir",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AllowedGreen,
                        checkedTrackColor = AllowedGreen.copy(alpha = 0.3f)
                    )
                )
            }

            if (enabled) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = DarkSurfaceElevated)
                Spacer(modifier = Modifier.height(16.dp))

                // Call count slider
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Repeat,
                        contentDescription = null,
                        tint = AllowedGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Intentos: $callCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.width(100.dp)
                    )
                    Slider(
                        value = callCount.toFloat(),
                        onValueChange = { onCallCountChange(it.toInt()) },
                        valueRange = 2f..10f,
                        steps = 7,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = AllowedGreen,
                            activeTrackColor = AllowedGreen
                        )
                    )
                }

                // Time window slider
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = null,
                        tint = AllowedGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ventana: ${timeWindow}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.width(100.dp)
                    )
                    Slider(
                        value = timeWindow.toFloat(),
                        onValueChange = { onTimeWindowChange(it.toInt()) },
                        valueRange = 1f..30f,
                        steps = 28,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = AllowedGreen,
                            activeTrackColor = AllowedGreen
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedNumberCard(stat: BlockedNumberStats) {
    val dateFormat = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Attempt count badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BlockedRed.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${stat.attemptCount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = BlockedRed,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stat.phoneNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = TextDisabled
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = dateFormat.format(Date(stat.lastAttempt)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = "${stat.attemptCount} intentos",
                style = MaterialTheme.typography.labelMedium,
                color = BlockedRed
            )
        }
    }
}
