package com.example.customspamblockcall.ui.screens.monitor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.customspamblockcall.data.db.entity.BlockedNumberStats
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MonitorViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    val blockedStats: StateFlow<List<BlockedNumberStats>> = repository.getBlockedNumberStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val persistenceEnabled: StateFlow<Boolean> = repository.settings.persistenceEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val persistenceCallCount: StateFlow<Int> = repository.settings.persistenceCallCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    val persistenceTimeWindow: StateFlow<Int> = repository.settings.persistenceTimeWindow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    fun setPersistenceEnabled(value: Boolean) {
        viewModelScope.launch { repository.settings.setPersistenceEnabled(value) }
    }

    fun setPersistenceCallCount(value: Int) {
        viewModelScope.launch { repository.settings.setPersistenceCallCount(value) }
    }

    fun setPersistenceTimeWindow(value: Int) {
        viewModelScope.launch { repository.settings.setPersistenceTimeWindow(value) }
    }
}
