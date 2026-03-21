package com.example.customspamblockcall.data.db.entity

data class BlockedNumberStats(
    val phoneNumber: String,
    val attemptCount: Int,
    val lastAttempt: Long
)
