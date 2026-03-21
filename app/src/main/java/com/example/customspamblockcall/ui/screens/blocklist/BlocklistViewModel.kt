package com.example.customspamblockcall.ui.screens.blocklist

import android.app.Application
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.customspamblockcall.data.db.entity.BlockedNumberEntity
import com.example.customspamblockcall.data.repository.CallRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DeviceContact(
    val id: String,
    val name: String,
    val phoneNumber: String
)

class BlocklistViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CallRepository(application)

    val blockedNumbers: StateFlow<List<BlockedNumberEntity>> = repository.getBlockedNumbers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    val filteredContacts: StateFlow<List<DeviceContact>> = combine(_contacts, _searchQuery) { contacts, query ->
        if (query.isBlank()) contacts
        else contacts.filter {
            it.name.contains(query, ignoreCase = true) || it.phoneNumber.contains(query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun loadContacts() {
        viewModelScope.launch(Dispatchers.IO) {
            val contactList = mutableListOf<DeviceContact>()
            val app = getApplication<Application>()
            val cursor = app.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )
            cursor?.use {
                val idIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = mutableSetOf<String>()
                while (it.moveToNext()) {
                    val id = it.getString(idIdx) ?: continue
                    val name = it.getString(nameIdx) ?: continue
                    val number = it.getString(numberIdx) ?: continue
                    val key = "$name|${number.replace(Regex("[^0-9+]"), "")}"
                    if (seen.add(key)) {
                        contactList.add(DeviceContact(id, name, number))
                    }
                }
            }
            _contacts.value = contactList
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addNumber(number: String, label: String?) {
        if (number.isBlank()) return
        viewModelScope.launch {
            repository.addBlockedNumber(number.trim(), label?.trim()?.ifEmpty { null })
        }
    }

    fun removeNumber(id: Long) {
        viewModelScope.launch {
            repository.removeBlockedNumber(id)
        }
    }
}
