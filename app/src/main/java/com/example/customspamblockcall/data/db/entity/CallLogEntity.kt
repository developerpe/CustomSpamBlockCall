package com.example.customspamblockcall.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val callType: String, // "blocked", "received", "missed"
    val blockReason: String? = null, // "unregistered", "all_blocked", "prefix_match", null
    val timestamp: Long = System.currentTimeMillis(),
    val duration: Int = 0, // seconds, for received calls
    val contactName: String? = null
)
