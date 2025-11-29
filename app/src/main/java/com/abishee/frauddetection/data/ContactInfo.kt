package com.abishee.frauddetection.data

/**
 * Represents a contact with potential fraud indicators
 */
data class ContactInfo(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val sources: List<ContactSource> = emptyList(),
    val riskLevel: ContactRiskLevel = ContactRiskLevel.UNKNOWN,
    val riskScore: Int = 0, // 0-100
    val suspiciousIndicators: List<String> = emptyList(),
    val messageCount: Int = 0,
    val upiTransactionCount: Int = 0,
    val lastContactDate: Long = 0,
    val metadata: Map<String, String> = emptyMap()
)

/**
 * Where the contact was found
 */
enum class ContactSource {
    PHONE_CONTACTS,
    SMS_MESSAGES,
    UPI_APPS,
    CALL_LOG
}

/**
 * Risk level classification
 */
enum class ContactRiskLevel {
    SAFE,
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL,
    UNKNOWN
}

/**
 * Fraud pattern indicators
 */
data class FraudIndicator(
    val pattern: String,
    val category: FraudCategory,
    val severity: Int, // 1-10
    val description: String
)

enum class FraudCategory {
    SUSPICIOUS_NUMBER_PATTERN,
    UNKNOWN_SENDER,
    FINANCIAL_SCAM,
    PHISHING_ATTEMPT,
    LOTTERY_SCAM,
    LOAN_SCAM,
    OTP_FRAUD,
    FAKE_DELIVERY,
    IMPERSONATION,
    MALICIOUS_LINK,
    URGENCY_TACTICS,
    REQUEST_FOR_MONEY,
    REQUEST_FOR_OTP,
    REQUEST_FOR_BANK_DETAILS
}

/**
 * Analysis result for a contact
 */
data class ContactAnalysisResult(
    val contact: ContactInfo,
    val indicators: List<FraudIndicator>,
    val recommendation: String,
    val shouldBlock: Boolean,
    val confidence: Int // 0-100
)
