package com.prioritycall.telecom

import android.telecom.Call
import android.util.Log

object ActiveCallManager {
    private const val TAG = "ActiveCallManager"
    val callbacks = mutableMapOf<Call, Call.Callback>()

    fun onCallAdded(call: Call) {
        val callback = object : Call.Callback() {
            override fun onStateChanged(c: Call, s: Int) {
                super.onStateChanged(c, s)
                Log.d(TAG, "onStateChanged: $s for call=$c")
                if (s == Call.STATE_ACTIVE) {
                    if ((ActiveCallHolder.currentCall === c || ActiveCallHolder.activeCallInstance === c) &&
                        ActiveCallHolder.callStartElapsedRealtime == 0L
                    ) {
                        ActiveCallHolder.currentCall = c
                        ActiveCallHolder.activeCallInstance = c
                        ActiveCallHolder.callStartElapsedRealtime = android.os.SystemClock.elapsedRealtime()
                        ActiveCallHolder.uiCallState.value = Call.STATE_ACTIVE
                    }
                } else if (s == Call.STATE_DISCONNECTED) {
                    if (ActiveCallHolder.currentCall === c || ActiveCallHolder.activeCallInstance === c) {
                        ActiveCallHolder.currentCall = null
                        ActiveCallHolder.activeCallInstance = null
                        ActiveCallHolder.callStartElapsedRealtime = 0L
                        ActiveCallHolder.uiCallState.value = Call.STATE_DISCONNECTED
                        InCallAudioController.clearCallState()
                    }
                }
            }
        }
        call.registerCallback(callback)
        callbacks[call] = callback
    }

    fun onCallRemoved(call: Call) {
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        if (ActiveCallHolder.currentCall === call || ActiveCallHolder.activeCallInstance === call) {
            ActiveCallHolder.currentCall = null
            ActiveCallHolder.activeCallInstance = null
            ActiveCallHolder.callStartElapsedRealtime = 0L
            ActiveCallHolder.uiCallState.value = Call.STATE_DISCONNECTED
            InCallAudioController.clearCallState()
        }
    }
}
