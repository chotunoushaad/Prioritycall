package com.prioritycall.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Trusted contact — one row per authorized phone number (PRD §30).
 *
 * [id]              — UUID string, set at insert time, never changes.
 * [contactLookupKey]— Android Contacts lookup key; survives contact moves/edits.
 *                     Used to refresh [displayName] if the contact is edited.
 * [phoneNumber]     — Raw number as returned by ContactsContract (e.g. "+15551234567").
 *                     Matching is done by [PhoneNumberUtils.matches], not string equality,
 *                     so country-code variations are handled at query time.
 * [priority]        — 100 / 75 / 50 / 25 per [Priority] enum (PRD §32).
 * [rank]            — Explicit rank for tie-breaking within the same priority (1 is highest).
 * [autoAnswerEnabled]— Per-contact kill switch (PRD §3.3).
 * [answerDelay]     — Seconds to wait before calling Call.answer() (PRD §30, §35).
 *                     Allows owner to pick up manually if they want.
 * [scheduleEnabled] — Whether this contact has a custom schedule.
 * [scheduleStart]   — 24-h time string "HH:mm".
 * [scheduleEnd]     — 24-h time string "HH:mm".
 * [daysOfWeek]      — Comma-separated list of days (e.g. "MONDAY,TUESDAY").
 */
@Entity(tableName = "trusted_contacts")
data class TrustedContactEntity(
    @PrimaryKey val id: String,
    val contactLookupKey: String,
    val phoneNumber: String,
    val displayName: String,
    val priority: Int,
    val rank: Int = 0,
    val autoAnswerEnabled: Boolean,
    val answerDelay: Int,
    val scheduleEnabled: Boolean = false,
    val scheduleStart: String? = null,
    val scheduleEnd: String? = null,
    val daysOfWeek: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
