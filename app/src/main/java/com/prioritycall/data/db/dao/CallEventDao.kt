package com.prioritycall.data.db.dao

import androidx.room.*
import com.prioritycall.data.db.entity.CallEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallEventDao {

    /**
     * All events ordered by priority descending then timestamp descending.
     * This ordering drives the Priority Inbox (PRD §15–16): Critical events
     * always appear before High, which appear before Normal.
     */
    @Query("""
        SELECT * FROM call_events
        ORDER BY priority DESC, incomingTimestamp DESC
    """)
    fun getAllEventsFlow(): Flow<List<CallEventEntity>>

    @Insert
    suspend fun insert(event: CallEventEntity): Long

    /** Called when a call ends — updates duration and endedTimestamp. */
    @Query("""
        UPDATE call_events
        SET endedTimestamp = :endedAt,
            duration = :duration
        WHERE id = :id
    """)
    suspend fun finalizeEvent(id: Long, endedAt: Long, duration: Long)

    @Query("""
        UPDATE call_events
        SET result = :resultStr
        WHERE id = :id
    """)
    suspend fun updateResult(id: Long, resultStr: String)

    @Query("DELETE FROM call_events")
    suspend fun clearAll()
}
