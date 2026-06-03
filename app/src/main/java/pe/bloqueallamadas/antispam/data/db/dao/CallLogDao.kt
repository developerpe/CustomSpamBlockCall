package pe.bloqueallamadas.antispam.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import pe.bloqueallamadas.antispam.data.db.entity.BlockedNumberStats
import pe.bloqueallamadas.antispam.data.db.entity.CallLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallLogDao {
    @Insert
    suspend fun insert(callLog: CallLogEntity)

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    suspend fun getAllCallsPage(limit: Int, offset: Int): List<CallLogEntity>

    @Query("SELECT * FROM call_logs WHERE callType = :type ORDER BY timestamp DESC LIMIT :limit OFFSET :offset")
    suspend fun getCallsByTypePage(type: String, limit: Int, offset: Int): List<CallLogEntity>

    @Query("""
        SELECT * FROM call_logs
        WHERE phoneNumber LIKE '%' || :query || '%'
           OR contactName LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun searchAllCallsPage(query: String, limit: Int, offset: Int): List<CallLogEntity>

    @Query("""
        SELECT * FROM call_logs
        WHERE callType = :type
          AND (phoneNumber LIKE '%' || :query || '%' OR contactName LIKE '%' || :query || '%')
        ORDER BY timestamp DESC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun searchCallsByTypePage(type: String, query: String, limit: Int, offset: Int): List<CallLogEntity>

    @Query("SELECT COUNT(*) FROM call_logs")
    fun getAllCallsCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM call_logs
        WHERE phoneNumber LIKE '%' || :query || '%'
           OR contactName LIKE '%' || :query || '%'
    """)
    fun searchAllCallsCount(query: String): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM call_logs
        WHERE callType = :type
          AND (phoneNumber LIKE '%' || :query || '%' OR contactName LIKE '%' || :query || '%')
    """)
    fun searchCallsByTypeCount(type: String, query: String): Flow<Int>

    @Query("""
        SELECT phoneNumber,
               COUNT(*) as attemptCount,
               MAX(timestamp) as lastAttempt
        FROM call_logs
        WHERE callType = 'blocked'
        GROUP BY phoneNumber
        ORDER BY lastAttempt DESC
    """)
    fun getBlockedNumberStats(): Flow<List<BlockedNumberStats>>

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = 'blocked' AND timestamp >= :since")
    fun getBlockedCountSince(since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = 'blocked' AND phoneNumber = :number AND timestamp >= :since")
    suspend fun getRecentCallCount(number: String, since: Long): Int

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = :type AND timestamp >= :since")
    fun getCountByTypeSince(type: String, since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = 'blocked'")
    fun getTotalBlockedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = 'missed'")
    fun getTotalMissedCount(): Flow<Int>

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    suspend fun getAllCallsList(): List<CallLogEntity>

    @Query("SELECT * FROM call_logs WHERE callType = :type ORDER BY timestamp DESC")
    suspend fun getCallsByTypeList(type: String): List<CallLogEntity>

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = 'blocked' AND timestamp >= :since AND timestamp < :until")
    suspend fun getBlockedCountInRange(since: Long, until: Long): Int

    @Query("SELECT COUNT(*) FROM call_logs WHERE callType = :type")
    fun getTotalCountByType(type: String): Flow<Int>
}
