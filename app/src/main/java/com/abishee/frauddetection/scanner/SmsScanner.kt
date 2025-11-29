package com.abishee.frauddetection.scanner

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.util.Log
import com.abishee.frauddetection.data.ContactInfo
import com.abishee.frauddetection.data.ContactSource

/**
 * Scans SMS messages for suspicious contacts
 */
class SmsScanner(private val context: Context) {

    companion object {
        private const val TAG = "SmsScanner"
        private const val SMS_URI = "content://sms/inbox"
        private const val MAX_MESSAGES = 500 // Limit for performance
    }

    data class SmsMessage(
        val address: String,
        val body: String,
        val date: Long
    )

    /**
     * Scan SMS messages and extract unique senders
     */
    fun scanSmsMessages(): Map<String, List<SmsMessage>> {
        val messagesBySender = mutableMapOf<String, MutableList<SmsMessage>>()

        try {
            val cursor: Cursor? = context.contentResolver.query(
                Uri.parse(SMS_URI),
                arrayOf("address", "body", "date"),
                null,
                null,
                "date DESC LIMIT $MAX_MESSAGES"
            )

            cursor?.use {
                val addressIndex = it.getColumnIndex("address")
                val bodyIndex = it.getColumnIndex("body")
                val dateIndex = it.getColumnIndex("date")

                while (it.moveToNext()) {
                    try {
                        val address = if (addressIndex >= 0) it.getString(addressIndex) ?: "" else ""
                        val body = if (bodyIndex >= 0) it.getString(bodyIndex) ?: "" else ""
                        val date = if (dateIndex >= 0) it.getLong(dateIndex) else 0L

                        if (address.isNotBlank()) {
                            val message = SmsMessage(address, body, date)
                            messagesBySender.getOrPut(address) { mutableListOf() }.add(message)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error reading SMS", e)
                    }
                }
            }

            Log.d(TAG, "Scanned SMS from ${messagesBySender.size} senders")
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning SMS messages", e)
        }

        return messagesBySender
    }

    /**
     * Extract contacts from SMS with message content
     */
    fun extractSmsContacts(): List<ContactInfo> {
        val contacts = mutableListOf<ContactInfo>()
        val messagesBySender = scanSmsMessages()

        for ((address, messages) in messagesBySender) {
            val messageCount = messages.size
            val lastMessage = messages.maxByOrNull { it.date }

            // Combine all message bodies for analysis
            val combinedContent = messages.joinToString(" ") { it.body }

            contacts.add(
                ContactInfo(
                    id = address,
                    name = address, // SMS uses address as name
                    phoneNumber = address,
                    sources = listOf(ContactSource.SMS_MESSAGES),
                    messageCount = messageCount,
                    lastContactDate = lastMessage?.date ?: 0,
                    metadata = mapOf(
                        "message_preview" to (lastMessage?.body?.take(100) ?: ""),
                        "combined_content" to combinedContent.take(1000)
                    )
                )
            )
        }

        Log.d(TAG, "Extracted ${contacts.size} SMS contacts")
        return contacts
    }

    /**
     * Get SMS message count
     */
    fun getSmsCount(): Int {
        return try {
            val cursor = context.contentResolver.query(
                Uri.parse(SMS_URI),
                arrayOf("_id"),
                null,
                null,
                null
            )
            val count = cursor?.count ?: 0
            cursor?.close()
            count
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SMS count", e)
            0
        }
    }
}
