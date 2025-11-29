package com.abishee.frauddetection.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Checks app reputation using web searches and heuristics
 */
class AppReputationChecker(private val context: Context) {

    companion object {
        private const val TAG = "AppReputationChecker"

        // Malicious keywords
        private val MALICIOUS_KEYWORDS = setOf(
            "malware", "virus", "trojan", "spyware", "adware",
            "scam", "fraud", "fake", "phishing", "steal",
            "dangerous", "harmful", "threat", "infected"
        )

        // Suspicious keywords
        private val SUSPICIOUS_KEYWORDS = setOf(
            "hack", "crack", "mod", "clone", "fake",
            "pirate", "unofficial", "modded", "cracked",
            "premium unlocked", "pro unlocked"
        )

        // Trusted sources
        private val TRUSTED_SOURCES = setOf(
            "play.google.com",
            "support.google.com",
            "developer.android.com",
            "github.com",
            "f-droid.org"
        )
    }

    data class ReputationResult(
        val isMalicious: Boolean = false,
        val isSuspicious: Boolean = false,
        val trustScore: Int = 50, // 0-100, higher is better
        val reasons: List<String> = emptyList(),
        val sources: List<String> = emptyList()
    )

    suspend fun checkAppReputation(packageName: String, appName: String): ReputationResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Checking reputation for: $appName ($packageName)")

            val reasons = mutableListOf<String>()
            var isMalicious = false
            var isSuspicious = false
            var trustScore = 50

            // 1. Check package name for suspicious patterns
            val packageCheck = checkPackageName(packageName)
            if (packageCheck.isNotEmpty()) {
                isSuspicious = true
                trustScore -= 15
                reasons.addAll(packageCheck)
            }

            // 2. Check app name for suspicious keywords
            val nameCheck = checkAppName(appName)
            if (nameCheck.isNotEmpty()) {
                isSuspicious = true
                trustScore -= 10
                reasons.addAll(nameCheck)
            }

            // 3. Perform web search for reputation
            val webSearchResults = performWebSearch(appName, packageName)
            if (webSearchResults.maliciousResults > 0) {
                isMalicious = true
                trustScore -= 40
                reasons.add("Found ${webSearchResults.maliciousResults} malicious reports online")
            }
            if (webSearchResults.suspiciousResults > 0) {
                isSuspicious = true
                trustScore -= 20
                reasons.add("Found ${webSearchResults.suspiciousResults} suspicious reports online")
            }
            if (webSearchResults.trustScore > 0) {
                trustScore += webSearchResults.trustScore
            }

            // 4. Check if app is from known trusted source
            if (isTrustedPackage(packageName)) {
                trustScore += 30
                isMalicious = false
                reasons.add("✓ From trusted source")
            }

            // Normalize trust score
            trustScore = trustScore.coerceIn(0, 100)

