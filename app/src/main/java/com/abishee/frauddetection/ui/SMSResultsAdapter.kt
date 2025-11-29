package com.abishee.frauddetection.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.abishee.frauddetection.databinding.ItemSmsResultBinding
import java.text.SimpleDateFormat
import java.util.*

class SMSResultsAdapter(
    private val suspiciousMessages: List<SuspiciousSMS>
) : RecyclerView.Adapter<SMSResultsAdapter.ViewHolder>() {

    private val dateFormat = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault())

    inner class ViewHolder(val binding: ItemSmsResultBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSmsResultBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val sms = suspiciousMessages[position]

        with(holder.binding) {
            textSender.text = sms.sender
            textMessage.text = sms.message
            textTimestamp.text = dateFormat.format(Date(sms.timestamp))

            // Display URLs
            if (sms.urls.isNotEmpty()) {
                textUrls.text = sms.urls.joinToString("\n")
            }

            // Display reasons
            if (sms.reasons.isNotEmpty()) {
                textReasons.text = "⚠️ " + sms.reasons.joinToString("\n⚠️ ")
            } else {
                textReasons.text = "⚠️ Suspicious link detected"
            }
        }
    }

    override fun getItemCount(): Int = suspiciousMessages.size
}
