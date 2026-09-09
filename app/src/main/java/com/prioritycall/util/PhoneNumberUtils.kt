package com.prioritycall.util

import com.google.i18n.phonenumbers.PhoneNumberUtil

/**
 * Deterministic phone number comparison (PRD §33 — no AI/ML in the decision path).
 *
 * Replaces unsafe last-10-digit matching with robust libphonenumber matching.
 */
object PhoneNumberUtils {

    private val phoneUtil = PhoneNumberUtil.getInstance()

    fun matches(stored: String, incoming: String): Boolean {
        if (stored.isBlank() || incoming.isBlank()) return false
        if (stored == incoming) return true // Handles exact short numbers like "911"
        return try {
            val matchType = phoneUtil.isNumberMatch(stored, incoming)
            matchType == PhoneNumberUtil.MatchType.EXACT_MATCH ||
            matchType == PhoneNumberUtil.MatchType.NSN_MATCH
        } catch (e: Exception) {
            // Unsafe or malformed numbers are treated as unknown (fail closed)
            false
        }
    }

    fun hash(number: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val digest = md.digest(number.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(8)
    }
}
