package com.prioritycall.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prioritycall.PriorityCallApplication
import com.prioritycall.data.db.entity.CallEventEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val currentFilter: String = "All",
    val groups: List<Pair<String, List<CallEventEntity>>> = emptyList(),
    val totalCount: Int = 0
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val app           = application as PriorityCallApplication
    private val callEventRepo = app.callEventRepo
    private val _filter       = MutableStateFlow("All")

    val uiState: StateFlow<HistoryUiState> = combine(callEventRepo.allEventsFlow, _filter) { events, filter ->
        val filtered = events.filter {
            when (filter) {
                "Auto Answered" -> it.result == "AUTO_ANSWERED"
                "Missed" -> it.result.startsWith("NOT_ANSWERED") || it.result == "MISSED"
                "Declined" -> it.result == "DECLINED" || it.result == "REJECTED" || it.result == "BLOCKED_BY_PRIORITY"
                "Priority" -> it.priority >= 75 // High or Critical
                else -> true
            }
        }.sortedWith(
            compareByDescending<CallEventEntity> { it.priority }
                .thenBy { importanceScore(it.result) }
                .thenByDescending { it.incomingTimestamp }
        )

        val grouped = filtered.groupBy { priorityLabel(it.priority) }
        val orderedGroups = listOf("Critical", "High", "Normal", "Low", "Unknown")
            .mapNotNull { label ->
                grouped[label]?.let { label to it }
            }
        HistoryUiState(currentFilter = filter, groups = orderedGroups, totalCount = filtered.size)
    }.stateIn(
        scope        = viewModelScope,
        started      = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun setFilter(filter: String) {
        _filter.value = filter
    }

    private fun importanceScore(result: String): Int = when (result) {
        "AUTO_ANSWERED" -> 0
        "MISSED", "NOT_ANSWERED_HUNG_UP_DURING_DELAY" -> 1
        "NOT_ANSWERED_ACTIVE_CALL", "NOT_ANSWERED_LOCK_BUSY", "BLOCKED_BY_PRIORITY" -> 2
        "NOT_ANSWERED_OUTSIDE_SCHEDULE", "NOT_ANSWERED_CONTACT_DISABLED", "NOT_ANSWERED_PERMISSION_REVOKED" -> 3
        else -> 4
    }

    private fun priorityLabel(score: Int): String = when (score) {
        100  -> "Critical"
        75   -> "High"
        50   -> "Normal"
        25   -> "Low"
        else -> "Unknown"
    }
}
