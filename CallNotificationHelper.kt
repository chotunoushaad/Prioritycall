package com.prioritycall.telecom

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.prioritycall.MainActivity
import com.prioritycall.PriorityCallApplication
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.domain.Priority
import com.prioritycall.ui.incall.InCallActivity

/**
 * Encapsulates Telecom-related notifications so [PriorityCallInCallService]
 * focuses solely on call routing and lifecycle orchestration (SRP).
 */
object CallNotificationHelper {

    private const val TAG = "PriorityCallNotify"
    private const val NOTIFICATION_ID_AUTO_ANSWER = 2001
    private const val NOTIFICATION_ID_ALERT       = 2002

    fun notifyAutoAnswered(context: Context, contact: TrustedContactEntity) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val priorityText = Priority.fromScore(contact.priority).label
        val openInCallIntent = Intent(context, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_AUTO_ANSWER,
            openInCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_CALLS)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Auto-answered call")
            .setContentText("Call from ${contact.displayName} ($priorityText) answered automatically")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        postSafely(nm, NOTIFICATION_ID_AUTO_ANSWER, notification, "auto-answer")
    }

    fun notifyPermissionRevoked(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_ALERT,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("PriorityCall — Action Required")
            .setContentText("Auto-answer stopped: ANSWER_PHONE_CALLS permission may have been revoked")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        postSafely(nm, NOTIFICATION_ID_ALERT, notification, "permission alert")
    }

    private fun postSafely(
        nm: NotificationManager,
        id: Int,
        notification: Notification,
        label: String
    ) {
        try {
            nm.notify(id, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS denied — skipping $label notification", e)
        }
    }
}
