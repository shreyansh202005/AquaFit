package com.example.Aquafit

import android.content.Context
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

class AiRepository(
    private val aiDao: AiDao,
    private val waterDao: WaterIntakeDao,
    private val context: Context
) {
    private fun getGenerativeModel() = GenerativeModel(
        modelName = "gemini-1.5-flash-latest",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    fun getChatMessages(): Flow<List<ChatMessage>> = aiDao.getAllMessages()

    fun getAllReports(): Flow<List<AiReport>> = aiDao.getAllReports()

    suspend fun sendMessage(content: String): String {
        // Save user message
        aiDao.insertMessage(ChatMessage(content = content, isUser = true))

        if (BuildConfig.GEMINI_API_KEY.isEmpty()) {
            val errorMsg = "Error: API Key is missing. Please add GEMINI_API_KEY to local.properties and Rebuild Project."
            aiDao.insertMessage(ChatMessage(content = errorMsg, isUser = false))
            return errorMsg
        }

        // Build context
        val contextData = gatherContextData()
        val fullPrompt = "You are an AI Hydration Coach for the app AquaFit. Use the following user data to provide personalized, motivating, and accurate advice. Be concise and friendly.\n\nContext:\n$contextData\n\nUser Message: $content"

        return try {
            val response = getGenerativeModel().generateContent(fullPrompt)
            val aiResponse = response.text ?: "I'm sorry, I couldn't process that."
            
            // Save AI response
            aiDao.insertMessage(ChatMessage(content = aiResponse, isUser = false))
            aiResponse
        } catch (e: Exception) {
            val errorMsg = when {
                e.message?.contains("403") == true -> "Error 403: Permission Denied. Please ensure your Gemini API Key is valid and the 'Generative Language API' is enabled in Google Cloud Console."
                e.message?.contains("404") == true -> "Error 404: Model not found. Please check if 'gemini-1.5-flash' is available for your API key and region."
                else -> "Error: ${e.localizedMessage ?: "Unknown error occurred"}"
            }
            aiDao.insertMessage(ChatMessage(content = errorMsg, isUser = false))
            errorMsg
        }
    }

    private suspend fun gatherContextData(): String {
        val prefs = context.getSharedPreferences("AquaFitPrefs", Context.MODE_PRIVATE)
        val name = prefs.getString("userName", "User")
        val age = prefs.getString("userAge", "N/A")
        val weight = prefs.getString("userWeight", "N/A")
        val height = prefs.getString("userHeight", "N/A")
        val gender = prefs.getString("userGender", "Male")
        val dailyGoal = prefs.getInt("dailyGoal", 2500)
        val currentStreak = prefs.getInt("currentStreak", 0)
        val longestStreak = prefs.getInt("longestStreak", 0)

        val calendar = Calendar.getInstance()
        val todayStart = calendar.apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
        val todayEnd = calendar.apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis

        val todayIntake = waterDao.getIntakeForPeriod(todayStart, todayEnd) ?: 0
        
        // Mock Weather for now
        val temp = "30°C" 

        return """
            User Name: $name
            Age: $age
            Weight: $weight
            Height: $height
            Gender: $gender
            Daily Goal: $dailyGoal ml
            Today's Intake: $todayIntake ml
            Current Streak: $currentStreak days
            Longest Streak: $longestStreak days
            Current Temperature: $temp
            Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())}
        """.trimIndent()
    }

    suspend fun clearHistory() = aiDao.clearChatHistory()

    suspend fun generateDailyReport(): AiReport {
        if (BuildConfig.GEMINI_API_KEY.isEmpty()) {
            return AiReport(date = "Error", content = "API Key missing", hydrationScore = 0)
        }

        val contextData = gatherContextData()
        val prompt = "Based on this hydration data, generate a daily report with: Water Intake, Goal, Completion %, Streak, Strengths, Improvements, and a Recommendation. Also provide a Hydration Score from 0 to 100. Format the score clearly like 'Score: 85'.\n\n$contextData"
        
        return try {
            val response = getGenerativeModel().generateContent(prompt).text ?: "Unable to generate report."
            val score = Regex("Score: (\\d+)").find(response)?.groupValues?.get(1)?.toIntOrNull() ?: 75
            
            val report = AiReport(
                date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                content = response,
                hydrationScore = score
            )
            aiDao.insertReport(report)
            report
        } catch (e: Exception) {
            AiReport(date = "Error", content = e.message ?: "Unknown error", hydrationScore = 0)
        }
    }

    suspend fun getRecommendedGoal(): String {
        val contextData = gatherContextData()
        val prompt = "Recommend a daily water intake goal (in ml) based on this data. Explain why. Return in this format: {goal: 3200, reason: '...'}\n\n$contextData"
        return getGenerativeModel().generateContent(prompt).text ?: "Unable to calculate goal."
    }

    suspend fun getPersonalizedReminder(): String {
        val contextData = gatherContextData()
        val prompt = "Create a short, motivating one-sentence hydration reminder message for the user. Mention their current progress if helpful.\n\n$contextData"
        return getGenerativeModel().generateContent(prompt).text ?: "Time for a water break! 💧"
    }
}
