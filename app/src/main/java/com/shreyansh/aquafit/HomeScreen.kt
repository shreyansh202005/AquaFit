package com.shreyansh.aquafit

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import com.shreyansh.aquafit.ui.theme.LocalAquaFitGradients

@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = DatabaseProvider.getDatabase(context)
    val dao = database.waterIntakeDao()
    val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)

    // State
    var waterIntake by remember { mutableStateOf(0) }
    var dailyGoal by remember { mutableStateOf(prefs.getInt("dailyGoal", 3000)) }
    var currentStreak by remember { mutableStateOf(prefs.getInt("currentStreak", 0)) }
    var longestStreak by remember { mutableStateOf(prefs.getInt("longestStreak", 0)) }
    var lastGoalDate by remember { mutableStateOf(prefs.getString("lastGoalDate", "")) }
    
    var showGoalDialog by remember { mutableStateOf(false) }
    var goalText by remember { mutableStateOf(dailyGoal.toString()) }

    // Load today's intake and check streak
    LaunchedEffect(Unit) {
        val calendar = Calendar.getInstance()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
        
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)

        // Reset current streak if missed yesterday
        if (lastGoalDate != today && lastGoalDate != yesterday) {
            currentStreak = 0
            prefs.edit().putInt("currentStreak", 0).apply()
        }

        calendar.time = Date()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startOfDay = calendar.timeInMillis
        
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfDay = calendar.timeInMillis

        waterIntake = dao.getIntakeForPeriod(startOfDay, endOfDay) ?: 0
        dailyGoal = prefs.getInt("dailyGoal", 3000)
    }

    val progress = (waterIntake.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "progress"
    )

    val isGoalAchieved = waterIntake >= dailyGoal
    val extraWater = if (waterIntake > dailyGoal) waterIntake - dailyGoal else 0
    val remainingWater = if (waterIntake < dailyGoal) dailyGoal - waterIntake else 0

    fun checkAndTrackStreak() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        if (waterIntake >= dailyGoal && lastGoalDate != today) {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)

            if (lastGoalDate == yesterday) {
                currentStreak++
            } else {
                currentStreak = 1
            }

            if (currentStreak > longestStreak) {
                longestStreak = currentStreak
            }

            lastGoalDate = today
            
            prefs.edit()
                .putInt("currentStreak", currentStreak)
                .putInt("longestStreak", longestStreak)
                .putString("lastGoalDate", lastGoalDate)
                .apply()

            NotificationHelper.sendGoalAchievedNotification(context)
        }
    }

    fun addWater(amount: Int) {
        val timestamp = System.currentTimeMillis()
        waterIntake += amount
        scope.launch {
            dao.insertWaterIntake(WaterIntakeEntity(amount = amount, timestamp = timestamp))
            checkAndTrackStreak()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalAquaFitGradients.current.mainBackground)
    ) {
        Scaffold(
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { navController.navigate(Screen.AiCoach.route) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Coach")
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Stay Hydrated \uD83D\uDCA7",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
                IconButton(
                    onClick = { navController.navigate(Screen.Settings.route) },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onBackground)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Main Progress Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(
                        brush = if (isGoalAchieved) 
                            Brush.verticalGradient(listOf(Color(0xFF4CAF50), Color(0xFF81C784)))
                        else 
                            Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)),
                        shape = RoundedCornerShape(32.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.size(220.dp),
                            color = Color.White,
                            strokeWidth = 16.dp,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isGoalAchieved) "Goal Reached! \uD83C\uDF89" else "Completed",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatSmallCard(
                    modifier = Modifier.weight(1f),
                    title = "Remaining",
                    value = "$remainingWater ml",
                    icon = Icons.Rounded.HourglassEmpty,
                    color = MaterialTheme.colorScheme.primary
                )
                if (extraWater > 0) {
                    StatSmallCard(
                        modifier = Modifier.weight(1f),
                        title = "Extra Water",
                        value = "$extraWater ml",
                        icon = Icons.Rounded.Celebration,
                        color = Color(0xFF4CAF50)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dashboard Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardCard(
                    modifier = Modifier.weight(1f),
                    title = "Consumed",
                    value = "$waterIntake ml",
                    icon = Icons.Rounded.WaterDrop,
                    iconColor = MaterialTheme.colorScheme.primary
                )
                DashboardCard(
                    modifier = Modifier.weight(1f),
                    title = "Daily Goal",
                    value = "$dailyGoal ml",
                    icon = Icons.Rounded.Flag,
                    iconColor = Color(0xFFFF9800)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DashboardCard(
                    modifier = Modifier.weight(1f),
                    title = "Current Streak",
                    value = "$currentStreak Days",
                    icon = Icons.Rounded.Whatshot,
                    iconColor = Color(0xFFFF5722)
                )
                DashboardCard(
                    modifier = Modifier.weight(1f),
                    title = "Longest Streak",
                    value = "$longestStreak Days",
                    icon = Icons.Rounded.EmojiEvents,
                    iconColor = Color(0xFFFFD700)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Quick Add Section
            Text(
                text = "Quick Add",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.align(Alignment.Start)
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickAddButton(modifier = Modifier.weight(1f), amount = 100) { addWater(100) }
                QuickAddButton(modifier = Modifier.weight(1f), amount = 250) { addWater(250) }
                QuickAddButton(modifier = Modifier.weight(1f), amount = 500) { addWater(500) }
                QuickAddButton(modifier = Modifier.weight(1f), amount = 1000) { addWater(1000) }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Update Daily Goal") },
            text = {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    label = { Text("Goal in ml") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    goalText.toIntOrNull()?.let {
                        dailyGoal = it
                        prefs.edit().putInt("dailyGoal", it).apply()
                    }
                    showGoalDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") }
            }
        )
    }
}
}

@Composable
fun DashboardCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    iconColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Surface(
                color = iconColor.copy(alpha = 0.1f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontWeight = FontWeight.Medium)
            Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun StatSmallCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontWeight = FontWeight.Medium)
                Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun QuickAddButton(
    modifier: Modifier = Modifier,
    amount: Int,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "+$amount", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(text = "ml", fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}
