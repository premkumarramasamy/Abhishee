package com.abishee.frauddetection.ui

import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.ChatMessage
import com.abishee.frauddetection.data.MessageType
import com.abishee.frauddetection.data.VerificationStatus
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter for chat messages in Fact Check feature
 */
class ChatAdapter(
    private val messages: MutableList<ChatMessage>,
    private val onSourceClick: (String) -> Unit
) : RecyclerView.Adapter<ChatAdapter.MessageViewHolder>() {

    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_ASSISTANT = 2
        private const val VIEW_TYPE_SYSTEM = 3
        private const val VIEW_TYPE_THINKING = 4
    }

    override fun getItemViewType(position: Int): Int {
        return when (messages[position].type) {
            MessageType.USER -> VIEW_TYPE_USER
            MessageType.ASSISTANT -> VIEW_TYPE_ASSISTANT
            MessageType.SYSTEM -> VIEW_TYPE_SYSTEM
            MessageType.THINKING -> VIEW_TYPE_THINKING
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val view = inflater.inflate(R.layout.item_chat_message, parent, false)
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(messages[position])
    }

    override fun getItemCount(): Int = messages.size

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    fun removeLastMessage() {
        if (messages.isNotEmpty()) {
            messages.removeAt(messages.size - 1)
            notifyItemRemoved(messages.size)
        }
    }

    fun updateLastMessage(message: ChatMessage) {
        if (messages.isNotEmpty()) {
            messages[messages.size - 1] = message
            notifyItemChanged(messages.size - 1)
        }
    }

    inner class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val messageCard: MaterialCardView = itemView.findViewById(R.id.messageCard)
        private val messageText: TextView = itemView.findViewById(R.id.textMessage)
        private val timestampText: TextView = itemView.findViewById(R.id.textTimestamp)
        private val verificationBadge: Chip = itemView.findViewById(R.id.chipVerificationBadge)
        private val sourcesContainer: LinearLayout = itemView.findViewById(R.id.containerSources)

        fun bind(message: ChatMessage) {
            messageText.text = message.content

            // Set timestamp
            timestampText.text = formatTime(message.timestamp)

            // Configure based on message type
            when (message.type) {
                MessageType.USER -> {
                    configureUserMessage()
                }
                MessageType.ASSISTANT -> {
                    configureAssistantMessage(message)
                }
                MessageType.SYSTEM -> {
                    configureSystemMessage()
                }
                MessageType.THINKING -> {
                    configureThinkingMessage()
                }
            }

            // Show verification badge if fact-checked
            if (message.isFactChecked && message.verificationStatus != null) {
                verificationBadge.visibility = View.VISIBLE
                configureVerificationBadge(message.verificationStatus)
            } else {
                verificationBadge.visibility = View.GONE
            }

            // Show sources if available
            if (message.sources.isNotEmpty()) {
                sourcesContainer.visibility = View.VISIBLE
                sourcesContainer.removeAllViews()

                message.sources.forEach { source ->
                    val sourceChip = Chip(itemView.context).apply {
                        text = source.source
                        chipIcon = ContextCompat.getDrawable(context, R.drawable.ic_link)
                        isClickable = true
                        setOnClickListener {
                            if (source.url.isNotEmpty()) {
                                onSourceClick(source.url)
                            }
                        }
                    }
                    sourcesContainer.addView(sourceChip)
                }
            } else {
                sourcesContainer.visibility = View.GONE
            }
        }

        private fun configureUserMessage() {
            val params = messageCard.layoutParams as ViewGroup.MarginLayoutParams
            params.marginStart = dpToPx(60)
            params.marginEnd = dpToPx(16)
            messageCard.layoutParams = params

            messageCard.setCardBackgroundColor(
                ContextCompat.getColor(itemView.context, R.color.user_message_background)
            )
            messageText.setTextColor(
                ContextCompat.getColor(itemView.context, android.R.color.white)
            )
            timestampText.setTextColor(
                ContextCompat.getColor(itemView.context, R.color.user_message_timestamp)
            )

            messageCard.cardElevation = dpToPx(2).toFloat()
        }

        private fun configureAssistantMessage(message: ChatMessage) {
            val params = messageCard.layoutParams as ViewGroup.MarginLayoutParams
            params.marginStart = dpToPx(16)
            params.marginEnd = dpToPx(60)
            messageCard.layoutParams = params

            messageCard.setCardBackgroundColor(
                ContextCompat.getColor(itemView.context, R.color.assistant_message_background)
            )
            messageText.setTextColor(
                ContextCompat.getColor(itemView.context, R.color.text_primary)
            )
            timestampText.setTextColor(
                ContextCompat.getColor(itemView.context, R.color.text_secondary)
            )

            messageCard.cardElevation = dpToPx(4).toFloat()
        }

        private fun configureSystemMessage() {
            val params = messageCard.layoutParams as ViewGroup.MarginLayoutParams
            params.marginStart = dpToPx(32)
            params.marginEnd = dpToPx(32)
            messageCard.layoutParams = params

            messageCard.setCardBackgroundColor(
                ContextCompat.getColor(itemView.context, R.color.system_message_background)
            )
            messageText.setTextColor(
                ContextCompat.getColor(itemView.context, R.color.text_secondary)
            )
            messageText.textSize = 12f
            messageText.gravity = Gravity.CENTER

            messageCard.cardElevation = dpToPx(1).toFloat()
        }

        private fun configureThinkingMessage() {
            val params = messageCard.layoutParams as ViewGroup.MarginLayoutParams
            params.marginStart = dpToPx(16)
            params.marginEnd = dpToPx(60)
            messageCard.layoutParams = params

            messageCard.setCardBackgroundColor(
                ContextCompat.getColor(itemView.context, R.color.thinking_message_background)
            )
            messageText.setTextColor(
                ContextCompat.getColor(itemView.context, R.color.text_secondary)
            )
            messageText.textSize = 14f
            messageText.text = "Thinking..."

            messageCard.cardElevation = dpToPx(2).toFloat()
        }

        private fun configureVerificationBadge(status: VerificationStatus) {
            when (status) {
                VerificationStatus.TRUE -> {
                    verificationBadge.text = "✓ TRUE"
                    verificationBadge.setChipBackgroundColorResource(R.color.verification_true)
                }
                VerificationStatus.FALSE -> {
                    verificationBadge.text = "✗ FALSE"
                    verificationBadge.setChipBackgroundColorResource(R.color.verification_false)
                }
                VerificationStatus.PARTIALLY_TRUE -> {
                    verificationBadge.text = "⚠ PARTIALLY TRUE"
                    verificationBadge.setChipBackgroundColorResource(R.color.verification_partial)
                }
                VerificationStatus.MISLEADING -> {
                    verificationBadge.text = "⚠ MISLEADING"
                    verificationBadge.setChipBackgroundColorResource(R.color.verification_misleading)
                }
                VerificationStatus.UNVERIFIED -> {
                    verificationBadge.text = "? UNVERIFIED"
                    verificationBadge.setChipBackgroundColorResource(R.color.verification_unverified)
                }
                VerificationStatus.CONTEXT_NEEDED -> {
                    verificationBadge.text = "i CONTEXT NEEDED"
                    verificationBadge.setChipBackgroundColorResource(R.color.verification_context)
                }
            }
        }

        private fun formatTime(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < 60000 -> "Just now"
                diff < 3600000 -> "${diff / 60000}m ago"
                diff < 86400000 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
                else -> SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(timestamp))
            }
        }

        private fun dpToPx(dp: Int): Int {
            val density = itemView.context.resources.displayMetrics.density
            return (dp * density).toInt()
        }
    }
}
