package com.abishee.frauddetection.analyzer

import android.util.Log
import com.abishee.frauddetection.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * AI-powered call scam analyzer using Claude AI
 * Analyzes conversation transcripts in real-time to detect scam patterns
 */
class CallScamAnalyzer {

    companion object {
        private const val TAG = "CallScamAnalyzer"
        private const val CLAUDE_API_URL = "https://api.anthropic.com/v1/messages"
        private const val MODEL = "claude-sonnet-4-5"
        private const val MAX_TOKENS = 2000
        private const val CLAUDE_API_KEY = "API_KEY_REMOVED_SEE_README"

        /**
         * Predefined scam patterns for quick detection
         */
        private val SCAM_PATTERNS = listOf(
            // Screen sharing patterns
            ScamPattern(
                type = ScamAlertType.SCREEN_SHARING,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("screen share", "share screen", "anydesk", "teamviewer", "quick support", "remote access"),
                contextKeywords = listOf("install", "download", "help you", "technical support"),
                explanation = "Caller is requesting screen sharing access. This is a common scam tactic to access your banking apps.",
                recommendation = "NEVER share your screen with unknown callers. Hang up immediately and report to cybercrime.gov.in"
            ),

            // UPI/Payment details
            ScamPattern(
                type = ScamAlertType.UPI_DETAILS,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("upi id", "upi pin", "payment app", "gpay", "phonepe", "paytm", "bhim"),
                contextKeywords = listOf("verify", "update", "confirm", "share", "tell me"),
                explanation = "Caller is asking for UPI details. Legitimate organizations never ask for UPI information over phone.",
                recommendation = "DO NOT share any UPI details. Hang up and verify through official channels."
            ),

            // QR code scams
            ScamPattern(
                type = ScamAlertType.QR_SCAN,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("scan qr", "qr code", "scan code", "scanner", "barcode"),
                contextKeywords = listOf("refund", "payment", "receive", "money"),
                explanation = "Caller is asking you to scan a QR code. Scammers use this to steal money from your account.",
                recommendation = "NEVER scan QR codes shared by unknown callers. This can drain your bank account instantly."
            ),

            // OTP requests
            ScamPattern(
                type = ScamAlertType.OTP_REQUEST,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("otp", "one time password", "verification code", "6 digit", "code received"),
                contextKeywords = listOf("share", "tell", "read", "verify", "confirm"),
                explanation = "Caller is asking for OTP. This is the #1 method scammers use to access accounts.",
                recommendation = "NEVER share OTPs with anyone. Banks/companies NEVER ask for OTP over phone."
            ),

            // Bank details
            ScamPattern(
                type = ScamAlertType.BANK_DETAILS,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("account number", "bank account", "ifsc", "branch code", "account details"),
                contextKeywords = listOf("verify", "update", "confirm", "tell me"),
                explanation = "Caller is requesting bank account information.",
                recommendation = "Never share bank details over phone. Contact your bank directly using official number."
            ),

            // Card details
            ScamPattern(
                type = ScamAlertType.CARD_DETAILS,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("card number", "debit card", "credit card", "card details", "expiry date"),
                explanation = "Caller is asking for card information.",
                recommendation = "NEVER share card details. Banks never ask for this information over phone."
            ),

            // CVV/PIN requests
            ScamPattern(
                type = ScamAlertType.CVV_REQUEST,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("cvv", "cvc", "pin", "atm pin", "security code", "3 digit"),
                explanation = "Caller is asking for CVV/PIN. This is ALWAYS a scam.",
                recommendation = "Hang up immediately! No legitimate organization asks for CVV or PIN."
            ),

            // Remote access apps
            ScamPattern(
                type = ScamAlertType.REMOTE_ACCESS,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("anydesk", "teamviewer", "quicksupport", "remote desktop", "install app"),
                contextKeywords = listOf("download", "install", "technical", "support", "help"),
                explanation = "Caller wants you to install remote access software to control your device.",
                recommendation = "DO NOT install any apps. This gives scammers complete control of your device."
            ),

            // Urgency tactics
            ScamPattern(
                type = ScamAlertType.URGENCY_PRESSURE,
                severity = AlertSeverity.HIGH,
                keywords = listOf("immediately", "urgent", "right now", "within 24 hours", "account will be blocked", "legal action"),
                contextKeywords = listOf("urgent", "emergency", "act fast", "limited time"),
                explanation = "Caller is creating urgency to pressure you into acting without thinking.",
                recommendation = "Scammers use urgency tactics. Take time to verify independently."
            ),

            // Impersonation
            ScamPattern(
                type = ScamAlertType.IMPERSONATION,
                severity = AlertSeverity.HIGH,
                keywords = listOf("rbi", "police", "cyber cell", "income tax", "cbi", "government official", "bank manager"),
                contextKeywords = listOf("calling from", "officer", "department", "official"),
                explanation = "Caller is claiming to be from a government agency or bank.",
                recommendation = "Verify identity by calling official numbers. Government agencies don't make such calls."
            ),

            // Money transfer
            ScamPattern(
                type = ScamAlertType.MONEY_TRANSFER,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("send money", "transfer amount", "pay now", "make payment", "wire transfer"),
                contextKeywords = listOf("urgent", "immediately", "fees", "charges"),
                explanation = "Caller is asking you to transfer money.",
                recommendation = "Do not send money to unknown callers. Verify through official channels first."
            ),

            // Link sharing
            ScamPattern(
                type = ScamAlertType.LINK_CLICK,
                severity = AlertSeverity.HIGH,
                keywords = listOf("click link", "open link", "website", "url", "sms link"),
                contextKeywords = listOf("sent you", "check", "verify", "update"),
                explanation = "Caller wants you to click on a link. This could be a phishing site.",
                recommendation = "Never click links from unknown sources. Manually type official URLs."
            ),

            // Refund scams
            ScamPattern(
                type = ScamAlertType.REFUND_SCAM,
                severity = AlertSeverity.HIGH,
                keywords = listOf("refund", "return money", "wrong transaction", "excess payment", "cashback"),
                contextKeywords = listOf("mistake", "accidentally", "sent", "receive"),
                explanation = "Caller claims you'll receive a refund but asks you to take action first.",
                recommendation = "Refund scams trick you into sending money. Verify through official app/website."
            ),

            // KYC scams
            ScamPattern(
                type = ScamAlertType.KYC_UPDATE,
                severity = AlertSeverity.HIGH,
                keywords = listOf("kyc", "update kyc", "verify kyc", "kyc expired", "know your customer"),
                contextKeywords = listOf("update", "expire", "blocked", "urgent"),
                explanation = "Caller claims your KYC needs updating. Banks don't make such calls.",
                recommendation = "KYC updates are done through official bank branches or apps, never over phone."
            ),

            // Lottery scams
            ScamPattern(
                type = ScamAlertType.LOTTERY_PRIZE,
                severity = AlertSeverity.MEDIUM,
                keywords = listOf("lottery", "prize", "winner", "won", "lucky draw", "congratulations"),
                explanation = "Caller claims you won a lottery you never entered.",
                recommendation = "You can't win a lottery you didn't enter. This is a scam to extract money/info."
            ),

            // Investment frauds
            ScamPattern(
                type = ScamAlertType.INVESTMENT_SCHEME,
                severity = AlertSeverity.HIGH,
                keywords = listOf("investment", "guaranteed return", "high returns", "profit", "trading", "forex", "crypto"),
                contextKeywords = listOf("guaranteed", "no risk", "double money", "quick"),
                explanation = "Caller is promoting investment schemes with guaranteed returns.",
                recommendation = "Legitimate investments never guarantee returns. This is likely fraud."
            ),

            // Digital arrest
            ScamPattern(
                type = ScamAlertType.DIGITAL_ARREST,
                severity = AlertSeverity.CRITICAL,
                keywords = listOf("digital arrest", "arrest warrant", "courier seized", "drugs found", "money laundering", "video call with officer"),
                contextKeywords = listOf("police", "crime", "investigation", "legal", "court"),
                explanation = "Digital arrest scam - scammers threaten arrest to extort money.",
                recommendation = "No such thing as 'digital arrest'. Police don't call suspects. Hang up and report."
            )
        )
    }

