package pe.bloqueallamadas.antispam.data.repository

import android.content.Context
import pe.bloqueallamadas.antispam.data.db.AppDatabase
import pe.bloqueallamadas.antispam.data.db.entity.BlockedNumberEntity
import pe.bloqueallamadas.antispam.data.db.entity.BlockedNumberStats
import pe.bloqueallamadas.antispam.data.db.entity.CallLogEntity
import pe.bloqueallamadas.antispam.data.preferences.SettingsDataStore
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

    suspend fun getCallsPage(
        filter: String,
        query: String,
        page: Int,
        pageSize: Int = HISTORY_PAGE_SIZE
    ): List<CallLogEntity> {
        val offset = page * pageSize
        return when {
            filter == "all" && query.isBlank() -> dao.getAllCallsPage(pageSize, offset)
            filter == "all"                    -> dao.searchAllCallsPage(query, pageSize, offset)
            query.isBlank()                    -> dao.getCallsByTypePage(filter, pageSize, offset)
            else                               -> dao.searchCallsByTypePage(filter, query, pageSize, offset)
        }
    }

    fun observeCallsCount(filter: String, query: String): Flow<Int> = when {
        filter == "all" && query.isBlank() -> dao.getAllCallsCount()
        filter == "all"                    -> dao.searchAllCallsCount(query)
        query.isBlank()                    -> dao.getTotalCountByType(filter)
        else                               -> dao.searchCallsByTypeCount(filter, query)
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

    companion object {
        const val HISTORY_PAGE_SIZE = 20
    }
}
