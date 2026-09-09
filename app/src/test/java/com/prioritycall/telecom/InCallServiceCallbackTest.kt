package com.prioritycall.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.*

class InCallServiceCallbackTest {

    private lateinit var mockCallA: Call
    private lateinit var mockCallB: Call
    private lateinit var mockService: InCallService

    @Before
    fun setUp() {
        ActiveCallManager.callbacks.clear()
        ActiveCallHolder.currentCall = null
        ActiveCallHolder.activeCallInstance = null
        ActiveCallHolder.callStartElapsedRealtime = 0L
        ActiveCallHolder.uiCallState.value = Call.STATE_NEW
        InCallAudioController.reset()

        mockCallA = mock(Call::class.java)
        mockCallB = mock(Call::class.java)
        mockService = mock(InCallService::class.java)

        `when`(mockCallA.state).thenReturn(Call.STATE_ACTIVE)
        `when`(mockCallB.state).thenReturn(Call.STATE_RINGING)
    }

    @After
    fun tearDown() {
        ActiveCallManager.callbacks.clear()
        ActiveCallHolder.currentCall = null
        ActiveCallHolder.activeCallInstance = null
        ActiveCallHolder.callStartElapsedRealtime = 0L
        ActiveCallHolder.uiCallState.value = Call.STATE_NEW
        InCallAudioController.reset()
    }

    @Test
    fun `Remote STATE_DISCONNECTED on active call clears state, timer, UI, and audio controller`() {
        InCallAudioController.service = mockService
        ActiveCallManager.onCallAdded(mockCallA)

        val captor = ArgumentCaptor.forClass(Call.Callback::class.java)
        verify(mockCallA).registerCallback(captor.capture())
        val callbackA = captor.value

        // Setup Call A as the active call
        ActiveCallHolder.currentCall = mockCallA
        ActiveCallHolder.activeCallInstance = mockCallA
        ActiveCallHolder.callStartElapsedRealtime = 5000L
        ActiveCallHolder.uiCallState.value = Call.STATE_ACTIVE

        // Set audio state on Call A
        val audioState = mock(CallAudioState::class.java)
        `when`(audioState.isMuted).thenReturn(true)
        `when`(audioState.route).thenReturn(CallAudioState.ROUTE_SPEAKER)
        InCallAudioController.onAudioStateChanged(audioState)

        assertTrue("Should be muted", InCallAudioController.isMuted.value)
        assertEquals(CallAudioState.ROUTE_SPEAKER, InCallAudioController.audioRoute.value)

        // Simulate remote hangup on Call A
        callbackA.onStateChanged(mockCallA, Call.STATE_DISCONNECTED)

        assertNull("currentCall should be cleared", ActiveCallHolder.currentCall)
        assertNull("activeCallInstance should be cleared", ActiveCallHolder.activeCallInstance)
        assertEquals("callStartElapsedRealtime should be cleared", 0L, ActiveCallHolder.callStartElapsedRealtime)
        assertEquals("UI state should be DISCONNECTED", Call.STATE_DISCONNECTED, ActiveCallHolder.uiCallState.value)
        assertFalse("Mute should be reset", InCallAudioController.isMuted.value)
        assertEquals("Route should be EARPIECE", CallAudioState.ROUTE_EARPIECE, InCallAudioController.audioRoute.value)
    }

    @Test
    fun `onCallRemoved on active call clears state even if disconnected callback was absent`() {
        ActiveCallManager.onCallAdded(mockCallA)

        val captor = ArgumentCaptor.forClass(Call.Callback::class.java)
        verify(mockCallA).registerCallback(captor.capture())
        val callbackA = captor.value

        ActiveCallHolder.currentCall = mockCallA
        ActiveCallHolder.activeCallInstance = mockCallA
        ActiveCallHolder.callStartElapsedRealtime = 2500L
        ActiveCallHolder.uiCallState.value = Call.STATE_ACTIVE

        // Call A removed abruptly
        ActiveCallManager.onCallRemoved(mockCallA)

        assertNull("currentCall should be cleared by onCallRemoved", ActiveCallHolder.currentCall)
        assertNull("activeCallInstance should be cleared", ActiveCallHolder.activeCallInstance)
        assertEquals(0L, ActiveCallHolder.callStartElapsedRealtime)
        assertEquals(Call.STATE_DISCONNECTED, ActiveCallHolder.uiCallState.value)
        verify(mockCallA).unregisterCallback(callbackA)
    }

