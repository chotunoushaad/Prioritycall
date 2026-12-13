package com.prioritycall.domain

import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import com.prioritycall.data.db.entity.TrustedContactEntity
import java.time.LocalTime

/**
 * Narrow read-only port for trusted-contact resolution (ISP / DIP).
 * [CallDecisionEngine] depends on this abstraction rather than the concrete repository.
 */
interface TrustedContactLookup {
    suspend fun findByNumber(callerNumber: String): TrustedContactEntity?
}

/**
 * Narrow config port needed by [CallDecisionEngine] (ISP / DIP).
 */
interface AutoAnswerConfigProvider {
    suspend fun getConfig(): AutoAnswerConfigEntity
    suspend fun disableAutoAnswer()
}

/**
 * Deterministic clock abstraction so [CallDecisionEngine] can be unit-tested
 * without relying on wall-clock time (DIP / testability).
 */
interface TimeProvider {
    fun currentTimeMillis(): Long
    fun currentLocalTime(): LocalTime
}

object SystemTimeProvider : TimeProvider {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
    override fun currentLocalTime(): LocalTime = LocalTime.now()
}
