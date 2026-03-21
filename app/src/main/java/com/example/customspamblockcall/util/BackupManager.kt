package com.example.customspamblockcall.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.customspamblockcall.data.preferences.SettingsDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class BackupManager(private val context: Context) {

    private val settings = SettingsDataStore(context)

    suspend fun createBackup(): Uri? {
        return try {
            val backup = JSONObject().apply {
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("settings", JSONObject().apply {
                    put("block_unregistered", settings.blockUnregistered.first())
                    put("block_all", settings.blockAll.first())
                    put("block_by_prefix", settings.blockByPrefix.first())
                    put("blocked_prefixes", settings.blockedPrefixes.first())
                    put("persistence_enabled", settings.persistenceEnabled.first())
                    put("persistence_call_count", settings.persistenceCallCount.first())
                    put("persistence_time_window", settings.persistenceTimeWindow.first())
                    put("notifications_enabled", settings.notificationsEnabled.first())
                })
            }

            val fileDate = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val backupDir = File(context.cacheDir, "backups")
            backupDir.mkdirs()
            val file = File(backupDir, "backup_$fileDate.json")
            file.writeText(backup.toString(2))
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun restoreBackup(uri: Uri): Boolean {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val json = inputStream?.bufferedReader()?.readText() ?: return false
            inputStream.close()

            val backup = JSONObject(json)
            val settingsJson = backup.getJSONObject("settings")

            settings.setBlockUnregistered(settingsJson.optBoolean("block_unregistered", false))
            settings.setBlockAll(settingsJson.optBoolean("block_all", false))
            settings.setBlockByPrefix(settingsJson.optBoolean("block_by_prefix", false))
            settings.setBlockedPrefixes(settingsJson.optString("blocked_prefixes", ""))
            settings.setPersistenceEnabled(settingsJson.optBoolean("persistence_enabled", true))
            settings.setPersistenceCallCount(settingsJson.optInt("persistence_call_count", 3))
            settings.setPersistenceTimeWindow(settingsJson.optInt("persistence_time_window", 5))
            settings.setNotificationsEnabled(settingsJson.optBoolean("notifications_enabled", true))

            true
        } catch (e: Exception) {
            false
        }
    }

    fun shareBackup(uri: Uri) {
        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Exportar backup"))
    }
}
