package com.prioritycall.domain

import android.util.Log
import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.data.repository.AutoAnswerConfigRepository
import com.prioritycall.data.repository.TrustedContactRepository
import com.prioritycall.util.PhoneNumberUtils
import java.time.LocalDate
import java.time.LocalTime

class CallDecisionEngine(
    private val contactRepo: TrustedContactRepository,
    private val configRepo: AutoAnswerConfigRepository
) {
    companion object { private const val TAG = "PriorityCallEngine" }

    suspend fun evaluate(callerNumber: String, hasActiveCall: Boolean): DecisionResult {
        val config = configRepo.getConfig()
        val hash = PhoneNumberUtils.hash(callerNumber)

        val contact = contactRepo.findByNumber(callerNumber)

        if (!config.enabled) {
            return DecisionResult.Normal("MANUALLY_HANDLED", contact, hash)
        }

        val nowMs = System.currentTimeMillis()
        if (config.sessionExpiry != null && nowMs > config.sessionExpiry) {
            configRepo.disableAutoAnswer()
            return DecisionResult.Normal("MANUALLY_HANDLED", contact, hash)
        }

        if (contact == null) {
            if (config.unknownCallerBehavior == "REJECT") {
                return DecisionResult.Reject("REJECTED", hash)
            }
            return DecisionResult.Normal("MANUALLY_HANDLED", null, hash)
        }

        if (!contact.autoAnswerEnabled) {
            return DecisionResult.Normal("NOT_ANSWERED_CONTACT_DISABLED", contact, hash)
        }

        if (!isWithinGlobalSchedule(config)) {
            return DecisionResult.Normal("NOT_ANSWERED_OUTSIDE_SCHEDULE", contact, hash)
        }

        if (!isWithinContactSchedule(contact)) {
            return DecisionResult.Normal("NOT_ANSWERED_OUTSIDE_SCHEDULE", contact, hash)
        }

        if (hasActiveCall) {
            return DecisionResult.CompetingCall(contact, "NOT_ANSWERED_ACTIVE_CALL")
        }

        val delay = if (contact.answerDelay > 0) contact.answerDelay else config.defaultDelay
        return DecisionResult.AutoAnswer(contact, delay, config.notifyOnAutoAnswer)
    }

    private fun isWithinGlobalSchedule(config: AutoAnswerConfigEntity): Boolean {
        if (!config.scheduleEnabled) return true
        return checkSchedule(config.scheduleStart, config.scheduleEnd, config.daysOfWeek)
    }

    private fun isWithinContactSchedule(contact: TrustedContactEntity): Boolean {
        if (!contact.scheduleEnabled) return true
        return checkSchedule(contact.scheduleStart, contact.scheduleEnd, contact.daysOfWeek)
    }

    private fun checkSchedule(startStr: String?, endStr: String?, daysOfWeekStr: String?): Boolean {
        if (startStr == null || endStr == null) return false // Incomplete configuration: fail closed

        return try {
            val now = LocalTime.now()
            val today = LocalDate.now().dayOfWeek.name.uppercase()
            val start = LocalTime.parse(startStr)
            val end = LocalTime.parse(endStr)

            val days = if (!daysOfWeekStr.isNullOrBlank()) {
                daysOfWeekStr.split(",").map { it.trim().uppercase() }
            } else {
                emptyList()
            }

            val isOvernight = start.isAfter(end)
            
            val inSameDayWindow = !isOvernight && !now.isBefore(start) && !now.isAfter(end)
            val inOvernightBeforeMidnight = isOvernight && !now.isBefore(start)
            val inOvernightAfterMidnight = isOvernight && !now.isAfter(end)

            if (days.isNotEmpty()) {
                if (inSameDayWindow || inOvernightBeforeMidnight) return days.contains(today)
                if (inOvernightAfterMidnight) {
                    val yesterday = LocalDate.now().minusDays(1).dayOfWeek.name.uppercase()
                    return days.contains(yesterday)
                }
                return false
            } else {
                return inSameDayWindow || inOvernightBeforeMidnight || inOvernightAfterMidnight
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not parse schedule times: start=$startStr end=$endStr", e)
            false // Parse error: fail closed
        }
    }
}
