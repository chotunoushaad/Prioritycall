package com.prioritycall.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.prioritycall.PriorityCallApplication
import com.prioritycall.MainActivity
import com.prioritycall.data.db.entity.TrustedContactEntity

object NotificationHelper {

    private const val NOTIFICATION_ID_PERSISTENT = 1001
    private const val NOTIFICATION_ID_EVENT = 1002
    private const val NOTIFICATION_ID_ALERT = 1003
    
    fun updatePersistentStatus(context: Context, enabled: Boolean) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!enabled) {
            nm.cancel(NOTIFICATION_ID_PERSISTENT)
            return
        }
        
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("PriorityCall Auto-Answer is Active")
            .setContentText("Trusted contacts will be answered automatically.")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
            
        nm.notify(NOTIFICATION_ID_PERSISTENT, notification)
    }

    fun notifyAutoAnswered(context: Context, contact: TrustedContactEntity) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_CALLS)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle("Call Auto-Answered")
            .setContentText("${contact.displayName} was answered automatically.")
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID_EVENT, notification)
    }

    fun notifyCallCompleted(context: Context, contactName: String, durationMs: Long) {
        val seconds = durationMs / 1000
        val durationStr = if (seconds > 60) "${seconds / 60}m ${seconds % 60}s" else "${seconds}s"
        
        val nm = context.getSystemService(NotificationManager::class.java)
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_CALLS)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle("Auto-Answer Call Completed")
            .setContentText("$contactName • Duration: $durationStr")
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID_EVENT, notification)
    }
    
    fun notifyMissedDuringActive(context: Context, contact: TrustedContactEntity) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_CALLS)
            .setSmallIcon(android.R.drawable.stat_notify_missed_call)
            .setContentTitle("Missed Priority Call")
            .setContentText("${contact.displayName} called while you were on another call.")
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID_EVENT + 1, notification) // different ID
    }

    fun notifyAlert(context: Context, title: String, message: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID_ALERT, notification)
    }
}
