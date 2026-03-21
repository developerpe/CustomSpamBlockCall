package com.example.customspamblockcall.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.customspamblockcall.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel()) {
    val blockedPrefixes by viewModel.blockedPrefixes.collectAsState()
    val persistenceEnabled by viewModel.persistenceEnabled.collectAsState()
    val persistenceCallCount by viewModel.persistenceCallCount.collectAsState()
    val persistenceTimeWindow by viewModel.persistenceTimeWindow.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()

    var prefixInput by remember(blockedPrefixes) { mutableStateOf(blockedPrefixes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Prefixes section
        Text(
            text = "Prefijos bloqueados",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Ingresa los prefijos separados por comas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = prefixInput,
                    onValueChange = { prefixInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("Ej: +34, 900, 800", color = TextDisabled)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = DarkSurfaceElevated,
                        cursorColor = Primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.setBlockedPrefixes(prefixInput) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar prefijos")
                }
            }
        }

        // Persistence section
        Text(
            text = "Regla de persistencia",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingsToggleRow(
                    icon = Icons.Default.Repeat,
                    title = "Permitir llamadas persistentes",
                    description = "Si un número insiste, dejar pasar la llamada",
                    isEnabled = persistenceEnabled,
                    onToggle = viewModel::setPersistenceEnabled
                )

                if (persistenceEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = DarkSurfaceElevated)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Número de intentos: $persistenceCallCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = persistenceCallCount.toFloat(),
                        onValueChange = { viewModel.setPersistenceCallCount(it.toInt()) },
                        valueRange = 2f..10f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = Primary,
                            activeTrackColor = Primary
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Ventana de tiempo: $persistenceTimeWindow minutos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = persistenceTimeWindow.toFloat(),
                        onValueChange = { viewModel.setPersistenceTimeWindow(it.toInt()) },
                        valueRange = 1f..30f,
                        steps = 28,
                        colors = SliderDefaults.colors(
                            thumbColor = Primary,
                            activeTrackColor = Primary
                        )
                    )
                }
            }
        }

        // Notifications section
        Text(
            text = "Notificaciones",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingsToggleRow(
                    icon = Icons.Default.Notifications,
                    title = "Notificaciones de bloqueo",
                    description = "Mostrar notificación cuando se bloquea una llamada",
                    isEnabled = notificationsEnabled,
                    onToggle = viewModel::setNotificationsEnabled
                )
            }
        }

        // App info
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "CustomSpamBlockCall",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Versión 1.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDisabled
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isEnabled) Primary else TextDisabled,
            modifier = Modifier.size(24.dp)
        )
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
        Switch(
            checked = isEnabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Primary,
                checkedTrackColor = Primary.copy(alpha = 0.3f)
            )
        )
    }
}