            ReputationResult(
                isMalicious = isMalicious,
                isSuspicious = isSuspicious && !isMalicious,
                trustScore = trustScore,
                reasons = reasons,
                sources = webSearchResults.sources
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error checking reputation: ${e.message}", e)
            ReputationResult(
                isMalicious = false,
                isSuspicious = false,
                trustScore = 50,
                reasons = listOf("Unable to verify online reputation")
            )
        }
    }

    private fun checkPackageName(packageName: String): List<String> {
        val issues = mutableListOf<String>()
        val lowercasePackage = packageName.lowercase()

        // Check for suspicious package patterns
        if (SUSPICIOUS_KEYWORDS.any { lowercasePackage.contains(it) }) {
            issues.add("Package name contains suspicious keywords")
        }

        // Check for fake popular apps (e.g., com.whatsapp.fake)
        if (lowercasePackage.contains("fake") ||
            lowercasePackage.contains("clone") ||
            lowercasePackage.contains("mod")) {
            issues.add("Potentially fake or modified app")
        }

        // Check for unusual package structure
        if (!packageName.contains(".")) {
            issues.add("Unusual package name structure")
        }

        return issues
    }

    private fun checkAppName(appName: String): List<String> {
        val issues = mutableListOf<String>()
        val lowercaseName = appName.lowercase()

        if (SUSPICIOUS_KEYWORDS.any { lowercaseName.contains(it) }) {
            issues.add("App name contains suspicious keywords")
        }

        return issues
    }

    private fun isTrustedPackage(packageName: String): Boolean {
        return packageName.startsWith("com.google.") ||
               packageName.startsWith("com.android.") ||
               packageName.startsWith("com.samsung.") ||
               packageName.startsWith("com.whatsapp") ||
               packageName.startsWith("com.facebook") ||
               packageName.startsWith("com.instagram") ||
               packageName.startsWith("com.twitter")
    }

    private data class WebSearchResult(
        val maliciousResults: Int = 0,
        val suspiciousResults: Int = 0,
        val trustScore: Int = 0,
        val sources: List<String> = emptyList()
    )

    private suspend fun performWebSearch(appName: String, packageName: String): WebSearchResult {
        return try {
            // Search for malicious reports
            val query = URLEncoder.encode("$appName $packageName malware virus scam", "UTF-8")
            val searchResult = searchWeb(query)

            val maliciousCount = countKeywords(searchResult, MALICIOUS_KEYWORDS)
            val suspiciousCount = countKeywords(searchResult, SUSPICIOUS_KEYWORDS)
            val trustedCount = countTrustedSources(searchResult)

            var trustScore = 0
            if (trustedCount > 0) {
                trustScore += 20
            }
            if (maliciousCount == 0 && suspiciousCount == 0) {
                trustScore += 10
            }

            WebSearchResult(
                maliciousResults = maliciousCount,
                suspiciousResults = suspiciousCount,
                trustScore = trustScore,
                sources = extractSources(searchResult)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Web search failed: ${e.message}")
            WebSearchResult()
        }
    }

    private fun searchWeb(query: String): String {
        return try {
            // Use DuckDuckGo HTML search (no API key needed)
            val url = URL("https://duckduckgo.com/html/?q=$query")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            response
        } catch (e: Exception) {
            Log.e(TAG, "Search request failed: ${e.message}")
            ""
        }
    }

    private fun countKeywords(text: String, keywords: Set<String>): Int {
        val lowercaseText = text.lowercase()
        return keywords.count { lowercaseText.contains(it) }
    }

    private fun countTrustedSources(text: String): Int {
        val lowercaseText = text.lowercase()
        return TRUSTED_SOURCES.count { lowercaseText.contains(it) }
    }

    private fun extractSources(html: String): List<String> {
        val sources = mutableListOf<String>()
        try {
            // Extract URLs from DuckDuckGo search results
            // Look for actual result URLs (uddg parameter contains the actual URL)
            val uddgRegex = Regex("""uddg=([^&"']+)""")
            val uddgMatches = uddgRegex.findAll(html)

            uddgMatches.take(10).forEach { match ->
                match.groups[1]?.value?.let { encodedUrl ->
                    try {
                        val decodedUrl = java.net.URLDecoder.decode(encodedUrl, "UTF-8")
                        // Extract domain from URL
                        val domainRegex = Regex("""https?://([^/]+)""")
                        val domainMatch = domainRegex.find(decodedUrl)
                        domainMatch?.groups?.get(1)?.value?.let { domain ->
                            // Add full URL if it contains security/malware related keywords
                            if (decodedUrl.contains("security", ignoreCase = true) ||
                                decodedUrl.contains("malware", ignoreCase = true) ||
                                decodedUrl.contains("virus", ignoreCase = true) ||
                                decodedUrl.contains("threat", ignoreCase = true) ||
                                decodedUrl.contains("scam", ignoreCase = true) ||
                                decodedUrl.contains("reddit", ignoreCase = true) ||
                                decodedUrl.contains("review", ignoreCase = true)) {
                                sources.add(decodedUrl)
                            } else {
                                sources.add(domain)
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Failed to decode URL: ${e.message}")
                    }
                }
            }

            // Fallback: Extract any visible URLs from result snippets
            if (sources.isEmpty()) {
                val visibleUrlRegex = Regex("""https?://[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}[^\s"'<>]*""")
                val visibleMatches = visibleUrlRegex.findAll(html)
                visibleMatches.take(5).forEach { match ->
                    sources.add(match.value)
                }
            }

            Log.d(TAG, "Extracted ${sources.size} sources from search results")
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting sources: ${e.message}")
        }
        return sources.distinct().take(5)
    }
}
