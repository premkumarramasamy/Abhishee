package com.abishee.frauddetection.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.abishee.frauddetection.data.FraudTrend
import com.abishee.frauddetection.data.TrendSeverity
import com.abishee.frauddetection.databinding.ItemFraudTrendBinding
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Adapter for displaying fraud trends
 */
class FraudTrendsAdapter(
    private val trends: List<FraudTrend>,
    private val onTrendClick: (FraudTrend) -> Unit
) : RecyclerView.Adapter<FraudTrendsAdapter.TrendViewHolder>() {

    inner class TrendViewHolder(private val binding: ItemFraudTrendBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(trend: FraudTrend) {
            // Title and description
            binding.textTitle.text = trend.title
            binding.textDescription.text = trend.description

            // Source and date
            val timeAgo = getTimeAgo(trend.timestamp)
            binding.textSourceDate.text = "${trend.sourceName} • $timeAgo"

            // Severity
            binding.textSeverity.text = trend.severity.name
            val (severityColor, badgeColor) = getSeverityColors(trend.severity)
            binding.viewSeverityIndicator.setBackgroundColor(Color.parseColor(severityColor))
            binding.textSeverity.setBackgroundColor(Color.parseColor(badgeColor))
            binding.textSeverity.setTextColor(Color.WHITE)

            // Category
            val categoryText = trend.category.name.replace("_", " ")
                .split(" ")
                .joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
            binding.chipCategory.text = categoryText

            // Stats (if available)
            val hasStats = trend.victimCount != null || trend.financialImpact != null
            binding.layoutStats.visibility = if (hasStats) View.VISIBLE else View.GONE

            trend.victimCount?.let {
                binding.textVictimCount.text = "👥 ${formatNumber(it)} victims"
                binding.textVictimCount.visibility = View.VISIBLE
            } ?: run {
                binding.textVictimCount.visibility = View.GONE
            }

            trend.financialImpact?.let {
                binding.textFinancialImpact.text = "💰 $it"
                binding.textFinancialImpact.visibility = View.VISIBLE
            } ?: run {
                binding.textFinancialImpact.visibility = View.GONE
            }

            // Click listener
            binding.buttonReadMore.setOnClickListener {
                onTrendClick(trend)
            }

            binding.root.setOnClickListener {
                onTrendClick(trend)
            }
        }

        private fun getSeverityColors(severity: TrendSeverity): Pair<String, String> {
            return when (severity) {
                TrendSeverity.CRITICAL -> Pair("#B71C1C", "#B71C1C")
                TrendSeverity.HIGH -> Pair("#EF4444", "#EF4444")
                TrendSeverity.MEDIUM -> Pair("#FF9800", "#FF9800")
                TrendSeverity.LOW -> Pair("#FFC107", "#FFC107")
            }
        }

        private fun getTimeAgo(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < TimeUnit.MINUTES.toMillis(1) -> "Just now"
                diff < TimeUnit.HOURS.toMillis(1) -> {
                    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
                    "$minutes minutes ago"
                }
                diff < TimeUnit.DAYS.toMillis(1) -> {
                    val hours = TimeUnit.MILLISECONDS.toHours(diff)
                    "$hours hours ago"
                }
                diff < TimeUnit.DAYS.toMillis(7) -> {
                    val days = TimeUnit.MILLISECONDS.toDays(diff)
                    "$days days ago"
                }
                else -> {
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    dateFormat.format(Date(timestamp))
                }
            }
        }

        private fun formatNumber(number: Int): String {
            return when {
                number >= 100000 -> {
                    val lakhs = number / 100000
                    val remainder = (number % 100000) / 1000
                    if (remainder > 0) {
                        "${lakhs}.${remainder / 10} lakh"
                    } else {
                        "$lakhs lakh"
                    }
                }
                number >= 1000 -> {
                    val thousands = number / 1000
                    "${thousands}K"
                }
                else -> number.toString()
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrendViewHolder {
        val binding = ItemFraudTrendBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TrendViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrendViewHolder, position: Int) {
        holder.bind(trends[position])
    }

    override fun getItemCount(): Int = trends.size
}
