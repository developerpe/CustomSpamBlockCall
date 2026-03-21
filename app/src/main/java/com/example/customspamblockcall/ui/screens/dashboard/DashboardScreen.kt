package com.example.customspamblockcall.ui.screens.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PhoneMissed
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.customspamblockcall.ui.theme.*

@Composable
fun DashboardScreen(
    onNavigateToBlocklist: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel()
) {
    val blockUnregistered by viewModel.blockUnregistered.collectAsState()
    val blockAll by viewModel.blockAll.collectAsState()
    val blockByPrefix by viewModel.blockByPrefix.collectAsState()
    val blockedToday by viewModel.blockedToday.collectAsState()
    val missedToday by viewModel.missedToday.collectAsState()
    val totalBlocked by viewModel.totalBlocked.collectAsState()

    val isAnyActive = blockUnregistered || blockAll || blockByPrefix

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 100.dp)
    ) {
        // Shield status header
        ShieldStatus(isActive = isAnyActive, blockedToday = blockedToday)

        Spacer(modifier = Modifier.height(24.dp))

        // Stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Hoy",
                value = "$blockedToday",
                subtitle = "bloqueadas",
                color = BlockedRed
            )
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Perdidas",
                value = "$missedToday",
                subtitle = "hoy",
                color = MissedOrange
            )
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Total",
                value = "$totalBlocked",
                subtitle = "bloqueadas",
                color = Primary
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Modos de bloqueo",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Blocking toggles
        BlockingToggleCard(
            icon = Icons.Default.ContactPhone,
            title = "Contactos no registrados",
            description = "Bloquear llamadas de números que no están en tus contactos",
            isEnabled = blockUnregistered,
            onToggle = viewModel::toggleBlockUnregistered
        )

        Spacer(modifier = Modifier.height(10.dp))

        BlockingToggleCard(
            icon = Icons.Default.CallEnd,
            title = "Todas las llamadas",
            description = "Bloquear todas las llamadas entrantes",
            isEnabled = blockAll,
            onToggle = viewModel::toggleBlockAll
        )

        Spacer(modifier = Modifier.height(10.dp))

        BlockingToggleCard(
            icon = Icons.Default.Dialpad,
            title = "Por prefijo numérico",
            description = "Bloquear llamadas que empiecen por secuencias específicas",
            isEnabled = blockByPrefix,
            onToggle = viewModel::toggleBlockByPrefix
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Blocklist card
        Card(
            onClick = onNavigateToBlocklist,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BlockedRed.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = "Lista negra",
                        tint = BlockedRed,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lista negra",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Bloquear números o contactos específicos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TextDisabled
                )
            }
        }
    }
}

@Composable
private fun ShieldStatus(isActive: Boolean, blockedToday: Int) {
    val shieldColor by animateColorAsState(
        targetValue = if (isActive) AllowedGreen else TextDisabled,
        label = "shield_color"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(shieldColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Estado del escudo",
                modifier = Modifier.size(52.dp),
                tint = shieldColor
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (isActive) "Protección activa" else "Protección inactiva",
            style = MaterialTheme.typography.titleLarge,
            color = shieldColor
        )

        Text(
            text = if (isActive) "$blockedToday llamadas bloqueadas hoy" else "Activa un modo de bloqueo",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    color: androidx.compose.ui.graphics.Color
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
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = TextDisabled
            )
        }
    }
}

@Composable
private fun BlockingToggleCard(
    icon: ImageVector,
    title: String,
    description: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val cardColor by animateColorAsState(
        targetValue = if (isEnabled) Primary.copy(alpha = 0.1f) else DarkSurface,
        label = "card_color"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isEnabled) Primary else TextDisabled,
        label = "icon_color"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Primary,
                    checkedTrackColor = Primary.copy(alpha = 0.3f),
                    uncheckedThumbColor = TextDisabled,
                    uncheckedTrackColor = DarkSurfaceElevated
                )
            )
        }
    }
}
