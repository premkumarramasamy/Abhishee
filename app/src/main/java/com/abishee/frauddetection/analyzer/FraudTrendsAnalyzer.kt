package com.abishee.frauddetection.analyzer

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.abishee.frauddetection.data.*
import com.abishee.frauddetection.scraper.FraudNewsScraper
import com.abishee.frauddetection.service.ClaudeAIService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Main analyzer for fraud trends
 * Aggregates news and calls Claude AI directly for analysis
 */
class FraudTrendsAnalyzer(
    private val context: Context
) {

    // Direct Claude AI service - no backend required
    private val claudeService = ClaudeAIService()

    private val scraper = FraudNewsScraper()
    private val prefs: SharedPreferences = context.getSharedPreferences("fraud_trends", Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "FraudTrendsAnalyzer"
        private const val CACHE_KEY_TRENDS = "cached_trends"
        private const val CACHE_KEY_ANALYSIS = "cached_analysis"
        private const val CACHE_KEY_TIMESTAMP = "cache_timestamp"
        private const val CACHE_DURATION = 6 * 60 * 60 * 1000L // 6 hours
    }

    data class FraudTrendsData(
        val trends: List<FraudTrend>,
        val analysis: ClaudeAnalysisResult,
        val statistics: TrendStatistics,
        val lastUpdated: Long
    )

    /**
     * Get fraud trends (from cache or fresh)
     */
    suspend fun getFraudTrends(
        forceRefresh: Boolean = false
    ): FraudTrendsData = withContext(Dispatchers.IO) {
        Log.d(TAG, "Getting fraud trends (forceRefresh=$forceRefresh)")

        // Check cache
        if (!forceRefresh && hasFreshCache()) {
            Log.d(TAG, "Using cached fraud trends")
            return@withContext loadFromCache()
        }

        // Fetch fresh data
        Log.d(TAG, "Fetching fresh fraud trends...")
        val data = fetchFreshTrends()

        // Save to cache
        saveToCache(data)

        data
    }

    /**
     * Fetch fresh fraud trends
     */
    private suspend fun fetchFreshTrends(): FraudTrendsData = withContext(Dispatchers.IO) {
        Log.d(TAG, "Scraping fraud news...")

        // Step 1: Scrape news articles
        val articles = scraper.scrapeRecentFraudNews(maxArticles = 20)
        Log.d(TAG, "Scraped ${articles.size} articles")

        // Step 2: Convert to trends
        val trends = articles.map { article ->
            FraudTrend(
                id = article.url.hashCode().toString(),
                title = article.title,
                description = article.summary,
                category = article.category,
                severity = categorizeSeverity(article.summary),
                sourceUrl = article.url,
                sourceName = article.source,
                timestamp = article.publishedDate,
                affectedRegions = listOf("India"),
                victimCount = extractVictimCount(article.summary),
                financialImpact = extractFinancialImpact(article.summary),
                preventionTips = emptyList(), // Will be filled by Claude
                relatedKeywords = extractKeywords(article.summary)
            )
        }

        Log.d(TAG, "Converted to ${trends.size} trends")

        // Step 3: Get article summaries for Claude analysis
        val summaries = scraper.getArticleSummariesForAnalysis(articles)

        // Step 4: Call Claude AI directly for analysis
        Log.d(TAG, "Calling Claude AI for fraud trends analysis...")
        val analysis = try {
            claudeService.analyzeFraudTrends(summaries, "India")
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing with Claude AI", e)
            createFallbackAnalysis()
        }

        Log.d(TAG, "Claude AI analysis complete")

        // Step 5: Generate statistics
        val statistics = generateStatistics(trends)

        FraudTrendsData(
            trends = trends,
            analysis = analysis,
            statistics = statistics,
            lastUpdated = System.currentTimeMillis()
        )
    }

    /**
     * Generate statistics from trends
     */
    private fun generateStatistics(trends: List<FraudTrend>): TrendStatistics {
        // Count by category
        val categoryCounts = trends.groupingBy { it.category }.eachCount()

        // Get trending categories (top 3)
        val trendingCategories = categoryCounts.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }

        // Extract affected regions
        val allRegions = trends.flatMap { it.affectedRegions }.distinct()

        // Calculate average impact (if available)
        val avgImpact = trends.mapNotNull { trend ->
            trend.financialImpact?.let { extractAmount(it) }
        }.average().takeIf { !it.isNaN() } ?: 0.0

        // Get recent incidents (last 7 days)
        val sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
        val recentIncidents = trends.filter { it.timestamp >= sevenDaysAgo }

        return TrendStatistics(
            totalIncidents = trends.size,
            categoryCounts = categoryCounts,
            mostAffectedRegions = allRegions,
            averageImpact = avgImpact,
            trendingCategories = trendingCategories,
            recentIncidents = recentIncidents
        )
    }

    /**
     * Categorize severity based on content
     */
    private fun categorizeSeverity(text: String): TrendSeverity {
        val lowerText = text.lowercase()

        return when {
            lowerText.contains("crore") || lowerText.contains("lakh") || lowerText.contains("thousand") ->
                TrendSeverity.CRITICAL

            lowerText.contains("warning") || lowerText.contains("alert") || lowerText.contains("surge") ->
                TrendSeverity.HIGH

            lowerText.contains("increase") || lowerText.contains("rise") || lowerText.contains("growing") ->
                TrendSeverity.MEDIUM

            else -> TrendSeverity.LOW
        }
    }

    /**
     * Extract victim count from text
     */
    private fun extractVictimCount(text: String): Int? {
        // Look for patterns like "2 lakh users", "95,000 cases", "thousands"
        val lakhPattern = Regex("(\\d+)\\s*lakh", RegexOption.IGNORE_CASE)
        val numberPattern = Regex("([\\d,]+)\\s*(?:users|victims|cases|people)", RegexOption.IGNORE_CASE)

        lakhPattern.find(text)?.let {
            val lakhs = it.groupValues[1].toIntOrNull() ?: return null
            return lakhs * 100000
        }

        numberPattern.find(text)?.let {
            val numStr = it.groupValues[1].replace(",", "")
            return numStr.toIntOrNull()
        }

        return null
    }

    /**
     * Extract financial impact from text
     */
    private fun extractFinancialImpact(text: String): String? {
        val crorePattern = Regex("₹?\\s*([\\d,.]+)\\s*crore", RegexOption.IGNORE_CASE)
        val lakhPattern = Regex("₹?\\s*([\\d,.]+)\\s*lakh", RegexOption.IGNORE_CASE)

        crorePattern.find(text)?.let {
            return "₹${it.groupValues[1]} Crore"
        }

        lakhPattern.find(text)?.let {
            return "₹${it.groupValues[1]} Lakh"
        }

        return null
    }

    /**
     * Extract amount in numeric form
     */
    private fun extractAmount(impact: String): Double {
        val crorePattern = Regex("([\\d,.]+)\\s*crore", RegexOption.IGNORE_CASE)
        val lakhPattern = Regex("([\\d,.]+)\\s*lakh", RegexOption.IGNORE_CASE)

        crorePattern.find(impact)?.let {
            val amount = it.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0
            return amount * 10000000 // 1 crore = 10 million
        }

        lakhPattern.find(impact)?.let {
            val amount = it.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0
            return amount * 100000 // 1 lakh = 100 thousand
        }

        return 0.0
    }

    /**
     * Extract keywords from text
     */
    private fun extractKeywords(text: String): List<String> {
        val keywords = mutableSetOf<String>()

        val commonFraudTerms = listOf(
            "UPI", "phishing", "scam", "fraud", "cyber", "digital", "payment",
            "bank", "OTP", "investment", "crypto", "loan", "fake", "alert"
        )

        for (term in commonFraudTerms) {
            if (text.contains(term, ignoreCase = true)) {
                keywords.add(term)
            }
        }

        return keywords.toList()
    }

    /**
     * Create fallback analysis if Claude fails
     */
    private fun createFallbackAnalysis(): ClaudeAnalysisResult {
        return ClaudeAnalysisResult(
            summary = "Recent fraud trends show increasing digital payment scams and phishing attacks targeting Indian users.",
            keyFindings = listOf(
                "UPI fraud cases have increased significantly",
                "Investment scams targeting young professionals",
                "Phishing attacks via WhatsApp and SMS on the rise"
            ),
            emergingPatterns = listOf(
                "AI-powered voice scams using deepfake technology",
                "Fake loan apps stealing personal data",
                "QR code scams in digital payments"
            ),
            recommendations = listOf(
                "Never share OTP or banking credentials",
                "Verify caller identity before sharing information",
                "Enable two-factor authentication on all accounts",
                "Report suspicious activities to cybercrime.gov.in"
            ),
            riskLevel = TrendSeverity.HIGH,
            affectedDemographics = listOf("General public", "Elderly citizens", "Young professionals", "Online shoppers")
        )
    }

    /**
     * Cache management
     */
    private fun hasFreshCache(): Boolean {
        val timestamp = prefs.getLong(CACHE_KEY_TIMESTAMP, 0)
        val age = System.currentTimeMillis() - timestamp
        return age < CACHE_DURATION && prefs.contains(CACHE_KEY_TRENDS)
    }

    private fun loadFromCache(): FraudTrendsData {
        val trendsJson = prefs.getString(CACHE_KEY_TRENDS, null) ?: throw Exception("No cache")
        val analysisJson = prefs.getString(CACHE_KEY_ANALYSIS, null) ?: throw Exception("No cache")
        val timestamp = prefs.getLong(CACHE_KEY_TIMESTAMP, 0)

        val trends = parseTrendsFromJson(trendsJson)
        val analysis = parseAnalysisFromJson(analysisJson)
        val statistics = generateStatistics(trends)

        return FraudTrendsData(trends, analysis, statistics, timestamp)
    }

    private fun saveToCache(data: FraudTrendsData) {
        prefs.edit().apply {
            putString(CACHE_KEY_TRENDS, trendsToJson(data.trends))
            putString(CACHE_KEY_ANALYSIS, analysisToJson(data.analysis))
            putLong(CACHE_KEY_TIMESTAMP, data.lastUpdated)
            apply()
        }
        Log.d(TAG, "Saved trends to cache")
    }

    private fun trendsToJson(trends: List<FraudTrend>): String {
        val jsonArray = JSONArray()
        for (trend in trends) {
            val json = JSONObject().apply {
                put("id", trend.id)
                put("title", trend.title)
                put("description", trend.description)
                put("category", trend.category.name)
                put("severity", trend.severity.name)
                put("sourceUrl", trend.sourceUrl)
                put("sourceName", trend.sourceName)
                put("timestamp", trend.timestamp)
            }
            jsonArray.put(json)
        }
        return jsonArray.toString()
    }

    private fun parseTrendsFromJson(json: String): List<FraudTrend> {
        val trends = mutableListOf<FraudTrend>()
        val jsonArray = JSONArray(json)

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            trends.add(
                FraudTrend(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    description = obj.getString("description"),
                    category = FraudTrendCategory.valueOf(obj.getString("category")),
                    severity = TrendSeverity.valueOf(obj.getString("severity")),
                    sourceUrl = obj.optString("sourceUrl", null),
                    sourceName = obj.getString("sourceName"),
                    timestamp = obj.getLong("timestamp")
                )
            )
        }
        return trends
    }

    private fun analysisToJson(analysis: ClaudeAnalysisResult): String {
        return JSONObject().apply {
            put("summary", analysis.summary)
            put("keyFindings", JSONArray(analysis.keyFindings))
            put("emergingPatterns", JSONArray(analysis.emergingPatterns))
            put("recommendations", JSONArray(analysis.recommendations))
            put("riskLevel", analysis.riskLevel.name)
            put("affectedDemographics", JSONArray(analysis.affectedDemographics))
        }.toString()
    }

    private fun parseAnalysisFromJson(json: String): ClaudeAnalysisResult {
        val obj = JSONObject(json)
        return ClaudeAnalysisResult(
            summary = obj.getString("summary"),
            keyFindings = jsonArrayToList(obj.getJSONArray("keyFindings")),
            emergingPatterns = jsonArrayToList(obj.getJSONArray("emergingPatterns")),
            recommendations = jsonArrayToList(obj.getJSONArray("recommendations")),
            riskLevel = TrendSeverity.valueOf(obj.getString("riskLevel")),
            affectedDemographics = jsonArrayToList(obj.getJSONArray("affectedDemographics"))
        )
    }

    private fun jsonArrayToList(array: JSONArray): List<String> {
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            list.add(array.getString(i))
        }
        return list
    }
}
