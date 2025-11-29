package com.abishee.frauddetection.data

import android.content.Context
import android.util.Log
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.io.InputStream

class FraudDatabaseManager private constructor(context: Context) {

    private val suspiciousUPIs = mutableSetOf<String>()
    private val suspiciousPhones = mutableSetOf<String>()
    private val muleDetails = mutableMapOf<String, MuleInfo>()

    companion object {
        private const val TAG = "FraudDatabase"

        @Volatile
        private var INSTANCE: FraudDatabaseManager? = null

        fun getInstance(context: Context): FraudDatabaseManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FraudDatabaseManager(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }

    init {
        Log.d(TAG, "========================================")
        Log.d(TAG, "Initializing Fraud Database Manager...")
        Log.d(TAG, "========================================")
        loadFraudData(context)
    }

    private fun loadFraudData(context: Context) {
        try {
            // Load Suspicious VPAs
            loadSuspiciousVPAs(context)

            // Load Mule Details
            loadMuleDetails(context)

            Log.d(TAG, "========================================")
            Log.d(TAG, "✅ Fraud Database Loaded Successfully!")
            Log.d(TAG, "Total suspicious UPIs: ${suspiciousUPIs.size}")
            Log.d(TAG, "Total suspicious phones: ${suspiciousPhones.size}")
            Log.d(TAG, "Total mule records: ${muleDetails.size}")
            Log.d(TAG, "========================================")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error loading fraud database: ${e.message}", e)
        }
    }

    private fun loadSuspiciousVPAs(context: Context) {
        try {
            val inputStream: InputStream = context.assets.open("suspicious_vpas.xlsx")
            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)

            Log.d(TAG, "Loading Suspicious VPAs from Excel...")
            Log.d(TAG, "Total rows in file: ${sheet.physicalNumberOfRows}")

            var rowCount = 0
            // Skip header row (row 0), start from row 1
            for (i in 1 until sheet.physicalNumberOfRows) {
                val row = sheet.getRow(i) ?: continue

                // VPA/UPI ID is in column 0
                val cell = row.getCell(0)
                if (cell != null) {
                    val vpa = cell.toString().trim().lowercase()
                    if (vpa.isNotEmpty() && vpa.contains("@")) {
                        suspiciousUPIs.add(vpa)
                        rowCount++

                        // Log first 5 entries for verification
                        if (rowCount <= 5) {
                            Log.d(TAG, "  Sample VPA #$rowCount: $vpa")
                        }
                    }
                }
            }

            workbook.close()
            inputStream.close()

            Log.d(TAG, "✅ Loaded $rowCount suspicious UPI IDs")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error loading suspicious VPAs: ${e.message}", e)
        }
    }

