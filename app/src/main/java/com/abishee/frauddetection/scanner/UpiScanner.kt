package com.abishee.frauddetection.scanner

import android.content.Context
import android.util.Log
import com.abishee.frauddetection.data.ContactInfo
import com.abishee.frauddetection.data.ContactSource

/**
 * Scans SMS messages for UPI transaction patterns
 * Note: Direct UPI app access is not possible, so we analyze SMS notifications
 */
class UpiScanner(private val context: Context) {

    companion object {
        private const val TAG = "UpiScanner"

        // UPI-related keywords
        private val UPI_KEYWORDS = listOf(
            "upi", "paytm", "phonepe", "googlepay", "gpay", "bhim",
            "amazonpay", "mobikwik", "freecharge", "whatsapp pay"
        )

        // Transaction keywords
        private val TRANSACTION_KEYWORDS = listOf(
            "paid", "received", "sent", "transferred", "credited", "debited",
            "payment", "transaction", "rs", "inr", "₹"
        )

        // UPI handle pattern: something@bank
        private val UPI_HANDLE_PATTERN = Regex("[a-zA-Z0-9._-]+@[a-zA-Z]+")

        // UPI transaction ID pattern
        private val UPI_REF_PATTERN = Regex("\\b\\d{12}\\b")

        // Amount pattern
        private val AMOUNT_PATTERN = Regex("(?:Rs\\.?|INR|₹)\\s*([\\d,]+(?:\\.\\d{2})?)")
    }

    data class UpiTransaction(
        val sender: String,
        val amount: String?,
        val upiHandle: String?,
        val referenceId: String?,
        val date: Long,
        val messageBody: String
    )

    /**
     * Extract UPI transactions from SMS messages
     */
    fun extractUpiTransactions(): List<UpiTransaction> {
        val transactions = mutableListOf<UpiTransaction>()
        val smsScanner = SmsScanner(context)
        val messagesBySender = smsScanner.scanSmsMessages()

        for ((sender, messages) in messagesBySender) {
            for (message in messages) {
                if (isUpiRelated(message.body)) {
                    val upiHandle = extractUpiHandle(message.body)
                    val amount = extractAmount(message.body)
                    val refId = extractReferenceId(message.body)

                    transactions.add(
                        UpiTransaction(
                            sender = sender,
                            amount = amount,
                            upiHandle = upiHandle,
                            referenceId = refId,
                            date = message.date,
                            messageBody = message.body
                        )
                    )
                }
            }
        }

        Log.d(TAG, "Found ${transactions.size} UPI transactions")
        return transactions
    }

    /**
     * Check if message is UPI-related
     */
    private fun isUpiRelated(messageBody: String): Boolean {
        val lowerBody = messageBody.lowercase()

        // Check for UPI keywords
        val hasUpiKeyword = UPI_KEYWORDS.any { lowerBody.contains(it) }

        // Check for transaction keywords
        val hasTransactionKeyword = TRANSACTION_KEYWORDS.any { lowerBody.contains(it) }

        // Check for UPI handle pattern
        val hasUpiHandle = UPI_HANDLE_PATTERN.containsMatchIn(messageBody)

        return hasUpiKeyword || (hasTransactionKeyword && hasUpiHandle)
    }

    /**
     * Extract UPI handle from message
     */
    private fun extractUpiHandle(messageBody: String): String? {
        val match = UPI_HANDLE_PATTERN.find(messageBody)
        return match?.value
    }

    /**
     * Extract amount from message
     */
    private fun extractAmount(messageBody: String): String? {
        val match = AMOUNT_PATTERN.find(messageBody)
        return match?.groupValues?.get(1)?.replace(",", "")
    }

    /**
     * Extract reference ID from message
     */
    private fun extractReferenceId(messageBody: String): String? {
        val match = UPI_REF_PATTERN.find(messageBody)
        return match?.value
    }

    /**
     * Extract contacts from UPI transactions
     */
    fun extractUpiContacts(): List<ContactInfo> {
        val contacts = mutableListOf<ContactInfo>()
        val transactions = extractUpiTransactions()

        // Group by sender
        val transactionsBySender = transactions.groupBy { it.sender }

        for ((sender, senderTransactions) in transactionsBySender) {
            val upiHandles = senderTransactions.mapNotNull { it.upiHandle }.distinct()
            val transactionCount = senderTransactions.size
            val lastTransaction = senderTransactions.maxByOrNull { it.date }
            val totalAmount = senderTransactions.mapNotNull { it.amount?.toDoubleOrNull() }.sum()

            contacts.add(
                ContactInfo(
                    id = sender,
                    name = sender,
                    phoneNumber = sender,
                    sources = listOf(ContactSource.UPI_APPS),
                    upiTransactionCount = transactionCount,
                    lastContactDate = lastTransaction?.date ?: 0,
                    metadata = mapOf(
                        "upi_handles" to upiHandles.joinToString(", "),
                        "transaction_count" to transactionCount.toString(),
                        "total_amount" to totalAmount.toString(),
                        "last_message" to (lastTransaction?.messageBody?.take(200) ?: "")
                    )
                )
            )
        }

        Log.d(TAG, "Extracted ${contacts.size} UPI contacts")
        return contacts
    }

    /**
     * Get UPI transaction count
     */
    fun getUpiTransactionCount(): Int {
        return extractUpiTransactions().size
    }

    /**
     * Analyze UPI transaction patterns for a specific sender
     */
    fun analyzeUpiPatterns(sender: String): Map<String, Any> {
        val transactions = extractUpiTransactions().filter { it.sender == sender }

        return mapOf(
            "transaction_count" to transactions.size,
            "unique_upi_handles" to transactions.mapNotNull { it.upiHandle }.distinct().size,
            "has_multiple_handles" to (transactions.mapNotNull { it.upiHandle }.distinct().size > 1),
            "total_amount" to transactions.mapNotNull { it.amount?.toDoubleOrNull() }.sum(),
            "recent_transactions" to transactions.sortedByDescending { it.date }.take(5)
        )
    }
}
