package com.prioritycall.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for [PhoneNumberUtils] — no Android framework needed.
 *
 * PRD §45 requirement: "100% correct trusted-contact matching against your test dataset."
 * The suffix-match strategy (last 10 digits) handles the cases listed below.
 */
class PhoneNumberUtilsTest {

    // ── matches — exact ────────────────────────────────────────────────────────

    @Test fun `exact match returns true`() {
        assertTrue(PhoneNumberUtils.matches("+15551234567", "+15551234567"))
    }

    @Test fun `national vs international match`() {
        // +1-555-123-4567 stored; 5551234567 incoming (no country code)
        assertTrue(PhoneNumberUtils.matches("+15551234567", "5551234567"))
    }

    @Test fun `formatted vs unformatted match`() {
        assertTrue(PhoneNumberUtils.matches("(555) 123-4567", "5551234567"))
    }

    @Test fun `different number does not match`() {
        assertFalse(PhoneNumberUtils.matches("+15551234567", "+15559999999"))
    }

    @Test fun `empty stored does not match`() {
        assertFalse(PhoneNumberUtils.matches("", "+15551234567"))
    }

    @Test fun `empty incoming does not match`() {
        assertFalse(PhoneNumberUtils.matches("+15551234567", ""))
    }

    @Test fun `both empty does not match`() {
        assertFalse(PhoneNumberUtils.matches("", ""))
    }

    // ── Strict Matching Tests ─────────────────────────────────────────────────

    @Test fun `different country codes do not match falsely`() {
        // Strict libphonenumber matching should reject identical national numbers in different countries
        assertFalse(PhoneNumberUtils.matches("+15551234567", "+445551234567"))
    }

    @Test fun `short numbers match exactly but do not match suffixes`() {
        assertTrue(PhoneNumberUtils.matches("911", "911"))
        assertFalse(PhoneNumberUtils.matches("911", "15555555911"))
    }

    @Test fun `malformed or unparseable numbers fail closed`() {
        assertFalse(PhoneNumberUtils.matches("invalid", "15551234567"))
        assertFalse(PhoneNumberUtils.matches("123", "abc"))
    }

    // ── PRD §44 Test 02 — unknown caller ──────────────────────────────────────

    @Test fun `caller with completely different number does not match any stored`() {
        val trustedNumbers = listOf("+15551234567", "+15559876543")
        val incomingNumber = "+15550000000"
        val matched = trustedNumbers.any { PhoneNumberUtils.matches(it, incomingNumber) }
        assertFalse("Unknown caller should not match trusted list", matched)
    }

    // ── PRD §45 — 100% match accuracy sample ──────────────────────────────────

    @Test fun `full trusted list match accuracy sample`() {
        data class Case(val stored: String, val incoming: String, val shouldMatch: Boolean)
        val cases = listOf(
            Case("+15551234567", "+15551234567", true),
            Case("+15551234567", "5551234567",   true),
            Case("(555) 123-4567", "5551234567", true),
            Case("+15551234567", "+44555 1234568", false), // different last digits
            Case("+15551234567", "",               false),
            Case("",             "+15551234567",   false),
        )
        cases.forEach { (stored, incoming, expected) ->
            val result = PhoneNumberUtils.matches(stored, incoming)
            assert(result == expected) {
                "matches(\"$stored\", \"$incoming\") expected=$expected actual=$result"
            }
        }
    }
}
