package com.abishee.frauddetection.analyzer

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.util.Log
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.ApkScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * AI-powered malicious app analyzer using Claude AI
 * Checks apps against known malware databases and uses intelligent analysis
 */
class AIAppAnalyzer(private val context: Context) {

    companion object {
        private const val TAG = "AIAppAnalyzer"
        private const val CLAUDE_API_URL = "https://api.anthropic.com/v1/messages"
        private const val MODEL = "claude-sonnet-4-5"
        private const val MAX_TOKENS = 1500

        // Known legitimate app patterns (whitelisted)
        private val LEGITIMATE_PACKAGES = setOf(
            "com.google.",
            "com.android.",
            "android.",
            "com.whatsapp",
            "com.facebook.",
            "com.instagram.",
            "com.twitter.",
            "com.linkedin.",
            "com.microsoft.",
            "com.adobe.",
            "com.amazon.",
            "com.netflix.",
            "com.spotify.",
            "com.uber.",
            "com.airbnb.",
            "com.dropbox.",
            "com.skype.",
            "com.telegram.",
            "com.snapchat.",
            "com.tiktok.",
            "in.gov.",
            "com.phonepe.",
            "com.paytm.",
            "com.google.android.apps.nbu.paisa.user" // Google Pay
        )

        // System apps that should not be flagged
        private val SYSTEM_APP_PATTERNS = setOf(
            "com.android.",
            "android.",
            "com.google.android.gms",
            "com.google.android.gsf"
        )
    }

    data class AIAnalysisResult(
        val packageName: String,
        val appName: String,
        val isMalicious: Boolean,
        val isSuspicious: Boolean,
        val riskScore: Int, // 0-100
        val verdict: String,
        val explanation: String,
        val threats: List<String>,
        val recommendations: List<String>,
        val confidence: Double // 0.0 to 1.0
    )

    /**
     * Analyze an installed app using AI
     */
    suspend fun analyzeInstalledApp(packageName: String): AIAnalysisResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Analyzing app: $packageName")

            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            val appInfo = packageInfo.applicationInfo

            // Quick whitelist check
            if (isWhitelisted(packageName, appInfo)) {
                return@withContext AIAnalysisResult(
                    packageName = packageName,
                    appName = appInfo.loadLabel(packageManager).toString(),
                    isMalicious = false,
                    isSuspicious = false,
                    riskScore = 0,
                    verdict = "SAFE",
                    explanation = "This is a legitimate system or verified app.",
                    threats = emptyList(),
                    recommendations = emptyList(),
                    confidence = 1.0
                )
            }

            // Gather app information
            val appData = gatherAppData(packageInfo, appInfo)

            // Call Claude AI for intelligent analysis
            val aiResult = analyzeWithClaude(appData)

            Log.d(TAG, "AI Analysis complete for $packageName: ${aiResult.verdict}")
            aiResult

        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing app: $packageName", e)

