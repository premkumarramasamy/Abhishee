package com.abishee.frauddetection.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.abishee.frauddetection.R
import com.abishee.frauddetection.analyzer.FraudTrendsAnalyzer
import com.abishee.frauddetection.data.FraudTrend
import com.abishee.frauddetection.databinding.ActivityFraudTrendsBinding
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class FraudTrendsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFraudTrendsBinding
    private var analyzer: FraudTrendsAnalyzer? = null
    private val trends = mutableListOf<FraudTrend>()

    companion object {
        private const val TAG = "FraudTrendsActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFraudTrendsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupUI()
        initializeAndLoad()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupUI() {
        binding.buttonRefresh.setOnClickListener {
            loadFraudTrends(forceRefresh = true)
        }
    }

    private fun initializeAndLoad() {
        // Initialize analyzer with direct Claude AI service
        analyzer = FraudTrendsAnalyzer(this)
        Log.d(TAG, "Analyzer initialized with direct Claude AI integration")

        // Start loading trends
        loadFraudTrends()
    }

    private fun loadFraudTrends(forceRefresh: Boolean = false) {
        val currentAnalyzer = analyzer
        if (currentAnalyzer == null) {
            Log.e(TAG, "Analyzer not initialized")
            return
        }

        // Show loading
        binding.cardLoading.visibility = View.VISIBLE
        binding.buttonRefresh.isEnabled = false
        binding.textLoadingStatus.text = "Fetching fraud news..."

        lifecycleScope.launch {
            try {
                // Update status
                binding.textLoadingStatus.text = "Scraping fraud news from trusted sources..."

                // Get trends
                val data = currentAnalyzer.getFraudTrends(forceRefresh)

                // Update status
                binding.textLoadingStatus.text = "Analyzing with Claude AI..."

                // Display results
                displayResults(data)

            } catch (e: Exception) {
                Log.e(TAG, "Error loading trends", e)
                binding.cardLoading.visibility = View.GONE
                binding.buttonRefresh.isEnabled = true

                // Show error dialog
                AlertDialog.Builder(this@FraudTrendsActivity)
                    .setTitle("Error Loading Trends")
                    .setMessage("Failed to load fraud trends: ${e.message}\n\n" +
                            "Please ensure:\n" +
                            "1. Internet connection is available\n" +
                            "2. Claude API key is valid\n" +
                            "3. Device has permission to access network")
                    .setPositiveButton("Retry") { _, _ ->
                        loadFraudTrends(forceRefresh)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    private fun displayResults(data: FraudTrendsAnalyzer.FraudTrendsData) {
        // Hide loading
        binding.cardLoading.visibility = View.GONE
        binding.buttonRefresh.isEnabled = true

        // Update stats
        binding.textTotalIncidents.text = data.statistics.totalIncidents.toString()
        binding.textLastUpdated.text = getTimeAgo(data.lastUpdated)

        // Update AI summary
        binding.textAISummary.text = buildString {
            append(data.analysis.summary)
            append("\n\n")

            if (data.analysis.keyFindings.isNotEmpty()) {
                append("🔍 Key Findings:\n")
                data.analysis.keyFindings.forEach { finding ->
                    append("• $finding\n")
                }
                append("\n")
            }

            if (data.analysis.emergingPatterns.isNotEmpty()) {
                append("📈 Emerging Patterns:\n")
                data.analysis.emergingPatterns.forEach { pattern ->
                    append("• $pattern\n")
                }
                append("\n")
            }

            if (data.analysis.recommendations.isNotEmpty()) {
                append("💡 Recommendations:\n")
                data.analysis.recommendations.forEach { rec ->
                    append("• $rec\n")
                }
            }
        }

        // Update trends list
        trends.clear()
        trends.addAll(data.trends)

        binding.recyclerViewTrends.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewTrends.adapter = FraudTrendsAdapter(trends) { trend ->
            showTrendDetails(trend)
        }

        Log.d(TAG, "Displayed ${trends.size} trends")
    }

    private fun showTrendDetails(trend: FraudTrend) {
        val message = buildString {
            append(trend.description)
            append("\n\n")

            append("📊 Details:\n")
            append("Category: ${trend.category.name.replace("_", " ")}\n")
            append("Severity: ${trend.severity.name}\n")
            append("Source: ${trend.sourceName}\n")

            trend.affectedRegions.takeIf { it.isNotEmpty() }?.let {
                append("Regions: ${it.joinToString(", ")}\n")
            }

            trend.victimCount?.let {
                append("Victims: ${formatVictimCount(it)}\n")
            }

            trend.financialImpact?.let {
                append("Impact: $it\n")
            }

            if (trend.relatedKeywords.isNotEmpty()) {
                append("\n🔖 Keywords: ${trend.relatedKeywords.joinToString(", ")}")
            }
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(trend.title)
            .setMessage(message)
            .setPositiveButton("OK", null)

        trend.sourceUrl?.let { url ->
            builder.setNeutralButton("Read Full Article") { _, _ ->
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    startActivity(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Error opening URL", e)
                }
            }
        }

        builder.show()
    }

    private fun getTimeAgo(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp

        return when {
            diff < TimeUnit.MINUTES.toMillis(5) -> "Just now"
            diff < TimeUnit.HOURS.toMillis(1) -> {
                val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
                "$minutes min ago"
            }
            diff < TimeUnit.DAYS.toMillis(1) -> {
                val hours = TimeUnit.MILLISECONDS.toHours(diff)
                "$hours hrs ago"
            }
            else -> {
                val days = TimeUnit.MILLISECONDS.toDays(diff)
                "$days days ago"
            }
        }
    }

    private fun formatVictimCount(count: Int): String {
        return when {
            count >= 100000 -> {
                val lakhs = count / 100000
                "$lakhs lakh"
            }
            count >= 1000 -> {
                val thousands = count / 1000
                "${thousands}K"
            }
            else -> count.toString()
        }
    }
}
