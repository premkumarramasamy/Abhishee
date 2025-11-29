package com.abishee.frauddetection.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.abishee.frauddetection.data.ChatMessage
import com.abishee.frauddetection.data.Conversation
import com.abishee.frauddetection.data.MessageType
import com.abishee.frauddetection.databinding.ActivityFactCheckBinding
import com.abishee.frauddetection.service.FactCheckChatService
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Fact Check Chat Activity
 * AI-powered financial assistant with real-time information
 */
class FactCheckActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFactCheckBinding
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var chatService: FactCheckChatService
    private lateinit var conversation: Conversation

    companion object {
        private const val TAG = "FactCheckActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFactCheckBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize chat service with context
        chatService = FactCheckChatService(this)

        setupToolbar()
        setupChat()
        setupSuggestions()
        addWelcomeMessage()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupChat() {
        // Initialize conversation
        conversation = Conversation(
            id = UUID.randomUUID().toString(),
            messages = mutableListOf(),
            createdAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis()
        )

        // Setup RecyclerView
        chatAdapter = ChatAdapter(conversation.messages) { url ->
            openUrl(url)
        }

        binding.recyclerViewChat.apply {
            layoutManager = LinearLayoutManager(this@FactCheckActivity).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }

        // Setup input
        binding.buttonSend.setOnClickListener {
            sendMessage()
        }

        binding.editTextQuery.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }
    }

    private fun setupSuggestions() {
        binding.chipSuggestion1.setOnClickListener {
            sendSuggestedQuery(binding.chipSuggestion1.text.toString())
        }
        binding.chipSuggestion2.setOnClickListener {
            sendSuggestedQuery(binding.chipSuggestion2.text.toString())
        }
        binding.chipSuggestion3.setOnClickListener {
            sendSuggestedQuery(binding.chipSuggestion3.text.toString())
        }
        binding.chipSuggestion4.setOnClickListener {
            sendSuggestedQuery(binding.chipSuggestion4.text.toString())
        }
    }

    private fun addWelcomeMessage() {
        val welcomeMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            content = "👋 Hello! I'm your financial fact-checking assistant.\n\n🌐 I search the internet in real-time to provide you with current, accurate information about:\n• Banking & Finance\n• Investment Fraud Detection\n• Insurance & Regulations\n• Tax & Legal Updates\n• Cryptocurrency & Digital Payments\n\nI'll verify every claim with the latest news and official sources. How can I help you today?",
            type = MessageType.SYSTEM,
            timestamp = System.currentTimeMillis()
        )

        chatAdapter.addMessage(welcomeMessage)
    }

    private fun sendSuggestedQuery(query: String) {
        binding.editTextQuery.setText(query)
        sendMessage()
    }

    private fun sendMessage() {
        val query = binding.editTextQuery.text.toString().trim()

        if (query.isEmpty()) {
            return
        }

        // Hide empty state
        binding.layoutEmptyState.visibility = View.GONE
        binding.recyclerViewChat.visibility = View.VISIBLE

        // Clear input
        binding.editTextQuery.text.clear()

        // Add user message
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            content = query,
            type = MessageType.USER,
            timestamp = System.currentTimeMillis()
        )

        chatAdapter.addMessage(userMessage)
        scrollToBottom()

        // Add thinking indicator with web search status
        val thinkingMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            content = "🔍 Searching the internet for current information...",
            type = MessageType.THINKING,
            timestamp = System.currentTimeMillis()
        )

        chatAdapter.addMessage(thinkingMessage)
        scrollToBottom()

        // Disable input while processing
        binding.editTextQuery.isEnabled = false
        binding.buttonSend.isEnabled = false

        // Process query
        lifecycleScope.launch {
            try {
                Log.d(TAG, "Processing query: $query")

                val response = chatService.processUserQuery(
                    query,
                    conversation.messages.filter { it.type != MessageType.THINKING }
                )

                // Remove thinking indicator
                chatAdapter.removeLastMessage()

                // Add assistant response
                chatAdapter.addMessage(response)
                scrollToBottom()

                Log.d(TAG, "Response received: ${response.content.take(100)}...")

            } catch (e: Exception) {
                Log.e(TAG, "Error processing query", e)

                // Remove thinking indicator
                chatAdapter.removeLastMessage()

                // Add error message
                val errorMessage = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    content = "I apologize, but I encountered an error. Please check your internet connection and try again.",
                    type = MessageType.ASSISTANT,
                    timestamp = System.currentTimeMillis()
                )

                chatAdapter.addMessage(errorMessage)
                scrollToBottom()
            } finally {
                // Re-enable input
                binding.editTextQuery.isEnabled = true
                binding.buttonSend.isEnabled = true
                binding.editTextQuery.requestFocus()
            }
        }
    }

    private fun scrollToBottom() {
        binding.recyclerViewChat.post {
            if (chatAdapter.itemCount > 0) {
                binding.recyclerViewChat.smoothScrollToPosition(chatAdapter.itemCount - 1)
            }
        }
    }

    private fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening URL: $url", e)
        }
    }

    override fun onResume() {
        super.onResume()

        // Show/hide empty state based on message count
        if (conversation.messages.size <= 1) { // Only welcome message
            binding.layoutEmptyState.visibility = View.VISIBLE
            binding.recyclerViewChat.visibility = View.GONE
        } else {
            binding.layoutEmptyState.visibility = View.GONE
            binding.recyclerViewChat.visibility = View.VISIBLE
        }
    }
}
