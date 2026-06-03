package pe.bloqueallamadas.antispam.ui.screens.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pe.bloqueallamadas.antispam.data.repository.CallRepository
import pe.bloqueallamadas.antispam.util.BackupManager
import pe.bloqueallamadas.antispam.util.CsvExporter
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AddPrefixResult {
    data object Success : AddPrefixResult
    data object Invalid : AddPrefixResult
    data object Duplicate : AddPrefixResult
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)
    private val backupManager = BackupManager(application)

    val blockedPrefixesList: StateFlow<List<String>> = repository.settings.blockedPrefixes
        .map { csv -> csv.split(",").map(String::trim).filter(String::isNotEmpty) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val persistenceEnabled: StateFlow<Boolean> = repository.settings.persistenceEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val persistenceCallCount: StateFlow<Int> = repository.settings.persistenceCallCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    val persistenceTimeWindow: StateFlow<Int> = repository.settings.persistenceTimeWindow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val notificationsEnabled: StateFlow<Boolean> = repository.settings.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _exportResult = MutableSharedFlow<Uri?>()
    val exportResult: SharedFlow<Uri?> = _exportResult

    private val _backupResult = MutableSharedFlow<Uri?>()
    val backupResult: SharedFlow<Uri?> = _backupResult

    private val _restoreResult = MutableSharedFlow<Boolean>()
    val restoreResult: SharedFlow<Boolean> = _restoreResult

    fun setBlockedPrefixes(value: String) {
        viewModelScope.launch { repository.settings.setBlockedPrefixes(value) }
    }

    fun addPrefix(raw: String): AddPrefixResult {
        val normalized = raw.trim()
        if (!PREFIX_REGEX.matches(normalized)) return AddPrefixResult.Invalid
        val current = blockedPrefixesList.value
        if (current.contains(normalized)) return AddPrefixResult.Duplicate

        val updated = (current + normalized).joinToString(",")
        viewModelScope.launch { repository.settings.setBlockedPrefixes(updated) }
        return AddPrefixResult.Success
    }

    fun removePrefix(prefix: String) {
        val updated = blockedPrefixesList.value
            .filterNot { it == prefix }
            .joinToString(",")
        viewModelScope.launch { repository.settings.setBlockedPrefixes(updated) }
    }

    fun setPersistenceEnabled(value: Boolean) {
        viewModelScope.launch { repository.settings.setPersistenceEnabled(value) }
    }

    fun setPersistenceCallCount(value: Int) {
        viewModelScope.launch { repository.settings.setPersistenceCallCount(value) }
    }

    fun setPersistenceTimeWindow(value: Int) {
        viewModelScope.launch { repository.settings.setPersistenceTimeWindow(value) }
    }

    fun setNotificationsEnabled(value: Boolean) {
        viewModelScope.launch { repository.settings.setNotificationsEnabled(value) }
    }

    fun exportCsv(filterType: String = "todas") {
        viewModelScope.launch {
            val calls = if (filterType == "todas") {
                repository.getAllCallsList()
            } else {
                repository.getCallsByTypeList(filterType)
            }
            val uri = CsvExporter.exportToCsv(getApplication(), calls, filterType)
            _exportResult.emit(uri)
        }
    }

    fun createBackup() {
        viewModelScope.launch {
            val uri = backupManager.createBackup()
            _backupResult.emit(uri)
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val success = backupManager.restoreBackup(uri)
            _restoreResult.emit(success)
        }
    }

    companion object {
        private val PREFIX_REGEX = Regex("^\\+?\\d{1,8}$")
    }
}
