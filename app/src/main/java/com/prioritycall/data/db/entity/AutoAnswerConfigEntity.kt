package com.prioritycall.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Singleton configuration row (PRD §30).  Always [id] = 0.
 *
 * [enabled]        — Master switch; false means auto-answer never fires.
 * [sessionExpiry]  — Epoch millis; non-null means auto-answer is active only
 *                    until this timestamp (Temporary Session, PRD §35, Test 10).
 *                    Checked in CallDecisionEngine and on boot (BootReceiver, Test 09).
 * [defaultDelay]   — Applied when a contact's own [answerDelay] = 0.
 * [scheduleEnabled]— Gate for the scheduling feature (PRD §35).
 * [scheduleStart]  — 24-h time string "HH:mm", e.g. "23:00".
 * [scheduleEnd]    — 24-h time string "HH:mm", e.g. "08:00".
 *                    Start > End is a valid overnight window.
 * [daysOfWeek]     — Comma-separated list of days (e.g. "MONDAY,TUESDAY").
 * [unknownCallerBehavior] — What to do with unknown callers ("RING", "REJECT").
 * [notifyOnAutoAnswer] — Whether to show notifications when auto-answering.
 */
@Entity(tableName = "auto_answer_configuration")
data class AutoAnswerConfigEntity(
    @PrimaryKey val id: Int = 0,
    val enabled: Boolean = false,
    val sessionExpiry: Long? = null,
    val defaultDelay: Int = 2,
    val scheduleEnabled: Boolean = false,
    val scheduleStart: String? = null,
    val scheduleEnd: String? = null,
    val daysOfWeek: String? = null,
    val unknownCallerBehavior: String = "RING",
    val notifyOnAutoAnswer: Boolean = true
)
