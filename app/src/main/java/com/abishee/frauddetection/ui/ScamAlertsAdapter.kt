package com.abishee.frauddetection.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.AlertSeverity
import com.abishee.frauddetection.data.ScamAlert
import com.google.android.material.chip.Chip

class ScamAlertsAdapter(
    private val alerts: List<ScamAlert>
) : RecyclerView.Adapter<ScamAlertsAdapter.AlertViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_scam_alert, parent, false)
        return AlertViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(alerts[position])
    }

    override fun getItemCount(): Int = alerts.size

    class AlertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageAlertIcon: ImageView = itemView.findViewById(R.id.imageAlertIcon)
        private val textAlertType: TextView = itemView.findViewById(R.id.textAlertType)
        private val textAlertTime: TextView = itemView.findViewById(R.id.textAlertTime)
        private val chipSeverity: Chip = itemView.findViewById(R.id.chipSeverity)
        private val textTriggerPhrase: TextView = itemView.findViewById(R.id.textTriggerPhrase)
        private val textExplanation: TextView = itemView.findViewById(R.id.textExplanation)
        private val textRecommendation: TextView = itemView.findViewById(R.id.textRecommendation)

        fun bind(alert: ScamAlert) {
            textAlertType.text = alert.alertType.displayName
            textAlertTime.text = formatTimestamp(alert.timestamp)
            textTriggerPhrase.text = "\"${alert.triggerPhrase}\""
            textExplanation.text = alert.explanation
            textRecommendation.text = alert.recommendation

            // Set severity chip
            chipSeverity.text = alert.severity.name
            when (alert.severity) {
                AlertSeverity.CRITICAL -> {
                    chipSeverity.setChipBackgroundColorResource(R.color.error)
                    imageAlertIcon.setColorFilter(itemView.context.getColor(R.color.error))
                }
                AlertSeverity.HIGH -> {
                    chipSeverity.setChipBackgroundColorResource(R.color.warning)
                    imageAlertIcon.setColorFilter(itemView.context.getColor(R.color.warning))
                }
                AlertSeverity.MEDIUM -> {
                    chipSeverity.setChipBackgroundColorResource(R.color.primary)
                    imageAlertIcon.setColorFilter(itemView.context.getColor(R.color.primary))
                }
                AlertSeverity.LOW -> {
                    chipSeverity.setChipBackgroundColorResource(R.color.text_hint)
                    imageAlertIcon.setColorFilter(itemView.context.getColor(R.color.text_hint))
                }
            }
        }

        private fun formatTimestamp(timestamp: Long): String {
            val diff = System.currentTimeMillis() - timestamp
            val seconds = diff / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24

            return when {
                seconds < 60 -> "Just now"
                minutes < 60 -> "$minutes minute${if (minutes > 1) "s" else ""} ago"
                hours < 24 -> "$hours hour${if (hours > 1) "s" else ""} ago"
                days < 7 -> "$days day${if (days > 1) "s" else ""} ago"
                else -> "${days / 7} week${if (days / 7 > 1) "s" else ""} ago"
            }
        }
    }
}
