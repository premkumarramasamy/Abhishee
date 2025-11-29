package com.abishee.frauddetection.analyzer

import android.content.Context
import android.util.Log
import com.abishee.frauddetection.data.ContactAnalysisResult
import com.abishee.frauddetection.data.ContactInfo
import com.abishee.frauddetection.data.ContactSource
import com.abishee.frauddetection.data.FraudPatternKnowledgeBase
import com.abishee.frauddetection.scanner.ContactScanner
import com.abishee.frauddetection.scanner.SmsScanner
import com.abishee.frauddetection.scanner.UpiScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Main analyzer for contact protection
 * Combines data from contacts, SMS, and UPI to detect suspicious contacts
 */
class ContactProtectionAnalyzer(private val context: Context) {

    private val contactScanner = ContactScanner(context)
    private val smsScanner = SmsScanner(context)
    private val upiScanner = UpiScanner(context)
    private val knowledgeBase = FraudPatternKnowledgeBase()

    companion object {
        private const val TAG = "ContactProtectionAnalyzer"
    }

    data class ScanProgress(
        val phase: String,
        val current: Int,
        val total: Int,
        val message: String
    )

    /**
     * Perform comprehensive contact protection scan
     */
    suspend fun performComprehensiveScan(
        onProgress: (ScanProgress) -> Unit
    ): List<ContactAnalysisResult> = withContext(Dispatchers.IO) {
        Log.d(TAG, "Starting comprehensive contact protection scan")
        val allResults = mutableListOf<ContactAnalysisResult>()

        try {
            // Phase 1: Scan phone contacts
            onProgress(ScanProgress("contacts", 0, 100, "Scanning phone contacts..."))
            val phoneContacts = contactScanner.scanPhoneContacts()
            Log.d(TAG, "Found ${phoneContacts.size} phone contacts")

            // Phase 2: Scan SMS messages
            onProgress(ScanProgress("sms", 25, 100, "Analyzing SMS messages..."))
            val smsContacts = smsScanner.extractSmsContacts()
            Log.d(TAG, "Found ${smsContacts.size} SMS senders")

            // Phase 3: Scan UPI transactions
            onProgress(ScanProgress("upi", 50, 100, "Analyzing UPI transactions..."))
            val upiContacts = upiScanner.extractUpiContacts()
            Log.d(TAG, "Found ${upiContacts.size} UPI contacts")

            // Phase 4: Merge and deduplicate contacts
            onProgress(ScanProgress("merge", 60, 100, "Merging contact data..."))
            val mergedContacts = mergeContacts(phoneContacts, smsContacts, upiContacts)
            Log.d(TAG, "Merged into ${mergedContacts.size} unique contacts")

            // Phase 5: Analyze each contact
            onProgress(ScanProgress("analyze", 70, 100, "Analyzing ${mergedContacts.size} contacts..."))
            var analyzed = 0

            for (contact in mergedContacts) {
                try {
                    val result = analyzeContact(contact)

                    // Only include suspicious contacts (risk score > 0)
                    if (result.contact.riskScore > 0) {
                        allResults.add(result)
                    }

                    analyzed++
                    if (analyzed % 10 == 0) {
                        val progress = 70 + (analyzed * 20 / mergedContacts.size)
                        onProgress(ScanProgress("analyze", progress, 100, "Analyzed $analyzed/${mergedContacts.size}"))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error analyzing contact: ${contact.name}", e)
                }
            }

            // Phase 6: Sort by risk score
            onProgress(ScanProgress("finalize", 95, 100, "Finalizing results..."))
            allResults.sortByDescending { it.contact.riskScore }

            onProgress(ScanProgress("complete", 100, 100, "Scan complete!"))
            Log.d(TAG, "Scan complete. Found ${allResults.size} suspicious contacts")

        } catch (e: Exception) {
            Log.e(TAG, "Error during comprehensive scan", e)
        }

        allResults
    }

    /**
     * Merge contacts from different sources
     */
    private fun mergeContacts(
        phoneContacts: List<ContactInfo>,
        smsContacts: List<ContactInfo>,
        upiContacts: List<ContactInfo>
    ): List<ContactInfo> {
        val contactMap = mutableMapOf<String, ContactInfo>()

        // Normalize phone numbers for matching
        fun normalizePhone(phone: String): String {
            return phone.replace(Regex("[^0-9]"), "").takeLast(10)
        }

        // Add phone contacts
        for (contact in phoneContacts) {
            val key = normalizePhone(contact.phoneNumber)
            contactMap[key] = contact
        }

        // Merge SMS contacts
        for (smsContact in smsContacts) {
            val key = normalizePhone(smsContact.phoneNumber)
            val existing = contactMap[key]

            if (existing != null) {
                // Merge with existing contact
                contactMap[key] = existing.copy(
                    sources = (existing.sources + smsContact.sources).distinct(),
                    messageCount = smsContact.messageCount,
                    lastContactDate = maxOf(existing.lastContactDate, smsContact.lastContactDate),
                    metadata = existing.metadata + smsContact.metadata
                )
            } else {
                // New contact from SMS
                contactMap[key] = smsContact
            }
        }

        // Merge UPI contacts
        for (upiContact in upiContacts) {
            val key = normalizePhone(upiContact.phoneNumber)
            val existing = contactMap[key]

            if (existing != null) {
                // Merge with existing contact
                contactMap[key] = existing.copy(
                    sources = (existing.sources + upiContact.sources).distinct(),
                    upiTransactionCount = upiContact.upiTransactionCount,
                    lastContactDate = maxOf(existing.lastContactDate, upiContact.lastContactDate),
                    metadata = existing.metadata + upiContact.metadata
                )
            } else {
                // New contact from UPI
                contactMap[key] = upiContact
            }
        }

        return contactMap.values.toList()
    }

    /**
     * Analyze a single contact for fraud indicators
     */
    private fun analyzeContact(contact: ContactInfo): ContactAnalysisResult {
        // Get message content if available
        val messageContent = contact.metadata["combined_content"] ?: contact.metadata["last_message"]

        // Get UPI handle if available
        val upiHandle = contact.metadata["upi_handles"]

        // Perform analysis using knowledge base
        return knowledgeBase.analyzeContact(
            phoneNumber = contact.phoneNumber,
            name = contact.name,
            messageContent = messageContent,
            upiHandle = upiHandle
        )
    }

    /**
     * Quick scan statistics
     */
    suspend fun getQuickStats(): Map<String, Int> = withContext(Dispatchers.IO) {
        mapOf(
            "phone_contacts" to contactScanner.getContactCount(),
            "sms_messages" to smsScanner.getSmsCount(),
            "upi_transactions" to upiScanner.getUpiTransactionCount()
        )
    }

    /**
     * Analyze a specific phone number
     */
    suspend fun analyzePhoneNumber(
        phoneNumber: String,
        name: String = phoneNumber
    ): ContactAnalysisResult = withContext(Dispatchers.IO) {
        // Get SMS messages for this number
        val messagesBySender = smsScanner.scanSmsMessages()
        val messages = messagesBySender[phoneNumber] ?: emptyList()
        val combinedContent = messages.joinToString(" ") { it.body }

        // Get UPI data for this number
        val upiPatterns = upiScanner.analyzeUpiPatterns(phoneNumber)
        val upiHandles = (upiPatterns["unique_upi_handles"] as? Int)?.let {
            if (it > 0) "present" else null
        }

        knowledgeBase.analyzeContact(
            phoneNumber = phoneNumber,
            name = name,
            messageContent = combinedContent.ifBlank { null },
            upiHandle = upiHandles
        )
    }
}
