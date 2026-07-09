package com.example.Aquafit

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)

    var showSavedMessage by remember { mutableStateOf(false) }
    var reminderEnabled by remember { mutableStateOf(prefs.getBoolean("reminderEnabled", false)) }
    var reminderMode by remember { mutableStateOf(prefs.getString("reminderMode", "Interval") ?: "Interval") }
    var reminderTime by remember { mutableStateOf(prefs.getString("reminderTime", "09:00") ?: "09:00") }
    var selectedInterval by remember { mutableStateOf(prefs.getString("reminderInterval", "1 Hour") ?: "1 Hour") }
    var customMinutes by remember { mutableStateOf(prefs.getString("customMinutes", "") ?: "") }
    var nextReminderTime by remember { mutableStateOf(prefs.getLong("nextReminderTime", 0L)) }
    
    var alarmVibrate by remember { mutableStateOf(prefs.getBoolean("alarmVibrate", true)) }
    var alarmRingtoneUri by remember { mutableStateOf(prefs.getString("alarmRingtone", Settings.System.DEFAULT_ALARM_ALERT_URI.toString())) }
    var alarmRingtoneName by remember { 
        mutableStateOf(getRingtoneName(context, alarmRingtoneUri))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                if (uri != null) {
                    alarmRingtoneUri = uri.toString()
                    alarmRingtoneName = getRingtoneName(context, alarmRingtoneUri)
                }
            }
        }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A237E), Color(0xFF2196F3), Color(0xFF00BCD4))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Reminders",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Status & Countdown Card
        StatusCard(reminderEnabled, nextReminderTime)

        Spacer(modifier = Modifier.height(24.dp))

        // Enable Switch Row
        Surface(
            color = Color.White.copy(alpha = 0.1f),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (reminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = if (reminderEnabled) Color.White else Color.White.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Master Switch",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { reminderEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF4CAF50)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        AnimatedVisibility(
            visible = reminderEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                // Mode Selection
                Text("Reminder Mode", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeChip(
                        selected = reminderMode == "Interval",
                        onClick = { reminderMode = "Interval" },
                        label = "Interval",
                        icon = Icons.Default.Timer
                    )
                    ModeChip(
                        selected = reminderMode == "Fixed Time",
                        onClick = { reminderMode = "Fixed Time" },
                        label = "Daily Fixed",
                        icon = Icons.Default.Schedule
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (reminderMode == "Interval") {
                    Text("Select Interval", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    val intervals = listOf("30 Min", "1 Hour", "2 Hour", "3 Hour", "Custom")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        intervals.forEach { interval ->
                            FilterChip(
                                selected = selectedInterval == interval,
                                onClick = { selectedInterval = interval },
                                label = { Text(interval) },
                                leadingIcon = if (selectedInterval == interval) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }

                    if (selectedInterval == "Custom") {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { if (it.all { char -> char.isDigit() }) customMinutes = it },
                            label = { Text("Minutes") },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Default.EditCalendar, null) },
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                } else {
                    Text("Daily Time", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedCard(
                        onClick = {
                            val parts = reminderTime.split(":")
                            val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
                            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                            TimePickerDialog(context, { _, hour, minute ->
                                reminderTime = String.format("%02d:%02d", hour, minute)
                            }, h, m, true).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reminderTime,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(32.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Sound & Vibration Settings
                Text("Alert Settings", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(12.dp))
                
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Ringtone") },
                            supportingContent = { Text(alarmRingtoneName ?: "Default") },
                            leadingContent = { Icon(Icons.Default.MusicNote, null) },
                            trailingContent = {
                                IconButton(onClick = {
                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(alarmRingtoneUri))
                                    }
                                    ringtoneLauncher.launch(intent)
                                }) {
                                    Icon(Icons.Default.ChevronRight, null)
                                }
                            },
                            modifier = Modifier.clickable { 
                                testRingtone(context, alarmRingtoneUri)
                            }
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text("Vibration") },
                            leadingContent = { Icon(Icons.Default.Vibration, null) },
                            trailingContent = {
                                Checkbox(checked = alarmVibrate, onCheckedChange = { alarmVibrate = it })
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                val timeParts = reminderTime.split(":")
                val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 9
                val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0

                val minutes = when (selectedInterval) {
                    "30 Min" -> 30L
                    "1 Hour" -> 60L
                    "2 Hour" -> 120L
                    "3 Hour" -> 180L
                    "Custom" -> customMinutes.toLongOrNull() ?: 60L
                    else -> 60L
                }

                prefs.edit().apply {
                    putBoolean("reminderEnabled", reminderEnabled)
                    putString("reminderInterval", selectedInterval)
                    putString("customMinutes", customMinutes)
                    putString("reminderTime", reminderTime)
                    putString("reminderMode", reminderMode)
                    putInt("reminderHour", hour)
                    putInt("reminderMinute", minute)
                    putLong("intervalMinutes", minutes)
                    putBoolean("alarmVibrate", alarmVibrate)
                    putString("alarmRingtone", alarmRingtoneUri)
                    apply()
                }

                if (reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    if (!alarmManager.canScheduleExactAlarms()) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        return@Button
                    }
                }

                if (reminderEnabled) {
                    AlarmScheduler.scheduleAlarms(context)
                    nextReminderTime = prefs.getLong("nextReminderTime", 0L)
                } else {
                    AlarmScheduler.cancelAlarms(context)
                    nextReminderTime = 0L
                }

                showSavedMessage = true
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(Icons.Default.Save, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("SAVE SETTINGS", fontWeight = FontWeight.Bold)
        }

        if (showSavedMessage) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                color = Color(0xFF4CAF50).copy(alpha = 0.1f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "✅ Reminders updated successfully!",
                    modifier = Modifier.padding(16.dp),
                    color = Color(0xFF2E7D32),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            LaunchedEffect(showSavedMessage) {
                delay(3000)
                showSavedMessage = false
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun StatusCard(enabled: Boolean, nextTime: Long) {
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }
    
    LaunchedEffect(enabled, nextTime) {
        while (enabled && nextTime > currentTime) {
            delay(1000)
            currentTime = System.currentTimeMillis()
        }
    }

    val diff = nextTime - currentTime
    val countdown = if (enabled && diff > 0) {
        val h = TimeUnit.MILLISECONDS.toHours(diff)
        val m = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
        val s = TimeUnit.MILLISECONDS.toSeconds(diff) % 60
        String.format("%02d:%02d:%02d", h, m, s)
    } else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f)
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (enabled) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.5f))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (enabled) "ALARM ACTIVE" else "REMINDERS DISABLED",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            if (enabled && nextTime > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("Next alert in", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                Text(
                    text = countdown ?: "00:00:00",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = Color.White
                )
                val sdf = SimpleDateFormat("EEEE, hh:mm a", Locale.getDefault())
                Text(
                    text = "Scheduled for: ${sdf.format(Date(nextTime))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Switch on to start tracking your hydration",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun ModeChip(selected: Boolean, onClick: () -> Unit, label: String, icon: ImageVector) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(150.dp).height(48.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) null else CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        }
    }
}

fun getRingtoneName(context: Context, uri: String?): String {
    if (uri == null) return "Default"
    return try {
        val ringtone = RingtoneManager.getRingtone(context, Uri.parse(uri))
        ringtone.getTitle(context)
    } catch (e: Exception) {
        "Default"
    }
}

fun testRingtone(context: Context, uri: String?) {
    try {
        val ringtone = RingtoneManager.getRingtone(context, Uri.parse(uri ?: Settings.System.DEFAULT_ALARM_ALERT_URI.toString()))
        ringtone.play()
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ ringtone.stop() }, 3000)
    } catch (e: Exception) {}
}
