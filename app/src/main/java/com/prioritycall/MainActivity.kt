package com.prioritycall

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.prioritycall.ui.MainScreen
import com.prioritycall.ui.theme.PriorityCallTheme

/**
 * Single-Activity host for the Phase 1 Compose UI.
 *
 * Responsibilities:
 *   1. Request POST_NOTIFICATIONS on API 33+ (needed for auto-answer alerts)
 *   2. Set content to [MainScreen] wrapped in [PriorityCallTheme]
 *
 * ROLE_DIALER is requested from [HomeScreen] on user action, not here —
 * requesting it silently at launch would conflict with the Explicit Consent
 * principle (PRD §3.1).
 */
class MainActivity : ComponentActivity() {

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or denied — notifications are non-blocking for core function */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermissionIfNeeded()

        setContent {
            PriorityCallTheme {
                MainScreen()
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
