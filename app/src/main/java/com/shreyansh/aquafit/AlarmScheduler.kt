package com.shreyansh.aquafit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {

    private const val ALARM_REQUEST_CODE = 1001
    private const val SNOOZE_REQUEST_CODE = 1002
    private const val VIEW_ALARM_REQUEST_CODE = 1003

    fun scheduleAlarms(context: Context) {
        val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("reminderEnabled", false)
        
        if (!enabled) {
            cancelAlarms(context)
            return
        }

        val mode = prefs.getString("reminderMode", "Interval") ?: "Interval"
        
        if (mode == "Fixed Time") {
            val hour = prefs.getInt("reminderHour", 9)
            val minute = prefs.getInt("reminderMinute", 0)
            scheduleFixedAlarm(context, hour, minute)
        } else {
            val intervalMinutes = prefs.getLong("intervalMinutes", 60L)
            scheduleIntervalAlarm(context, intervalMinutes)
        }
    }

    private fun scheduleFixedAlarm(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, ALARM_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        setExactAlarm(context, alarmManager, calendar.timeInMillis, pendingIntent)
        
        context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE).edit()
            .putLong("nextReminderTime", calendar.timeInMillis)
            .apply()
    }

    fun scheduleIntervalAlarm(context: Context, minutes: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, ALARM_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = System.currentTimeMillis() + (minutes * 60 * 1000)

        setExactAlarm(context, alarmManager, triggerAtMillis, pendingIntent)
        
        context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE).edit()
            .putLong("nextReminderTime", triggerAtMillis)
            .apply()
    }

    fun scheduleSnooze(context: Context, minutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, SNOOZE_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = System.currentTimeMillis() + (minutes * 60 * 1000)

        setExactAlarm(context, alarmManager, triggerAtMillis, pendingIntent)
        
        context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE).edit()
            .putLong("nextReminderTime", triggerAtMillis)
            .apply()
    }

    private fun setExactAlarm(context: Context, alarmManager: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                val showIntent = Intent(context, MainActivity::class.java)
                val showPendingIntent = PendingIntent.getActivity(
                    context, VIEW_ALARM_REQUEST_CODE, showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val showIntent = Intent(context, MainActivity::class.java)
            val showPendingIntent = PendingIntent.getActivity(
                context, VIEW_ALARM_REQUEST_CODE, showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        
        val pendingIntent = PendingIntent.getBroadcast(
            context, ALARM_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        val snoozeIntent = PendingIntent.getBroadcast(
            context, SNOOZE_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(snoozeIntent)
        
        context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE).edit()
            .remove("nextReminderTime")
            .apply()
    }
}
