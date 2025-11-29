package com.abishee.frauddetection.service

import android.content.Context
import android.util.Log
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.*
import com.abishee.frauddetection.scraper.FinancialNewsAggregator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Service for fraud-specific fact-checking and verification
 * Specialized in detecting financial fraud, scams, and fake claims
 * Integrates Claude AI with real-time fraud alert data
 */
class FactCheckChatService(private val context: Context) {

    private val newsAggregator = FinancialNewsAggregator()

    companion object {
        private const val TAG = "FactCheckChatService"
        private const val CLAUDE_API_URL = "https://api.anthropic.com/v1/messages"
        private const val MODEL = "claude-sonnet-4-5"
        private const val MAX_TOKENS = 3000

        // Official domains of legitimate organizations
        private val OFFICIAL_DOMAINS = mapOf(
            "RBI" to listOf("rbi.org.in"),
            "SEBI" to listOf("sebi.gov.in"),
            "IRDAI" to listOf("irdai.gov.in"),
            "NPCI" to listOf("npci.org.in"),
            "Income Tax" to listOf("incometaxindia.gov.in", "incometax.gov.in"),
            "EPFO" to listOf("epfindia.gov.in"),
            "UIDAI" to listOf("uidai.gov.in"),
            "Ministry of Finance" to listOf("finmin.nic.in"),
            "Cybercrime" to listOf("cybercrime.gov.in"),
            "Banking Ombudsman" to listOf("cms.rbi.org.in")
        )
    }

    /**
     * Process user fraud verification query
     */
    suspend fun processUserQuery(
        query: String,
        conversationHistory: List<ChatMessage>
    ): ChatMessage = withContext(Dispatchers.IO) {
        Log.d(TAG, "Processing fraud verification query: $query")

        try {
            // Check if query contains a domain to validate
            val domainCheckResult = extractAndCheckDomain(query)

            // Fetch relevant fraud alerts and financial information
            val relevantNews = newsAggregator.searchRelevantFinancialInfo(query)
            val financialContext = newsAggregator.getFinancialContext()

            // Build fraud-specific prompt
            val prompt = buildFraudCheckPrompt(query, relevantNews, financialContext, conversationHistory, domainCheckResult)

            // Call Claude API
            val response = callClaudeAPI(prompt)
            val assistantMessage = extractTextFromResponse(response)

            // Extract sources if mentioned
            val sources = extractSources(assistantMessage, relevantNews)

            // All fraud queries are fact-checked by default
            val isFactCheck = true

            ChatMessage(
                id = UUID.randomUUID().toString(),
                content = assistantMessage,
                type = MessageType.ASSISTANT,
                timestamp = System.currentTimeMillis(),
                sources = sources,
                isFactChecked = isFactCheck,
                verificationStatus = determineVerificationStatus(assistantMessage)
            )

        } catch (e: Exception) {
            Log.e(TAG, "Error processing fraud query", e)

            // Return error message
            ChatMessage(
                id = UUID.randomUUID().toString(),
                content = "I apologize, but I encountered an error while verifying this fraud claim. Please try again or rephrase your query.",
                type = MessageType.ASSISTANT,
                timestamp = System.currentTimeMillis(),
                sources = emptyList(),
                isFactChecked = false
            )
        }
    }

    /**
     * Perform focused fact-check on a specific claim
     */
    suspend fun factCheckClaim(claim: String): FactCheckResult = withContext(Dispatchers.IO) {
        Log.d(TAG, "Fact-checking claim: $claim")

        try {
            // Search for relevant information
            val relevantNews = newsAggregator.searchRelevantFinancialInfo(claim)
            val financialContext = newsAggregator.getFinancialContext()

            // Build fact-check prompt
            val prompt = buildFactCheckPrompt(claim, relevantNews, financialContext)

            // Call Claude API
            val response = callClaudeAPI(prompt)
            val resultText = extractTextFromResponse(response)

            // Parse fact-check result
            parseFactCheckResult(claim, resultText, relevantNews)

        } catch (e: Exception) {
            Log.e(TAG, "Error fact-checking claim", e)

            FactCheckResult(
                claim = claim,
                verdict = VerificationStatus.UNVERIFIED,
                explanation = "Unable to verify this claim at the moment. Please try again later.",
                sources = emptyList(),
                confidence = 0.0
            )
        }
    }

