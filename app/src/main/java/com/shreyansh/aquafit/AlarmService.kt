package com.shreyansh.aquafit

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.util.Log

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        
        if (action == ACTION_STOP_ALARM) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Start as foreground service immediately
        try {
            startForeground(
                NotificationHelper.NOTIFICATION_ID,
                NotificationHelper.getReminderNotification(this)
            )
        } catch (e: Exception) {
            Log.e("AlarmService", "Failed to start foreground service", e)
        }

        startAlarm()

        // Fallback: Manually start the activity if the fullScreenIntent fails
        try {
            val alarmIntent = Intent(this, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            startActivity(alarmIntent)
        } catch (e: Exception) {
            Log.e("AlarmService", "Failed to start AlarmActivity explicitly", e)
        }
        
        return START_STICKY
    }

    private fun startAlarm() {
        val prefs = getSharedPreferences("AquaFitPrefs", MODE_PRIVATE)
        val ringtoneUriString = prefs.getString("alarmRingtone", null)
        val ringtoneUri = if (ringtoneUriString != null) Uri.parse(ringtoneUriString) else Settings.System.DEFAULT_ALARM_ALERT_URI
        val vibrate = prefs.getBoolean("alarmVibrate", true)

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@AlarmService, ringtoneUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            mediaPlayer = MediaPlayer.create(this, Settings.System.DEFAULT_ALARM_ALERT_URI)
            mediaPlayer?.isLooping = true
            mediaPlayer?.start()
        }

        if (vibrate) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            val pattern = longArrayOf(0, 500, 500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }
    }

    override fun onDestroy() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP_ALARM = "com.shreyansh.aquafit.STOP_ALARM"
    }
}