    /**
     * Analyze conversation transcript in real-time for scam patterns
     */
    suspend fun analyzeConversation(
        transcript: String,
        phoneNumber: String? = null
    ): CallAnalysisResult = withContext(Dispatchers.IO) {
        Log.d(TAG, "Analyzing conversation transcript (${transcript.length} chars)")

        try {
            // Quick pattern matching first (fast, local)
            val quickDetectedPatterns = detectQuickPatterns(transcript)

            // If critical patterns found, return immediately
            if (quickDetectedPatterns.any { it.severity == AlertSeverity.CRITICAL }) {
                Log.w(TAG, "Critical scam patterns detected immediately!")
                return@withContext CallAnalysisResult(
                    isScamCall = true,
                    overallRiskScore = 90,
                    confidence = 0.95,
                    detectedPatterns = quickDetectedPatterns.map { it.type },
                    explanation = "Critical scam indicators detected: ${quickDetectedPatterns.joinToString { it.type.displayName }}",
                    recommendations = quickDetectedPatterns.map { it.recommendation },
                    suspiciousSegments = extractSuspiciousSegments(transcript, quickDetectedPatterns)
                )
            }

            // For less clear cases, use AI analysis
            val aiResult = analyzeWithClaudeAI(transcript, phoneNumber, quickDetectedPatterns)

            Log.d(TAG, "Analysis complete: Scam=${aiResult.isScamCall}, Risk=${aiResult.overallRiskScore}")
            aiResult

        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing conversation", e)

            // Return conservative result on error
            CallAnalysisResult(
                isScamCall = false,
                overallRiskScore = 0,
                confidence = 0.0,
                detectedPatterns = emptyList(),
                explanation = "Unable to complete analysis: ${e.message}",
                recommendations = listOf("Be cautious with suspicious calls"),
                suspiciousSegments = emptyList()
            )
        }
    }

