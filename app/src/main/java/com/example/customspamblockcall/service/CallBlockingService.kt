package com.example.customspamblockcall.service

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.provider.ContactsContract
import com.example.customspamblockcall.data.preferences.SettingsDataStore
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CallBlockingService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: CallRepository
    private lateinit var notificationHelper: NotificationHelper

    override fun onCreate() {
        super.onCreate()
        repository = CallRepository(applicationContext)
        notificationHelper = NotificationHelper(applicationContext)
    }

    override fun onScreenCall(callDetails: Call.Details) {
        serviceScope.launch {
            val number = callDetails.handle?.schemeSpecificPart ?: "Unknown"
            val shouldBlock = shouldBlockCall(number)

            if (shouldBlock.first) {
                // Log blocked call
                repository.logCall(
                    phoneNumber = number,
                    callType = "blocked",
                    blockReason = shouldBlock.second
                )

                // Send notification if enabled
                val notifyEnabled = repository.settings.notificationsEnabled.first()
                if (notifyEnabled) {
                    notificationHelper.showBlockedCallNotification(
                        phoneNumber = number,
                        reason = shouldBlock.second ?: "blocked"
                    )
                }

                val response = CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(false)
                    .build()
                respondToCall(callDetails, response)
            } else {
                val response = CallResponse.Builder()
                    .setDisallowCall(false)
                    .setRejectCall(false)
                    .setSkipCallLog(false)
                    .setSkipNotification(false)
                    .build()
                respondToCall(callDetails, response)
            }
        }
    }

    private suspend fun shouldBlockCall(number: String): Pair<Boolean, String?> {
        val settings = repository.settings

        // Check persistence rule first - if number called enough times, allow it
        val persistenceEnabled = settings.persistenceEnabled.first()
        if (persistenceEnabled) {
            val callCount = settings.persistenceCallCount.first()
            val timeWindow = settings.persistenceTimeWindow.first()
            val recentCalls = repository.getRecentCallCount(number, timeWindow)
            if (recentCalls >= callCount) {
                return Pair(false, null) // Allow through - persistence rule
            }
        }

        // Check specific blocked numbers list
        val cleanNumber = number.replace(Regex("[^0-9+]"), "")
        if (repository.isNumberInBlocklist(cleanNumber) || repository.isNumberInBlocklist(number)) {
            return Pair(true, "blocklist")
        }

        // Block all calls
        val blockAll = settings.blockAll.first()
        if (blockAll) {
            return Pair(true, "all_blocked")
        }

        // Block unregistered contacts
        val blockUnregistered = settings.blockUnregistered.first()
        if (blockUnregistered && !isContactRegistered(number)) {
            return Pair(true, "unregistered")
        }

        // Block by prefix
        val blockByPrefix = settings.blockByPrefix.first()
        if (blockByPrefix) {
            val prefixes = settings.blockedPrefixes.first()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val cleanNumber = number.replace(Regex("[^0-9+]"), "")
            for (prefix in prefixes) {
                if (cleanNumber.startsWith(prefix)) {
                    return Pair(true, "prefix_match")
                }
            }
        }

        return Pair(false, null)
    }

    private fun isContactRegistered(phoneNumber: String): Boolean {
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            val cursor = contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null, null, null
            )
            val exists = cursor?.use { it.moveToFirst() } ?: false
            exists
        } catch (e: Exception) {
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
