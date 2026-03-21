package com.example.customspamblockcall.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import androidx.compose.foundation.lazy.LazyColumn
import com.example.customspamblockcall.data.db.entity.CallLogEntity
import com.example.customspamblockcall.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = viewModel()) {
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val callLogs = viewModel.callLogs.collectAsLazyPagingItems()

    val filters = listOf(
        "all" to "Todas",
        "blocked" to "Bloqueadas",
        "received" to "Recibidas",
        "missed" to "Perdidas"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Filter tabs
        ScrollableTabRow(
            selectedTabIndex = filters.indexOfFirst { it.first == selectedFilter }.coerceAtLeast(0),
            containerColor = Color.Transparent,
            contentColor = Primary,
            edgePadding = 20.dp,
            divider = {},
            indicator = {}
        ) {
            filters.forEach { (key, label) ->
                val isSelected = selectedFilter == key
                Tab(
                    selected = isSelected,
                    onClick = { viewModel.setFilter(key) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) Primary else DarkSurfaceElevated,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color.White else TextSecondary
                        )
                    }
                }
            }
        }

        if (callLogs.itemCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = TextDisabled
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No hay registros",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextDisabled
                    )
                    Text(
                        text = "Las llamadas aparecerán aquí",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextDisabled
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    count = callLogs.itemCount,
                    key = callLogs.itemKey { it.id }
                ) { index ->
                    val item = callLogs[index]
                    if (item != null) {
                        CallLogCard(callLog = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun CallLogCard(callLog: CallLogEntity) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())

    val (icon, color, label) = when (callLog.callType) {
        "blocked" -> Triple(Icons.Default.Block, BlockedRed, "Bloqueada")
        "received" -> Triple(Icons.AutoMirrored.Filled.CallReceived, AllowedGreen, "Recibida")
        "missed" -> Triple(Icons.AutoMirrored.Filled.PhoneMissed, MissedOrange, "Perdida")
        else -> Triple(Icons.Default.Phone, TextSecondary, callLog.callType)
    }

    val reasonText = when (callLog.blockReason) {
        "unregistered" -> "No registrado"
        "all_blocked" -> "Bloqueo total"
        "prefix_match" -> "Prefijo bloqueado"
        "blocklist" -> "Lista negra"
        else -> null
    }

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
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = callLog.contactName ?: callLog.phoneNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (callLog.contactName != null) {
                    Text(
                        text = callLog.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Text(
                    text = dateFormat.format(Date(callLog.timestamp)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDisabled
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = color.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = color
                    )
                }
                if (reasonText != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reasonText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextDisabled
                    )
                }
                if (callLog.callType == "received" && callLog.duration > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatDuration(callLog.duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val min = seconds / 60
    val sec = seconds % 60
    return if (min > 0) "${min}m ${sec}s" else "${sec}s"
}
