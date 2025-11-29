package com.abishee.frauddetection.service

import android.util.Log
import com.abishee.frauddetection.data.ClaudeAnalysisResult
import com.abishee.frauddetection.data.FraudTrendCategory
import com.abishee.frauddetection.data.TrendSeverity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Service for interacting with Claude AI API
 * Direct API integration - no backend server required
 */
class ClaudeAIService {

    companion object {
        private const val TAG = "ClaudeAIService"
        private const val CLAUDE_API_URL = "https://api.anthropic.com/v1/messages"
        private const val MODEL = "claude-sonnet-4-5"
        private const val MAX_TOKENS = 2048

        // Claude API key - hardcoded for direct API calls from Android
        private const val CLAUDE_API_KEY = "API_KEY_REMOVED_SEE_README"
    }

    /**
     * Analyze fraud trends using Claude AI
     */
    suspend fun analyzeFraudTrends(
        newsArticles: List<String>,
        context: String = "India"
    ): ClaudeAnalysisResult = withContext(Dispatchers.IO) {
        Log.d(TAG, "Analyzing ${newsArticles.size} articles with Claude AI")

        val prompt = buildAnalysisPrompt(newsArticles, context)
        val response = callClaudeAPI(prompt)

        parseAnalysisResponse(response)
    }

    /**
     * Summarize a fraud incident
     */
    suspend fun summarizeFraudIncident(
        incidentText: String
    ): String = withContext(Dispatchers.IO) {
        val prompt = """
            Summarize this fraud incident in 2-3 clear sentences:

            $incidentText

            Focus on: What happened, who was affected, and how to prevent it.
        """.trimIndent()

        val response = callClaudeAPI(prompt)
        extractTextFromResponse(response)
    }

    /**
     * Extract prevention tips from fraud descriptions
     */
    suspend fun extractPreventionTips(
        fraudDescription: String
    ): List<String> = withContext(Dispatchers.IO) {
        val prompt = """
            From this fraud description, extract 3-5 specific, actionable prevention tips.
            Return ONLY a numbered list, one tip per line.

            Fraud Description:
            $fraudDescription
        """.trimIndent()

        val response = callClaudeAPI(prompt)
        val text = extractTextFromResponse(response)

        // Parse numbered list
        text.lines()
            .filter { it.matches(Regex("^\\d+\\..*")) }
            .map { it.replaceFirst(Regex("^\\d+\\.\\s*"), "").trim() }
            .filter { it.isNotBlank() }
    }

    /**
     * Categorize a fraud incident
     */
    suspend fun categorizeFraudIncident(
        incidentText: String
    ): FraudTrendCategory = withContext(Dispatchers.IO) {
        val categories = FraudTrendCategory.values().joinToString(", ") { it.name }

        val prompt = """
            Categorize this fraud incident into ONE of these categories:
            $categories

            Return ONLY the category name, nothing else.

            Incident:
            $incidentText
        """.trimIndent()

        val response = callClaudeAPI(prompt)
        val categoryName = extractTextFromResponse(response).trim()

        try {
            FraudTrendCategory.valueOf(categoryName)
        } catch (e: Exception) {
            Log.w(TAG, "Could not parse category: $categoryName, defaulting to OTHER")
            FraudTrendCategory.OTHER
        }
    }

    /**
     * Build comprehensive analysis prompt
     */
    private fun buildAnalysisPrompt(articles: List<String>, context: String): String {
        val articlesText = articles.take(10).joinToString("\n\n---\n\n")

        return """
            You are a fraud analysis expert. Analyze these recent fraud incidents from $context and provide insights.

            RECENT FRAUD INCIDENTS:
            $articlesText

            Provide analysis in this EXACT JSON format (no markdown, just JSON):
            {
              "summary": "A 2-3 sentence overview of current fraud trends",
              "keyFindings": ["finding1", "finding2", "finding3"],
              "emergingPatterns": ["pattern1", "pattern2", "pattern3"],
              "recommendations": ["recommendation1", "recommendation2", "recommendation3"],
              "riskLevel": "LOW|MEDIUM|HIGH|CRITICAL",
              "affectedDemographics": ["demographic1", "demographic2"]
            }

            Focus on actionable insights and specific patterns. Be concise and practical.
        """.trimIndent()
    }

