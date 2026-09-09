package com.prioritycall.ui.settings

import android.app.Application
import android.app.role.RoleManager
import android.content.Context
import android.os.Build
import android.telecom.TelecomManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prioritycall.PriorityCallApplication
import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class SettingsUiState(
    val config: AutoAnswerConfigEntity = AutoAnswerConfigEntity(),
    val isDialerRoleHeld: Boolean = false,
    val hasAnswerCallsPermission: Boolean = false
)

/** Session options shown in the UI (Test 10). */
enum class SessionDuration(val label: String, val millis: Long?) {
    PERMANENT("Until manually disabled",   null),
    THIRTY_MINS("30 minutes",            TimeUnit.MINUTES.toMillis(30)),
    ONE_HOUR("1 hour",                   TimeUnit.HOURS.toMillis(1)),
    TWO_HOURS("2 hours",                 TimeUnit.HOURS.toMillis(2)),
    FOUR_HOURS("4 hours",               TimeUnit.HOURS.toMillis(4)),
    EIGHT_HOURS("8 hours",              TimeUnit.HOURS.toMillis(8))
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app        = application as PriorityCallApplication
    private val configRepo = app.configRepo

    val uiState: StateFlow<SettingsUiState> = configRepo.configFlow
        .map { config ->
            SettingsUiState(
                config                 = config,
                isDialerRoleHeld       = isDialerRoleHeld(application),
                hasAnswerCallsPermission = hasAnswerCallsPermission(application)
            )
        }
        .stateIn(
            scope        = viewModelScope,
            started      = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState()
        )

    fun setDefaultDelay(seconds: Int) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(defaultDelay = seconds))
    }

    fun setScheduleEnabled(enabled: Boolean) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(scheduleEnabled = enabled))
    }

    fun setScheduleStart(time: String) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(scheduleStart = time))
    }

    fun setDaysOfWeek(days: String) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(daysOfWeek = days))
    }

    fun setScheduleEnd(time: String) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(scheduleEnd = time))
    }

    fun setSessionDuration(option: SessionDuration) = viewModelScope.launch {
        val current = configRepo.getConfig()
        val expiry: Long? = when {
            option.millis == null -> null
            else -> System.currentTimeMillis() + option.millis
        }
        configRepo.updateConfig(current.copy(sessionExpiry = expiry))
        if (expiry != null) {
            com.prioritycall.telecom.SessionExpiryReceiver.schedule(app, expiry)
        } else {
            com.prioritycall.telecom.SessionExpiryReceiver.cancel(app)
        }
    }

    fun setUnknownCallerBehavior(behavior: String) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(unknownCallerBehavior = behavior))
    }

    fun setNotifyOnAutoAnswer(notify: Boolean) = viewModelScope.launch {
        val current = configRepo.getConfig()
        configRepo.updateConfig(current.copy(notifyOnAutoAnswer = notify))
    }

    fun clearHistory() = viewModelScope.launch {
        app.callEventRepo.clearAll()
    }

    private fun isDialerRoleHeld(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (context.getSystemService(Context.ROLE_SERVICE) as RoleManager)
                .isRoleHeld(RoleManager.ROLE_DIALER)
        } else {
            (context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager)
                .defaultDialerPackage == context.packageName
        }

    private fun hasAnswerCallsPermission(context: Context): Boolean =
        true
}
