package com.example.customspamblockcall.ui.screens.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.customspamblockcall.data.db.entity.CallLogEntity
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    private val _selectedFilter = MutableStateFlow("all")
    val selectedFilter: StateFlow<String> = _selectedFilter

    val callLogs: Flow<PagingData<CallLogEntity>> = _selectedFilter.flatMapLatest { filter ->
        when (filter) {
            "all" -> repository.getAllCalls()
            else -> repository.getCallsByType(filter)
        }
    }.cachedIn(viewModelScope)

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }
}
