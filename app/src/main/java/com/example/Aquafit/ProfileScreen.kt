package com.example.Aquafit

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.*
import kotlin.math.pow
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)
    val scope = rememberCoroutineScope()
    
    // User State
    var name by remember { mutableStateOf(prefs.getString("userName", "") ?: "") }
    var age by remember { mutableStateOf(prefs.getString("userAge", "") ?: "") }
    var weight by remember { mutableStateOf(prefs.getString("userWeight", "") ?: "") }
    var height by remember { mutableStateOf(prefs.getString("userHeight", "") ?: "") }
    var gender by remember { mutableStateOf(prefs.getString("userGender", "Male") ?: "Male") }
    var activityLevel by remember { mutableStateOf(prefs.getString("activityLevel", "Moderate") ?: "Moderate") }
    var profileImageUri by remember { mutableStateOf(prefs.getString("profileImage", null)) }
    
    // Stats
    val currentStreak = prefs.getInt("currentStreak", 0)
    val longestStreak = prefs.getInt("longestStreak", 0)
    val totalConsumed = prefs.getInt("totalConsumed", 0)
    val goalsAchieved = prefs.getInt("goalsAchieved", 0)

    val recommendedGoal = remember(weight, activityLevel) {
        val weightKg = weight.toIntOrNull() ?: 0
        if (weightKg == 0) 2500 else {
            when (activityLevel) {
                "Low" -> weightKg * 30
                "Moderate" -> weightKg * 35
                "High" -> weightKg * 40
                else -> weightKg * 35
            }
        }
    }
    
    val currentGoal = prefs.getInt("dailyGoal", recommendedGoal)
    
    val bmi = remember(weight, height) {
        val w = weight.toFloatOrNull() ?: 0f
        val h = (height.toFloatOrNull() ?: 0f) / 100f
        if (h > 0) w / h.pow(2) else 0f
    }

    var isSaving by remember { mutableStateOf(false) }
    var showSuccess by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF4FC3F7))
                )
            )
    ) {
        FloatingBubbles()

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Text("AquaFit Profile", fontWeight = FontWeight.ExtraBold, color = Color.White) 
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
                    actions = {
                        IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }
                )
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                // Profile Avatar with Sloshing Water Animation
                ProfileAvatarSection(profileImageUri) { uri ->
                    val savedUri = saveImageToInternalStorage(context, uri)
                    savedUri?.let {
                        profileImageUri = it.toString()
                        prefs.edit().putString("profileImage", it.toString()).apply()
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Personalized Greeting
                Text(
                    if (name.isNotBlank()) "Hello, $name 👋" else "Welcome to AquaFit 👋",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "Let's stay hydrated today!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Completion Progress
                ProfileCompletionBar(calculateCompletion(name, age, weight, height))

                Spacer(modifier = Modifier.height(32.dp))

                // Personal Info Section
                SectionTitle("Personal Details")
                PersonalInfoGrid(
                    name = name, onNameChange = { name = it },
                    age = age, onAgeChange = { age = it },
                    weight = weight, onWeightChange = { weight = it },
                    height = height, onHeightChange = { height = it }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Lifestyle Choices
                SectionTitle("Lifestyle")
                SelectionChips(
                    title = "Gender",
                    options = listOf("Male", "Female", "Other"),
                    selected = gender,
                    onSelect = { gender = it }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                SelectionChips(
                    title = "Activity Level",
                    options = listOf("Low", "Moderate", "High"),
                    selected = activityLevel,
                    onSelect = { activityLevel = it }
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Hydration Goal Dashboard
                HydrationGoalCard(currentGoal, recommendedGoal)

                Spacer(modifier = Modifier.height(32.dp))

                // BMI Health Indicator
                BMICard(bmi)

                Spacer(modifier = Modifier.height(32.dp))

                // Statistics Dashboard
                SectionTitle("Hydration Statistics")
                StatsGrid(currentStreak, longestStreak, totalConsumed, goalsAchieved)

                Spacer(modifier = Modifier.height(32.dp))

                // Achievement Badges
                SectionTitle("Achievements")
                AchievementBadges(currentStreak, goalsAchieved)

                Spacer(modifier = Modifier.height(40.dp))

                // Premium Animated Save Button
                AnimatedSaveButton(isSaving, showSuccess) {
                    scope.launch {
                        isSaving = true
                        prefs.edit().apply {
                            putString("userName", name)
                            putString("userAge", age)
                            putString("userWeight", weight)
                            putString("userHeight", height)
                            putString("userGender", gender)
                            putString("activityLevel", activityLevel)
                            putInt("dailyGoal", recommendedGoal)
                        }.apply()
                        delay(1500)
                        isSaving = false
                        showSuccess = true
                        delay(2000)
                        showSuccess = false
                    }
                }

                Spacer(modifier = Modifier.height(50.dp))
            }
        }
    }
}

@Composable
fun ProfileAvatarSection(imageUri: String?, onImageSelected: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? -> uri?.let { onImageSelected(it) } }

    Box(contentAlignment = Alignment.BottomEnd) {
        Surface(
            modifier = Modifier
                .size(130.dp)
                .shadow(20.dp, CircleShape)
                .border(4.dp, Color.White.copy(alpha = 0.6f), CircleShape),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.2f)
        ) {
            if (imageUri != null) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Profile Picture",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                WaterSloshAvatar()
            }
        }
        
        FloatingActionButton(
            onClick = { launcher.launch("image/*") },
            modifier = Modifier.size(42.dp).offset(x = (-4).dp, y = (-4).dp),
            containerColor = Color(0xFF00B0FF),
            contentColor = Color.White,
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun WaterSloshAvatar() {
    val infiniteTransition = rememberInfiniteTransition(label = "water_slosh")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_offset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val waveHeight = 15f
        
        val path = Path()
        path.moveTo(0f, height * 0.4f)
        
        for (x in 0..width.toInt()) {
            val y = height * 0.5f + sin(x * 0.05f + waveOffset) * waveHeight
            path.lineTo(x.toFloat(), y)
        }
        
        path.lineTo(width, height)
        path.lineTo(0f, height)
        path.close()

        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF81D4FA), Color(0xFF0288D1))
            )
        )
        
        // Draw a small bubble or icon on top
        drawCircle(
            color = Color.White.copy(alpha = 0.3f),
            radius = 10f,
            center = Offset(width * 0.3f, height * 0.3f)
        )
    }
    
    Box(contentAlignment = Alignment.Center) {
        Icon(
            Icons.Rounded.WaterDrop, 
            contentDescription = null, 
            modifier = Modifier.size(48.dp), 
            tint = Color.White.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun ProfileCompletionBar(progress: Float) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "completion_anim"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text("Profile Completion", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text("${(progress * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF00E5FF), Color(0xFF00B0FF))
                        )
                    )
            )
        }
    }
}