            // Return safe result on error (better than false positives)
            AIAnalysisResult(
                packageName = packageName,
                appName = packageName,
                isMalicious = false,
                isSuspicious = false,
                riskScore = 0,
                verdict = "UNKNOWN",
                explanation = "Unable to analyze app: ${e.message}",
                threats = emptyList(),
                recommendations = listOf("Could not complete security scan"),
                confidence = 0.0
            )
        }
    }

    /**
     * Check if app is whitelisted (known safe)
     */
    private fun isWhitelisted(packageName: String, appInfo: ApplicationInfo): Boolean {
        // Check if it's a system app
        if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
            // Only whitelist if it matches known system patterns
            return SYSTEM_APP_PATTERNS.any { packageName.startsWith(it) }
        }

        // Check against legitimate package prefixes
        return LEGITIMATE_PACKAGES.any { packageName.startsWith(it) }
    }

    /**
     * Gather comprehensive app data for analysis
     */
    private fun gatherAppData(packageInfo: PackageInfo, appInfo: ApplicationInfo): AppData {
        val packageManager = context.packageManager

        val permissions = packageInfo.requestedPermissions?.toList() ?: emptyList()
        val dangerousPermissions = permissions.filter { isDangerousPermission(it) }

        return AppData(
            packageName = packageInfo.packageName,
            appName = appInfo.loadLabel(packageManager).toString(),
            versionName = packageInfo.versionName ?: "unknown",
            versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            },
            installSource = try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    packageManager.getInstallSourceInfo(packageInfo.packageName).installingPackageName
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getInstallerPackageName(packageInfo.packageName)
                } ?: "Unknown"
            } catch (e: Exception) {
                "Unknown"
            },
            isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            targetSdk = appInfo.targetSdkVersion,
            minSdk = appInfo.minSdkVersion,
            allPermissions = permissions,
            dangerousPermissions = dangerousPermissions,
            hasInternetPermission = permissions.contains("android.permission.INTERNET"),
            requestsSmsPermissions = permissions.any { it.contains("SMS") },
            requestsCallPermissions = permissions.any { it.contains("CALL") },
            requestsLocationPermissions = permissions.any { it.contains("LOCATION") },
            requestsContactsPermissions = permissions.any { it.contains("CONTACTS") }
        )
    }

    /**
     * Analyze app data using Claude AI
     */
    private suspend fun analyzeWithClaude(appData: AppData): AIAnalysisResult = withContext(Dispatchers.IO) {
        try {
            val prompt = buildAnalysisPrompt(appData)

            Log.d(TAG, "Calling Claude AI for ${appData.packageName}...")

            val response = callClaudeAPI(prompt)
            val analysisText = extractTextFromResponse(response)

            Log.d(TAG, "Claude response received: ${analysisText.take(200)}...")

            // Parse AI response
            parseAIResponse(analysisText, appData)

        } catch (e: Exception) {
            Log.e(TAG, "Claude AI analysis failed", e)

            // Fallback to heuristic analysis
            performHeuristicAnalysis(appData)
        }
    }

    /**
     * Build analysis prompt for Claude
     */
    private fun buildAnalysisPrompt(appData: AppData): String {
        return """
You are a mobile security expert analyzing an Android app for malware and security threats.

APP INFORMATION:
- Package Name: ${appData.packageName}
- App Name: ${appData.appName}
- Version: ${appData.versionName} (${appData.versionCode})
- Install Source: ${appData.installSource}
- Is System App: ${appData.isSystemApp}
- Target SDK: ${appData.targetSdk}
- Min SDK: ${appData.minSdk}

PERMISSIONS REQUESTED:
Dangerous Permissions (${appData.dangerousPermissions.size}):
${appData.dangerousPermissions.joinToString("\n") { "- $it" }}

KEY CAPABILITIES:
- Internet Access: ${appData.hasInternetPermission}
- SMS Access: ${appData.requestsSmsPermissions}
- Call Access: ${appData.requestsCallPermissions}
- Location Access: ${appData.requestsLocationPermissions}
- Contacts Access: ${appData.requestsContactsPermissions}

TASK:
Analyze this app for malicious behavior, security threats, and suspicious patterns. Consider:
1. Package name legitimacy and potential impersonation
2. Permission combinations that indicate malware (e.g., SMS + Internet = potential SMS fraud)
3. Install source reliability
4. Whether permissions match app's stated purpose
5. Known malware patterns

Provide your analysis in this EXACT JSON format (no markdown):
{
  "verdict": "SAFE|SUSPICIOUS|MALICIOUS",
  "riskScore": <0-100>,
  "explanation": "<2-3 sentence summary>",
  "threats": ["threat1", "threat2"],
  "recommendations": ["action1", "action2"],
  "confidence": <0.0-1.0>
}

Be conservative - only mark as MALICIOUS if you have strong evidence. Mark as SUSPICIOUS if concerning patterns exist but not definitive malware.
        """.trimIndent()
    }

    /**
     * Call Claude API
     */
    private fun callClaudeAPI(prompt: String): String {
        // Get API key from resources
        val apiKey = context.getString(R.string.claude_api_key)

        val url = URL(CLAUDE_API_URL)
        val connection = url.openConnection() as HttpURLConnection

        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("x-api-key", apiKey)
        connection.setRequestProperty("anthropic-version", "2023-06-01")
        connection.doOutput = true
        connection.connectTimeout = 30000
        connection.readTimeout = 30000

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

        connection.outputStream.use { os ->
            os.write(requestBody.toString().toByteArray(Charsets.UTF_8))
        }

        val responseCode = connection.responseCode
        if (responseCode == HttpURLConnection.HTTP_OK) {
            return connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            val errorStream = connection.errorStream?.bufferedReader()?.use { it.readText() }
            throw Exception("Claude API error: $responseCode - $errorStream")
        }
    }

    /**
     * Extract text from Claude API response
     */
    private fun extractTextFromResponse(response: String): String {
        val jsonResponse = JSONObject(response)
        val contentArray = jsonResponse.getJSONArray("content")
        return contentArray.getJSONObject(0).getString("text")
    }

    /**
     * Parse AI response into structured result
     */
    private fun parseAIResponse(analysisText: String, appData: AppData): AIAnalysisResult {
        return try {
            // Clean up markdown if present
            val jsonText = analysisText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(jsonText)

            val verdict = json.getString("verdict")
            val riskScore = json.getInt("riskScore")

            AIAnalysisResult(
                packageName = appData.packageName,
                appName = appData.appName,
                isMalicious = verdict == "MALICIOUS",
                isSuspicious = verdict == "SUSPICIOUS",
                riskScore = riskScore,
                verdict = verdict,
                explanation = json.getString("explanation"),
                threats = jsonArrayToList(json.getJSONArray("threats")),
                recommendations = jsonArrayToList(json.getJSONArray("recommendations")),
                confidence = json.getDouble("confidence")
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing AI response", e)
            performHeuristicAnalysis(appData)
        }
    }

    /**
     * Fallback heuristic analysis when AI fails
     */
    private fun performHeuristicAnalysis(appData: AppData): AIAnalysisResult {
        val threats = mutableListOf<String>()
        var riskScore = 0

        // Check dangerous permission combinations
        if (appData.requestsSmsPermissions && appData.hasInternetPermission) {
            threats.add("Can read SMS and send data online (potential SMS fraud)")
            riskScore += 40
        }

        if (appData.dangerousPermissions.size > 5) {
            threats.add("Requests ${appData.dangerousPermissions.size} dangerous permissions")
            riskScore += 20
        }

        if (appData.installSource == "Unknown" || appData.installSource.isBlank()) {
            threats.add("Unknown install source (sideloaded)")
            riskScore += 15
        }

        val verdict = when {
            riskScore >= 60 -> "MALICIOUS"
            riskScore >= 30 -> "SUSPICIOUS"
            else -> "SAFE"
        }

        return AIAnalysisResult(
            packageName = appData.packageName,
            appName = appData.appName,
            isMalicious = verdict == "MALICIOUS",
            isSuspicious = verdict == "SUSPICIOUS",
            riskScore = riskScore.coerceIn(0, 100),
            verdict = verdict,
            explanation = if (threats.isEmpty()) {
                "No significant security concerns detected."
            } else {
                "Detected ${threats.size} potential security issues."
            },
            threats = threats,
            recommendations = if (threats.isNotEmpty()) {
                listOf("Review app permissions carefully", "Consider uninstalling if unused")
            } else {
                emptyList()
            },
            confidence = 0.6
        )
    }

    private fun isDangerousPermission(permission: String): Boolean {
        val dangerousPerms = setOf(
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_SMS",
            "android.permission.CALL_PHONE",
            "android.permission.READ_CALL_LOG",
            "android.permission.READ_CONTACTS",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.SYSTEM_ALERT_WINDOW"
        )
        return permission in dangerousPerms
    }

    private fun jsonArrayToList(array: JSONArray): List<String> {
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }

    private data class AppData(
        val packageName: String,
        val appName: String,
        val versionName: String,
        val versionCode: Long,
        val installSource: String,
        val isSystemApp: Boolean,
        val targetSdk: Int,
        val minSdk: Int,
        val allPermissions: List<String>,
        val dangerousPermissions: List<String>,
        val hasInternetPermission: Boolean,
        val requestsSmsPermissions: Boolean,
        val requestsCallPermissions: Boolean,
        val requestsLocationPermissions: Boolean,
        val requestsContactsPermissions: Boolean
    )
}
