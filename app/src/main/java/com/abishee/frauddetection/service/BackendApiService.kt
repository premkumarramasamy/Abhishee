package com.abishee.frauddetection.service

import android.util.Log
import com.abishee.frauddetection.data.ClaudeAnalysisResult
import com.abishee.frauddetection.data.TrendSeverity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Service for communicating with backend server
 * Backend handles Claude API calls to keep the API key secure
 */
class BackendApiService {

    companion object {
        private const val TAG = "BackendApiService"

        // TODO: Replace with your actual backend URL
        private const val BACKEND_BASE_URL = "YOUR_BACKEND_URL"
        private const val ANALYZE_TRENDS_ENDPOINT = "$BACKEND_BASE_URL/api/analyze-fraud-trends"
    }

    /**
     * Send fraud articles to backend for Claude AI analysis
     * Backend makes the Claude API call and returns the analysis
     */
    suspend fun analyzeFraudTrends(
        articles: List<String>,
        context: String = "India"
    ): ClaudeAnalysisResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Sending ${articles.size} articles to backend for analysis...")

            val url = URL(ANALYZE_TRENDS_ENDPOINT)
            val connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.connectTimeout = 60000 // 60 seconds for AI analysis
            connection.readTimeout = 60000
            connection.doOutput = true

            // Prepare request body
            val requestBody = JSONObject().apply {
                put("articles", JSONArray(articles))
                put("context", context)
            }

            Log.d(TAG, "Sending request to backend...")

            // Send request
            connection.outputStream.use { os ->
                os.write(requestBody.toString().toByteArray(Charsets.UTF_8))
            }

            // Read response
            val responseCode = connection.responseCode
            Log.d(TAG, "Backend response code: $responseCode")

            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                Log.d(TAG, "Backend analysis received: ${response.length} chars")

                return@withContext parseBackendResponse(response)
            } else {
                val errorStream = connection.errorStream?.bufferedReader()?.use { it.readText() }
                Log.e(TAG, "Backend error: $errorStream")
                throw Exception("Backend error: $responseCode - $errorStream")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error calling backend analysis", e)
            throw e
        }
    }

    /**
     * Parse backend response into ClaudeAnalysisResult
     */
    private fun parseBackendResponse(response: String): ClaudeAnalysisResult {
        try {
            val json = JSONObject(response)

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

            return ClaudeAnalysisResult(
                summary = json.getString("summary"),
                keyFindings = keyFindings,
                emergingPatterns = emergingPatterns,
                recommendations = recommendations,
                riskLevel = riskLevel,
                affectedDemographics = affectedDemographics
            )

        } catch (e: Exception) {
            Log.e(TAG, "Error parsing backend response", e)
            throw Exception("Failed to parse backend response: ${e.message}")
        }
    }

    /**
     * Check if backend is reachable
     */
    suspend fun isBackendReachable(): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL(BACKEND_BASE_URL)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "HEAD"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            val responseCode = connection.responseCode
            return@withContext responseCode in 200..299
        } catch (e: Exception) {
            Log.e(TAG, "Backend not reachable", e)
            return@withContext false
        }
    }
}
