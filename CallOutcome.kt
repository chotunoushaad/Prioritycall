package com.prioritycall.domain

/**
 * Canonical typed outcomes persisted in [com.prioritycall.data.db.entity.CallEventEntity.result]
 * and rendered in the Priority Inbox.
 *
 * Replaces raw magic strings across `domain`, `telecom`, `data`, and `ui`.
 */
enum class CallOutcome(val code: String, val displayLabel: String) {
    AUTO_ANSWERED("AUTO_ANSWERED", "Auto-answered"),
    NOT_ANSWERED_ACTIVE_CALL("NOT_ANSWERED_ACTIVE_CALL", "Active call — not answered"),
    NOT_ANSWERED_LOCK_BUSY("NOT_ANSWERED_LOCK_BUSY", "Answer in progress — skipped"),
    NOT_ANSWERED_OUTSIDE_SCHEDULE("NOT_ANSWERED_OUTSIDE_SCHEDULE", "Outside schedule window"),
    NOT_ANSWERED_CONTACT_DISABLED("NOT_ANSWERED_CONTACT_DISABLED", "Contact auto-answer disabled"),
    NOT_ANSWERED_HUNG_UP_DURING_DELAY("NOT_ANSWERED_HUNG_UP_DURING_DELAY", "Caller hung up before answer"),
    NOT_ANSWERED_PERMISSION_REVOKED("NOT_ANSWERED_PERMISSION_REVOKED", "Permission revoked"),
    MANUALLY_HANDLED("MANUALLY_HANDLED", "Handled normally");

    companion object {
        fun fromCode(code: String): CallOutcome? = entries.firstOrNull { it.code == code }
    }
}