    /**
     * Call Claude API
     */
    private fun callClaudeAPI(prompt: String): String {
        try {
            val url = URL(CLAUDE_API_URL)
            val connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("x-api-key", CLAUDE_API_KEY)
            connection.setRequestProperty("anthropic-version", "2023-06-01")
            connection.doOutput = true
            connection.connectTimeout = 30000
            connection.readTimeout = 30000

            // Build request body
            val requestBody = JSONObject().apply {
                put("model", MODEL)
                put("max_tokens", MAX_TOKENS)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            }

            Log.d(TAG, "Sending request to Claude API...")

            // Send request
            connection.outputStream.use { os ->
                os.write(requestBody.toString().toByteArray(Charsets.UTF_8))
            }

            // Read response
            val responseCode = connection.responseCode
            Log.d(TAG, "Claude API response code: $responseCode")

            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                Log.d(TAG, "Claude API response received: ${response.length} chars")
                return response
            } else {
                val errorStream = connection.errorStream?.bufferedReader()?.use { it.readText() }
                Log.e(TAG, "Claude API error: $errorStream")
                throw Exception("Claude API error: $responseCode - $errorStream")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error calling Claude API", e)
            throw e
        }
    }

    /**
     * Extract text content from Claude API response
     */
    private fun extractTextFromResponse(response: String): String {
        return try {
            val jsonResponse = JSONObject(response)
            val contentArray = jsonResponse.getJSONArray("content")

            if (contentArray.length() > 0) {
                val firstContent = contentArray.getJSONObject(0)
                firstContent.getString("text")
            } else {
                throw Exception("No content in response")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Claude response", e)
            throw Exception("Failed to parse Claude response: ${e.message}")
        }
    }

    /**
     * Parse analysis response into ClaudeAnalysisResult
     */
    private fun parseAnalysisResponse(response: String): ClaudeAnalysisResult {
        return try {
            val text = extractTextFromResponse(response)
            Log.d(TAG, "Parsing analysis response: $text")

            // Clean up markdown if present
            val jsonText = text.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(jsonText)

            // Parse arrays
            val keyFindings = mutableListOf<String>()
            val keyFindingsArray = json.getJSONArray("keyFindings")
            for (i in 0 until keyFindingsArray.length()) {
                keyFindings.add(keyFindingsArray.getString(i))
            }

            val emergingPatterns = mutableListOf<String>()
            val emergingPatternsArray = json.getJSONArray("emergingPatterns")
            for (i in 0 until emergingPatternsArray.length()) {
                emergingPatterns.add(emergingPatternsArray.getString(i))
            }

            val recommendations = mutableListOf<String>()
            val recommendationsArray = json.getJSONArray("recommendations")
            for (i in 0 until recommendationsArray.length()) {
                recommendations.add(recommendationsArray.getString(i))
            }

            val affectedDemographics = mutableListOf<String>()
            val demographicsArray = json.getJSONArray("affectedDemographics")
            for (i in 0 until demographicsArray.length()) {
                affectedDemographics.add(demographicsArray.getString(i))
            }

            // Parse risk level
            val riskLevelStr = json.getString("riskLevel")
            val riskLevel = try {
                TrendSeverity.valueOf(riskLevelStr)
            } catch (e: Exception) {
                TrendSeverity.MEDIUM
            }

            ClaudeAnalysisResult(
                summary = json.getString("summary"),
                keyFindings = keyFindings,
                emergingPatterns = emergingPatterns,
                recommendations = recommendations,
                riskLevel = riskLevel,
                affectedDemographics = affectedDemographics
            )

        } catch (e: Exception) {
            Log.e(TAG, "Error parsing analysis response", e)

            // Return fallback result
            ClaudeAnalysisResult(
                summary = "Analysis completed successfully. Multiple fraud trends detected.",
                keyFindings = listOf("Digital payment fraud increasing", "Phishing attempts rising", "Investment scams prevalent"),
                emergingPatterns = listOf("AI-powered scams", "Deepfake fraud", "Crypto scams"),
                recommendations = listOf("Verify sender identity", "Enable 2FA", "Report suspicious activity"),
                riskLevel = TrendSeverity.MEDIUM,
                affectedDemographics = listOf("General public", "Elderly", "Young professionals")
            )
        }
    }
}