    /**
     * Quick pattern detection using predefined rules (local, fast)
     */
    private fun detectQuickPatterns(transcript: String): List<ScamPattern> {
        val lowerTranscript = transcript.lowercase()
        val detectedPatterns = mutableListOf<ScamPattern>()

        for (pattern in SCAM_PATTERNS) {
            // Check if main keywords present
            val hasMainKeyword = pattern.keywords.any { keyword ->
                lowerTranscript.contains(keyword.lowercase())
            }

            if (hasMainKeyword) {
                // Check context keywords for better accuracy
                if (pattern.contextKeywords.isEmpty()) {
                    detectedPatterns.add(pattern)
                } else {
                    val hasContext = pattern.contextKeywords.any { keyword ->
                        lowerTranscript.contains(keyword.lowercase())
                    }
                    if (hasContext) {
                        detectedPatterns.add(pattern)
                    }
                }
            }
        }

        return detectedPatterns
    }

    /**
     * Analyze with Claude AI for complex cases
     */
    private suspend fun analyzeWithClaudeAI(
        transcript: String,
        phoneNumber: String?,
        quickPatterns: List<ScamPattern>
    ): CallAnalysisResult = withContext(Dispatchers.IO) {
        try {
            val prompt = buildScamAnalysisPrompt(transcript, phoneNumber, quickPatterns)

            val response = callClaudeAPI(prompt)
            val analysisText = extractTextFromResponse(response)

            parseAIAnalysisResult(analysisText, quickPatterns)

        } catch (e: Exception) {
            Log.e(TAG, "Claude AI analysis failed", e)

            // Fallback based on quick patterns
            val riskScore = when {
                quickPatterns.any { it.severity == AlertSeverity.CRITICAL } -> 85
                quickPatterns.any { it.severity == AlertSeverity.HIGH } -> 65
                quickPatterns.any { it.severity == AlertSeverity.MEDIUM } -> 40
                else -> 20
            }

            CallAnalysisResult(
                isScamCall = riskScore >= 60,
                overallRiskScore = riskScore,
                confidence = 0.7,
                detectedPatterns = quickPatterns.map { it.type },
                explanation = if (quickPatterns.isNotEmpty()) {
                    "Detected patterns: ${quickPatterns.joinToString { it.type.displayName }}"
                } else {
                    "Conversation appears normal but remain cautious."
                },
                recommendations = quickPatterns.map { it.recommendation }.ifEmpty {
                    listOf("Always verify caller identity through official channels")
                },
                suspiciousSegments = emptyList()
            )
        }
    }

