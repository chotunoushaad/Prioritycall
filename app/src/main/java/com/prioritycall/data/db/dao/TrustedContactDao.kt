package com.prioritycall.data.db.dao

import androidx.room.*
import com.prioritycall.data.db.entity.TrustedContactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrustedContactDao {

    /** All contacts, ordered by priority descending then name — drives Trusted screen list. */
    @Query("SELECT * FROM trusted_contacts ORDER BY priority DESC, rank ASC, displayName ASC")
    fun getAllContactsFlow(): Flow<List<TrustedContactEntity>>

    /** Only enabled contacts — used by DecisionEngine for matching (loaded into memory). */
    @Query("SELECT * FROM trusted_contacts WHERE autoAnswerEnabled = 1")
    suspend fun getEnabledContacts(): List<TrustedContactEntity>

    @Query("SELECT * FROM trusted_contacts")
    suspend fun getAllContacts(): List<TrustedContactEntity>

    @Query("SELECT COUNT(*) FROM trusted_contacts WHERE autoAnswerEnabled = 1")
    fun getEnabledCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: TrustedContactEntity)

    @Delete
    suspend fun delete(contact: TrustedContactEntity)

    @Query("UPDATE trusted_contacts SET autoAnswerEnabled = :enabled, updatedAt = :now WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE trusted_contacts SET priority = :priority, updatedAt = :now WHERE id = :id")
    suspend fun setPriority(id: String, priority: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE trusted_contacts SET rank = :rank, updatedAt = :now WHERE id = :id")
    suspend fun setRank(id: String, rank: Int, now: Long = System.currentTimeMillis())
}
