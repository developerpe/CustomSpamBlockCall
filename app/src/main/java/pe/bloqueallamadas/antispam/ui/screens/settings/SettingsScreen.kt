package pe.bloqueallamadas.antispam.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.bloqueallamadas.antispam.ui.theme.*
import pe.bloqueallamadas.antispam.util.CsvExporter

@Composable
fun SettingsScreen(
    onNavigateToPrivacy: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val blockedPrefixesList by viewModel.blockedPrefixesList.collectAsStateWithLifecycle()
    val persistenceEnabled by viewModel.persistenceEnabled.collectAsStateWithLifecycle()
    val persistenceCallCount by viewModel.persistenceCallCount.collectAsStateWithLifecycle()
    val persistenceTimeWindow by viewModel.persistenceTimeWindow.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()

    // File picker for restore
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.restoreBackup(it) }
    }

    // Collect export results
    LaunchedEffect(Unit) {
        viewModel.exportResult.collect { uri ->
            if (uri != null) {
                CsvExporter.shareFile(context, uri)
            } else {
                Toast.makeText(context, "Error al exportar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Collect backup results
    LaunchedEffect(Unit) {
        viewModel.backupResult.collect { uri ->
            if (uri != null) {
                val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(shareIntent, "Exportar backup"))
            } else {
                Toast.makeText(context, "Error al crear backup", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Collect restore results
    LaunchedEffect(Unit) {
        viewModel.restoreResult.collect { success ->
            Toast.makeText(
                context,
                if (success) "Configuración restaurada" else "Error al restaurar",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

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

        PrefixesSection(
            prefixes = blockedPrefixesList,
            onAdd = viewModel::addPrefix,
            onRemove = viewModel::removePrefix
        )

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

        // Export section
        Text(
            text = "Exportar datos",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Exportar historial de llamadas a CSV",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.exportCsv("todas") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                    ) {
                        Text("Todas", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { viewModel.exportCsv("blocked") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BlockedRed)
                    ) {
                        Text("Bloqueadas", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Backup section
        Text(
            text = "Backup y restauración",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Guarda o restaura tu configuración",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.createBackup() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AllowedGreen)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup")
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedOrange)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restaurar")
                    }
                }
            }
        }

        // Donations section
        Text(
            text = "Apoyar al desarrollador",
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Si esta app te resulta útil, considera apoyar su desarrollo con una colaboración voluntaria.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                // PayPal
                DonationButton(
                    icon = Icons.Default.Language,
                    label = "PayPal",
                    description = "Enviar colaboración internacional",
                    color = Primary,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://paypal.me/oliversando"))
                        context.startActivity(intent)
                    }
                )

                HorizontalDivider(color = DarkSurfaceElevated)

                Text(
                    text = "Desde Perú",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextDisabled
                )

                // Plin
                DonationOptionWithCopy(
                    icon = Icons.Default.PhoneAndroid,
                    label = "Plin",
                    number = "960690766",
                    color = AllowedGreen,
                    context = context
                )
            }
        }

        // Privacy policy
        Card(
            onClick = onNavigateToPrivacy,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.PrivacyTip,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "Política de privacidad",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TextDisabled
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

@Composable
private fun DonationButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    description: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(text = description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun DonationOptionWithCopy(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    number: String,
    color: androidx.compose.ui.graphics.Color,
    context: Context
) {
    Card(
        onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, number.replace(" ", "")))
            Toast.makeText(context, "Número de $label copiado", Toast.LENGTH_SHORT).show()
        },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(text = number, style = MaterialTheme.typography.bodyLarge, color = color, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar", tint = TextDisabled, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PrefixesSection(
    prefixes: List<String>,
    onAdd: (String) -> AddPrefixResult,
    onRemove: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    fun tryAdd() {
        if (draft.isBlank()) return
        when (onAdd(draft)) {
            AddPrefixResult.Success -> draft = ""
            AddPrefixResult.Invalid ->
                Toast.makeText(context, "Prefijo inválido (solo dígitos, opcional +)", Toast.LENGTH_SHORT).show()
            AddPrefixResult.Duplicate ->
                Toast.makeText(context, "Ese prefijo ya existe", Toast.LENGTH_SHORT).show()
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Añade prefijos a bloquear. Cualquier llamada cuyo número comience con uno de ellos será rechazada.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ej: +51, 0800, 900", color = TextDisabled) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { tryAdd() }),
                trailingIcon = {
                    IconButton(onClick = { tryAdd() }) {
                        Icon(Icons.Default.Add, contentDescription = "Añadir prefijo", tint = Primary)
                    }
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

            Spacer(modifier = Modifier.height(16.dp))

            if (prefixes.isEmpty()) {
                Text(
                    text = "Aún no hay prefijos bloqueados",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDisabled
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    prefixes.forEach { prefix ->
                        InputChip(
                            selected = false,
                            onClick = { onRemove(prefix) },
                            label = { Text(prefix) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Eliminar $prefix",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
