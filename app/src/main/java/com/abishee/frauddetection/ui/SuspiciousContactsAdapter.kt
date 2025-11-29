package com.abishee.frauddetection.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.ContactAnalysisResult
import com.abishee.frauddetection.data.ContactRiskLevel
import com.abishee.frauddetection.data.ContactSource
import com.abishee.frauddetection.databinding.ItemSuspiciousContactBinding

/**
 * Adapter for displaying suspicious contacts
 */
class SuspiciousContactsAdapter(
    private val contacts: List<ContactAnalysisResult>,
    private val onDetailsClick: (ContactAnalysisResult) -> Unit
) : RecyclerView.Adapter<SuspiciousContactsAdapter.ContactViewHolder>() {

    inner class ContactViewHolder(private val binding: ItemSuspiciousContactBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(result: ContactAnalysisResult) {
            val contact = result.contact

            // Contact info
            binding.textContactName.text = contact.name
            binding.textPhoneNumber.text = contact.phoneNumber

            // Risk score and level
            binding.textRiskScore.text = contact.riskScore.toString()
            binding.textRiskLevel.text = contact.riskLevel.name

            // Set risk colors
            val (riskColor, badgeColor, textColor) = when (contact.riskLevel) {
                ContactRiskLevel.CRITICAL -> Triple("#B71C1C", "#FFEBEE", "#B71C1C")
                ContactRiskLevel.HIGH -> Triple("#EF4444", "#FFEBEE", "#EF4444")
                ContactRiskLevel.MEDIUM -> Triple("#FF9800", "#FFF3E0", "#E65100")
                ContactRiskLevel.LOW -> Triple("#FFC107", "#FFFDE7", "#F57F17")
                else -> Triple("#9E9E9E", "#F5F5F5", "#616161")
            }

            binding.viewRiskIndicator.setBackgroundColor(Color.parseColor(riskColor))
            binding.layoutRiskBadge.setBackgroundColor(Color.parseColor(badgeColor))
            binding.textRiskScore.setTextColor(Color.parseColor(textColor))
            binding.textRiskLevel.setTextColor(Color.parseColor(textColor))

            // Sources
            binding.chipPhoneContact.visibility =
                if (contact.sources.contains(ContactSource.PHONE_CONTACTS)) View.VISIBLE else View.GONE
            binding.chipSms.visibility =
                if (contact.sources.contains(ContactSource.SMS_MESSAGES)) View.VISIBLE else View.GONE
            binding.chipUpi.visibility =
                if (contact.sources.contains(ContactSource.UPI_APPS)) View.VISIBLE else View.GONE

            // Fraud indicators
            val indicators = result.indicators.take(3).joinToString("\n") { "⚠️ ${it.description}" }
            binding.textFraudIndicators.text = indicators

            // Recommendation
            binding.textRecommendation.text = result.recommendation

            // Set recommendation background color
            val (recBgColor, recTextColor) = when (contact.riskLevel) {
                ContactRiskLevel.CRITICAL -> Pair("#FFEBEE", "#B71C1C")
                ContactRiskLevel.HIGH -> Pair("#FFEBEE", "#D32F2F")
                ContactRiskLevel.MEDIUM -> Pair("#FFF3E0", "#E65100")
                ContactRiskLevel.LOW -> Pair("#FFFDE7", "#F57F17")
                else -> Pair("#F5F5F5", "#616161")
            }

            binding.textRecommendation.setBackgroundColor(Color.parseColor(recBgColor))
            binding.textRecommendation.setTextColor(Color.parseColor(recTextColor))

            // Show block button for high risk contacts
            binding.buttonBlock.visibility =
                if (result.shouldBlock) View.VISIBLE else View.GONE

            // Click listeners
            binding.buttonViewDetails.setOnClickListener {
                onDetailsClick(result)
            }

            binding.buttonBlock.setOnClickListener {
                // TODO: Implement block functionality
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val binding = ItemSuspiciousContactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        holder.bind(contacts[position])
    }

    override fun getItemCount(): Int = contacts.size
}
