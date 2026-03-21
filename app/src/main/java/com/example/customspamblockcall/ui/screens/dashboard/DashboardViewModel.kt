package com.example.customspamblockcall.ui.screens.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    val blockUnregistered: StateFlow<Boolean> = repository.settings.blockUnregistered
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val blockAll: StateFlow<Boolean> = repository.settings.blockAll
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val blockByPrefix: StateFlow<Boolean> = repository.settings.blockByPrefix
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val blockedToday: StateFlow<Int> = repository.getBlockedCountToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val missedToday: StateFlow<Int> = repository.getMissedCountToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalBlocked: StateFlow<Int> = repository.getTotalBlockedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun toggleBlockUnregistered(value: Boolean) {
        viewModelScope.launch { repository.settings.setBlockUnregistered(value) }
    }

    fun toggleBlockAll(value: Boolean) {
        viewModelScope.launch { repository.settings.setBlockAll(value) }
    }

    fun toggleBlockByPrefix(value: Boolean) {
        viewModelScope.launch { repository.settings.setBlockByPrefix(value) }
    }
}
