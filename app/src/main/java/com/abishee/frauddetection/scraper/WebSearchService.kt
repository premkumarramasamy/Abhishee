package com.abishee.frauddetection.scraper

import android.util.Log
import com.abishee.frauddetection.data.FinancialCategory
import com.abishee.frauddetection.data.FinancialNewsItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Service for performing real-time web searches
 * Uses multiple search methods to fetch current information from the internet
 */
class WebSearchService {

    companion object {
        private const val TAG = "WebSearchService"
        private const val TIMEOUT = 15000

        // Using DuckDuckGo HTML scraping as a free alternative
        private const val DUCKDUCKGO_HTML = "https://html.duckduckgo.com/html/"

        // Brave Search API (free tier available)
        private const val BRAVE_SEARCH_API = "https://api.search.brave.com/res/v1/web/search"
        // Note: User should add their own API key if they want to use Brave
        private const val BRAVE_API_KEY = "" // Leave empty, will use DuckDuckGo fallback
    }

    /**
     * Perform web search and return results
     */
    suspend fun searchWeb(query: String, maxResults: Int = 5): List<SearchResult> = withContext(Dispatchers.IO) {
        Log.d(TAG, "Performing web search for: $query")

        val results = mutableListOf<SearchResult>()

        // Try Brave Search API first if API key is available
        if (BRAVE_API_KEY.isNotEmpty()) {
            try {
                val braveResults = searchBrave(query, maxResults)
                if (braveResults.isNotEmpty()) {
                    results.addAll(braveResults)
                    Log.d(TAG, "Got ${braveResults.size} results from Brave Search")
                    return@withContext results
                }
            } catch (e: Exception) {
                Log.w(TAG, "Brave Search failed, falling back to DuckDuckGo", e)
            }
        }

        // Fallback to DuckDuckGo Instant Answer API
        try {
            val duckResults = searchDuckDuckGoInstantAnswer(query)
            if (duckResults.isNotEmpty()) {
                results.addAll(duckResults)
                Log.d(TAG, "Got ${duckResults.size} results from DuckDuckGo")
            }
        } catch (e: Exception) {
            Log.e(TAG, "DuckDuckGo search failed", e)
        }

        // If we still have no results, provide a fallback message
        if (results.isEmpty()) {
            Log.w(TAG, "No search results found, using fallback")
            results.add(
                SearchResult(
                    title = "No recent web results found",
                    snippet = "Unable to fetch current web results. Using AI knowledge base for response.",
                    url = "",
                    source = "System"
                )
            )
        }

        results.take(maxResults)
    }

    /**
     * Search using Brave Search API
     */
    private fun searchBrave(query: String, maxResults: Int): List<SearchResult> {
        val results = mutableListOf<SearchResult>()

        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val urlString = "$BRAVE_SEARCH_API?q=$encodedQuery&count=$maxResults"

            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("X-Subscription-Token", BRAVE_API_KEY)
            connection.connectTimeout = TIMEOUT
            connection.readTimeout = TIMEOUT

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)

                if (json.has("web") && json.getJSONObject("web").has("results")) {
                    val resultsArray = json.getJSONObject("web").getJSONArray("results")

                    for (i in 0 until minOf(resultsArray.length(), maxResults)) {
                        val result = resultsArray.getJSONObject(i)

                        results.add(
                            SearchResult(
                                title = result.optString("title", ""),
                                snippet = result.optString("description", ""),
                                url = result.optString("url", ""),
                                source = extractDomain(result.optString("url", ""))
                            )
                        )
                    }
                }
            } else {
                Log.w(TAG, "Brave Search API returned: $responseCode")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error searching Brave", e)
            throw e
        }

        return results
    }

    /**
     * Search using DuckDuckGo Instant Answer API
     */
    private fun searchDuckDuckGoInstantAnswer(query: String): List<SearchResult> {
        val results = mutableListOf<SearchResult>()

        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val urlString = "https://api.duckduckgo.com/?q=$encodedQuery&format=json&no_html=1&skip_disambig=1"

            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT
            connection.readTimeout = TIMEOUT

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)

                // Try Abstract first (best result)
                if (json.has("Abstract") && json.getString("Abstract").isNotEmpty()) {
                    results.add(
                        SearchResult(
                            title = json.optString("Heading", query),
                            snippet = json.getString("Abstract"),
                            url = json.optString("AbstractURL", ""),
                            source = json.optString("AbstractSource", "DuckDuckGo")
                        )
                    )
                }

                // Add related topics
                if (json.has("RelatedTopics")) {
                    val topics = json.getJSONArray("RelatedTopics")

                    for (i in 0 until minOf(topics.length(), 4)) {
                        try {
                            val topic = topics.getJSONObject(i)

                            if (topic.has("Text") && topic.has("FirstURL")) {
                                val text = topic.getString("Text")
                                val topicUrl = topic.getString("FirstURL")

                                // Extract title and snippet
                                val parts = text.split(" - ", limit = 2)
                                val title = if (parts.size > 1) parts[0] else text.take(60)
                                val snippet = if (parts.size > 1) parts[1] else text

                                results.add(
                                    SearchResult(
                                        title = title,
                                        snippet = snippet,
                                        url = topicUrl,
                                        source = extractDomain(topicUrl)
                                    )
                                )
                            }
                        } catch (e: Exception) {
                            // Skip malformed topics
                            continue
                        }
                    }
                }

                // Add results from "Results" array if available
                if (json.has("Results")) {
                    val resultsArray = json.getJSONArray("Results")
                    for (i in 0 until minOf(resultsArray.length(), 3)) {
                        val result = resultsArray.getJSONObject(i)
                        if (result.has("Text") && result.has("FirstURL")) {
                            results.add(
                                SearchResult(
                                    title = result.optString("Text", "").take(100),
                                    snippet = result.optString("Text", ""),
                                    url = result.getString("FirstURL"),
                                    source = extractDomain(result.getString("FirstURL"))
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error searching DuckDuckGo", e)
            throw e
        }

        return results
    }

    /**
     * Extract domain from URL
     */
    private fun extractDomain(url: String): String {
        return try {
            val urlObj = URL(url)
            urlObj.host.removePrefix("www.")
        } catch (e: Exception) {
            "Unknown"
        }
    }

    /**
     * Convert search results to FinancialNewsItems for compatibility
     */
    fun searchResultsToFinancialNews(
        results: List<SearchResult>,
        category: FinancialCategory = FinancialCategory.OTHER
    ): List<FinancialNewsItem> {
        return results.map { result ->
            FinancialNewsItem(
                title = result.title,
                summary = result.snippet,
                category = category,
                source = result.source,
                url = result.url.takeIf { it.isNotEmpty() },
                publishedDate = System.currentTimeMillis(),
                relevance = 0.9 // High relevance since it's from web search
            )
        }
    }

    /**
     * Data class for search results
     */
    data class SearchResult(
        val title: String,
        val snippet: String,
        val url: String,
        val source: String
    )
}
