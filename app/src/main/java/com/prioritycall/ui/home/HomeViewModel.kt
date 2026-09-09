package com.prioritycall.ui.home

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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val config: AutoAnswerConfigEntity = AutoAnswerConfigEntity(),
    val enabledContactCount: Int = 0,
    val isDialerRoleHeld: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val app        = application as PriorityCallApplication
    private val configRepo = app.configRepo
    private val contactRepo = app.trustedContactRepo

    val uiState: StateFlow<HomeUiState> = combine(
        configRepo.configFlow,
        contactRepo.enabledCountFlow
    ) { config, count ->
        HomeUiState(
            config               = config,
            enabledContactCount  = count,
            isDialerRoleHeld     = isDialerRoleHeld(application)
        )
    }.stateIn(
        scope          = viewModelScope,
        started        = SharingStarted.WhileSubscribed(5_000),
        initialValue   = HomeUiState()
    )

    init {
        viewModelScope.launch {
            uiState.collect { state ->
                if (state.config.enabled && !state.isDialerRoleHeld) {
                    configRepo.disableAutoAnswer()
                    com.prioritycall.util.NotificationHelper.notifyAlert(
                        application,
                        "Auto-Answer Disabled",
                        "PriorityCall lost the default phone app role."
                    )
                }
            }
        }
    }

    /** Toggle master switch.  Clears sessionExpiry when disabling (Test 10 cleanup). */
    fun setEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled) configRepo.enableAutoAnswer()
        else         configRepo.disableAutoAnswer()
        com.prioritycall.telecom.SessionExpiryReceiver.cancelResume(app)
    }

    /** Emergency stop (PRD §28) — one action, always reachable. */
    fun emergencyStop() = viewModelScope.launch {
        configRepo.disableAutoAnswer()
    }

    fun pauseForOneHour() = viewModelScope.launch {
        configRepo.disableAutoAnswer()
        val resumeTime = System.currentTimeMillis() + java.util.concurrent.TimeUnit.HOURS.toMillis(1)
        com.prioritycall.telecom.SessionExpiryReceiver.scheduleResume(app, resumeTime)
    }
    
    fun extendSessionByOneHour() = viewModelScope.launch {
        val config = configRepo.getConfig()
        val currentExpiry = config.sessionExpiry ?: System.currentTimeMillis()
        val newExpiry = currentExpiry + java.util.concurrent.TimeUnit.HOURS.toMillis(1)
        configRepo.updateConfig(config.copy(sessionExpiry = newExpiry))
        com.prioritycall.telecom.SessionExpiryReceiver.schedule(app, newExpiry)
    }

    private fun isDialerRoleHeld(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (context.getSystemService(Context.ROLE_SERVICE) as RoleManager)
                .isRoleHeld(RoleManager.ROLE_DIALER)
        } else {
            (context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager)
                .defaultDialerPackage == context.packageName
        }
}
