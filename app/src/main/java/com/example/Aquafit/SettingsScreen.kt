package com.example.Aquafit

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)
    val scope = rememberCoroutineScope()
    val database = DatabaseProvider.getDatabase(context)
    val dao = database.waterIntakeDao()

    // 1. Daily Goal State
    var dailyGoal by remember { mutableStateOf(prefs.getInt("dailyGoal", 2500).toString()) }

    // 2. Profile States
    var name by remember { mutableStateOf(prefs.getString("userName", "") ?: "") }
    var age by remember { mutableStateOf(prefs.getString("userAge", "") ?: "") }
    var weightInput by remember { mutableStateOf(prefs.getString("userWeight", "") ?: "") }

    // 3. Reminder States (Unifying with AlarmScheduler keys)
    var remindersEnabled by remember { mutableStateOf(prefs.getBoolean("reminderEnabled", true)) }
    var reminderMode by remember { mutableStateOf(prefs.getString("reminderMode", "Interval") ?: "Interval") }
    var intervalMinutes by remember { mutableStateOf(prefs.getLong("intervalMinutes", 60L).toInt()) }
    var fixedTime by remember { mutableStateOf(prefs.getString("reminderTime", "08:00") ?: "08:00") }

    // 4. Notification States
    var vibrationEnabled by remember { mutableStateOf(prefs.getBoolean("vibrationEnabled", true)) }

    // 5. Appearance
    var darkMode by remember { mutableStateOf(prefs.getBoolean("darkMode", false)) }

    // UI Helpers
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showResetTodayDialog by remember { mutableStateOf(false) }
    var showResetAllDialog by remember { mutableStateOf(false) }

    // Debounced Saving & Alarm Scheduling
    LaunchedEffect(dailyGoal) {
        if (dailyGoal.isNotBlank()) {
            delay(500)
            dailyGoal.toIntOrNull()?.let { goal ->
                prefs.edit().putInt("dailyGoal", goal).apply()
            }
        }
    }

    LaunchedEffect(name, age, weightInput) {
        delay(800)
        prefs.edit().apply {
            putString("userName", name)
            putString("userAge", age)
            putString("userWeight", weightInput)
        }.apply()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF4FC3F7))
                )
            )
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Settings", fontWeight = FontWeight.ExtraBold, color = Color.White) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Daily Water Goal
                SettingsCard(title = "Hydration Goal", icon = Icons.Rounded.WaterDrop) {
                    OutlinedTextField(
                        value = dailyGoal,
                        onValueChange = { dailyGoal = it },
                        label = { Text("Daily Goal (ml)", color = Color.White.copy(alpha = 0.7f)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.Cyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                            focusedLabelColor = Color.Cyan,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                        )
                    )
                }

                // 2. Reminder Settings
                SettingsCard(title = "Reminders", icon = Icons.Rounded.Notifications) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Reminders", color = Color.White, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = remindersEnabled,
                            onCheckedChange = { enabled ->
                                remindersEnabled = enabled
                                prefs.edit().putBoolean("reminderEnabled", enabled).apply()
                                AlarmScheduler.scheduleAlarms(context)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Cyan)
                        )
                    }

                    if (remindersEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Reminder Type", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChoiceChip(selected = reminderMode == "Interval", label = "Interval") {
                                reminderMode = "Interval"
                                prefs.edit().putString("reminderMode", "Interval").apply()
                                AlarmScheduler.scheduleAlarms(context)
                            }
                            ChoiceChip(selected = reminderMode == "Fixed Time", label = "Fixed Time") {
                                reminderMode = "Fixed Time"
                                prefs.edit().putString("reminderMode", "Fixed Time").apply()
                                AlarmScheduler.scheduleAlarms(context)
                            }
                        }

                        if (reminderMode == "Interval") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Interval (Minutes)", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf(30, 60, 90, 120).forEach { mins ->
                                    ChoiceChip(selected = intervalMinutes == mins, label = mins.toString()) {
                                        intervalMinutes = mins
                                        prefs.edit().putLong("intervalMinutes", mins.toLong()).apply()
                                        AlarmScheduler.scheduleAlarms(context)
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    val calendar = Calendar.getInstance()
                                    TimePickerDialog(context, { _, h, m ->
                                        val timeStr = String.format("%02d:%02d", h, m)
                                        fixedTime = timeStr
                                        prefs.edit().apply {
                                            putString("reminderTime", timeStr)
                                            putInt("reminderHour", h)
                                            putInt("reminderMinute", m)
                                        }.apply()
                                        AlarmScheduler.scheduleAlarms(context)
                                    }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f))
                            ) {
                                Text("Set Time: $fixedTime", color = Color.White)
                            }
                        }
                    }
                }

                // 3. Notification & Alarm
                SettingsCard(title = "Notification & Alarm", icon = Icons.Rounded.Vibration) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vibration", color = Color.White)
                        Checkbox(
                            checked = vibrationEnabled,
                            onCheckedChange = {
                                vibrationEnabled = it
                                prefs.edit().putBoolean("vibrationEnabled", it).apply()
                            },
                            colors = CheckboxDefaults.colors(checkedColor = Color.Cyan)
                        )
                    }
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { NotificationHelper.showNotification(context, "AquaFit Test", "Testing notifications!") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Cyan.copy(alpha = 0.3f))
                        ) {
                            Text("Test Notification", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { /* Test Alarm logic */ },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Cyan.copy(alpha = 0.3f))
                        ) {
                            Text("Test Alarm", fontSize = 12.sp)
                        }
                    }
                }

                // 4. Profile Settings
                SettingsCard(title = "Profile Settings", icon = Icons.Rounded.Person) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsTextField(
                            value = name, 
                            label = "Name", 
                            onValueChange = { name = it },
                            imeAction = ImeAction.Next
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsTextField(
                                modifier = Modifier.weight(1f), 
                                value = age, 
                                label = "Age", 
                                onValueChange = { age = it },
                                imeAction = ImeAction.Next,
                                keyboardType = KeyboardType.Number
                            )
                            SettingsTextField(
                                modifier = Modifier.weight(1f), 
                                value = weightInput, 
                                label = "Weight (kg)", 
                                onValueChange = { weightInput = it },
                                imeAction = ImeAction.Done,
                                keyboardType = KeyboardType.Number,
                                onDone = { focusManager.clearFocus() }
                            )
                        }
                    }
                }

                // 5. Appearance
                SettingsCard(title = "Appearance", icon = Icons.Rounded.Palette) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Dark Mode", color = Color.White)
                        Switch(
                            checked = darkMode,
                            onCheckedChange = {
                                darkMode = it
                                prefs.edit().putBoolean("darkMode", it).apply()
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Cyan)
                        )
                    }
                }

                // 6. Data Management
                SettingsCard(title = "Data Management", icon = Icons.Rounded.DeleteSweep) {
                    Button(
                        onClick = { showResetTodayDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset Today's Intake", color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showResetAllDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset All App Data", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // 7. About
                SettingsCard(title = "About", icon = Icons.AutoMirrored.Rounded.HelpOutline) {
                    Text("AquaFit v1.0.0", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Developer: AquaFit Team", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                    Text(
                        "AquaFit helps you stay hydrated by tracking your water intake and providing smart reminders based on your lifestyle.",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }

        // Confirmation Dialogs
        if (showResetTodayDialog) {
            AlertDialog(
                onDismissRequest = { showResetTodayDialog = false },
                title = { Text("Reset Today?") },
                text = { Text("This will delete all water intake logs for today. Proceed?") },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            val startOfDay = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                            }.timeInMillis
                            val endOfDay = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 23)
                                set(Calendar.MINUTE, 59)
                            }.timeInMillis
                            dao.deleteIntakeForPeriod(startOfDay, endOfDay)
                            showResetTodayDialog = false
                            snackbarHostState.showSnackbar("Today's intake has been reset")
                        }
                    }) { Text("Reset") }
                },
                dismissButton = { TextButton(onClick = { showResetTodayDialog = false }) { Text("Cancel") } }
            )
        }

        if (showResetAllDialog) {
            AlertDialog(
                onDismissRequest = { showResetAllDialog = false },
                title = { Text("Reset All Data?") },
                text = { Text("This will permanently delete ALL your history and settings. This cannot be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            dao.deleteAllData()
                            prefs.edit().clear().apply()
                            showResetAllDialog = false
                            snackbarHostState.showSnackbar("All app data has been cleared")
                        }
                    }) { Text("DELETE ALL", color = Color.Red) }
                },
                dismissButton = { TextButton(onClick = { showResetAllDialog = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
fun SettingsCard(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White.copy(alpha = 0.15f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Color.Cyan, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun ChoiceChip(selected: Boolean, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) Color.Cyan else Color.White.copy(alpha = 0.2f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (selected) Color(0xFF0D47A1) else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTextField(
    value: String, 
    label: String, 
    onValueChange: (String) -> Unit, 
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Default,
    keyboardType: KeyboardType = KeyboardType.Text,
    onDone: (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.White.copy(alpha = 0.5f)) },
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.Cyan,
            focusedIndicatorColor = Color.Cyan,
            unfocusedIndicatorColor = Color.White.copy(alpha = 0.3f)
        )
    )
}
