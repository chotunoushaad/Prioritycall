package com.prioritycall.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Immutable record of every call decision (PRD §14, §30).
 * This table is the source of truth for the Priority Inbox (History screen).
 *
 * [result] values (PRD §14):
 *   "AUTO_ANSWERED"            — call.answer() was dispatched successfully
 *   "NOT_ANSWERED_ACTIVE_CALL" — competing-call guard blocked it (PRD §11)
 *   "NOT_ANSWERED_LOCK_BUSY"   — ActiveCallLock was held by another answer attempt
 *   "NOT_ANSWERED_OUTSIDE_SCHEDULE" — schedule window blocked it
 *   "NOT_ANSWERED_CONTACT_DISABLED" — per-contact autoAnswerEnabled = false
 *   "NOT_ANSWERED_HUNG_UP_DURING_DELAY" — caller disconnected before delay expired (Test 07)
 *   "NOT_ANSWERED_PERMISSION_REVOKED" — SecurityException on answer() (Test 08)
 *   "MANUALLY_HANDLED"         — unknown caller or master switch off
 *   "BLOCKED_BY_PRIORITY"      — dropped due to lower priority in arbitration queue
 */
@Entity(tableName = "call_events")
data class CallEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String?,
    val contactName: String?,          // denormalised for display after contact deletion
    val callerNumberHash: String?,     // hashed identifier for unknown calls
    val priority: Int,                 // 0 for unknown callers
    val incomingTimestamp: Long,
    val answeredTimestamp: Long?,
    val endedTimestamp: Long?,
    val duration: Long?,               // millis; null until call ends
    val result: String
)
