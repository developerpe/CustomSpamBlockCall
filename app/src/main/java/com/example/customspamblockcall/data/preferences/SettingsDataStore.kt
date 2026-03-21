package com.example.customspamblockcall.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val BLOCK_UNREGISTERED = booleanPreferencesKey("block_unregistered")
        val BLOCK_ALL = booleanPreferencesKey("block_all")
        val BLOCK_BY_PREFIX = booleanPreferencesKey("block_by_prefix")
        val BLOCKED_PREFIXES = stringPreferencesKey("blocked_prefixes") // comma-separated
        val PERSISTENCE_ENABLED = booleanPreferencesKey("persistence_enabled")
        val PERSISTENCE_CALL_COUNT = intPreferencesKey("persistence_call_count")
        val PERSISTENCE_TIME_WINDOW = intPreferencesKey("persistence_time_window_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val blockUnregistered: Flow<Boolean> = context.dataStore.data.map { it[BLOCK_UNREGISTERED] ?: false }
    val blockAll: Flow<Boolean> = context.dataStore.data.map { it[BLOCK_ALL] ?: false }
    val blockByPrefix: Flow<Boolean> = context.dataStore.data.map { it[BLOCK_BY_PREFIX] ?: false }
    val blockedPrefixes: Flow<String> = context.dataStore.data.map { it[BLOCKED_PREFIXES] ?: "" }
    val persistenceEnabled: Flow<Boolean> = context.dataStore.data.map { it[PERSISTENCE_ENABLED] ?: true }
    val persistenceCallCount: Flow<Int> = context.dataStore.data.map { it[PERSISTENCE_CALL_COUNT] ?: 3 }
    val persistenceTimeWindow: Flow<Int> = context.dataStore.data.map { it[PERSISTENCE_TIME_WINDOW] ?: 5 }
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[NOTIFICATIONS_ENABLED] ?: true }
    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_COMPLETED] ?: false }

    suspend fun setBlockUnregistered(value: Boolean) {
        context.dataStore.edit { it[BLOCK_UNREGISTERED] = value }
    }

    suspend fun setBlockAll(value: Boolean) {
        context.dataStore.edit { it[BLOCK_ALL] = value }
    }

    suspend fun setBlockByPrefix(value: Boolean) {
        context.dataStore.edit { it[BLOCK_BY_PREFIX] = value }
    }

    suspend fun setBlockedPrefixes(value: String) {
        context.dataStore.edit { it[BLOCKED_PREFIXES] = value }
    }

    suspend fun setPersistenceEnabled(value: Boolean) {
        context.dataStore.edit { it[PERSISTENCE_ENABLED] = value }
    }

    suspend fun setPersistenceCallCount(value: Int) {
        context.dataStore.edit { it[PERSISTENCE_CALL_COUNT] = value }
    }

    suspend fun setPersistenceTimeWindow(value: Int) {
        context.dataStore.edit { it[PERSISTENCE_TIME_WINDOW] = value }
    }

    suspend fun setNotificationsEnabled(value: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS_ENABLED] = value }
    }

    suspend fun setOnboardingCompleted(value: Boolean) {
        context.dataStore.edit { it[ONBOARDING_COMPLETED] = value }
    }
}
