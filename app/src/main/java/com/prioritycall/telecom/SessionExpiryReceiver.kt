package com.prioritycall.telecom

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.os.Build
import com.prioritycall.PriorityCallApplication
import com.prioritycall.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.app.Notification
import android.content.SharedPreferences

class SessionExpiryReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SESSION_EXPIRE = "com.prioritycall.ACTION_SESSION_EXPIRE"
        const val ACTION_PAUSE_RESUME = "com.prioritycall.ACTION_PAUSE_RESUME"
        private const val NOTIFICATION_ID_EXPIRED = 2003
        private const val NOTIFICATION_ID_RESUMED = 2004
        
        fun schedule(context: Context, expiryTimeMs: Long) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, SessionExpiryReceiver::class.java).apply {
                action = ACTION_SESSION_EXPIRE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else true
            if (canScheduleExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, expiryTimeMs, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, expiryTimeMs, pendingIntent)
            }
        }
        
        fun cancel(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, SessionExpiryReceiver::class.java).apply {
                action = ACTION_SESSION_EXPIRE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pendingIntent)
        }

        fun scheduleResume(context: Context, resumeTimeMs: Long) {
            val prefs = context.getSharedPreferences("PriorityCallPrefs", Context.MODE_PRIVATE)
            prefs.edit().putLong("pauseResumeTime", resumeTimeMs).apply()

            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, SessionExpiryReceiver::class.java).apply {
                action = ACTION_PAUSE_RESUME
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else true
            if (canScheduleExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, resumeTimeMs, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, resumeTimeMs, pendingIntent)
            }
        }
        
        fun cancelResume(context: Context) {
            val prefs = context.getSharedPreferences("PriorityCallPrefs", Context.MODE_PRIVATE)
            prefs.edit().remove("pauseResumeTime").apply()
            
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, SessionExpiryReceiver::class.java).apply {
                action = ACTION_PAUSE_RESUME
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pendingIntent)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SESSION_EXPIRE) {
            Log.d("SessionExpiryReceiver", "Session expired alarm triggered")
            CoroutineScope(Dispatchers.IO).launch {
                val db = AppDatabase.getInstance(context)
                val config = db.autoAnswerConfigDao().getConfig()
                if (config != null && config.enabled && config.sessionExpiry != null && System.currentTimeMillis() >= config.sessionExpiry) {
                    db.autoAnswerConfigDao().upsertConfig(config.copy(enabled = false, sessionExpiry = null))
                    
                    // Notify user
                    val nm = context.getSystemService(NotificationManager::class.java)
                    val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_ALERTS)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Auto-Answer Session Ended")
                        .setContentText("Your temporary auto-answer session has expired.")
                        .setAutoCancel(true)
                        .build()
                    nm.notify(NOTIFICATION_ID_EXPIRED, notification)
                }
            }
        } else if (intent.action == ACTION_PAUSE_RESUME) {
            Log.d("SessionExpiryReceiver", "Pause resume alarm triggered")
            CoroutineScope(Dispatchers.IO).launch {
                val db = AppDatabase.getInstance(context)
                val config = db.autoAnswerConfigDao().getConfig()
                if (config != null) {
                    db.autoAnswerConfigDao().upsertConfig(config.copy(enabled = true))
                    
                    val nm = context.getSystemService(NotificationManager::class.java)
                    val notification = Notification.Builder(context, PriorityCallApplication.CHANNEL_ID_ALERTS)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Auto-Answer Resumed")
                        .setContentText("Your 1-hour pause has ended.")
                        .setAutoCancel(true)
                        .build()
                    nm.notify(NOTIFICATION_ID_RESUMED, notification)
                }
                cancelResume(context)
            }
        }
    }
}
