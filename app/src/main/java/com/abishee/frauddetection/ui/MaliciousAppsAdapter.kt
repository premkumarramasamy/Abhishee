package com.abishee.frauddetection.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.abishee.frauddetection.R
import com.abishee.frauddetection.databinding.ItemMaliciousAppBinding
import com.google.android.material.textview.MaterialTextView

class MaliciousAppsAdapter(
    private val apps: List<AppInfo>,
    private val packageManager: PackageManager
) : RecyclerView.Adapter<MaliciousAppsAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemMaliciousAppBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMaliciousAppBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = apps[position]
        val binding = holder.binding
        val context = holder.itemView.context

        // App name and package
        binding.textAppName.text = app.name
        binding.textPackageName.text = app.packageName

        // App icon
        try {
            val appInfo = packageManager.getApplicationInfo(app.packageName, 0)
            val icon = packageManager.getApplicationIcon(appInfo)
            binding.iconApp.setImageDrawable(icon)
        } catch (e: Exception) {
            binding.iconApp.setImageResource(R.drawable.ic_security)
        }

        // Risk level chip
        when (app.riskLevel) {
            RiskLevel.HIGH -> {
                binding.chipRiskLevel.text = "HIGH RISK"
                binding.chipRiskLevel.chipBackgroundColor = ContextCompat.getColorStateList(context, android.R.color.holo_red_light)
                binding.chipRiskLevel.setTextColor(Color.WHITE)

                // Card stroke color
                binding.root.strokeColor = ContextCompat.getColor(context, android.R.color.holo_red_dark)
            }
            RiskLevel.MEDIUM -> {
                binding.chipRiskLevel.text = "SUSPICIOUS"
                binding.chipRiskLevel.chipBackgroundColor = ContextCompat.getColorStateList(context, android.R.color.holo_orange_light)
                binding.chipRiskLevel.setTextColor(Color.WHITE)

                // Card stroke color
                binding.root.strokeColor = ContextCompat.getColor(context, android.R.color.holo_orange_dark)
            }
            RiskLevel.LOW -> {
                binding.chipRiskLevel.text = "LOW RISK"
                binding.chipRiskLevel.chipBackgroundColor = ContextCompat.getColorStateList(context, android.R.color.holo_orange_light)
                binding.chipRiskLevel.setTextColor(Color.WHITE)

                // Card stroke color
                binding.root.strokeColor = ContextCompat.getColor(context, android.R.color.holo_orange_dark)
            }
        }

        // Trust score
        binding.textTrustScore.text = "${app.trustScore}/100"
        binding.progressTrustScore.progress = app.trustScore

        // Progress indicator color based on score
        val progressColor = when {
            app.trustScore < 30 -> ContextCompat.getColor(context, android.R.color.holo_red_dark)
            app.trustScore < 50 -> ContextCompat.getColor(context, android.R.color.holo_orange_dark)
            else -> ContextCompat.getColor(context, android.R.color.holo_green_dark)
        }
        binding.progressTrustScore.setIndicatorColor(progressColor)

        // Reasons
        binding.layoutReasons.removeAllViews()
        app.reasons.forEach { reason ->
            val textView = MaterialTextView(context).apply {
                text = "• $reason"
                textSize = 13f
                setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                setPadding(0, 4.dpToPx(context), 0, 4.dpToPx(context))
            }
            binding.layoutReasons.addView(textView)
        }

        // Sources (if available)
        if (app.sources.isNotEmpty()) {
            binding.textSourcesLabel.visibility = android.view.View.VISIBLE
            binding.layoutSources.removeAllViews()

            app.sources.take(3).forEach { source ->
                val textView = MaterialTextView(context).apply {
                    text = "• $source"
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                    setPadding(0, 4.dpToPx(context), 0, 4.dpToPx(context))
                }
                binding.layoutSources.addView(textView)
            }
        } else {
            binding.textSourcesLabel.visibility = android.view.View.GONE
        }

        // View Details button
        binding.buttonViewDetails.setOnClickListener {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${app.packageName}")
            }
            context.startActivity(intent)
        }

        // Uninstall button
        binding.buttonUninstall.setOnClickListener {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${app.packageName}")
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = apps.size

    private fun Int.dpToPx(context: android.content.Context): Int {
        return (this * context.resources.displayMetrics.density).toInt()
    }
}