    @Test
    fun `Disconnecting a secondary call does not alter primary active call timer, audio route, mute, UI state, or DTMF`() {
        InCallAudioController.service = mockService

        // Register Call A (active) and Call B (competing/secondary)
        ActiveCallManager.onCallAdded(mockCallA)
        ActiveCallManager.onCallAdded(mockCallB)

        val captorA = ArgumentCaptor.forClass(Call.Callback::class.java)
        verify(mockCallA).registerCallback(captorA.capture())

        val captorB = ArgumentCaptor.forClass(Call.Callback::class.java)
        verify(mockCallB).registerCallback(captorB.capture())
        val callbackB = captorB.value

        // Setup Call A as the established active call
        ActiveCallHolder.currentCall = mockCallA
        ActiveCallHolder.activeCallInstance = mockCallA
        val initialStartTime = 123456L
        ActiveCallHolder.callStartElapsedRealtime = initialStartTime
        ActiveCallHolder.uiCallState.value = Call.STATE_ACTIVE

        // Setup custom audio routing on Call A (e.g., Muted + Speaker)
        val audioState = mock(CallAudioState::class.java)
        `when`(audioState.isMuted).thenReturn(true)
        `when`(audioState.route).thenReturn(CallAudioState.ROUTE_SPEAKER)
        `when`(audioState.supportedRouteMask).thenReturn(
            CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER
        )
        InCallAudioController.onAudioStateChanged(audioState)

        // Act: Secondary call B is rejected / disconnected
        callbackB.onStateChanged(mockCallB, Call.STATE_DISCONNECTED)

        // Assert: Primary call A state is completely UNTOUCHED
        assertEquals("Active call must remain Call A", mockCallA, ActiveCallHolder.currentCall)
        assertEquals("activeCallInstance must remain Call A", mockCallA, ActiveCallHolder.activeCallInstance)
        assertEquals("Timer start time must not change", initialStartTime, ActiveCallHolder.callStartElapsedRealtime)
        assertEquals("UI state must remain ACTIVE", Call.STATE_ACTIVE, ActiveCallHolder.uiCallState.value)
        assertTrue("Mute must remain true on Call A", InCallAudioController.isMuted.value)
        assertEquals("Route must remain SPEAKER on Call A", CallAudioState.ROUTE_SPEAKER, InCallAudioController.audioRoute.value)

        // DTMF tone sent on Call A must still dispatch to Call A, not Call B
        InCallAudioController.playDtmfTone('7')
        verify(mockCallA).playDtmfTone('7')
        verify(mockCallB, never()).playDtmfTone(anyChar())
    }

    @Test
    fun `Removing a secondary call does not alter primary active call state`() {
        ActiveCallManager.onCallAdded(mockCallA)
        ActiveCallManager.onCallAdded(mockCallB)

        val captorB = ArgumentCaptor.forClass(Call.Callback::class.java)
        verify(mockCallB).registerCallback(captorB.capture())
        val callbackB = captorB.value

        ActiveCallHolder.currentCall = mockCallA
        ActiveCallHolder.activeCallInstance = mockCallA
        ActiveCallHolder.callStartElapsedRealtime = 9999L
        ActiveCallHolder.uiCallState.value = Call.STATE_ACTIVE

        // Secondary Call B removed
        ActiveCallManager.onCallRemoved(mockCallB)

        // Verify Call B unregistered
        verify(mockCallB).unregisterCallback(callbackB)

        // Call A must remain undisturbed
        assertEquals(mockCallA, ActiveCallHolder.currentCall)
        assertEquals(9999L, ActiveCallHolder.callStartElapsedRealtime)
        assertEquals(Call.STATE_ACTIVE, ActiveCallHolder.uiCallState.value)
    }

    @Test
    fun `A stale callback from an old call cannot affect a newer active call`() {
        ActiveCallManager.onCallAdded(mockCallA)

        val captor = ArgumentCaptor.forClass(Call.Callback::class.java)
        verify(mockCallA).registerCallback(captor.capture())
        val staleCallbackA = captor.value

        // A newer call arrives and becomes active
        val newCall = mock(Call::class.java)
        `when`(newCall.state).thenReturn(Call.STATE_ACTIVE)
        ActiveCallHolder.currentCall = newCall
        ActiveCallHolder.activeCallInstance = newCall
        ActiveCallHolder.callStartElapsedRealtime = 100L
        ActiveCallHolder.uiCallState.value = Call.STATE_ACTIVE

        // Stale callback fires a disconnected event for the old Call A
        staleCallbackA.onStateChanged(mockCallA, Call.STATE_DISCONNECTED)

        assertEquals("currentCall should not be cleared", newCall, ActiveCallHolder.currentCall)
        assertEquals(100L, ActiveCallHolder.callStartElapsedRealtime)
        assertEquals(Call.STATE_ACTIVE, ActiveCallHolder.uiCallState.value)
    }

    @Test
    fun `Removing an already cleared active call does not crash or corrupt UI state`() {
        // State already cleared
        ActiveCallHolder.currentCall = null
        ActiveCallHolder.activeCallInstance = null
        ActiveCallHolder.callStartElapsedRealtime = 0L
        ActiveCallHolder.uiCallState.value = Call.STATE_DISCONNECTED

        // Call onCallRemoved on an already-cleared call
        ActiveCallManager.onCallRemoved(mockCallA)

        assertNull(ActiveCallHolder.currentCall)
        assertEquals(0L, ActiveCallHolder.callStartElapsedRealtime)
        assertEquals(Call.STATE_DISCONNECTED, ActiveCallHolder.uiCallState.value)
    }

    @Test
    fun `Local hangup still works`() {
        ActiveCallManager.onCallAdded(mockCallA)
        ActiveCallHolder.currentCall = mockCallA

        ActiveCallHolder.currentCall?.disconnect()
        verify(mockCallA).disconnect()
    }
}