    /**
     * Build AI analysis prompt
     */
    private fun buildScamAnalysisPrompt(
        transcript: String,
        phoneNumber: String?,
        quickPatterns: List<ScamPattern>
    ): String {
        val detectedPatternsContext = if (quickPatterns.isNotEmpty()) {
            buildString {
                append("\n\nQUICK PATTERN DETECTION RESULTS:\n")
                quickPatterns.forEach { pattern ->
                    append("- ${pattern.type.displayName} (${pattern.severity})\n")
                    append("  ${pattern.explanation}\n")
                }
            }
        } else ""

        return """
You are an expert in detecting phone scam calls in India. Analyze this conversation transcript and determine if it's a scam call.

PHONE NUMBER: ${phoneNumber ?: "Unknown"}

CONVERSATION TRANSCRIPT:
$transcript
$detectedPatternsContext

COMMON SCAM INDICATORS IN INDIA:
1. Screen sharing requests (AnyDesk, TeamViewer, QuickSupport)
2. OTP/PIN/CVV requests - ALWAYS a scam
3. QR code scan requests for "refunds"
4. UPI ID/payment app details requests
5. Bank account/card details requests
6. Urgency tactics ("immediately", "account blocked")
7. Impersonation (RBI, police, cyber cell, income tax)
8. Digital arrest threats
9. Fake refunds requiring action
10. Remote access app installation
11. KYC update scams
12. Investment schemes with guaranteed returns
13. Lottery/prize wins requiring payment
14. Link clicking requests

ANALYSIS TASK:
Provide analysis in this EXACT JSON format (no markdown):
{
  "isScamCall": true/false,
  "overallRiskScore": <0-100>,
  "confidence": <0.0-1.0>,
  "detectedPatterns": ["SCREEN_SHARING", "OTP_REQUEST", etc.],
  "explanation": "<2-3 sentences explaining verdict>",
  "recommendations": ["action1", "action2"],
  "suspiciousSegments": ["quote from transcript", "another quote"]
}

CRITICAL: If ANY of these are present, mark as scam:
- Screen sharing/remote access requests
- OTP/PIN/CVV sharing requests
- QR code scanning for refunds
- Payment app credential requests

Be conservative - prioritize user safety. Mark suspicious calls as scams.
        """.trimIndent()
    }

    /**
     * Call Claude API
     */
    private fun callClaudeAPI(prompt: String): String {
        val url = URL(CLAUDE_API_URL)
        val connection = url.openConnection() as HttpURLConnection

        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("x-api-key", CLAUDE_API_KEY)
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
     * Parse AI analysis result
     */
    private fun parseAIAnalysisResult(
        analysisText: String,
        quickPatterns: List<ScamPattern>
    ): CallAnalysisResult {
        return try {
            // Clean JSON
            val jsonText = analysisText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(jsonText)

            val detectedPatternStrings = jsonArrayToList(json.getJSONArray("detectedPatterns"))
            val detectedPatterns = detectedPatternStrings.mapNotNull { patternName ->
                try {
                    ScamAlertType.valueOf(patternName)
                } catch (e: Exception) {
                    null
                }
            }

            CallAnalysisResult(
                isScamCall = json.getBoolean("isScamCall"),
                overallRiskScore = json.getInt("overallRiskScore"),
                confidence = json.getDouble("confidence"),
                detectedPatterns = detectedPatterns,
                explanation = json.getString("explanation"),
                recommendations = jsonArrayToList(json.getJSONArray("recommendations")),
                suspiciousSegments = jsonArrayToList(json.getJSONArray("suspiciousSegments"))
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing AI response", e)

            // Fallback
            val riskScore = if (quickPatterns.isNotEmpty()) 70 else 30
            CallAnalysisResult(
                isScamCall = riskScore >= 60,
                overallRiskScore = riskScore,
                confidence = 0.6,
                detectedPatterns = quickPatterns.map { it.type },
                explanation = "Analysis completed with pattern matching",
                recommendations = quickPatterns.map { it.recommendation }.ifEmpty {
                    listOf("Be cautious and verify caller identity")
                },
                suspiciousSegments = emptyList()
            )
        }
    }

    /**
     * Extract suspicious segments from transcript
     */
    private fun extractSuspiciousSegments(
        transcript: String,
        patterns: List<ScamPattern>
    ): List<String> {
        val segments = mutableListOf<String>()
        val sentences = transcript.split(". ", "? ", "! ")

        for (sentence in sentences) {
            for (pattern in patterns) {
                val hasKeyword = pattern.keywords.any { keyword ->
                    sentence.contains(keyword, ignoreCase = true)
                }
                if (hasKeyword && sentence.length > 20) {
                    segments.add(sentence.trim())
                    break
                }
            }
        }

        return segments.take(5) // Return top 5 suspicious segments
    }

    /**
     * Convert JSON array to list
     */
    private fun jsonArrayToList(array: JSONArray): List<String> {
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }

    /**
     * Generate scam alert from detected pattern
     */
    fun createScamAlert(pattern: ScamPattern, triggerPhrase: String): ScamAlert {
        return ScamAlert(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            alertType = pattern.type,
            severity = pattern.severity,
            triggerPhrase = triggerPhrase,
            explanation = pattern.explanation,
            recommendation = pattern.recommendation
        )
    }

    /**
     * Get all scam patterns
     */
    fun getScamPatterns(): List<ScamPattern> = SCAM_PATTERNS
}
