package com.prioritycall.domain

/**
 * Explicit numeric priority scores (PRD §32).
 *
 * These values are stored in [TrustedContactEntity.priority] and [CallEventEntity.priority].
 * They are deterministic constants — never derived from AI/ML (PRD §33).
 *
 * Display labels used in the Priority Inbox (PRD §15):
 *   P1 = "Critical"
 *   P2 = "High"
 *   P3 = "Normal"
 *   P4 = "Low"
 */
enum class Priority(val score: Int, val label: String) {
    P1(100, "Critical"),
    P2(75,  "High"),
    P3(50,  "Normal"),
    P4(25,  "Low"),
    UNKNOWN(0, "Unknown");

    companion object {
        fun fromScore(score: Int): Priority =
            entries.firstOrNull { it.score == score } ?: UNKNOWN

        /** All named levels (excludes UNKNOWN) — shown in the "choose priority" picker. */
        val selectableLevels: List<Priority> = listOf(P1, P2, P3, P4)
    }
}
