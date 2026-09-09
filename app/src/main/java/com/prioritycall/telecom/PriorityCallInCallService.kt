package com.prioritycall.telecom

import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import android.util.Log
import com.prioritycall.PriorityCallApplication
import com.prioritycall.data.db.entity.CallEventEntity
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.domain.DecisionResult
import com.prioritycall.ui.incall.InCallActivity
import com.prioritycall.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Phase 1 InCallService — wired to Call State Machine, ActiveCallLock, and Decision Engine.
 *
 * THREADING MODEL:
 *   onCallAdded / onCallRemoved are called on the MAIN thread by Telecom.
 *   The coroutine scope uses Dispatchers.Default for DB work.
 *   call.answer() is switched back to Dispatchers.Main (required by Telecom).
 *
 * CALL LIFECYCLE:
 *   RINGING → ELIGIBILITY_CHECK → PRIORITY_CHECK → ANSWERING → ACTIVE → DISCONNECTED
 *   (or any alternate exit: MISSED, BLOCKED_BY_PRIORITY, MANUAL_HANDLING)
 *
 * CONCURRENT CALL PROTECTION (PRD §13, Test 04):
 *   ActiveCallLock.tryAcquire() is an atomic CAS.  Exactly one concurrent
 *   caller can win; the other immediately goes to BLOCKED_BY_PRIORITY.
 *   The lock is released in a finally block on every exit path.
 *
 * COMPETING CALL (PRD §11, Test 05):
 *   If a call is already ACTIVE, the new call is NEVER force-swapped in.
 *   The event is logged as NOT_ANSWERED_ACTIVE_CALL and the call rings normally.
 *
 * DURATION RECORDING (PRD §14, Test 06):
 *   onCallRemoved() calls finalizeEvent() exactly once per auto-answered call
 *   via ActiveCallHolder.eventRowId.  A guard (eventRowId == -1L) prevents
 *   double-finalization if onCallRemoved fires more than once.
 */
class PriorityCallInCallService : InCallService() {

    companion object {
        private const val TAG = "PriorityCallService"
        private const val NOTIFICATION_ID_AUTO_ANSWER = 2001
        private const val NOTIFICATION_ID_ALERT       = 2002
    }

