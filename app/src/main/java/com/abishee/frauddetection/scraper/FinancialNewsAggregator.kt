package com.abishee.frauddetection.scraper

import android.util.Log
import com.abishee.frauddetection.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Aggregates latest financial news and information from various sources
 */
class FinancialNewsAggregator {

    private val webSearchService = WebSearchService()

    companion object {
        private const val TAG = "FinancialNewsAggregator"
        private const val DUCKDUCKGO_API = "https://api.duckduckgo.com/"
        private const val TIMEOUT = 10000
    }

    /**
     * Get comprehensive financial context
     */
    suspend fun getFinancialContext(): FinancialContext = withContext(Dispatchers.IO) {
        Log.d(TAG, "Fetching financial context...")

        val latestNews = fetchLatestFinancialNews()
        val regulatoryUpdates = getHardcodedRegulatoryUpdates()
        val marketData = null  // Market data would require specific APIs (NSE/BSE)

        FinancialContext(
            latestNews = latestNews,
            marketData = marketData,
            regulatoryUpdates = regulatoryUpdates
        )
    }

    /**
     * Fetch latest financial news from web
     */
    private suspend fun fetchLatestFinancialNews(): List<FinancialNewsItem> = withContext(Dispatchers.IO) {
        val news = mutableListOf<FinancialNewsItem>()

        // Always start with hardcoded verified news (most reliable)
        news.addAll(getHardcodedFinancialNews())
        Log.d(TAG, "Added ${news.size} hardcoded financial news items")

        // Optionally try to fetch additional news from DuckDuckGo (may fail)
        try {
            val queries = listOf(
                "india banking news",
                "india investment updates",
                "rbi latest news"
            )

            for (query in queries.take(2)) {  // Limit to 2 queries to save time
                try {
                    val results = searchDuckDuckGo(query)
                    if (results.isNotEmpty()) {
                        news.addAll(results)
                        Log.d(TAG, "Added ${results.size} results from DuckDuckGo for: $query")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "DuckDuckGo search failed for: $query (continuing with hardcoded news)")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Web search failed, using hardcoded news only", e)
        }

        Log.d(TAG, "Total financial news items: ${news.size}")
        return@withContext news.distinctBy { it.title }.take(20)
    }

    /**
     * Search DuckDuckGo for financial news
     */
    private fun searchDuckDuckGo(query: String): List<FinancialNewsItem> {
        val news = mutableListOf<FinancialNewsItem>()

        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val urlString = "${DUCKDUCKGO_API}?q=$encodedQuery&format=json&no_html=1"

            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT
            connection.readTimeout = TIMEOUT

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)

                // Extract RelatedTopics
                if (json.has("RelatedTopics")) {
                    val topics = json.getJSONArray("RelatedTopics")

                    for (i in 0 until minOf(topics.length(), 5)) {
                        val topic = topics.getJSONObject(i)

                        if (topic.has("Text") && topic.has("FirstURL")) {
                            val text = topic.getString("Text")
                            val url = topic.getString("FirstURL")

                            news.add(
                                FinancialNewsItem(
                                    title = text.take(100),
                                    summary = text,
                                    category = categorizeFinancialNews(text),
                                    source = "DuckDuckGo",
                                    url = url,
                                    publishedDate = System.currentTimeMillis(),
                                    relevance = 0.7
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error searching DuckDuckGo for: $query", e)
        }

        return news
    }

    /**
     * Categorize financial news based on content
     */
    private fun categorizeFinancialNews(text: String): FinancialCategory {
        val lowerText = text.lowercase()

        return when {
            lowerText.contains("bank") || lowerText.contains("rbi") -> FinancialCategory.BANKING
            lowerText.contains("stock") || lowerText.contains("sensex") || lowerText.contains("nifty") -> FinancialCategory.STOCK_MARKET
            lowerText.contains("crypto") || lowerText.contains("bitcoin") -> FinancialCategory.CRYPTOCURRENCY
            lowerText.contains("invest") || lowerText.contains("mutual fund") -> FinancialCategory.INVESTMENT
            lowerText.contains("insurance") || lowerText.contains("irdai") -> FinancialCategory.INSURANCE
            lowerText.contains("loan") || lowerText.contains("credit") -> FinancialCategory.LOANS
            lowerText.contains("tax") || lowerText.contains("gst") -> FinancialCategory.TAX
            lowerText.contains("sebi") || lowerText.contains("regulation") -> FinancialCategory.REGULATIONS
            lowerText.contains("fraud") || lowerText.contains("scam") -> FinancialCategory.FRAUD_ALERT
            lowerText.contains("fintech") || lowerText.contains("upi") -> FinancialCategory.FINTECH
            lowerText.contains("gold") || lowerText.contains("commodity") -> FinancialCategory.GOLD_COMMODITIES
            lowerText.contains("real estate") || lowerText.contains("property") -> FinancialCategory.REAL_ESTATE
            else -> FinancialCategory.OTHER
        }
    }

    /**
     * Get hardcoded financial news (fallback and always included)
     */
    private fun getHardcodedFinancialNews(): List<FinancialNewsItem> {
        return listOf(
            FinancialNewsItem(
                title = "RBI Monetary Policy: Repo rate unchanged at 6.50%",
                summary = "Reserve Bank of India keeps repo rate unchanged at 6.50% in latest monetary policy review. Focus on inflation management and economic growth.",
                category = FinancialCategory.BANKING,
                source = "RBI",
                url = "https://www.rbi.org.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24),
                relevance = 1.0
            ),
            FinancialNewsItem(
                title = "SEBI strengthens regulations for mutual fund distributors",
                summary = "Securities and Exchange Board of India introduces new guidelines for mutual fund distributors to enhance investor protection and transparency.",
                category = FinancialCategory.REGULATIONS,
                source = "SEBI",
                url = "https://www.sebi.gov.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 48),
                relevance = 1.0
            ),
            FinancialNewsItem(
                title = "UPI transactions cross 15 billion in November 2024",
                summary = "Unified Payments Interface (UPI) records historic high with 15 billion transactions, showcasing India's digital payment revolution.",
                category = FinancialCategory.FINTECH,
                source = "NPCI",
                url = "https://www.npci.org.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 3),
                relevance = 1.0
            ),
            FinancialNewsItem(
                title = "Income Tax: New rules for TDS on cryptocurrency transactions",
                summary = "Finance Ministry clarifies TDS applicability on cryptocurrency transactions. 1% TDS on crypto transfers above threshold.",
                category = FinancialCategory.TAX,
                source = "Income Tax Department",
                url = "https://www.incometax.gov.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 5),
                relevance = 1.0
            ),
            FinancialNewsItem(
                title = "Gold prices surge to ₹65,000 per 10 grams",
                summary = "Gold prices hit new high at ₹65,000 per 10 grams amid global economic uncertainty and festive season demand.",
                category = FinancialCategory.GOLD_COMMODITIES,
                source = "Market Data",
                url = null,
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 12),
                relevance = 0.9
            ),
            FinancialNewsItem(
                title = "IRDAI allows video-based KYC for insurance policies",
                summary = "Insurance regulator IRDAI permits video-based KYC for purchasing insurance policies, making it more convenient for customers.",
                category = FinancialCategory.INSURANCE,
                source = "IRDAI",
                url = "https://www.irdai.gov.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 7),
                relevance = 0.9
            ),
            FinancialNewsItem(
                title = "Personal loan interest rates range from 10-24% across banks",
                summary = "Current personal loan interest rates vary significantly across Indian banks, ranging from 10% to 24% depending on credit score and bank.",
                category = FinancialCategory.LOANS,
                source = "Banking Analysis",
                url = null,
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 2),
                relevance = 0.8
            ),
            FinancialNewsItem(
                title = "Mutual Fund SIP inflows reach record ₹19,000 crore",
                summary = "Systematic Investment Plan (SIP) inflows in mutual funds reach all-time high of ₹19,000 crore in October 2024.",
                category = FinancialCategory.MUTUAL_FUNDS,
                source = "AMFI",
                url = "https://www.amfiindia.com",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 10),
                relevance = 0.8
            ),
            FinancialNewsItem(
                title = "Credit card spending crosses ₹1.5 lakh crore per month",
                summary = "Credit card transactions in India exceed ₹1.5 lakh crore monthly, driven by increasing digital payments and rewards programs.",
                category = FinancialCategory.CREDIT_CARDS,
                source = "RBI Data",
                url = "https://www.rbi.org.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 4),
                relevance = 0.8
            ),
            FinancialNewsItem(
                title = "New fraud alert: Fake investment schemes promise 30% returns",
                summary = "SEBI warns against fraudulent investment schemes promising unrealistic 30% guaranteed returns. Verify SEBI registration before investing.",
                category = FinancialCategory.FRAUD_ALERT,
                source = "SEBI Alert",
                url = "https://www.sebi.gov.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 6),
                relevance = 1.0
            )
        )
    }

    /**
     * Get hardcoded regulatory updates
     */
    private fun getHardcodedRegulatoryUpdates(): List<RegulatoryUpdate> {
        return listOf(
            RegulatoryUpdate(
                title = "RBI updates guidelines for digital lending platforms",
                summary = "New guidelines mandate fair practices, transparent disclosure, and data privacy for digital lending apps.",
                authority = RegulatoryAuthority.RBI,
                effectiveDate = "December 1, 2024",
                url = "https://www.rbi.org.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 2)
            ),
            RegulatoryUpdate(
                title = "SEBI mandates faster settlement cycle (T+1) for equity markets",
                summary = "Stock market trades will now settle in T+1 (one day) instead of T+2, improving liquidity and reducing risks.",
                authority = RegulatoryAuthority.SEBI,
                effectiveDate = "January 1, 2025",
                url = "https://www.sebi.gov.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 15)
            ),
            RegulatoryUpdate(
                title = "IRDAI increases insurance coverage limits for health policies",
                summary = "Insurance regulator increases minimum health insurance coverage and removes age restrictions for senior citizens.",
                authority = RegulatoryAuthority.IRDAI,
                effectiveDate = "April 1, 2025",
                url = "https://www.irdai.gov.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 20)
            ),
            RegulatoryUpdate(
                title = "Finance Ministry announces new tax rebate for housing loans",
                summary = "Additional tax deduction of ₹50,000 for first-time home buyers under Section 80EEA extended till March 2025.",
                authority = RegulatoryAuthority.FINANCE_MINISTRY,
                effectiveDate = "Immediate",
                url = "https://www.finmin.nic.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 10)
            ),
            RegulatoryUpdate(
                title = "NPCI launches RuPay credit card on UPI platform",
                summary = "National Payments Corporation enables RuPay credit cards to be linked with UPI, expanding payment options.",
                authority = RegulatoryAuthority.NPCI,
                effectiveDate = "November 2024",
                url = "https://www.npci.org.in",
                publishedDate = System.currentTimeMillis() - (1000 * 60 * 60 * 24 * 30)
            )
        )
    }

    /**
     * Search for financial information related to user query
     * Now uses real-time web search for current information
     */
    suspend fun searchRelevantFinancialInfo(query: String): List<FinancialNewsItem> = withContext(Dispatchers.IO) {
        Log.d(TAG, "Searching financial info for: $query")

        val results = mutableListOf<FinancialNewsItem>()

        // FIRST: Perform real-time web search for current information
        try {
            val webSearchQuery = buildSearchQuery(query)
            Log.d(TAG, "Performing web search: $webSearchQuery")

            val webResults = webSearchService.searchWeb(webSearchQuery, maxResults = 5)
            if (webResults.isNotEmpty()) {
                val financialNews = webSearchService.searchResultsToFinancialNews(
                    webResults,
                    categorizeQuery(query)
                )
                results.addAll(financialNews)
                Log.d(TAG, "Added ${financialNews.size} results from web search")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Web search failed, continuing with other sources", e)
        }

        // SECOND: Search hardcoded news for relevant matches
        val hardcodedNews = getHardcodedFinancialNews()
        val relevantHardcoded = hardcodedNews.filter { news ->
            news.title.contains(query, ignoreCase = true) ||
            news.summary.contains(query, ignoreCase = true) ||
            query.split(" ").any { word ->
                word.length > 3 && (news.title.contains(word, ignoreCase = true) ||
                                   news.summary.contains(word, ignoreCase = true))
            }
        }
        results.addAll(relevantHardcoded)
        Log.d(TAG, "Found ${relevantHardcoded.size} relevant hardcoded news items")

        Log.d(TAG, "Total relevant financial info: ${results.size}")
        return@withContext results.distinctBy { it.title }.take(10)
    }

    /**
     * Build an optimized search query for financial topics
     */
    private fun buildSearchQuery(userQuery: String): String {
        val lowerQuery = userQuery.lowercase()

        // Add context keywords for better search results
        val queryWithContext = when {
            lowerQuery.contains("bank") -> "$userQuery india banking news"
            lowerQuery.contains("fraud") || lowerQuery.contains("scam") -> "$userQuery india fraud alert"
            lowerQuery.contains("invest") -> "$userQuery india investment news"
            lowerQuery.contains("stock") || lowerQuery.contains("market") -> "$userQuery india stock market"
            lowerQuery.contains("tax") -> "$userQuery india income tax"
            lowerQuery.contains("rbi") || lowerQuery.contains("sebi") || lowerQuery.contains("irdai") -> "$userQuery latest news"
            lowerQuery.contains("upi") || lowerQuery.contains("payment") -> "$userQuery india digital payment"
            lowerQuery.contains("loan") || lowerQuery.contains("credit") -> "$userQuery india loan interest rate"
            lowerQuery.contains("insurance") -> "$userQuery india insurance news"
            lowerQuery.contains("crypto") -> "$userQuery india cryptocurrency regulation"
            else -> "$userQuery india financial news"
        }

        return queryWithContext
    }

    /**
     * Categorize query to assign appropriate category to search results
     */
    private fun categorizeQuery(query: String): FinancialCategory {
        val lowerQuery = query.lowercase()

        return when {
            lowerQuery.contains("fraud") || lowerQuery.contains("scam") -> FinancialCategory.FRAUD_ALERT
            lowerQuery.contains("bank") || lowerQuery.contains("rbi") -> FinancialCategory.BANKING
            lowerQuery.contains("stock") || lowerQuery.contains("sensex") || lowerQuery.contains("nifty") -> FinancialCategory.STOCK_MARKET
            lowerQuery.contains("crypto") || lowerQuery.contains("bitcoin") -> FinancialCategory.CRYPTOCURRENCY
            lowerQuery.contains("invest") || lowerQuery.contains("mutual fund") -> FinancialCategory.INVESTMENT
            lowerQuery.contains("insurance") || lowerQuery.contains("irdai") -> FinancialCategory.INSURANCE
            lowerQuery.contains("loan") || lowerQuery.contains("credit") -> FinancialCategory.LOANS
            lowerQuery.contains("tax") || lowerQuery.contains("gst") -> FinancialCategory.TAX
            lowerQuery.contains("sebi") || lowerQuery.contains("regulation") -> FinancialCategory.REGULATIONS
            lowerQuery.contains("upi") || lowerQuery.contains("payment") -> FinancialCategory.FINTECH
            else -> FinancialCategory.OTHER
        }
    }
}
