package com.prioritycall.telecom

import android.telecom.Call
import com.prioritycall.data.db.entity.TrustedContactEntity
import java.util.PriorityQueue

data class PendingCall(
    val call: Call,
    val contact: TrustedContactEntity,
    val delaySeconds: Int,
    val incomingTs: Long,
    val notifyOnAutoAnswer: Boolean
) : Comparable<PendingCall> {
    override fun compareTo(other: PendingCall): Int {
        // 1. Authorization: Both are authorized (implied by being in this queue).
        // 2. Priority level (descending: 100 > 75)
        if (this.contact.priority != other.contact.priority) {
            return other.contact.priority.compareTo(this.contact.priority)
        }
        // 3. Manually configured contact rank (ascending: 1 is better than 2. 0 is unranked)
        // If one is ranked and the other isn't, the ranked one wins.
        val thisRank = if (this.contact.rank > 0) this.contact.rank else Int.MAX_VALUE
        val otherRank = if (other.contact.rank > 0) other.contact.rank else Int.MAX_VALUE
        if (thisRank != otherRank) {
            return thisRank.compareTo(otherRank)
        }
        // 4. Arrival time (ascending: earlier wins)
        return this.incomingTs.compareTo(other.incomingTs)
    }
}

/**
 * Thread-safe arbitration queue for incoming calls.
 */
object ArbitrationQueue {
    private val queue = PriorityQueue<PendingCall>()

    @Synchronized
    fun add(pendingCall: PendingCall) {
        queue.offer(pendingCall)
    }

    @Synchronized
    fun remove(call: Call): PendingCall? {
        val pending = queue.find { it.call === call }
        if (pending != null) {
            queue.remove(pending)
        }
        return pending
    }

    @Synchronized
    fun peek(): PendingCall? {
        return queue.peek()
    }

    @Synchronized
    fun poll(): PendingCall? {
        return queue.poll()
    }
    
    @Synchronized
    fun getAndRemoveLowerPriorityCalls(than: PendingCall): List<PendingCall> {
        val lower = queue.filter { it.compareTo(than) > 0 }
        queue.removeAll(lower.toSet())
        return lower
    }

    @Synchronized
    fun clear(): List<PendingCall> {
        val all = queue.toList()
        queue.clear()
        return all
    }
}
