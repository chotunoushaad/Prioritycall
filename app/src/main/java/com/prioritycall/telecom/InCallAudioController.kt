package com.prioritycall.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Bridges audio state between PriorityCallInCallService and the in-call UI.
 *
 * The InCallService owns the mute/audio-route APIs. This singleton holds a
 * reference to the active service so the UI can invoke controls and observe
 * real Telecom audio state through StateFlows — no polling, no duplicate
 * callbacks.
 *
 * THREADING: All Telecom API calls (setMuted, setAudioRoute) are safe from
 * any thread — the framework dispatches them internally.
 * StateFlow emissions are thread-safe by design.
 */
object InCallAudioController {

    private const val TAG = "InCallAudioCtrl"

    /** Set by PriorityCallInCallService.onCallAdded, cleared in onDestroy. */
    @Volatile
    var service: InCallService? = null

    // ── Observable state ──────────────────────────────────────────────────────

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted

    private val _audioRoute = MutableStateFlow(CallAudioState.ROUTE_EARPIECE)
    val audioRoute: StateFlow<Int> = _audioRoute

    private val _supportedRoutes = MutableStateFlow(
        CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER
    )
    val supportedRoutes: StateFlow<Int> = _supportedRoutes

    // ── Called by InCallService.onCallAudioStateChanged ────────────────────────

    fun onAudioStateChanged(state: CallAudioState) {
        _isMuted.value = state.isMuted
        _audioRoute.value = state.route
        _supportedRoutes.value = state.supportedRouteMask
        Log.d(TAG, "Audio state: muted=${state.isMuted} route=${routeLabel(state.route)} " +
                "supported=${state.supportedRouteMask}")
    }

    // ── Actions (called from UI) ──────────────────────────────────────────────

    fun toggleMute() {
        val svc = service ?: run {
            Log.w(TAG, "toggleMute: no active InCallService")
            return
        }
        svc.setMuted(!_isMuted.value)
    }

    fun setSpeaker(on: Boolean) {
        val svc = service ?: run {
            Log.w(TAG, "setSpeaker: no active InCallService")
            return
        }
        svc.setAudioRoute(
            if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        )
    }

    fun setAudioRoute(route: Int) {
        val svc = service ?: run {
            Log.w(TAG, "setAudioRoute: no active InCallService")
            return
        }
        svc.setAudioRoute(route)
    }

    fun playDtmfTone(digit: Char) {
        val call = ActiveCallHolder.currentCall ?: run {
            Log.w(TAG, "playDtmfTone: no active call")
            return
        }
        if (call.state != Call.STATE_ACTIVE) {
            Log.w(TAG, "playDtmfTone: call is not in STATE_ACTIVE (state=${call.state})")
            return
        }
        try {
            call.playDtmfTone(digit)
        } catch (e: Exception) {
            Log.w(TAG, "playDtmfTone failed", e)
        }
    }

    fun stopDtmfTone() {
        val call = ActiveCallHolder.currentCall ?: return
        try {
            call.stopDtmfTone()
        } catch (e: Exception) {
            Log.w(TAG, "stopDtmfTone failed", e)
        }
    }

    /** Returns true if the given route is available on this device/call. */
    fun isRouteSupported(route: Int): Boolean =
        (_supportedRoutes.value and route) != 0

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    /**
     * Clears per-call audio state (mute, route, DTMF) when a call disconnects or is removed.
     * Keeps the service reference intact for subsequent calls while InCallService is bound.
     */
    fun clearCallState() {
        stopDtmfTone()
        _isMuted.value = false
        _audioRoute.value = CallAudioState.ROUTE_EARPIECE
        _supportedRoutes.value = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER
        Log.d(TAG, "clearCallState: reset per-call audio state")
    }

    /**
     * Full teardown called when InCallService.onDestroy() fires.
     */
    fun reset() {
        clearCallState()
        service = null
        Log.d(TAG, "reset: cleared service and audio state")
    }

    private fun routeLabel(route: Int): String = when (route) {
        CallAudioState.ROUTE_EARPIECE    -> "EARPIECE"
        CallAudioState.ROUTE_SPEAKER     -> "SPEAKER"
        CallAudioState.ROUTE_BLUETOOTH   -> "BLUETOOTH"
        CallAudioState.ROUTE_WIRED_HEADSET -> "WIRED_HEADSET"
        else -> "UNKNOWN($route)"
    }
}
