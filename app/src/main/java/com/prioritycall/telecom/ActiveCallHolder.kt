package com.prioritycall.telecom

import android.telecom.Call
import kotlinx.coroutines.flow.MutableStateFlow

object ActiveCallHolder {
    @Volatile var currentCall:        Call? = null
    @Volatile var activeCallInstance: Call? = null
    @Volatile var eventRowId:         Long  = -1L
    @Volatile var answeredTimestamp:  Long  = 0L
    @Volatile var callStartElapsedRealtime: Long = 0L
    @Volatile var contactName:        String? = null
    @Volatile var notifyOnAutoAnswer: Boolean = true

    val uiCallState = MutableStateFlow(Call.STATE_NEW)
}
