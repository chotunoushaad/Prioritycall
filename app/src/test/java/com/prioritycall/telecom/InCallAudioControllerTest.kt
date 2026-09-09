package com.prioritycall.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

class InCallAudioControllerTest {

    private lateinit var mockService: InCallService
    private lateinit var mockCall: Call

    @Before
    fun setUp() {
        InCallAudioController.reset()
        ActiveCallHolder.currentCall = null
        mockService = mock(InCallService::class.java)
        mockCall = mock(Call::class.java)
        `when`(mockCall.state).thenReturn(Call.STATE_ACTIVE)
    }

    @After
    fun tearDown() {
        InCallAudioController.reset()
        ActiveCallHolder.currentCall = null
    }

    @Test
    fun `onAudioStateChanged updates muted, route, and supportedRoutes StateFlows`() {
        val audioState = mock(CallAudioState::class.java)
        `when`(audioState.isMuted).thenReturn(true)
        `when`(audioState.route).thenReturn(CallAudioState.ROUTE_SPEAKER)
        `when`(audioState.supportedRouteMask).thenReturn(
            CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER or CallAudioState.ROUTE_BLUETOOTH
        )

        InCallAudioController.onAudioStateChanged(audioState)

        assertTrue("isMuted should be true", InCallAudioController.isMuted.value)
        assertEquals("route should be SPEAKER", CallAudioState.ROUTE_SPEAKER, InCallAudioController.audioRoute.value)
        assertEquals(
            "supportedRoutes should match mask",
            CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER or CallAudioState.ROUTE_BLUETOOTH,
            InCallAudioController.supportedRoutes.value
        )
    }

    @Test
    fun `toggleMute inverts current muted state and dispatches to InCallService`() {
        InCallAudioController.service = mockService

        // Initially not muted -> toggleMute should call setMuted(true)
        assertFalse(InCallAudioController.isMuted.value)
        InCallAudioController.toggleMute()
        verify(mockService).setMuted(true)

        // Simulate framework notifying mute state change
        val mutedState = mock(CallAudioState::class.java)
        `when`(mutedState.isMuted).thenReturn(true)
        InCallAudioController.onAudioStateChanged(mutedState)

        // Now muted -> toggleMute should call setMuted(false)
        InCallAudioController.toggleMute()
        verify(mockService).setMuted(false)
    }

    @Test
    fun `setSpeaker dispatches correct route to InCallService`() {
        InCallAudioController.service = mockService

        InCallAudioController.setSpeaker(true)
        verify(mockService).setAudioRoute(CallAudioState.ROUTE_SPEAKER)

        InCallAudioController.setSpeaker(false)
        verify(mockService).setAudioRoute(CallAudioState.ROUTE_EARPIECE)
    }

    @Test
    fun `setAudioRoute dispatches specified route to InCallService`() {
        InCallAudioController.service = mockService

        InCallAudioController.setAudioRoute(CallAudioState.ROUTE_BLUETOOTH)
        verify(mockService).setAudioRoute(CallAudioState.ROUTE_BLUETOOTH)
    }

    @Test
    fun `playDtmfTone and stopDtmfTone delegate to active Call`() {
        ActiveCallHolder.currentCall = mockCall

        InCallAudioController.playDtmfTone('5')
        verify(mockCall).playDtmfTone('5')

        InCallAudioController.stopDtmfTone()
        verify(mockCall).stopDtmfTone()
    }

    @Test
    fun `playDtmfTone is ignored when call is not in STATE_ACTIVE`() {
        `when`(mockCall.state).thenReturn(Call.STATE_RINGING)
        ActiveCallHolder.currentCall = mockCall

        InCallAudioController.playDtmfTone('9')
        verify(mockCall, never()).playDtmfTone(anyChar())
    }

    @Test
    fun `stopDtmfTone handles framework exceptions gracefully`() {
        ActiveCallHolder.currentCall = mockCall
        doThrow(RuntimeException("Call already disconnected")).`when`(mockCall).stopDtmfTone()

        // Must not throw
        InCallAudioController.stopDtmfTone()
    }

    @Test
    fun `isRouteSupported correctly checks bitmask`() {
        val audioState = mock(CallAudioState::class.java)
        `when`(audioState.supportedRouteMask).thenReturn(
            CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER
        )
        InCallAudioController.onAudioStateChanged(audioState)

        assertTrue(InCallAudioController.isRouteSupported(CallAudioState.ROUTE_EARPIECE))
        assertTrue(InCallAudioController.isRouteSupported(CallAudioState.ROUTE_SPEAKER))
        assertFalse(InCallAudioController.isRouteSupported(CallAudioState.ROUTE_BLUETOOTH))
    }

    @Test
    fun `clearCallState resets mute and route but preserves service reference`() {
        InCallAudioController.service = mockService
        ActiveCallHolder.currentCall = mockCall

        val audioState = mock(CallAudioState::class.java)
        `when`(audioState.isMuted).thenReturn(true)
        `when`(audioState.route).thenReturn(CallAudioState.ROUTE_SPEAKER)
        InCallAudioController.onAudioStateChanged(audioState)

        InCallAudioController.clearCallState()

        // Service is preserved so subsequent calls can still route
        assertEquals(mockService, InCallAudioController.service)
        assertFalse("isMuted should be reset to false", InCallAudioController.isMuted.value)
        assertEquals("route should be EARPIECE", CallAudioState.ROUTE_EARPIECE, InCallAudioController.audioRoute.value)
        // DTMF tone should have been stopped
        verify(mockCall).stopDtmfTone()
    }

    @Test
    fun `reset clears service and restores defaults`() {
        InCallAudioController.service = mockService
        val audioState = mock(CallAudioState::class.java)
        `when`(audioState.isMuted).thenReturn(true)
        `when`(audioState.route).thenReturn(CallAudioState.ROUTE_SPEAKER)
        InCallAudioController.onAudioStateChanged(audioState)

        InCallAudioController.reset()

        assertNull("service should be null", InCallAudioController.service)
        assertFalse("isMuted should be reset to false", InCallAudioController.isMuted.value)
        assertEquals("route should be EARPIECE", CallAudioState.ROUTE_EARPIECE, InCallAudioController.audioRoute.value)
    }
}
