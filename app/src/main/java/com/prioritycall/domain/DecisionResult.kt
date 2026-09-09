package com.prioritycall.domain

import com.prioritycall.data.db.entity.TrustedContactEntity

sealed class DecisionResult {
    data class Normal(
        val reason: String,
        val contact: TrustedContactEntity? = null,
        val callerNumberHash: String? = null
    ) : DecisionResult()

    data class AutoAnswer(
        val contact: TrustedContactEntity,
        val delaySeconds: Int,
        val notifyOnAutoAnswer: Boolean
    ) : DecisionResult()

    data class CompetingCall(
        val contact: TrustedContactEntity,
        val reason: String
    ) : DecisionResult()

    data class Reject(
        val reason: String,
        val callerNumberHash: String? = null
    ) : DecisionResult()
}