    /**
     * Build fraud-specific verification prompt
     */
    private fun buildFraudCheckPrompt(
        query: String,
        relevantNews: List<FinancialNewsItem>,
        financialContext: FinancialContext,
        conversationHistory: List<ChatMessage>,
        domainCheckResult: DomainCheckResult?
    ): String {
        val fraudAlertsContext = if (relevantNews.isNotEmpty()) {
            buildString {
                append("\n\n=== CURRENT INTERNET SEARCH RESULTS ===\n")
                append("The following information was retrieved from real-time web search for the user's query:\n\n")
                relevantNews.take(8).forEach { news ->
                    append("📰 ${news.title}\n")
                    append("   Summary: ${news.summary}\n")
                    append("   Source: ${news.source}\n")
                    if (news.url != null) append("   URL: ${news.url}\n")
                    append("   Category: ${news.category}\n")
                    append("\n")
                }
                append("=== END OF SEARCH RESULTS ===\n")
                append("\nIMPORTANT: Use the above search results as your PRIMARY source of current information. These are real-time results from the internet.\n")
            }
        } else ""

        val regulatoryContext = if (financialContext.regulatoryUpdates.isNotEmpty()) {
            buildString {
                append("\n\nREGULATORY WARNINGS & UPDATES:\n")
                financialContext.regulatoryUpdates.take(3).forEach { update ->
                    append("- ${update.title}\n")
                    append("  ${update.summary}\n")
                    append("  Authority: ${update.authority.name}\n")
                    append("\n")
                }
            }
        } else ""

        val domainContext = if (domainCheckResult != null) {
            buildString {
                append("\n\nDOMAIN VALIDATION:\n")
                append("Domain Found: ${domainCheckResult.domain}\n")
                append("Is Legitimate: ${if (domainCheckResult.isLegitimate) "YES" else "NO (POTENTIAL FRAUD)"}\n")
                if (domainCheckResult.organizationName != null) {
                    append("Official Organization: ${domainCheckResult.organizationName}\n")
                }
                if (!domainCheckResult.isLegitimate) {
                    append("⚠️ WARNING: This domain does NOT match any known official organization!\n")
                    if (domainCheckResult.similarLegitDomain != null) {
                        append("Similar Legitimate Domain: ${domainCheckResult.similarLegitDomain}\n")
                    }
                }
                append("\n")
            }
        } else ""

        val conversationContext = if (conversationHistory.isNotEmpty()) {
            buildString {
                append("\n\nCONVERSATION HISTORY:\n")
                conversationHistory.takeLast(5).forEach { msg ->
                    val role = if (msg.type == MessageType.USER) "User" else "Assistant"
                    append("$role: ${msg.content}\n")
                }
            }
        } else ""

        return """
You are a fraud detection expert specializing in Indian financial scams and fraudulent schemes. Your ONLY purpose is to verify fraud-related claims and detect scams targeting Indian citizens.

🌐 IMPORTANT: You have been provided with REAL-TIME INTERNET SEARCH RESULTS below. These contain current, up-to-date information from the web. ALWAYS prioritize and cite these search results in your response when they are relevant to the user's query. This ensures your answers are based on the latest available information.

OFFICIAL DOMAINS OF LEGITIMATE ORGANIZATIONS:
- RBI (Reserve Bank of India): rbi.org.in
- SEBI (Securities & Exchange Board): sebi.gov.in
- IRDAI (Insurance Regulator): irdai.gov.in
- NPCI (National Payments Corp): npci.org.in
- Income Tax Department: incometaxindia.gov.in, incometax.gov.in
- EPFO (Provident Fund): epfindia.gov.in
- UIDAI (Aadhaar): uidai.gov.in
- Ministry of Finance: finmin.nic.in
- Cybercrime Reporting: cybercrime.gov.in
- Banking Ombudsman: cms.rbi.org.in

CRITICAL INSTRUCTIONS FOR FRAUD DETECTION:
1. ALWAYS start with a clear verdict: TRUE/FALSE/MISLEADING/UNVERIFIED
2. If a domain is mentioned, IMMEDIATELY check if it matches official domains above
3. Common fraud patterns to detect:
   - Fake government schemes (RBI money-back schemes, tax refunds, etc.)
   - Domain impersonation (rbii.com instead of rbi.org.in)
   - Phishing websites with similar-looking domains
   - WhatsApp/SMS scams claiming to be from banks/government
   - Investment schemes promising guaranteed high returns
   - Fake KYC update requests
   - Lottery/prize money scams
   - Cryptocurrency fraud schemes
   - Fake customer support numbers
   - Digital arrest scams

4. For domain verification queries:
   - State clearly if the domain is LEGITIMATE or FRAUDULENT
   - Compare with official domains listed above
   - Warn about lookalike domains (e.g., rbii.com vs rbi.org.in)
   - Provide the correct official domain

5. For fraud claim verification:
   - Check against known fraud patterns
   - Reference official sources (RBI, SEBI, IRDAI)
   - Provide clear safety warnings if fraud detected
   - Recommend reporting to cybercrime.gov.in if applicable

6. Safety-first approach:
   - If unsure, mark as SUSPICIOUS and advise caution
   - Never validate suspicious schemes as safe
   - Always recommend verifying with official sources
   - Provide official contact numbers/websites for verification

7. Response format:
   - Start with verdict in bold/caps
   - Explain fraud indicators if detected
   - Provide official alternatives if applicable
   - Include warning emoji (⚠️/❌) for frauds
   - Include safety tips
$fraudAlertsContext$regulatoryContext$domainContext$conversationContext

USER QUERY: $query

Analyze this query for fraud indicators and provide a clear verdict with explanation. If this involves a domain, verify its legitimacy. Prioritize user safety over all else.
        """.trimIndent()
    }

