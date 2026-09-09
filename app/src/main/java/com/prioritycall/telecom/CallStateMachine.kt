package com.prioritycall.telecom

import android.telecom.Call
import java.util.concurrent.ConcurrentHashMap

/**
 * Per-call state machine (PRD §12).
 *
 * State graph:
 *
 *   RINGING
 *     ↓
 *   ELIGIBILITY_CHECK
 *     ↓
 *   PRIORITY_CHECK
 *     ↓
 *   ANSWERING        (ActiveCallLock acquired here)
 *     ↓
 *   ACTIVE
 *     ↓
 *   DISCONNECTED
 *
 * Alternate exits from RINGING / ELIGIBILITY_CHECK / PRIORITY_CHECK:
 *   → REJECTED             (future: explicit reject action)
 *   → MISSED               (caller hung up before we could decide)
 *   → BLOCKED_BY_PRIORITY  (competing-call guard fired, or lock busy)
 *   → MANUAL_HANDLING      (unknown caller / master switch off)
 *
 * Purpose: prevent two async Telecom callbacks from both trying to answer
 * the same call.  Each call object is tracked by its JVM identity hash code
 * so no stable ID from the Telecom API is required.
 */
enum class MachineState {
    RINGING,
    ELIGIBILITY_CHECK,
    PRIORITY_CHECK,
    ANSWERING,
    ACTIVE,
    DISCONNECTED,
    REJECTED,
    MISSED,
    BLOCKED_BY_PRIORITY,
    MANUAL_HANDLING
}

object CallStateMachine {

    private val states = ConcurrentHashMap<Int, MachineState>()

    fun setState(call: Call, state: MachineState) {
        states[System.identityHashCode(call)] = state
    }

    fun getState(call: Call): MachineState =
        states[System.identityHashCode(call)] ?: MachineState.RINGING

    fun remove(call: Call) {
        states.remove(System.identityHashCode(call))
    }
}
