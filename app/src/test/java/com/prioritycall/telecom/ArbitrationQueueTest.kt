package com.prioritycall.telecom

import android.telecom.Call
import com.prioritycall.data.db.entity.TrustedContactEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock

class ArbitrationQueueTest {

    private fun contact(priority: Int, rank: Int): TrustedContactEntity {
        return TrustedContactEntity(
            id = "test",
            contactLookupKey = "test",
            phoneNumber = "+15551234567",
            displayName = "Test",
            priority = priority,
            rank = rank,
            autoAnswerEnabled = true,
            answerDelay = 3,
            createdAt = 0L,
            updatedAt = 0L
        )
    }

    @Before
    fun setup() {
        ArbitrationQueue.clear()
    }

    @Test
    fun `priority takes precedence over everything`() {
        val p1 = PendingCall(mock(), contact(100, 0), 3, 1000L, true)
        val p2 = PendingCall(mock(), contact(75, 1), 3, 900L, true) // lower priority, but better rank and earlier
        
        ArbitrationQueue.add(p2)
        ArbitrationQueue.add(p1)
        
        // P1 should be at the head
        assertEquals(p1, ArbitrationQueue.peek())
        assertEquals(p1, ArbitrationQueue.poll())
        assertEquals(p2, ArbitrationQueue.poll())
    }

    @Test
    fun `rank breaks ties for same priority`() {
        val call1 = PendingCall(mock(), contact(100, 2), 3, 900L, true) // earlier, but worse rank
        val call2 = PendingCall(mock(), contact(100, 1), 3, 1000L, true) // later, but better rank
        
        ArbitrationQueue.add(call1)
        ArbitrationQueue.add(call2)
        
        assertEquals(call2, ArbitrationQueue.poll())
        assertEquals(call1, ArbitrationQueue.poll())
    }

    @Test
    fun `arrival time breaks ties for same priority and rank`() {
        val call1 = PendingCall(mock(), contact(100, 1), 3, 1000L, true) // later
        val call2 = PendingCall(mock(), contact(100, 1), 3, 900L, true)  // earlier
        
        ArbitrationQueue.add(call1)
        ArbitrationQueue.add(call2)
        
        assertEquals(call2, ArbitrationQueue.poll())
        assertEquals(call1, ArbitrationQueue.poll())
    }

    @Test
    fun `unranked contact is treated as lower rank than ranked contact`() {
        val ranked = PendingCall(mock(), contact(100, 5), 3, 1000L, true)
        val unranked = PendingCall(mock(), contact(100, 0), 3, 900L, true)
        
        ArbitrationQueue.add(unranked)
        ArbitrationQueue.add(ranked)
        
        assertEquals(ranked, ArbitrationQueue.poll())
        assertEquals(unranked, ArbitrationQueue.poll())
    }

    @Test
    fun `concurrent arrivals are resolved correctly`() {
        val c1 = PendingCall(mock(), contact(75, 1), 3, 1000L, true)
        val c2 = PendingCall(mock(), contact(100, 2), 3, 1000L, true)
        val c3 = PendingCall(mock(), contact(100, 1), 3, 1000L, true)
        
        ArbitrationQueue.add(c1)
        ArbitrationQueue.add(c2)
        ArbitrationQueue.add(c3)
        
        assertEquals(c3, ArbitrationQueue.poll()) // Highest priority, highest rank
        assertEquals(c2, ArbitrationQueue.poll()) // Highest priority, lower rank
        assertEquals(c1, ArbitrationQueue.poll()) // Lower priority
    }

    @Test
    fun `cancellation removes call correctly`() {
        val mockCall: Call = mock()
        val c1 = PendingCall(mockCall, contact(100, 1), 3, 1000L, true)
        
        ArbitrationQueue.add(c1)
        val removed = ArbitrationQueue.remove(mockCall)
        
        assertEquals(c1, removed)
        assertTrue(ArbitrationQueue.clear().isEmpty())
    }
}
