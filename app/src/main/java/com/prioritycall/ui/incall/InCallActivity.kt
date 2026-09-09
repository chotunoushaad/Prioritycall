package com.prioritycall.ui.incall

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prioritycall.telecom.ActiveCallHolder
import com.prioritycall.telecom.CallStateMachine
import com.prioritycall.telecom.InCallAudioController
import com.prioritycall.telecom.MachineState
import kotlinx.coroutines.delay

/**
 * Full-screen in-call Activity shown over the lock screen.
 *
 * All call state is observed reactively from [ActiveCallHolder.uiCallState]
 * and [InCallAudioController]. No polling loops, no duplicate callbacks.
 */
class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            InCallScreen(
                onEndCall = {
                    ActiveCallHolder.currentCall?.disconnect()
                },
                onAnswerCall = {
                    ActiveCallHolder.currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
                },
                onRejectCall = { rejectCall() }
            )
        }
    }

    private fun rejectCall() {
        ActiveCallHolder.currentCall?.reject(false, null)
    }
}

// ── Theme colors ──────────────────────────────────────────────────────────────

private val BgDark = Color(0xFF0D1B2A)
private val CardBg = Color(0xFF1B2838)
private val AccentBlue = Color(0xFF99CCEE)
private val TimerColor = Color(0xFFBBDDFF)
private val ControlActive = Color(0xFF4FC3F7)
private val ControlInactive = Color(0xFF546E7A)
private val ControlDisabled = Color(0xFF37474F)

// ── Main composable ───────────────────────────────────────────────────────────

