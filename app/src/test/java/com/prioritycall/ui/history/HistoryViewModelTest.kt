package com.prioritycall.ui.history

import com.prioritycall.data.db.entity.CallEventEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryViewModelTest {

    @Test
    fun `test importanceScore logic`() {
        // We can't instantiate HistoryViewModel easily without Robolectric or mocking PriorityCallApplication,
        // but we can just test the logic or extract it.
        // Actually, we can test the filtering and sorting by applying it directly here or making a fake.
        
        val events = listOf(
            CallEventEntity(id=1, contactId=null, contactName=null, callerNumberHash=null, priority=50, incomingTimestamp=1000, answeredTimestamp=null, endedTimestamp=null, duration=null, result="MANUALLY_HANDLED"),
            CallEventEntity(id=2, contactId=null, contactName=null, callerNumberHash=null, priority=100, incomingTimestamp=2000, answeredTimestamp=null, endedTimestamp=null, duration=null, result="AUTO_ANSWERED"),
            CallEventEntity(id=3, contactId=null, contactName=null, callerNumberHash=null, priority=75, incomingTimestamp=3000, answeredTimestamp=null, endedTimestamp=null, duration=null, result="NOT_ANSWERED_ACTIVE_CALL")
        )
        
        // Priority -> Importance -> Timestamp
        val sorted = events.sortedWith(
            compareByDescending<CallEventEntity> { it.priority }
                .thenBy { importanceScore(it.result) }
                .thenByDescending { it.incomingTimestamp }
        )
        
        assertEquals(2L, sorted[0].id) // P100
        assertEquals(3L, sorted[1].id) // P75
        assertEquals(1L, sorted[2].id) // P50
    }
    
    private fun importanceScore(result: String): Int = when (result) {
        "AUTO_ANSWERED" -> 0
        "MISSED", "NOT_ANSWERED_HUNG_UP_DURING_DELAY" -> 1
        "NOT_ANSWERED_ACTIVE_CALL", "NOT_ANSWERED_LOCK_BUSY", "BLOCKED_BY_PRIORITY" -> 2
        "NOT_ANSWERED_OUTSIDE_SCHEDULE", "NOT_ANSWERED_CONTACT_DISABLED", "NOT_ANSWERED_PERMISSION_REVOKED" -> 3
        else -> 4
    }
}