@Composable
fun PersonalInfoGrid(
    name: String, onNameChange: (String) -> Unit,
    age: String, onAgeChange: (String) -> Unit,
    weight: String, onWeightChange: (String) -> Unit,
    height: String, onHeightChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModernTextField(value = name, onValueChange = onNameChange, label = "Full Name", icon = Icons.Rounded.Person)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ModernTextField(value = age, onValueChange = onAgeChange, label = "Age", icon = Icons.Rounded.Cake, modifier = Modifier.weight(1f))
            ModernTextField(value = weight, onValueChange = onWeightChange, label = "Weight (kg)", icon = Icons.Rounded.Scale, modifier = Modifier.weight(1f))
        }
        ModernTextField(value = height, onValueChange = onHeightChange, label = "Height (cm)", icon = Icons.Rounded.Height)
    }
}

@Composable
fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF81D4FA), modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            TextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Color.Cyan
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }
}

@Composable
fun SelectionChips(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column {
        Text(title, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(options) { option ->
                val isSelected = option == selected
                Surface(
                    onClick = { onSelect(option) },
                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.2f)),
                    shadowElevation = if (isSelected) 8.dp else 0.dp
                ) {
                    Text(
                        text = option,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                        color = if (isSelected) Color(0xFF0D47A1) else Color.White,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun HydrationGoalCard(currentGoal: Int, recommended: Int) {
    val progress = (currentGoal.toFloat() / recommended).coerceIn(0f, 1.5f)
    val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(1500), label = "goal_circle")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f))
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF00B0FF).copy(alpha = 0.1f), Color(0xFF00E5FF).copy(alpha = 0.3f))
                    )
                )
                .padding(24.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(90.dp)) {
                    CircularProgressIndicator(
                        progress = animatedProgress,
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Cyan,
                        strokeWidth = 10.dp,
                        trackColor = Color.White.copy(alpha = 0.1f),
                        strokeCap = StrokeCap.Round
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(progress * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
                
                Spacer(modifier = Modifier.width(20.dp))
                
                Column {
                    Text("Hydration Target", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text("Recommended: $recommended ml", color = Color(0xFF81D4FA), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        if (currentGoal >= recommended) "Perfect! Stay consistent. \uD83D\uDCA7" 
                        else "Hydrate more to reach your goal!",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun BMICard(bmi: Float) {
    val status = when {
        bmi < 18.5 -> "Underweight"
        bmi < 25 -> "Normal"
        bmi < 30 -> "Overweight"
        else -> "Obese"
    }
    val statusColor = when (status) {
        "Normal" -> Color(0xFF4CAF50)
        "Underweight" -> Color(0xFFFFC107)
        "Overweight" -> Color(0xFFFF9800)
        else -> Color(0xFFFF5252)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Your BMI Score", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
                    Text(String.format("%.1f", bmi), color = Color.White, fontWeight = FontWeight.Black, fontSize = 32.sp)
                }
                Surface(color = statusColor.copy(alpha = 0.25f), shape = RoundedCornerShape(14.dp)) {
                    Text(status, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = statusColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            // Animated BMI scale can be added here
            LinearProgressIndicator(
                progress = (bmi / 40f).coerceIn(0f, 1f),
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = statusColor,
                trackColor = Color.White.copy(alpha = 0.1f)
            )
        }
    }
}

@Composable
fun StatsGrid(streak: Int, longest: Int, total: Int, achieved: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatItem(modifier = Modifier.weight(1f), "Current Streak", "$streak days", Icons.Rounded.Whatshot, Color(0xFFFF7043))
            StatItem(modifier = Modifier.weight(1f), "Longest Streak", "$longest days", Icons.Rounded.EmojiEvents, Color(0xFFFFD54F))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatItem(modifier = Modifier.weight(1f), "Total Intake", "${total/1000}L", Icons.Rounded.Opacity, Color(0xFF4FC3F7))
            StatItem(modifier = Modifier.weight(1f), "Goals Hit", achieved.toString(), Icons.Rounded.Verified, Color(0xFF81C784))
        }
    }
}

@Composable
fun StatItem(modifier: Modifier, title: String, value: String, icon: ImageVector, color: Color) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.1f),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text(title, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun AchievementBadges(streak: Int, goals: Int) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        item { BadgeItem("First Goal", Icons.Rounded.DoneAll, goals >= 1) }
        item { BadgeItem("7-Day Streak", Icons.Rounded.LocalFireDepartment, streak >= 7) }
        item { BadgeItem("30-Day Streak", Icons.Rounded.AutoAwesome, streak >= 30) }
        item { BadgeItem("Hydra-Pro", Icons.Rounded.MilitaryTech, goals >= 50) }
    }
}

@Composable
fun BadgeItem(title: String, icon: ImageVector, unlocked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(75.dp)
                .shadow(if (unlocked) 12.dp else 0.dp, CircleShape)
                .clip(CircleShape)
                .background(if (unlocked) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.3f))
                .border(2.dp, if (unlocked) Color.Cyan else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (unlocked) Color.Cyan else Color.Gray, modifier = Modifier.size(34.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, color = if (unlocked) Color.White else Color.White.copy(alpha = 0.4f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AnimatedSaveButton(isSaving: Boolean, success: Boolean, onClick: () -> Unit) {
    val state = if (isSaving) "saving" else if (success) "success" else "idle"
    
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(60.dp).shadow(8.dp, RoundedCornerShape(30.dp)),
        shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (success) Color(0xFF43A047) else Color.White,
            contentColor = if (success) Color.White else Color(0xFF0D47A1)
        ),
        enabled = !isSaving
    ) {
        AnimatedContent(targetState = state, label = "SaveButtonAnim") { target ->
            when (target) {
                "saving" -> CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Color(0xFF0D47A1), strokeWidth = 3.dp)
                "success" -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Settings Saved!", fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
                else -> Text("SAVE PROFILE & GOALS", fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun FloatingBubbles() {
    val infiniteTransition = rememberInfiniteTransition(label = "bubbles")
    
    // Generate bubble data once
    val bubbleData = remember {
        List(12) {
            val startX = (Math.random() * 1200).toFloat()
            val duration = (5000 + Math.random() * 7000).toInt()
            val delay = (Math.random() * 4000).toInt()
            val size = (10 + Math.random() * 20).toFloat()
            BubbleParams(startX, duration, delay, size)
        }
    }

    // Create the animations directly in the composable
    val bubbleStates = mutableListOf<State<Float>>()
    for (data in bubbleData) {
        bubbleStates.add(
            infiniteTransition.animateFloat(
                initialValue = 1500f,
                targetValue = -200f,
                animationSpec = infiniteRepeatable(
                    animation = tween(data.duration, delayMillis = data.delay, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "bubble_y"
            )
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        bubbleData.forEachIndexed { index, data ->
            val yOffset = bubbleStates[index].value
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = data.size,
                center = Offset(data.startX, yOffset)
            )
        }
    }
}

data class BubbleParams(val startX: Float, val duration: Int, val delay: Int, val size: Float)

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Black,
        color = Color.White,
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp, top = 10.dp)
    )
}

fun calculateCompletion(name: String, age: String, weight: String, height: String): Float {
    var count = 0
    if (name.length > 2) count++
    if (age.isNotEmpty()) count++
    if (weight.isNotEmpty()) count++
    if (height.isNotEmpty()) count++
    return count / 4f
}

fun saveImageToInternalStorage(context: Context, uri: Uri): Uri? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File(context.filesDir, "profile_image.jpg")
        val outputStream = FileOutputStream(file)
        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(file)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
