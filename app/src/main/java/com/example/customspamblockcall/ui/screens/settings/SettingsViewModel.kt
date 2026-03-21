package com.example.customspamblockcall.ui.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    val blockedPrefixes: StateFlow<String> = repository.settings.blockedPrefixes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val persistenceEnabled: StateFlow<Boolean> = repository.settings.persistenceEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val persistenceCallCount: StateFlow<Int> = repository.settings.persistenceCallCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    val persistenceTimeWindow: StateFlow<Int> = repository.settings.persistenceTimeWindow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val notificationsEnabled: StateFlow<Boolean> = repository.settings.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setBlockedPrefixes(value: String) {
        viewModelScope.launch { repository.settings.setBlockedPrefixes(value) }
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
}
