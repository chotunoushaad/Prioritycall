package com.prioritycall.ui.home

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* result handled via onResume state refresh */ }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // ── App title ─────────────────────────────────────────────────────────
        Text(
            text  = "PriorityCall",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text  = "Trusted contacts. Auto-answered.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // ── Dialer role warning ────────────────────────────────────────────────
        if (!state.isDialerRoleHeld) {
            RoleWarningCard(onRequestRole = {
                requestDialerRole(context, roleLauncher::launch)
            })
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ── Master switch card ────────────────────────────────────────────────
        MasterSwitchCard(
            enabled       = state.config.enabled && state.isDialerRoleHeld,
            contactCount  = state.enabledContactCount,
            sessionExpiry = state.config.sessionExpiry,
            onToggle      = { toggle ->
                if (!state.isDialerRoleHeld) {
                    requestDialerRole(context, roleLauncher::launch)
                } else {
                    vm.setEnabled(toggle)
                }
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ── Emergency stop (PRD §28) — visible only when auto-answer is ON ───
        AnimatedVisibility(
            visible = state.config.enabled,
            enter   = fadeIn() + slideInVertically(),
            exit    = fadeOut() + slideOutVertically()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                EmergencyStopButton(onClick = { vm.emergencyStop() })
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { vm.pauseForOneHour() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pause (1h)")
                    }
                    
                    OutlinedButton(
                        onClick = { vm.extendSessionByOneHour() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Extend (1h)")
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MasterSwitchCard(
    enabled: Boolean,
    contactCount: Int,
    sessionExpiry: Long?,
    onToggle: (Boolean) -> Unit
) {
    val containerColor = if (enabled)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.surfaceVariant

    val onContainerColor = if (enabled)
        MaterialTheme.colorScheme.onPrimary
    else
        MaterialTheme.colorScheme.onSurface

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(20.dp),
        colors   = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (enabled) 6.dp else 2.dp)
    ) {
        Row(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment   = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (enabled) Icons.Filled.CheckCircle else Icons.Filled.Phone,
                        contentDescription = null,
                        tint   = onContainerColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text  = if (enabled) "Auto-Answer Active" else "Auto-Answer Off",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = onContainerColor
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text  = if (enabled) {
                        "$contactCount trusted ${if (contactCount == 1) "contact" else "contacts"} enabled"
                    } else {
                        "Toggle to enable automatic call answering"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = onContainerColor.copy(alpha = 0.85f)
                )

                if (enabled && sessionExpiry != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val fmtDate = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                        .format(Date(sessionExpiry))
                    Text(
                        text  = "Session expires: $fmtDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = onContainerColor.copy(alpha = 0.75f)
                    )
                }
            }

            Switch(
                checked         = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor       = Color.White,
                    checkedTrackColor       = Color.White.copy(alpha = 0.3f),
                    uncheckedThumbColor     = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor     = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            )
        }
    }
}

@Composable
private fun EmergencyStopButton(onClick: () -> Unit) {
    Button(
        onClick  = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape  = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor   = MaterialTheme.colorScheme.onError
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text  = "STOP AUTO-ANSWER",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun RoleWarningCard(onRequestRole: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Set Default Phone App") },
            text = { Text("PriorityCall must be set as your default phone app so it can automatically intercept and answer calls from your trusted contacts.\n\nAll call matching is processed locally on your device. If you decline, auto-answering will remain disabled.") },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onRequestRole()
                }) {
                    Text("Proceed")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("System Role Protection") },
            text = {
                Text(
                    "On Android 13/14+ and Samsung One UI 6+, the operating system restricts sensitive default roles for sideloaded test apps with 'App was denied access' or 'Restricted setting'.\n\n" +
                    "How to allow on this device:\n" +
                    "1. Tap 'Open App Settings' below.\n" +
                    "2. Tap the 3 dots (⋮) in the top-right corner.\n" +
                    "3. Tap 'Allow restricted settings' and confirm your PIN or fingerprint.\n" +
                    "4. If Samsung Auto Blocker is on: temporarily disable it in Settings > Security and privacy > Auto Blocker.\n" +
                    "5. Return here and tap 'Grant Default Phone Role'.\n\n" +
                    "Note: Installing via Google Play automatically clears this restriction without manual steps."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showHelpDialog = false
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }) {
                    Text("Open App Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text  = "Default Phone Role Required",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text  = "PriorityCall must be your default phone app to auto-answer calls. Tap below to grant access.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showDialog = true },
                    modifier = Modifier.weight(1f),
                    colors  = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Grant Role")
                }
                TextButton(
                    onClick = { showHelpDialog = true },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Blocked?")
                }
            }
        }
    }
}

// ── Helper ────────────────────────────────────────────────────────────────────

private fun requestDialerRole(context: Context, launch: (Intent) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
        if (!rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    } else {
        val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        if (tm.defaultDialerPackage != context.packageName) {
            launch(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName))
        }
    }
}
