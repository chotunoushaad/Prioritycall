package com.prioritycall.data.repository

import com.prioritycall.data.db.dao.TrustedContactDao
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.util.PhoneNumberUtils
import kotlinx.coroutines.flow.Flow

class TrustedContactRepository(private val dao: TrustedContactDao) {

    val allContactsFlow: Flow<List<TrustedContactEntity>> = dao.getAllContactsFlow()
    val enabledCountFlow: Flow<Int> = dao.getEnabledCountFlow()

    /**
     * Fuzzy phone number match used by the decision engine.
     *
     * We load all enabled contacts into memory and compare with [PhoneNumberUtils.matches].
     * This avoids the need for a SQL function that strips formatting, and is negligible
     * overhead for a trusted contacts list (typically < 20 entries).
     */
    suspend fun findByNumber(callerNumber: String): TrustedContactEntity? =
        dao.getAllContacts().firstOrNull { PhoneNumberUtils.matches(it.phoneNumber, callerNumber) }

    suspend fun upsert(contact: TrustedContactEntity) = dao.upsert(contact)
    suspend fun delete(contact: TrustedContactEntity) = dao.delete(contact)
    suspend fun setEnabled(id: String, enabled: Boolean) = dao.setEnabled(id, enabled)
    suspend fun setPriority(id: String, priority: Int)   = dao.setPriority(id, priority)
    suspend fun setRank(id: String, rank: Int)       = dao.setRank(id, rank)
    suspend fun findById(id: String): TrustedContactEntity? = dao.getAllContacts().find { it.id == id }
}
