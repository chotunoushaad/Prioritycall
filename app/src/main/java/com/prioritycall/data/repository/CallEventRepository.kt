package com.prioritycall.data.repository

import com.prioritycall.data.db.dao.CallEventDao
import com.prioritycall.data.db.entity.CallEventEntity
import kotlinx.coroutines.flow.Flow

class CallEventRepository(private val dao: CallEventDao) {

    /** Priority-ordered stream for the History/Priority Inbox screen. */
    val allEventsFlow: Flow<List<CallEventEntity>> = dao.getAllEventsFlow()

    suspend fun insert(event: CallEventEntity): Long = dao.insert(event)

    suspend fun finalizeEvent(id: Long, endedAt: Long, duration: Long) =
        dao.finalizeEvent(id, endedAt, duration)

    suspend fun updateResult(id: Long, resultStr: String) = dao.updateResult(id, resultStr)

    suspend fun clearAll() = dao.clearAll()
}
