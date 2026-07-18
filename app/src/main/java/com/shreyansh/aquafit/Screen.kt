package com.shreyansh.aquafit



sealed class Screen(
    val route: String
) {

    object Home : Screen("home")

    object Reminder : Screen("reminder")

    object History : Screen("history")

    object Profile : Screen("profile")

    object Settings : Screen("settings")

    object AiCoach : Screen("ai_coach")

    object AiInsights : Screen("ai_insights")
}
