package com.example.customspamblockcall.data.repository

import android.content.Context
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.example.customspamblockcall.data.db.AppDatabase
import com.example.customspamblockcall.data.db.entity.BlockedNumberEntity
import com.example.customspamblockcall.data.db.entity.BlockedNumberStats
import com.example.customspamblockcall.data.db.entity.BlockReasonCount
import com.example.customspamblockcall.data.db.entity.CallLogEntity
import com.example.customspamblockcall.data.preferences.SettingsDataStore
import kotlinx.coroutines.flow.Flow

class CallRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val dao = db.callLogDao()
    private val blockedNumberDao = db.blockedNumberDao()
    val settings = SettingsDataStore(context)

    suspend fun logCall(
        phoneNumber: String,
        callType: String,
        blockReason: String? = null,
        contactName: String? = null
    ) {
        dao.insert(
            CallLogEntity(
                phoneNumber = phoneNumber,
                callType = callType,
                blockReason = blockReason,
                contactName = contactName
            )
        )
    }

    fun getCallsByType(type: String): Flow<PagingData<CallLogEntity>> {
        return Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = { dao.getCallsByType(type) }
        ).flow
    }

    fun getAllCalls(): Flow<PagingData<CallLogEntity>> {
        return Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = { dao.getAllCalls() }
        ).flow
    }

    fun getBlockedNumberStats(): Flow<List<BlockedNumberStats>> = dao.getBlockedNumberStats()

    fun getBlockedCountToday(): Flow<Int> {
        val startOfDay = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        return dao.getBlockedCountSince(startOfDay)
    }

    suspend fun getRecentCallCount(number: String, timeWindowMinutes: Int): Int {
        val since = System.currentTimeMillis() - (timeWindowMinutes * 60 * 1000L)
        return dao.getRecentCallCount(number, since)
    }

    fun getTotalBlockedCount(): Flow<Int> = dao.getTotalBlockedCount()
    fun getTotalMissedCount(): Flow<Int> = dao.getTotalMissedCount()

    fun getMissedCountToday(): Flow<Int> {
        val startOfDay = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        return dao.getCountByTypeSince("missed", startOfDay)
    }

    suspend fun getAllCallsList(): List<CallLogEntity> = dao.getAllCallsList()

    suspend fun getCallsByTypeList(type: String): List<CallLogEntity> = dao.getCallsByTypeList(type)

    fun getBlockReasonCounts() = dao.getBlockReasonCounts()

    fun getTotalCountByType(type: String) = dao.getTotalCountByType(type)

    suspend fun getBlockedCountInRange(since: Long, until: Long): Int = dao.getBlockedCountInRange(since, until)

    // Blocked numbers list
    fun getBlockedNumbers() = blockedNumberDao.getAll()
    fun getBlockedNumbersCount() = blockedNumberDao.getCount()
    suspend fun addBlockedNumber(number: String, label: String? = null) {
        blockedNumberDao.insert(BlockedNumberEntity(phoneNumber = number, label = label))
    }
    suspend fun removeBlockedNumber(id: Long) = blockedNumberDao.deleteById(id)
    suspend fun isNumberInBlocklist(number: String): Boolean = blockedNumberDao.isNumberBlocked(number) > 0
}