    private fun loadMuleDetails(context: Context) {
        try {
            val inputStream: InputStream = context.assets.open("mules.xlsx")
            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)

            Log.d(TAG, "Loading Mule Details from Excel...")
            Log.d(TAG, "Total rows in file: ${sheet.physicalNumberOfRows}")

            var rowCount = 0
            // Skip header row (row 0), start from row 1
            for (i in 1 until sheet.physicalNumberOfRows) {
                val row = sheet.getRow(i) ?: continue

                // Columns based on actual Excel structure:
                // Column 0: UPI ID
                // Column 4: Mobile Number
                // Column 5: Business Name
                // Column 6: Business Address
                val upi = row.getCell(0)?.toString()?.trim()?.lowercase() ?: ""
                val phone = row.getCell(4)?.toString()?.trim() ?: ""
                val businessName = row.getCell(5)?.toString()?.trim() ?: ""
                val businessAddress = row.getCell(6)?.toString()?.trim() ?: ""

                // Add phone numbers to suspicious list
                if (phone.isNotEmpty()) {
                    val cleanPhone = phone.replace(Regex("[^0-9]"), "")
                    if (cleanPhone.length >= 10) {
                        suspiciousPhones.add(cleanPhone)

                        // Log first 3 phone numbers
                        if (rowCount < 3) {
                            Log.d(TAG, "  Sample Phone #${rowCount + 1}: $cleanPhone")
                        }
                    }
                }

                // Add UPI to suspicious list
                if (upi.isNotEmpty() && upi.contains("@")) {
                    suspiciousUPIs.add(upi)

                    // Log first 3 UPIs
                    if (rowCount < 3) {
                        Log.d(TAG, "  Sample UPI #${rowCount + 1}: $upi")
                    }
                }

                // Store mule info with both UPI and phone as keys
                if (upi.isNotEmpty() || phone.isNotEmpty()) {
                    val info = MuleInfo(businessName, phone, upi, businessAddress, "")

                    // Store with UPI as key
                    if (upi.isNotEmpty()) {
                        muleDetails[upi] = info
                    }

                    // Store with phone as key
                    if (phone.isNotEmpty()) {
                        val cleanPhone = phone.replace(Regex("[^0-9]"), "")
                        muleDetails[cleanPhone] = info
                    }

                    rowCount++
                }
            }

            workbook.close()
            inputStream.close()

            Log.d(TAG, "✅ Loaded $rowCount mule records")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error loading mule details: ${e.message}", e)
        }
    }

    fun isSuspiciousUPI(upi: String): Boolean {
        val normalized = upi.trim().lowercase()

        Log.d(TAG, "Checking UPI: $normalized")

        val found = suspiciousUPIs.contains(normalized)

        if (found) {
            Log.d(TAG, "🚨 FRAUD ALERT: Suspicious UPI detected: $upi")
        } else {
            Log.d(TAG, "UPI not in database: $normalized")
        }

        return found
    }

    fun isSuspiciousPhone(phone: String): Boolean {
        val cleanPhone = phone.replace(Regex("[^0-9]"), "")

        Log.d(TAG, "Checking phone: $cleanPhone")

        // Check both full number and last 10 digits
        val found = suspiciousPhones.contains(cleanPhone) ||
                    (cleanPhone.length > 10 && suspiciousPhones.contains(cleanPhone.takeLast(10)))

        if (found) {
            Log.d(TAG, "🚨 FRAUD ALERT: Suspicious phone detected: $phone")
        } else {
            Log.d(TAG, "Phone not in database: $cleanPhone")
        }

        return found
    }

    fun getMuleInfo(identifier: String): MuleInfo? {
        val normalized = identifier.trim().lowercase()
        val cleanPhone = identifier.replace(Regex("[^0-9]"), "")

        return muleDetails[normalized] ?: muleDetails[cleanPhone]
    }

    fun checkTransaction(text: String): FraudCheckResult {
        val upiPattern = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+")
        val phonePattern = Regex("\\d{10,12}")

        Log.d(TAG, "Checking text for fraud: ${text.take(100)}...")

        // Check for UPI IDs
        val upis = upiPattern.findAll(text)
        val upiList = upis.map { it.value }.toList()
        if (upiList.isNotEmpty()) {
            Log.d(TAG, "Found ${upiList.size} UPI patterns: ${upiList.take(3)}")
        }

        for (match in upiPattern.findAll(text)) {
            val upi = match.value
            if (isSuspiciousUPI(upi)) {
                val info = getMuleInfo(upi)
                return FraudCheckResult(
                    isFraud = true,
                    type = FraudType.UPI,
                    identifier = upi,
                    muleInfo = info
                )
            }
        }

        // Check for phone numbers
        val phones = phonePattern.findAll(text)
        val phoneList = phones.map { it.value }.toList()
        if (phoneList.isNotEmpty()) {
            Log.d(TAG, "Found ${phoneList.size} phone patterns: ${phoneList.take(3)}")
        }

        for (match in phonePattern.findAll(text)) {
            val phone = match.value
            if (isSuspiciousPhone(phone)) {
                val info = getMuleInfo(phone)
                return FraudCheckResult(
                    isFraud = true,
                    type = FraudType.PHONE,
                    identifier = phone,
                    muleInfo = info
                )
            }
        }

        return FraudCheckResult(isFraud = false)
    }

    // Debug function to list some fraud entries
    fun debugDumpData() {
        Log.d(TAG, "=== DEBUG: First 5 suspicious UPIs ===")
        suspiciousUPIs.take(5).forEach {
            Log.d(TAG, "  - $it")
        }

        Log.d(TAG, "=== DEBUG: First 5 suspicious phones ===")
        suspiciousPhones.take(5).forEach {
            Log.d(TAG, "  - $it")
        }
    }
}

data class MuleInfo(
    val name: String,
    val phone: String,
    val upi: String,
    val bank: String,
    val account: String
)

data class FraudCheckResult(
    val isFraud: Boolean,
    val type: FraudType? = null,
    val identifier: String? = null,
    val muleInfo: MuleInfo? = null
)

enum class FraudType {
    UPI,
    PHONE
}
