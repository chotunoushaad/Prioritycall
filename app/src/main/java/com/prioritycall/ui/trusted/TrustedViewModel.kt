package com.prioritycall.ui.trusted

import android.app.Application
import android.content.ContentResolver
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prioritycall.PriorityCallApplication
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.domain.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID


class TrustedViewModel(application: Application) : AndroidViewModel(application) {

    private val app         = application as PriorityCallApplication
    private val contactRepo = app.trustedContactRepo

    val contacts: StateFlow<List<TrustedContactEntity>> =
        contactRepo.allContactsFlow.stateIn(
            scope        = viewModelScope,
            started      = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /**
     * Called after the user picks a phone number via the contacts picker Intent.
     * Reads name, number, and lookup key from the content URI, then
     * opens a pending-add state that the screen shows as an "add contact" dialog.
     */
    fun resolvePickedContact(
        uri: android.net.Uri,
        contentResolver: ContentResolver,
        onResolved: (name: String, number: String, lookupKey: String) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY
                    ),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        Triple(
                            cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)),
                            cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)),
                            cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY))
                        )
                    } else null
                }
            }
            result?.let { (name, number, lookupKey) -> onResolved(name, number, lookupKey) }
        }
    }

    fun addContact(
        name: String,
        number: String,
        lookupKey: String,
        priority: Priority,
        answerDelay: Int
    ) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        contactRepo.upsert(
            TrustedContactEntity(
                id               = UUID.randomUUID().toString(),
                contactLookupKey = lookupKey,
                phoneNumber      = number,
                displayName      = name,
                priority         = priority.score,
                autoAnswerEnabled = true,
                answerDelay      = answerDelay,
                createdAt        = now,
                updatedAt        = now
            )
        )
    }

    fun removeContact(contact: TrustedContactEntity) = viewModelScope.launch {
        contactRepo.delete(contact)
    }

    fun toggleEnabled(contact: TrustedContactEntity) = viewModelScope.launch {
        contactRepo.setEnabled(contact.id, !contact.autoAnswerEnabled)
    }

    fun setPriority(contact: TrustedContactEntity, priority: Priority) = viewModelScope.launch {
        contactRepo.setPriority(contact.id, priority.score)
    }

    fun updateContact(contact: TrustedContactEntity) = viewModelScope.launch {
        contactRepo.upsert(contact.copy(updatedAt = System.currentTimeMillis()))
    }

    /**
     * Called after a drag-to-reorder gesture completes.
     * Updates the rank (tie-breaker) based on visual order, where lower index = higher rank.
     */
    fun persistOrder(reordered: List<TrustedContactEntity>) = viewModelScope.launch {
        reordered.forEachIndexed { index, contact ->
            if (contact.rank != index) {
                contactRepo.setRank(contact.id, index)
            }
        }
    }
}
