package com.shreyansh.aquafit


import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shreyansh.aquafit.ui.theme.AquaFitTheme
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel


class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        installSplashScreen()

        super.onCreate(savedInstanceState)

        NotificationHelper.createNotificationChannel(this)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE) }
            
            // Observe Dark Mode preference
            var darkModeEnabled by remember { mutableStateOf(prefs.getBoolean("darkMode", false)) }
            
            // Listener for preference changes
            DisposableEffect(prefs) {
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
                    if (key == "darkMode") {
                        darkModeEnabled = p.getBoolean("darkMode", false)
                    }
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose {
                    prefs.unregisterOnSharedPreferenceChangeListener(listener)
                }
            }

            AquaFitTheme(darkTheme = darkModeEnabled) {
                var showSplash by remember { mutableStateOf(true) }

                if (showSplash) {
                    SplashScreen {
                        showSplash = false
                    }
                } else {
                    val context = LocalContext.current
                    val prefs = remember { context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE) }
                    var showProfilePrompt by remember { mutableStateOf(prefs.getBoolean("isFirstLaunch", true)) }

                    val db = DatabaseProvider.getDatabase(context)
                    val aiRepository = AiRepository(db.aiDao(), db.waterIntakeDao(), context)
                    val aiViewModel: AiCoachViewModel = viewModel(factory = AiCoachViewModel.Factory(aiRepository))

                    val navController = rememberNavController()
                    val items = listOf(
                        BottomNavItem(Screen.Home.route, "Home", Icons.Rounded.Home),
                        BottomNavItem(Screen.Reminder.route, "Reminder", Icons.Rounded.NotificationsActive),
                        BottomNavItem(Screen.History.route, "History", Icons.Rounded.History),
                        BottomNavItem(Screen.Profile.route, "Profile", Icons.Rounded.Person)
                    )

                    if (showProfilePrompt) {
                        ProfilePromptDialog(
                            onDismiss = {
                                prefs.edit().putBoolean("isFirstLaunch", false).apply()
                                showProfilePrompt = false
                            },
                            onGoToProfile = {
                                prefs.edit().putBoolean("isFirstLaunch", false).apply()
                                showProfilePrompt = false
                                navController.navigate(Screen.Profile.route)
                            }
                        )
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        bottomBar = {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentRoute = navBackStackEntry?.destination?.route

                            // Hide bottom bar on AI screens
                            if (currentRoute != Screen.AiCoach.route && currentRoute != Screen.AiInsights.route) {
                                NavigationBar(
                                    containerColor = Color.White,
                                    tonalElevation = 8.dp
                                ) {
                                    items.forEach { item ->
                                        NavigationBarItem(
                                            selected = currentRoute == item.route,
                                            onClick = {
                                                navController.navigate(item.route) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = item.title,
                                                    tint = if (currentRoute == item.route) Color(0xFF1976D2) else Color.Gray
                                                )
                                            },
                                            label = {
                                                Text(
                                                    item.title,
                                                    color = if (currentRoute == item.route) Color(0xFF1976D2) else Color.Gray,
                                                    fontWeight = if (currentRoute == item.route) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                indicatorColor = Color(0xFFE3F2FD)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Home.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            composable(Screen.Home.route) { HomeScreen(navController) }
                            composable(Screen.Reminder.route) { ReminderScreen() }
                            composable(Screen.History.route) { HistoryScreen(navController) }
                            composable(Screen.Profile.route) { ProfileScreen(navController) }
                            composable(Screen.Settings.route) { SettingsScreen(navController) }
                            composable(Screen.AiCoach.route) { AiCoachScreen(navController, aiViewModel) }
                            composable(Screen.AiInsights.route) { AiInsightsScreen(navController, aiViewModel) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfilePromptDialog(onDismiss: () -> Unit, onGoToProfile: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .wrapContentHeight()
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFE3F2FD), Color.White)
                        )
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Color(0xFF1976D2)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    "Welcome to AquaFit!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0D47A1)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    "To give you the best hydration experience, please complete your profile details.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.DarkGray
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = onGoToProfile,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2))
                ) {
                    Text("Complete Profile", fontWeight = FontWeight.Bold)
                }
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Later", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.WaterDrop,
                contentDescription = null,
                modifier = Modifier.size(120.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "AquaFit",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    LaunchedEffect(Unit) {
        delay(2000)
        onTimeout()
    }
}
