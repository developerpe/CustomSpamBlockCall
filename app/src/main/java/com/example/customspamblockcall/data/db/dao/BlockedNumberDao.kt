package com.example.customspamblockcall.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.customspamblockcall.data.db.entity.BlockedNumberEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedNumberDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(blockedNumber: BlockedNumberEntity)

    @Delete
    suspend fun delete(blockedNumber: BlockedNumberEntity)

    @Query("DELETE FROM blocked_numbers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM blocked_numbers ORDER BY createdAt DESC")
    fun getAll(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT COUNT(*) FROM blocked_numbers WHERE phoneNumber = :number")
    suspend fun isNumberBlocked(number: String): Int

    @Query("SELECT COUNT(*) FROM blocked_numbers")
    fun getCount(): Flow<Int>
}