    // Service-scoped coroutine scope; cancelled in onDestroy() so no leaks.
    private val serviceJob   = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Default + serviceJob)

    // Lazy access to app-level singletons (safe: applicationContext is set before onCallAdded)
    private val app           get() = applicationContext as PriorityCallApplication
    private val decisionEngine get() = app.decisionEngine
    private val callEventRepo  get() = app.callEventRepo

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onDestroy() {
        InCallAudioController.reset()
        super.onDestroy()
        serviceJob.cancel()
        Log.d(TAG, "Service destroyed — coroutine scope cancelled")
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        InCallAudioController.onAudioStateChanged(audioState)
    }

    // ── Incoming call ─────────────────────────────────────────────────────────

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)

        // Wire audio controller to this service instance; capture initial state.
        InCallAudioController.service = this
        callAudioState?.let { InCallAudioController.onAudioStateChanged(it) }

        ActiveCallManager.onCallAdded(call)


        val state  = call.state
        val number = call.details?.handle?.schemeSpecificPart ?: run {
            Log.w(TAG, "onCallAdded: no number in handle — ignoring")
            return
        }

        Log.d(TAG, "onCallAdded: state=${stateLabel(state)} number=$number")

        // Non-ringing calls (outgoing, held) → show InCallActivity but skip evaluation.
        if (state != Call.STATE_RINGING) {
            showInCallActivity(call)
            return
        }

        // ── State Machine: RINGING ────────────────────────────────────────────
        CallStateMachine.setState(call, MachineState.RINGING)

        val hasActiveCall = calls.any { it.state == Call.STATE_ACTIVE }

        // ── State Machine: ELIGIBILITY_CHECK ──────────────────────────────────
        CallStateMachine.setState(call, MachineState.ELIGIBILITY_CHECK)

        serviceScope.launch {
            val incomingTs = System.currentTimeMillis()
            when (val result = decisionEngine.evaluate(number, hasActiveCall)) {

                is DecisionResult.AutoAnswer -> {
                    // ── State Machine: PRIORITY_CHECK ─────────────────────────
                    CallStateMachine.setState(call, MachineState.PRIORITY_CHECK)
                    ArbitrationQueue.add(PendingCall(call, result.contact, result.delaySeconds, incomingTs, result.notifyOnAutoAnswer))
                    triggerArbitration()
                }

                is DecisionResult.Reject -> {
                    CallStateMachine.setState(call, MachineState.MISSED)
                    Log.d(TAG, "Reject: ${result.reason}")
                    logEvent(
                        call = call,
                        contact = null,
                        callerHash = result.callerNumberHash,
                        resultStr = result.reason,
                        incomingTs = incomingTs
                    )
                    call.reject(false, null)
                }

                is DecisionResult.CompetingCall -> {
                    // PRD §11: never terminate an active call
                    CallStateMachine.setState(call, MachineState.BLOCKED_BY_PRIORITY)
                    Log.d(TAG, "CompetingCall: ${result.contact.displayName} — ${result.reason}")
                    logEvent(call, result.contact, null, "NOT_ANSWERED_ACTIVE_CALL", incomingTs)
                    notifyMissedDuringActiveCall(result.contact)
                }

                is DecisionResult.Normal -> {
                    CallStateMachine.setState(call, MachineState.MANUAL_HANDLING)
                    Log.d(TAG, "Normal: ${result.reason}")
                    val rowId = logEvent(
                        call = call,
                        contact = result.contact,
                        callerHash = result.callerNumberHash,
                        resultStr = result.reason,
                        incomingTs = incomingTs
                    )
                    ActiveCallHolder.currentCall = call
                    ActiveCallHolder.activeCallInstance = call
                    ActiveCallHolder.eventRowId = rowId
                    
                    // PRD §22: Must show in-call UI for manual handling since we are default dialer
                    showInCallActivity(call)
                }
            }
        }
    }

    /**
     * Called by Telecom when a call is fully removed (disconnected + cleaned up).
     *
     * FINALIZATION (PRD §14, Test 06):
     *   If this call was auto-answered (ActiveCallHolder.eventRowId >= 0), we
     *   record endedTimestamp and duration exactly once, then reset eventRowId
     *   to -1L so a second onCallRemoved callback (can happen on some OEMs)
     *   does NOT double-finalize.
     */
    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)

        val isCurrentCall = (ActiveCallHolder.currentCall === call || ActiveCallHolder.activeCallInstance === call)
        ActiveCallManager.onCallRemoved(call)

        Log.d(TAG, "onCallRemoved: state=${stateLabel(call.state)} isCurrent=$isCurrentCall")

        // ── Duration finalization ─────────────────────────────────────────────
        if (isCurrentCall) {
            val rowId = ActiveCallHolder.eventRowId
            if (rowId >= 0) {
                // Snapshot the row ID and clear immediately to prevent double-finalization.
                ActiveCallHolder.eventRowId = -1L
                val endedAt  = System.currentTimeMillis()
                val answeredTs = ActiveCallHolder.answeredTimestamp
                val duration  = if (answeredTs > 0) endedAt - answeredTs else 0L
                val contactName = ActiveCallHolder.contactName
                serviceScope.launch {
                    try {
                        callEventRepo.finalizeEvent(rowId, endedAt, duration)
                        Log.d(TAG, "Finalized event rowId=$rowId duration=${duration}ms")
                        if (contactName != null && duration > 0 && ActiveCallHolder.notifyOnAutoAnswer) {
                            NotificationHelper.notifyCallCompleted(applicationContext, contactName, duration)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to finalize call event rowId=$rowId", e)
                    }
                }
            }
            ActiveCallHolder.currentCall = null
            ActiveCallHolder.activeCallInstance = null
            ActiveCallHolder.answeredTimestamp = 0L
            ActiveCallHolder.contactName = null
            ActiveCallHolder.notifyOnAutoAnswer = true
        }

        CallStateMachine.remove(call)
    }

    private var arbitrationJob: kotlinx.coroutines.Job? = null

    @Synchronized
    private fun triggerArbitration() {
        arbitrationJob?.cancel()
        arbitrationJob = serviceScope.launch {
            while (true) {
                val winner = ArbitrationQueue.peek() ?: break

                val elapsed = System.currentTimeMillis() - winner.incomingTs
                val remainingDelay = (winner.delaySeconds * 1000L) - elapsed

                if (remainingDelay > 0) {
                    delay(remainingDelay)
                    // When delay finishes, loop continues and re-evaluates peek()
                    continue
                }

                // Delay has passed, time to answer
                ArbitrationQueue.remove(winner.call)

                if (winner.call.state != Call.STATE_RINGING) {
                    Log.d(TAG, "Winner no longer RINGING")
                    CallStateMachine.setState(winner.call, MachineState.MISSED)
                    logEvent(winner.call, winner.contact, null, "NOT_ANSWERED_HUNG_UP_DURING_DELAY", winner.incomingTs)
                    continue
                }

                if (!ActiveCallLock.tryAcquire()) {
                    Log.d(TAG, "ActiveCallLock already locked — aborting answer for ${winner.contact.displayName}")
                    CallStateMachine.setState(winner.call, MachineState.BLOCKED_BY_PRIORITY)
                    logEvent(winner.call, winner.contact, null, "NOT_ANSWERED_ACTIVE_CALL", winner.incomingTs)
                    if (winner.contact != null) {
                        notifyMissedDuringActiveCall(winner.contact)
                    }
                    continue
                }

                CallStateMachine.setState(winner.call, MachineState.ANSWERING)
                Log.d(TAG, "Answering ${winner.contact.displayName}")

                try {
                    withContext(Dispatchers.Main) {
                        winner.call.answer(VideoProfile.STATE_AUDIO_ONLY)
                        showInCallActivity(winner.call)
                    }

                    val answeredTs = System.currentTimeMillis()
                    CallStateMachine.setState(winner.call, MachineState.ACTIVE)
                    ActiveCallHolder.currentCall = winner.call
                    ActiveCallHolder.activeCallInstance = winner.call
                    ActiveCallHolder.answeredTimestamp = answeredTs
                    ActiveCallHolder.contactName = winner.contact.displayName
                    ActiveCallHolder.notifyOnAutoAnswer = winner.notifyOnAutoAnswer
                    val rowId = logEvent(winner.call, winner.contact, null, "AUTO_ANSWERED", winner.incomingTs, answeredTs)
                    ActiveCallHolder.eventRowId = rowId
                    if (winner.notifyOnAutoAnswer) {
                        notifyAutoAnswered(winner.contact)
                    }

                    // Block all other pending calls since we now have an active call
                    val losers = ArbitrationQueue.clear()
                    losers.forEach { loser ->
                        CallStateMachine.setState(loser.call, MachineState.BLOCKED_BY_PRIORITY)
                        logEvent(loser.call, loser.contact, null, "NOT_ANSWERED_ACTIVE_CALL", loser.incomingTs)
                        if (loser.contact != null) {
                            notifyMissedDuringActiveCall(loser.contact)
                        }
                    }
                    break

                } catch (e: SecurityException) {
                    Log.e(TAG, "SecurityException while answering call", e)
                    CallStateMachine.setState(winner.call, MachineState.MANUAL_HANDLING)
                    logEvent(winner.call, winner.contact, null, "PERMISSION_ROLE_FAILURE", winner.incomingTs)
                    notifyPermissionRevoked()
                } finally {
                    ActiveCallLock.release()
                }
            }
        }
    }

    // ── Event logging ─────────────────────────────────────────────────────────

    private suspend fun logEvent(
        call: Call,
        contact: TrustedContactEntity?,
        callerHash: String?,
        resultStr: String,
        incomingTs: Long,
        answeredTs: Long? = null
    ): Long {
        val event = CallEventEntity(
            contactId         = contact?.id,
            contactName       = contact?.displayName,
            callerNumberHash  = callerHash,
            priority          = contact?.priority ?: 0,
            incomingTimestamp = incomingTs,
            answeredTimestamp = answeredTs,
            endedTimestamp    = null,
            duration          = null,
            result            = resultStr
        )
        return try {
            callEventRepo.insert(event)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log call event", e)
            -1L
        }
    }

    // ── Notifications ─────────────────────────────────────────────────────────

    private fun notifyAutoAnswered(contact: TrustedContactEntity) {
        NotificationHelper.notifyAutoAnswered(applicationContext, contact)
    }

    private fun notifyMissedDuringActiveCall(contact: TrustedContactEntity) {
        NotificationHelper.notifyMissedDuringActive(applicationContext, contact)
    }

    /** Test 08: inform the owner that auto-answer stopped working. */
    private fun notifyPermissionRevoked() {
        val nm = getSystemService(NotificationManager::class.java)
        val notification = Notification.Builder(this, PriorityCallApplication.CHANNEL_ID_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("PriorityCall — Action Required")
            .setContentText("Auto-answer stopped: SecurityException occurred")
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID_ALERT, notification)
    }

    // ── InCallActivity ────────────────────────────────────────────────────────

    /** Launch the minimal in-call screen when a call becomes active or is added. */
    private fun showInCallActivity(call: Call) {
        ActiveCallHolder.currentCall = call
        ActiveCallHolder.activeCallInstance = call
        ActiveCallHolder.uiCallState.value = call.state
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun stateLabel(state: Int): String = when (state) {
        Call.STATE_NEW           -> "NEW"
        Call.STATE_DIALING       -> "DIALING"
        Call.STATE_RINGING       -> "RINGING"
        Call.STATE_HOLDING       -> "HOLDING"
        Call.STATE_ACTIVE        -> "ACTIVE"
        Call.STATE_DISCONNECTED  -> "DISCONNECTED"
        Call.STATE_CONNECTING    -> "CONNECTING"
        Call.STATE_DISCONNECTING -> "DISCONNECTING"
        else                     -> "OTHER($state)"
    }

    private fun priorityLabel(score: Int): String = when (score) {
        100  -> "Critical"
        75   -> "High"
        50   -> "Normal"
        25   -> "Low"
        else -> "Unknown"
    }
}
