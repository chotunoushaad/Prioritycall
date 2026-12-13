package com.prioritycall.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Launches a coroutine on [viewModelScope] that catches non-cancellation failures
 * (such as SQLiteException on low-storage or corrupt DB) so UI mutations fail
 * safely instead of crashing the app process.
 */
fun ViewModel.safeLaunch(
    tag: String,
    block: suspend CoroutineScope.() -> Unit
): Job = viewModelScope.launch {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(tag, "ViewModel operation failed", e)
    }
}