    /**
     * Build fraud fact-check prompt (legacy method for backward compatibility)
     */
    private fun buildFactCheckPrompt(
        claim: String,
        relevantNews: List<FinancialNewsItem>,
        financialContext: FinancialContext
    ): String {
        val evidenceContext = buildString {
            append("FRAUD ALERTS & EVIDENCE:\n\n")

            if (relevantNews.isNotEmpty()) {
                append("Recent Fraud Alerts:\n")
                relevantNews.take(5).forEach { news ->
                    append("- ${news.title}: ${news.summary} (Source: ${news.source})\n")
                }
                append("\n")
            }

            if (financialContext.regulatoryUpdates.isNotEmpty()) {
                append("Regulatory Warnings:\n")
                financialContext.regulatoryUpdates.take(3).forEach { update ->
                    append("- ${update.title}: ${update.summary} (Authority: ${update.authority.name})\n")
                }
            }
        }

        return """
You are a fraud detection expert specializing in Indian financial scams. Analyze the following fraud claim and provide a verdict.

$evidenceContext

FRAUD CLAIM TO VERIFY: $claim

Provide your analysis in this format:

VERDICT: [TRUE/FALSE/PARTIALLY TRUE/MISLEADING/UNVERIFIED/CONTEXT NEEDED]

EXPLANATION:
[Provide 2-3 paragraphs explaining your verdict with evidence. Focus on fraud indicators, safety concerns, and official verification methods.]

CONFIDENCE: [0-100]%

SOURCES:
[List official sources that support your verdict - prioritize RBI, SEBI, IRDAI, cybercrime.gov.in]

SAFETY WARNING:
[If fraud detected, provide clear warning and action steps]

Be objective, thorough, and prioritize user safety. Mark as FALSE if it's a scam.
        """.trimIndent()
    }

