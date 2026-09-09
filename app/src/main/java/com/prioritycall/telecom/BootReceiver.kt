package com.prioritycall.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.prioritycall.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles BOOT_COMPLETED to enforce Test 09:
 * "Device reboots → App does not silently re-enable a mode contrary to
 * configured session/persistence rules."
 *
 * Specifically: if a Temporary Session was active before the reboot and its
 * [sessionExpiry] has now passed, we disable auto-answer so it does NOT
 * silently re-activate after boot.
 *
 * If sessionExpiry is null (permanent mode), auto-answer persists across reboots
 * as-configured — this is the expected behaviour for the non-session case.
 */
class BootReceiver : BroadcastReceiver() {

    companion object { private const val TAG = "PriorityCallBoot" }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        Log.d(TAG, "BOOT_COMPLETED received — checking session expiry")

        // Use goAsync to avoid ANR while doing DB work.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db     = AppDatabase.getInstance(context)
                val dao    = db.autoAnswerConfigDao()
                val config = dao.getConfig() ?: return@launch

                val now = System.currentTimeMillis()
                if (config.sessionExpiry != null) {
                    if (now > config.sessionExpiry) {
                        Log.d(TAG, "Session expired (was ${config.sessionExpiry}, now $now) — disabling auto-answer")
                        dao.upsertConfig(config.copy(enabled = false, sessionExpiry = null))
                    } else {
                        Log.d(TAG, "Session active (expires ${config.sessionExpiry}) — scheduling alarm")
                        SessionExpiryReceiver.schedule(context, config.sessionExpiry)
                    }
                } else {
                    Log.d(TAG, "Permanent — keeping state: enabled=${config.enabled}")
                }
                
                val prefs = context.getSharedPreferences("PriorityCallPrefs", Context.MODE_PRIVATE)
                val pauseResumeTime = prefs.getLong("pauseResumeTime", 0L)
                if (pauseResumeTime > 0) {
                    if (now > pauseResumeTime) {
                        dao.upsertConfig(config.copy(enabled = true))
                        SessionExpiryReceiver.cancelResume(context)
                    } else {
                        SessionExpiryReceiver.scheduleResume(context, pauseResumeTime)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
