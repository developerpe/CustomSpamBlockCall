package com.example.customspamblockcall.ui.screens.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.customspamblockcall.data.db.entity.BlockReasonCount
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class WeeklyData(
    val dayLabel: String,
    val count: Int
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    val totalBlocked: StateFlow<Int> = repository.getTotalBlockedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalMissed: StateFlow<Int> = repository.getTotalMissedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalReceived: StateFlow<Int> = repository.getTotalCountByType("received")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val blockReasons: StateFlow<List<BlockReasonCount>> = repository.getBlockReasonCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _weeklyData = MutableStateFlow<List<WeeklyData>>(emptyList())
    val weeklyData: StateFlow<List<WeeklyData>> = _weeklyData

    init {
        loadWeeklyData()
    }

    private fun loadWeeklyData() {
        viewModelScope.launch {
            val days = mutableListOf<WeeklyData>()
            val dayLabels = arrayOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
            val calendar = Calendar.getInstance()

            // Go to start of today
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            // Go back 6 days to get 7 days total
            calendar.add(Calendar.DAY_OF_YEAR, -6)

            for (i in 0 until 7) {
                val dayStart = calendar.timeInMillis
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                val dayEnd = calendar.timeInMillis

                val count = repository.getBlockedCountInRange(dayStart, dayEnd)
                val dayOfWeek = Calendar.getInstance().apply { timeInMillis = dayStart }
                    .get(Calendar.DAY_OF_WEEK)
                val label = when (dayOfWeek) {
                    Calendar.MONDAY -> dayLabels[0]
                    Calendar.TUESDAY -> dayLabels[1]
                    Calendar.WEDNESDAY -> dayLabels[2]
                    Calendar.THURSDAY -> dayLabels[3]
                    Calendar.FRIDAY -> dayLabels[4]
                    Calendar.SATURDAY -> dayLabels[5]
                    Calendar.SUNDAY -> dayLabels[6]
                    else -> ""
                }
                days.add(WeeklyData(label, count))
            }

            _weeklyData.value = days
        }
    }
}
