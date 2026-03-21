package com.example.customspamblockcall.ui.screens.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.customspamblockcall.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        TopAppBar(
            title = { Text("Política de privacidad") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = DarkSurface,
                titleContentColor = TextPrimary,
                navigationIconContentColor = TextPrimary
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PolicySection(
                title = "Información que recopilamos",
                content = "CustomSpamBlockCall recopila y almacena localmente en tu dispositivo:\n\n" +
                    "• Registros de llamadas bloqueadas (número, fecha, motivo del bloqueo)\n" +
                    "• Configuración de bloqueo (prefijos, reglas de persistencia)\n" +
                    "• Estadísticas de uso de la aplicación\n\n" +
                    "Toda esta información se almacena exclusivamente en tu dispositivo y nunca se envía a servidores externos."
            )

            PolicySection(
                title = "Permisos utilizados",
                content = "• Estado del teléfono: Para detectar llamadas entrantes\n" +
                    "• Registro de llamadas: Para mantener el historial de llamadas bloqueadas\n" +
                    "• Contactos: Para identificar si un número está en tu agenda\n" +
                    "• Gestionar llamadas: Para bloquear llamadas no deseadas\n" +
                    "• Notificaciones: Para informarte de llamadas bloqueadas"
            )

            PolicySection(
                title = "Almacenamiento de datos",
                content = "Todos los datos se almacenan localmente en tu dispositivo utilizando una base de datos cifrada. " +
                    "No utilizamos servidores en la nube ni servicios de terceros para almacenar tu información."
            )

            PolicySection(
                title = "Compartir datos",
                content = "No compartimos, vendemos ni transferimos tu información personal a terceros. " +
                    "La función de exportar a CSV genera un archivo local que solo se comparte si tú lo decides explícitamente."
            )

            PolicySection(
                title = "Seguridad",
                content = "Implementamos medidas de seguridad para proteger tu información personal, " +
                    "incluyendo el almacenamiento local exclusivo y el uso de las mejores prácticas de seguridad de Android."
            )

            PolicySection(
                title = "Eliminación de datos",
                content = "Puedes eliminar todos los datos de la aplicación en cualquier momento " +
                    "desde Ajustes del sistema > Aplicaciones > CustomSpamBlockCall > Almacenamiento > Borrar datos."
            )

            PolicySection(
                title = "Contacto",
                content = "Si tienes preguntas sobre esta política de privacidad, puedes contactarnos " +
                    "a través de la página de la aplicación en Google Play Store."
            )

            Text(
                text = "Última actualización: Marzo 2026",
                style = MaterialTheme.typography.bodyMedium,
                color = TextDisabled
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PolicySection(title: String, content: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
