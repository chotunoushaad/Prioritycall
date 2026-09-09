package com.prioritycall.data.repository

import com.prioritycall.data.db.dao.AutoAnswerConfigDao
import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AutoAnswerConfigRepository(private val dao: AutoAnswerConfigDao) {

    /** Returns default (disabled) config when no row exists yet (first launch). */
    suspend fun getConfig(): AutoAnswerConfigEntity =
        dao.getConfig() ?: AutoAnswerConfigEntity()

    /** Reactive stream; maps null → default so observers never receive null. */
    val configFlow: Flow<AutoAnswerConfigEntity> =
        dao.getConfigFlow().map { it ?: AutoAnswerConfigEntity() }

    suspend fun updateConfig(config: AutoAnswerConfigEntity) = dao.upsertConfig(config)

    /** Convenience: one-tap emergency stop (PRD §28). */
    suspend fun disableAutoAnswer() {
        val current = getConfig()
        dao.upsertConfig(current.copy(enabled = false, sessionExpiry = null))
    }

    /** Convenience: activate with optional session expiry (Test 10). */
    suspend fun enableAutoAnswer(sessionExpiryMillis: Long? = null) {
        val current = getConfig()
        dao.upsertConfig(current.copy(enabled = true, sessionExpiry = sessionExpiryMillis))
    }
}