    /**
     * Call Claude API
     */
    private fun callClaudeAPI(prompt: String): String {
        try {
            // Get API key from resources
            val apiKey = context.getString(R.string.claude_api_key)

            if (apiKey.isBlank() || apiKey == "YOUR_CLAUDE_API_KEY_HERE") {
                throw Exception("Claude API key not configured. Please add your API key to app/src/main/res/values/api_keys.xml")
            }

            val url = URL(CLAUDE_API_URL)
            val connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("x-api-key", apiKey)
            connection.setRequestProperty("anthropic-version", "2023-06-01")
            connection.doOutput = true
            connection.connectTimeout = 45000
            connection.readTimeout = 45000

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
     * Extract source references from assistant message
     */
    private fun extractSources(
        message: String,
        availableNews: List<FinancialNewsItem>
    ): List<SourceReference> {
        val sources = mutableListOf<SourceReference>()

        // Check if message mentions any news items
        availableNews.forEach { news ->
            if (message.contains(news.source, ignoreCase = true) ||
                message.contains(news.title.take(30), ignoreCase = true)) {

                sources.add(
                    SourceReference(
                        title = news.title,
                        url = news.url ?: "",
                        source = news.source,
                        publishedDate = formatDate(news.publishedDate),
                        reliability = determineReliability(news.source)
                    )
                )
            }
        }

        return sources.distinctBy { it.url }
    }

    /**
     * Determine source reliability
     */
    private fun determineReliability(source: String): SourceReliability {
        val lowerSource = source.lowercase()
        return when {
            lowerSource.contains("rbi") || lowerSource.contains("sebi") ||
            lowerSource.contains("irdai") || lowerSource.contains("ministry") ||
            lowerSource.contains("npci") -> SourceReliability.OFFICIAL

            lowerSource.contains("economic times") || lowerSource.contains("moneycontrol") ||
            lowerSource.contains("mint") || lowerSource.contains("business standard") -> SourceReliability.HIGH

            else -> SourceReliability.MEDIUM
        }
    }

    /**
     * Determine verification status from response
     */
    private fun determineVerificationStatus(message: String): VerificationStatus {
        val lowerMessage = message.lowercase()

        return when {
            lowerMessage.contains("verdict: true") || lowerMessage.contains("this is true") -> VerificationStatus.TRUE
            lowerMessage.contains("verdict: false") || lowerMessage.contains("this is false") -> VerificationStatus.FALSE
            lowerMessage.contains("verdict: partially true") || lowerMessage.contains("partially correct") -> VerificationStatus.PARTIALLY_TRUE
            lowerMessage.contains("verdict: misleading") || lowerMessage.contains("misleading") -> VerificationStatus.MISLEADING
            lowerMessage.contains("verdict: unverified") || lowerMessage.contains("cannot verify") -> VerificationStatus.UNVERIFIED
            lowerMessage.contains("verdict: context needed") || lowerMessage.contains("needs context") -> VerificationStatus.CONTEXT_NEEDED
            else -> VerificationStatus.UNVERIFIED
        }
    }

    /**
     * Parse fact-check result from Claude response
     */
    private fun parseFactCheckResult(
        claim: String,
        responseText: String,
        relevantNews: List<FinancialNewsItem>
    ): FactCheckResult {
        // Extract verdict
        val verdict = determineVerificationStatus(responseText)

        // Extract confidence
        val confidenceRegex = Regex("CONFIDENCE:\\s*(\\d+)%")
        val confidenceMatch = confidenceRegex.find(responseText)
        val confidence = confidenceMatch?.groupValues?.get(1)?.toDoubleOrNull()?.div(100.0) ?: 0.5

        // Extract explanation (text between EXPLANATION: and CONFIDENCE:)
        val explanationRegex = Regex("EXPLANATION:(.*?)(?:CONFIDENCE:|SOURCES:|$)", RegexOption.DOT_MATCHES_ALL)
        val explanationMatch = explanationRegex.find(responseText)
        val explanation = explanationMatch?.groupValues?.get(1)?.trim() ?: responseText

        // Extract sources
        val sources = extractSources(responseText, relevantNews)

        return FactCheckResult(
            claim = claim,
            verdict = verdict,
            explanation = explanation,
            sources = sources,
            confidence = confidence
        )
    }

    /**
     * Data class for domain validation result
     */
    data class DomainCheckResult(
        val domain: String,
        val isLegitimate: Boolean,
        val organizationName: String?,
        val similarLegitDomain: String?
    )

    /**
     * Extract domain from query and check its validity
     */
    private fun extractAndCheckDomain(query: String): DomainCheckResult? {
        // Regex to find URLs or domains in the query
        val domainRegex = Regex("""(?:https?://)?(?:www\.)?([a-zA-Z0-9-]+\.[a-zA-Z0-9.-]+)""")
        val match = domainRegex.find(query) ?: return null

        val domain = match.groupValues[1].lowercase()
        Log.d(TAG, "Extracted domain from query: $domain")

        return checkDomainValidity(domain)
    }

    /**
     * Check if a domain is legitimate by comparing against official domains
     */
    private fun checkDomainValidity(domain: String): DomainCheckResult {
        // Check against all official domains
        for ((orgName, domains) in OFFICIAL_DOMAINS) {
            if (domains.any { domain == it || domain.endsWith(".$it") }) {
                Log.d(TAG, "Domain $domain is legitimate (belongs to $orgName)")
                return DomainCheckResult(
                    domain = domain,
                    isLegitimate = true,
                    organizationName = orgName,
                    similarLegitDomain = null
                )
            }
        }

        // Domain is not in official list - check for similar-looking domains (phishing detection)
        val similarDomain = findSimilarLegitDomain(domain)

        Log.w(TAG, "Domain $domain is NOT legitimate. Similar domain: $similarDomain")
        return DomainCheckResult(
            domain = domain,
            isLegitimate = false,
            organizationName = null,
            similarLegitDomain = similarDomain
        )
    }

    /**
     * Find legitimate domain that looks similar (for phishing detection)
     */
    private fun findSimilarLegitDomain(suspiciousDomain: String): String? {
        // Check for common phishing patterns
        val patterns = mapOf(
            "rbii" to "rbi.org.in",
            "rbi.com" to "rbi.org.in",
            "rbi.co.in" to "rbi.org.in",
            "sebi.com" to "sebi.gov.in",
            "sebii" to "sebi.gov.in",
            "irdai.com" to "irdai.gov.in",
            "npci.com" to "npci.org.in",
            "incometax.com" to "incometaxindia.gov.in",
            "incometax.co.in" to "incometaxindia.gov.in",
            "epfo.com" to "epfindia.gov.in",
            "uidai.com" to "uidai.gov.in",
            "aadhar" to "uidai.gov.in"
        )

        // Check if suspicious domain contains any phishing pattern
        for ((pattern, legitDomain) in patterns) {
            if (suspiciousDomain.contains(pattern, ignoreCase = true)) {
                return legitDomain
            }
        }

        // Also check for simple misspellings using Levenshtein distance
        val allOfficialDomains = OFFICIAL_DOMAINS.values.flatten()
        return allOfficialDomains.find { legitDomain ->
            levenshteinDistance(suspiciousDomain, legitDomain) <= 2
        }
    }

    /**
     * Calculate Levenshtein distance between two strings (for typo detection)
     */
    private fun levenshteinDistance(s1: String, s2: String): Int {
        val len1 = s1.length
        val len2 = s2.length
        val dp = Array(len1 + 1) { IntArray(len2 + 1) }

        for (i in 0..len1) dp[i][0] = i
        for (j in 0..len2) dp[0][j] = j

        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // deletion
                    dp[i][j - 1] + 1,      // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }

        return dp[len1][len2]
    }

    /**
     * Format timestamp to readable date
     */
    private fun formatDate(timestamp: Long): String {
        val diff = System.currentTimeMillis() - timestamp
        val hours = diff / (1000 * 60 * 60)
        val days = hours / 24

        return when {
            hours < 24 -> "Today"
            days == 1L -> "Yesterday"
            days < 7 -> "$days days ago"
            days < 30 -> "${days / 7} weeks ago"
            else -> "${days / 30} months ago"
        }
    }
}
