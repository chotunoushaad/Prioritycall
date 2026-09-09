package com.prioritycall

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.prioritycall.data.db.AppDatabase
import com.prioritycall.data.repository.AutoAnswerConfigRepository
import com.prioritycall.data.repository.CallEventRepository
import com.prioritycall.data.repository.TrustedContactRepository
import com.prioritycall.domain.CallDecisionEngine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Application-level singleton container.
 *
 * Provides lazy-initialized singletons for the database, repositories, and
 * decision engine.  This is a lightweight manual DI approach — no Hilt/Dagger
 * needed for Phase 1.
 *
 * Accessed by:
 *   - [PriorityCallInCallService] — via applicationContext cast
 *   - AndroidViewModels          — via (application as PriorityCallApplication)
 *   - [BootReceiver]             — accesses AppDatabase directly (no Application)
 */
class PriorityCallApplication : Application() {

    companion object {
        const val CHANNEL_ID_CALLS  = "priority_call_auto_answer"
        const val CHANNEL_ID_ALERTS = "priority_call_alerts"
    }

    // ── Singletons ────────────────────────────────────────────────────────────

    val database by lazy { AppDatabase.getInstance(this) }

    val trustedContactRepo by lazy { TrustedContactRepository(database.trustedContactDao()) }
    val configRepo         by lazy { AutoAnswerConfigRepository(database.autoAnswerConfigDao()) }
    val callEventRepo      by lazy { CallEventRepository(database.callEventDao()) }

    val decisionEngine by lazy { CallDecisionEngine(trustedContactRepo, configRepo) }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        
        // Keep persistent notification in sync with config state
        CoroutineScope(Dispatchers.Main).launch {
            configRepo.configFlow.collect { config ->
                com.prioritycall.util.NotificationHelper.updatePersistentStatus(this@PriorityCallApplication, config.enabled)
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)

            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID_CALLS,
                    "Auto-answered calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifies you when PriorityCall automatically answers a call"
                }
            )

            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID_ALERTS,
                    "Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "System alerts — permission changes, session expiry"
                }
            )
        }
    }
}
