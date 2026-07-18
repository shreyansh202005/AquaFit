package com.shreyansh.aquafit

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max
import com.shreyansh.aquafit.ui.theme.LocalAquaFitGradients

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(navController: NavController) {
    val context = LocalContext.current
    val database = DatabaseProvider.getDatabase(context)
    val dao = database.waterIntakeDao()
    val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)
    val dailyGoal = prefs.getInt("dailyGoal", 3000)

    var history by remember { mutableStateOf<List<WaterIntakeEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf("Daily") }
    val tabs = listOf("Daily", "Weekly", "Monthly", "Yearly")

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            history = dao.getAllWaterIntakes()
            delay(500) // Smooth transition
            isLoading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalAquaFitGradients.current.mainBackground)
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Text(
                            "Hydration Analytics", 
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        ) 
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(Screen.AiInsights.route) }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Insights", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                    }
                } else if (history.isEmpty()) {
                    EmptyStateUI()
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        // Tab Selection
                        TabSelector(selectedTab, tabs) { selectedTab = it }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Hero Chart Section
                        HeroChartSection(history, selectedTab, dailyGoal)

                        Spacer(modifier = Modifier.height(32.dp))

                        // Hydration Insights
                        Text(
                            "Insights",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        InsightCards(history, dailyGoal)

                        Spacer(modifier = Modifier.height(32.dp))

                        // Statistics Grid
                        Text(
                            "Statistics",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        StatisticsGrid(history, dailyGoal)

                        Spacer(modifier = Modifier.height(32.dp))

                        // Achievements Section
                        Text(
                            "Achievements",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        AchievementsRow(history, prefs)

                        Spacer(modifier = Modifier.height(32.dp))

                        // Recent History List
                        Text(
                            "Recent Activity",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        RecentActivityList(history.take(10), dailyGoal)

                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TabSelector(selected: String, tabs: List<String>, onSelect: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { tab ->
                val isSelected = selected == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { onSelect(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun HeroChartSection(history: List<WaterIntakeEntity>, mode: String, dailyGoal: Int) {
    // ... same comparison logic ...
    val comparison = remember(history, mode) {
        val calendar = Calendar.getInstance()
        val currentTotal: Int
        val previousTotal: Int
        
        when (mode) {
            "Daily" -> {
                currentTotal = history.filter {
                    val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                    itemCal.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR) &&
                    itemCal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR)
                }.sumOf { it.amount }
                
                val yesterday = calendar.clone() as Calendar
                yesterday.add(Calendar.DAY_OF_YEAR, -1)
                previousTotal = history.filter {
                    val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                    itemCal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) &&
                    itemCal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR)
                }.sumOf { it.amount }
            }
            "Weekly" -> {
                currentTotal = history.filter {
                    val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                    itemCal.get(Calendar.WEEK_OF_YEAR) == calendar.get(Calendar.WEEK_OF_YEAR) &&
                    itemCal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR)
                }.sumOf { it.amount }
                
                val lastWeek = calendar.clone() as Calendar
                lastWeek.add(Calendar.WEEK_OF_YEAR, -1)
                previousTotal = history.filter {
                    val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                    itemCal.get(Calendar.WEEK_OF_YEAR) == lastWeek.get(Calendar.WEEK_OF_YEAR) &&
                    itemCal.get(Calendar.YEAR) == lastWeek.get(Calendar.YEAR)
                }.sumOf { it.amount }
            }
            else -> {
                currentTotal = 0
                previousTotal = 0
            }
        }
        
        if (previousTotal > 0) {
            val diff = ((currentTotal - previousTotal).toFloat() / previousTotal * 100).toInt()
            Pair(diff, if (diff >= 0) "+$diff% from last" else "$diff% from last")
        } else {
            Pair(0, "No data")
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .shadow(12.dp, RoundedCornerShape(32.dp)),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Hydration Trend", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (mode == "Daily") "Today" else "$mode",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (comparison.second != "No data") {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = if (comparison.first >= 0) Color(0xFF4CAF50).copy(alpha = 0.2f) else Color(0xFFFF5252).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    comparison.second,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = if (comparison.first >= 0) Color(0xFF4CAF50) else Color(0xFFFF5252),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Animated Chart Implementation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.BottomCenter
            ) {
                HydrationChart(history, mode, dailyGoal)
            }
        }
    }
}

@Composable
fun HydrationChart(history: List<WaterIntakeEntity>, mode: String, dailyGoal: Int) {
    // ... same logic ...
    val dataPoints = remember(history, mode) {
        val calendar = Calendar.getInstance()
        when (mode) {
            "Daily" -> {
                // Today's intake grouped by 3-hour slots (8 slots total)
                List(8) { i ->
                    history.filter {
                        val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        itemCal.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR) &&
                                itemCal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                                itemCal.get(Calendar.HOUR_OF_DAY) / 3 == i
                    }.sumOf { it.amount }.toFloat()
                }
            }
            "Weekly" -> {
                // Last 7 days
                List(7) { i ->
                    val targetDay = calendar.clone() as Calendar
                    targetDay.add(Calendar.DAY_OF_YEAR, -(6 - i))
                    history.filter {
                        val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        itemCal.get(Calendar.DAY_OF_YEAR) == targetDay.get(Calendar.DAY_OF_YEAR) &&
                                itemCal.get(Calendar.YEAR) == targetDay.get(Calendar.YEAR)
                    }.sumOf { it.amount }.toFloat()
                }
            }
            "Monthly" -> {
                // Last 4 weeks
                List(4) { i ->
                    val targetWeek = calendar.clone() as Calendar
                    targetWeek.add(Calendar.WEEK_OF_YEAR, -(3 - i))
                    history.filter {
                        val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        itemCal.get(Calendar.WEEK_OF_YEAR) == targetWeek.get(Calendar.WEEK_OF_YEAR) &&
                                itemCal.get(Calendar.YEAR) == targetWeek.get(Calendar.YEAR)
                    }.sumOf { it.amount }.toFloat()
                }
            }
            "Yearly" -> {
                // Last 12 months
                List(12) { i ->
                    val targetMonth = calendar.clone() as Calendar
                    targetMonth.add(Calendar.MONTH, -(11 - i))
                    history.filter {
                        val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                        itemCal.get(Calendar.MONTH) == targetMonth.get(Calendar.MONTH) &&
                                itemCal.get(Calendar.YEAR) == targetMonth.get(Calendar.YEAR)
                    }.sumOf { it.amount }.toFloat()
                }
            }
            else -> emptyList()
        }
    }

    val labels = remember(mode) {
        val calendar = Calendar.getInstance()
        when (mode) {
            "Daily" -> listOf("12a", "3a", "6a", "9a", "12p", "3p", "6p", "9p")
            "Weekly" -> List(7) { i ->
                val targetDay = calendar.clone() as Calendar
                targetDay.add(Calendar.DAY_OF_YEAR, -(6 - i))
                SimpleDateFormat("EEE", Locale.getDefault()).format(targetDay.time)
            }
            "Monthly" -> List(4) { i -> "W${i+1}" }
            "Yearly" -> List(12) { i ->
                val targetMonth = calendar.clone() as Calendar
                targetMonth.add(Calendar.MONTH, -(11 - i))
                SimpleDateFormat("MMM", Locale.getDefault()).format(targetMonth.time).take(1)
            }
            else -> emptyList()
        }
    }

    val currentGoal = when (mode) {
        "Monthly" -> dailyGoal * 7f
        "Yearly" -> dailyGoal * 30f
        else -> dailyGoal.toFloat()
    }

    val maxValue = max(dataPoints.maxOrNull() ?: 1f, currentGoal * 1.2f)
    val animatedProgress = remember { Animatable(0f) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    LaunchedEffect(dataPoints) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(1f, animationSpec = tween(1000, easing = FastOutSlowInEasing))
    }

    Column {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val spacing = if (dataPoints.size > 1) width / (dataPoints.size - 1) else width

                val path = Path()
                val fillPath = Path()

                dataPoints.forEachIndexed { index, value ->
                    val x = index * spacing
                    val y = height - (value / maxValue * height * animatedProgress.value)
                    
                    if (index == 0) {
                        path.moveTo(x, y)
                        fillPath.moveTo(x, height)
                        fillPath.lineTo(x, y)
                    } else {
                        path.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    
                    if (index == dataPoints.size - 1) {
                        fillPath.lineTo(x, height)
                        fillPath.close()
                    }
                }

                // Draw Area Fill
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.3f), Color.Transparent)
                    )
                )

                // Draw Line
                drawPath(
                    path = path,
                    color = onSurfaceColor,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Draw Points
                dataPoints.forEachIndexed { index, value ->
                    val x = index * spacing
                    val y = height - (value / maxValue * height * animatedProgress.value)
                    drawCircle(
                        color = onSurfaceColor,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 2.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
                
                // Goal Line
                val goalY = height - (currentGoal / maxValue * height)
                drawLine(
                    color = onSurfaceColor.copy(alpha = 0.3f),
                    start = Offset(0f, goalY),
                    end = Offset(width, goalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    color = onSurfaceColor.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun InsightCards(history: List<WaterIntakeEntity>, dailyGoal: Int) {
    val context = LocalContext.current
    val totalToday = history.filter { 
        val cal = Calendar.getInstance()
        val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
        itemCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
    }.sumOf { it.amount }

    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val totalYesterday = history.filter { 
        val itemCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
        itemCal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
    }.sumOf { it.amount }

    val diff = if (totalYesterday > 0) ((totalToday - totalYesterday).toFloat() / totalYesterday * 100).toInt() else 0

    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            InsightCard(
                title = "Daily Trend",
                description = if (diff >= 0) "You drank $diff% more water than yesterday! \uD83D\uDCAA" 
                             else "You are ${Math.abs(diff)}% behind yesterday. Catch up! \uD83D\uDCA7",
                icon = if (diff >= 0) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                color = if (diff >= 0) Color(0xFF4CAF50) else Color(0xFFFF9800)
            )
        }
        item {
            InsightCard(
                title = "Goal Progress",
                description = if (totalToday >= dailyGoal) "Daily goal reached! Keep it up! \uD83C\uDF89" 
                             else "You need ${dailyGoal - totalToday}ml more to reach your goal.",
                icon = Icons.Rounded.EmojiEvents,
                color = Color(0xFFFFD700)
            )
        }
    }
}

@Composable
fun InsightCard(title: String, description: String, icon: ImageVector, color: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.width(260.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = color.copy(alpha = 0.2f),
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text(description, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
fun StatisticsGrid(history: List<WaterIntakeEntity>, dailyGoal: Int) {
    val totalConsumed = history.sumOf { it.amount }
    val avgIntake = if (history.isNotEmpty()) totalConsumed / max(1, history.distinctBy {
        val cal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
        "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }.size) else 0
    val largestDrink = history.maxOfOrNull { it.amount } ?: 0

    val daysMetGoal = history.groupBy {
        val cal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
        "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }.filter { it.value.sumOf { entry -> entry.amount } >= dailyGoal }.size

    val completionRate = if (history.isNotEmpty()) (daysMetGoal.toFloat() / max(1, history.distinctBy {
        val cal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
        "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }.size) * 100).toInt() else 0

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(modifier = Modifier.weight(1f), "Total Consumed", "$totalConsumed ml", Icons.Rounded.WaterDrop, MaterialTheme.colorScheme.primary)
            StatCard(modifier = Modifier.weight(1f), "Daily Average", "$avgIntake ml", Icons.Rounded.BarChart, Color(0xFF9C27B0))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(modifier = Modifier.weight(1f), "Largest Drink", "$largestDrink ml", Icons.Rounded.LocalDrink, Color(0xFFFF5722))
            StatCard(modifier = Modifier.weight(1f), "Goal Rate", "$completionRate%", Icons.Rounded.CheckCircle, Color(0xFF4CAF50))
        }
    }
}

@Composable
fun StatCard(modifier: Modifier, title: String, value: String, icon: ImageVector, color: Color) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp)
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun AchievementsRow(history: List<WaterIntakeEntity>, prefs: SharedPreferences) {
    val currentStreak = prefs.getInt("currentStreak", 0)
    
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        item { AchievementBadge("First Sip", "First drink logged", Icons.Rounded.Celebration, true) }
        item { AchievementBadge("7-Day Streak", "Goal met for 7 days", Icons.Rounded.Whatshot, currentStreak >= 7) }
        item { AchievementBadge("Hydration Pro", "30 days logged", Icons.Rounded.Star, history.distinctBy { 
            val cal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
            "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        }.size >= 30) }
    }
}

@Composable
fun AchievementBadge(title: String, desc: String, icon: ImageVector, unlocked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(100.dp)) {
        Surface(
            color = if (unlocked) MaterialTheme.colorScheme.surface.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.2f),
            shape = CircleShape,
            modifier = Modifier.size(64.dp),
            border = if (unlocked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon, 
                    contentDescription = null, 
                    tint = if (unlocked) MaterialTheme.colorScheme.primary else Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun RecentActivityList(items: List<WaterIntakeEntity>, dailyGoal: Int) {
    val primaryColor = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEach { item ->
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = primaryColor.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.amount} ml", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        val time = SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()).format(Date(item.timestamp))
                        Text(time, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), fontSize = 12.sp)
                    }
                    Text(
                        "${(item.amount.toFloat() / dailyGoal * 100).toInt()}% Goal",
                        color = primaryColor,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateUI() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f), modifier = Modifier.size(80.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("No Hydration History", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("Start drinking water to see your progress!", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
    }
}
