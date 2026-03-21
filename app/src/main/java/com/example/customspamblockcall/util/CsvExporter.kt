package com.example.customspamblockcall.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.customspamblockcall.data.db.entity.CallLogEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object CsvExporter {

    fun exportToCsv(context: Context, calls: List<CallLogEntity>, filterType: String): Uri? {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        val fileDate = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "llamadas_${filterType}_$fileDate.csv"

        val csvContent = buildString {
            appendLine("ID,Número,Tipo,Motivo Bloqueo,Fecha,Duración (seg),Contacto")
            calls.forEach { call ->
                val date = dateFormat.format(Date(call.timestamp))
                val reason = when (call.blockReason) {
                    "unregistered" -> "No registrado"
                    "all_blocked" -> "Bloqueo total"
                    "prefix_match" -> "Prefijo bloqueado"
                    else -> ""
                }
                val type = when (call.callType) {
                    "blocked" -> "Bloqueada"
                    "received" -> "Recibida"
                    "missed" -> "Perdida"
                    else -> call.callType
                }
                appendLine("${call.id},\"${call.phoneNumber}\",\"$type\",\"$reason\",\"$date\",${call.duration},\"${call.contactName ?: ""}\"")
            }
        }

        return try {
            val exportDir = File(context.cacheDir, "exports")
            exportDir.mkdirs()
            val file = File(exportDir, fileName)
            file.writeText(csvContent)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            null
        }
    }

    fun shareFile(context: Context, uri: Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Exportar historial"))
    }
}
