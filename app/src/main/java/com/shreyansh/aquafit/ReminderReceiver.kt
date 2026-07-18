package com.shreyansh.aquafit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        
        // Acquire wake lock to ensure the system wakes up
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "AquaFit:AlarmWakeLock"
        )
        wakeLock.acquire(10000)

        // Start Alarm Service
        val serviceIntent = Intent(context, AlarmService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        // Reschedule if it's an interval alarm or recurring fixed alarm
        val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("reminderEnabled", false)
        
        if (enabled) {
            val mode = prefs.getString("reminderMode", "Interval") ?: "Interval"
            if (mode == "Interval") {
                val intervalMinutes = prefs.getLong("intervalMinutes", 60L)
                AlarmScheduler.scheduleIntervalAlarm(context, intervalMinutes)
            } else {
                // For Fixed Time, we schedule for tomorrow
                AlarmScheduler.scheduleAlarms(context)
            }
        }
        
        wakeLock.release()
    }
}
