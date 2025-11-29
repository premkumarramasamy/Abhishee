package com.abishee.frauddetection.data

/**
 * Data models for AI call screening feature
 * Detects scam calls in real-time by analyzing conversation
 */

/**
 * Represents a phone call being monitored
 */
data class CallSession(
    val callId: String,
    val phoneNumber: String,
    val startTime: Long,
    val endTime: Long? = null,
    val transcription: String = "",
    val scamAlerts: List<ScamAlert> = emptyList(),
    val overallRiskScore: Int = 0, // 0-100
    val callDuration: Long = 0,
    val isScamCall: Boolean = false
)

/**
 * Scam alert triggered during call
 */
data class ScamAlert(
    val id: String,
    val timestamp: Long,
    val alertType: ScamAlertType,
    val severity: AlertSeverity,
    val triggerPhrase: String,
    val explanation: String,
    val recommendation: String
)

/**
 * Types of scam alerts
 */
enum class ScamAlertType {
    SCREEN_SHARING("Screen Sharing Request"),
    UPI_DETAILS("UPI/Payment Details Request"),
    QR_SCAN("QR Code Scan Request"),
    OTP_REQUEST("OTP Sharing Request"),
    BANK_DETAILS("Bank Account Details Request"),
    REMOTE_ACCESS("Remote Access Request"),
    URGENCY_PRESSURE("Urgency/Pressure Tactics"),
    IMPERSONATION("Government/Bank Impersonation"),
    MONEY_TRANSFER("Money Transfer Request"),
    CARD_DETAILS("Card Details Request"),
    CVV_REQUEST("CVV/PIN Request"),
    LINK_CLICK("Suspicious Link Sharing"),
    REFUND_SCAM("Fake Refund Offer"),
    KYC_UPDATE("Fake KYC Update Request"),
    LOTTERY_PRIZE("Lottery/Prize Scam"),
    INVESTMENT_SCHEME("Investment Fraud"),
    DIGITAL_ARREST("Digital Arrest Scam"),
    SUSPICIOUS_QUESTION("Other Suspicious Activity");

    val displayName: String

    constructor(displayName: String) {
        this.displayName = displayName
    }
}

/**
 * Severity levels for alerts
 */
enum class AlertSeverity {
    CRITICAL,  // Immediate action required - likely scam
    HIGH,      // Very suspicious - strong warning
    MEDIUM,    // Suspicious - caution advised
    LOW        // Potentially concerning - monitor
}

/**
 * Scam patterns to detect in conversations
 */
data class ScamPattern(
    val type: ScamAlertType,
    val severity: AlertSeverity,
    val keywords: List<String>,
    val contextKeywords: List<String> = emptyList(),
    val explanation: String,
    val recommendation: String
)

/**
 * Real-time transcript segment
 */
data class TranscriptSegment(
    val timestamp: Long,
    val speaker: Speaker,
    val text: String,
    val confidence: Float = 0.0f
)

/**
 * Speaker identification
 */
enum class Speaker {
    CALLER,    // The person calling
    USER,      // The phone owner
    UNKNOWN    // Unable to determine
}

/**
 * Call screening configuration
 */
data class CallScreeningConfig(
    val isEnabled: Boolean = true,
    val enableRealTimeAlerts: Boolean = true,
    val enableVibrationAlerts: Boolean = true,
    val enableSoundAlerts: Boolean = true,
    val minimumSeverity: AlertSeverity = AlertSeverity.MEDIUM,
    val autoDisconnectOnCritical: Boolean = false,
    val recordCallAudio: Boolean = false
)

/**
 * Call analysis result from AI
 */
data class CallAnalysisResult(
    val isScamCall: Boolean,
    val overallRiskScore: Int, // 0-100
    val confidence: Double, // 0.0-1.0
    val detectedPatterns: List<ScamAlertType>,
    val explanation: String,
    val recommendations: List<String>,
    val suspiciousSegments: List<String>
)

/**
 * Call screening statistics
 */
data class CallScreeningStats(
    val totalCallsMonitored: Int = 0,
    val scamCallsDetected: Int = 0,
    val alertsTriggered: Int = 0,
    val callsBlocked: Int = 0,
    val lastScanTime: Long = 0
)