@Composable
fun InCallScreen(
    onEndCall: () -> Unit,
    onAnswerCall: () -> Unit,
    onRejectCall: () -> Unit
) {
    val callState by ActiveCallHolder.uiCallState.collectAsState()
    val isMuted by InCallAudioController.isMuted.collectAsState()
    val audioRoute by InCallAudioController.audioRoute.collectAsState()

    val number = ActiveCallHolder.currentCall?.details?.handle?.schemeSpecificPart ?: "Unknown"
    val contactName = ActiveCallHolder.contactName
    var elapsedSeconds by remember { mutableStateOf(0L) }
    var showKeypad by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val isActive = callState == Call.STATE_ACTIVE
    val isRinging = callState == Call.STATE_RINGING

    // ── Timer & disconnect handling ───────────────────────────────────────────

    LaunchedEffect(callState) {
        if (callState == Call.STATE_DISCONNECTED) {
            showKeypad = false
            InCallAudioController.stopDtmfTone()
            ActiveCallHolder.currentCall?.let {
                CallStateMachine.setState(it, MachineState.DISCONNECTED)
            }
            delay(1000)
            (context as? Activity)?.finish()
        } else if (callState == Call.STATE_ACTIVE) {
            while (true) {
                val start = ActiveCallHolder.callStartElapsedRealtime
                if (start > 0L) {
                    elapsedSeconds = (SystemClock.elapsedRealtime() - start) / 1000L
                }
                delay(500)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            InCallAudioController.stopDtmfTone()
        }
    }

    // ── Layout ────────────────────────────────────────────────────────────────

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // ── Caller info ──────────────────────────────────────────────────────

        if (contactName != null) {
            Text(
                text = contactName,
                fontSize = 28.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = number,
                fontSize = 16.sp,
                color = AccentBlue
            )
        } else {
            Text(
                text = number,
                fontSize = 32.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── Call status ──────────────────────────────────────────────────────

        val statusText = when (callState) {
            Call.STATE_RINGING       -> "Incoming call\u2026"
            Call.STATE_ACTIVE        -> "In call"
            Call.STATE_HOLDING       -> "On hold"
            Call.STATE_DIALING       -> "Dialing\u2026"
            Call.STATE_DISCONNECTED  -> "Call ended"
            else                     -> "Connecting\u2026"
        }
        Text(
            text = statusText,
            fontSize = 18.sp,
            color = AccentBlue
        )

        // ── Timer ────────────────────────────────────────────────────────────

        Spacer(modifier = Modifier.height(12.dp))
        if (isActive) {
            val m = elapsedSeconds / 60
            val s = elapsedSeconds % 60
            Text(
                text = String.format("%d:%02d", m, s),
                fontSize = 24.sp,
                color = TimerColor,
                modifier = Modifier.semantics {
                    contentDescription = "Call duration: $m minutes $s seconds"
                }
            )
        } else {
            // Placeholder so layout doesn't jump
            Text(text = " ", fontSize = 24.sp)
        }

        Spacer(modifier = Modifier.weight(1f))

        // ── DTMF keypad (shown only when toggled on and call is active) ──────

        if (showKeypad && isActive) {
            DtmfKeypad(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // ── In-call controls (Mute, Keypad, Speaker) ─────────────────────────

        if (isActive || callState == Call.STATE_HOLDING || callState == Call.STATE_DIALING) {
            val isSpeaker = audioRoute == CallAudioState.ROUTE_SPEAKER
            val isBluetooth = audioRoute == CallAudioState.ROUTE_BLUETOOTH
            val isWired = audioRoute == CallAudioState.ROUTE_WIRED_HEADSET

            val audioIcon = when {
                isBluetooth -> Icons.Filled.Bluetooth
                isWired     -> Icons.Filled.Headset
                isSpeaker   -> Icons.Filled.VolumeUp
                else        -> Icons.Filled.VolumeUp
            }
            val audioLabel = when {
                isBluetooth -> "Bluetooth"
                isWired     -> "Headset"
                isSpeaker   -> "Speaker"
                else        -> "Speaker"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Mute
                InCallControlButton(
                    icon = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    label = if (isMuted) "Unmute" else "Mute",
                    isActive = isMuted,
                    enabled = isActive,
                    onClick = { InCallAudioController.toggleMute() }
                )

                // Keypad
                InCallControlButton(
                    icon = Icons.Filled.Dialpad,
                    label = "Keypad",
                    isActive = showKeypad,
                    enabled = isActive,
                    onClick = {
                        showKeypad = !showKeypad
                        if (!showKeypad) {
                            InCallAudioController.stopDtmfTone()
                        }
                    }
                )

                // Speaker / Audio route
                InCallControlButton(
                    icon = audioIcon,
                    label = audioLabel,
                    isActive = isSpeaker || isBluetooth,
                    enabled = isActive,
                    onClick = {
                        if (isSpeaker) {
                            // Turn off speaker → go to earpiece (or BT if available)
                            InCallAudioController.setSpeaker(false)
                        } else {
                            InCallAudioController.setSpeaker(true)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }

        // ── Answer / Reject (ringing) ────────────────────────────────────────

        if (isRinging) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FloatingActionButton(
                    onClick = onRejectCall,
                    containerColor = Color.Red,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        Icons.Filled.CallEnd,
                        contentDescription = "Reject call",
                        modifier = Modifier.size(28.dp)
                    )
                }

                FloatingActionButton(
                    onClick = onAnswerCall,
                    containerColor = Color(0xFF4CAF50),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        Icons.Filled.Call,
                        contentDescription = "Answer call",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        // ── End Call (active / holding / dialing) ─────────────────────────────

        if (isActive || callState == Call.STATE_HOLDING || callState == Call.STATE_DIALING) {
            FloatingActionButton(
                onClick = onEndCall,
                containerColor = Color.Red,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Icon(
                    Icons.Filled.CallEnd,
                    contentDescription = "End call",
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ── Reusable control button ───────────────────────────────────────────────────

@Composable
private fun InCallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        !enabled  -> ControlDisabled
        isActive  -> ControlActive
        else      -> ControlInactive
    }
    val contentColor = when {
        !enabled  -> Color.Gray
        isActive  -> BgDark
        else      -> Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics {
            contentDescription = "$label: ${if (!enabled) "unavailable" else if (isActive) "on" else "off"}"
        }
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            modifier = Modifier.size(56.dp),
            onClick = { if (enabled) onClick() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null, // handled by parent semantics
                    tint = contentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (enabled) Color.White else Color.Gray,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

// ── DTMF Keypad ───────────────────────────────────────────────────────────────

private val dtmfRows = listOf(
    listOf('1' to "", '2' to "ABC", '3' to "DEF"),
    listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
    listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
    listOf('*' to "", '0' to "+", '#' to "")
)

@Composable
private fun DtmfKeypad(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        dtmfRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { (digit, letters) ->
                    DtmfKey(digit = digit, letters = letters)
                }
            }
        }
    }
}

@Composable
private fun DtmfKey(digit: Char, letters: String) {
    Surface(
        shape = CircleShape,
        color = CardBg,
        modifier = Modifier
            .size(72.dp)
            .pointerInput(digit) {
                detectTapGestures(
                    onPress = {
                        try {
                            InCallAudioController.playDtmfTone(digit)
                            tryAwaitRelease()
                        } finally {
                            InCallAudioController.stopDtmfTone()
                        }
                    }
                )
            }
            .semantics { contentDescription = "Dial $digit" }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = digit.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    fontSize = 10.sp,
                    color = AccentBlue,
                    textAlign = TextAlign.Center,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}
