package com.abishee.frauddetection.data

import android.util.Log

/**
 * Knowledge base for detecting fraud patterns in contacts and messages
 */
class FraudPatternKnowledgeBase {

    companion object {
        private const val TAG = "FraudKnowledgeBase"

        // Suspicious number patterns
        private val SUSPICIOUS_NUMBER_PATTERNS = listOf(
            Regex("^(\\+91)?[6-9]\\d{9}$"), // Valid Indian mobile but will check context
            Regex("^\\d{5}$"), // Short codes (often used by scammers)
            Regex("^[A-Za-z]{2,6}-[A-Za-z]{2,6}$"), // Alphabetic sender IDs
            Regex("^\\d{6}$") // 6-digit codes
        )

        // Fraud keywords in messages/names (case-insensitive)
        private val FRAUD_KEYWORDS = mapOf(
            FraudCategory.LOTTERY_SCAM to listOf(
                "lottery", "winner", "won", "prize", "congratulations", "claim",
                "lucky draw", "jackpot", "lotto", "reward", "selected"
            ),
            FraudCategory.LOAN_SCAM to listOf(
                "instant loan", "quick loan", "easy loan", "loan approved",
                "personal loan", "urgent loan", "no documents", "low interest"
            ),
            FraudCategory.OTP_FRAUD to listOf(
                "otp", "verification code", "confirm", "verify account",
                "authentication", "security code", "pin code", "verification pin"
            ),
            FraudCategory.PHISHING_ATTEMPT to listOf(
                "update your", "verify your account", "suspended account",
                "urgent action", "click here", "update kyc", "kyc pending",
                "account blocked", "restore access"
            ),
            FraudCategory.FAKE_DELIVERY to listOf(
                "delivery pending", "courier", "parcel", "package waiting",
                "failed delivery", "redelivery", "shipping confirmation"
            ),
            FraudCategory.IMPERSONATION to listOf(
                "bank official", "police", "government", "income tax",
                "rbi", "sebi", "customs", "legal action", "arrest warrant"
            ),
            FraudCategory.REQUEST_FOR_MONEY to listOf(
                "send money", "transfer amount", "urgent payment", "medical emergency",
                "hospital", "accident", "help needed", "financial help"
            ),
            FraudCategory.REQUEST_FOR_BANK_DETAILS to listOf(
                "account number", "card number", "cvv", "pin", "password",
                "bank details", "credit card", "debit card", "net banking"
            ),
            FraudCategory.URGENCY_TACTICS to listOf(
                "immediately", "urgent", "within 24 hours", "expire today",
                "last chance", "act now", "limited time", "hurry"
            ),
            FraudCategory.MALICIOUS_LINK to listOf(
                "bit.ly", "tinyurl", "short.link", "cutt.ly", "ow.ly",
                ".tk", ".ml", ".ga", ".cf", ".gq" // Free suspicious domains
            )
        )

        // Suspicious sender IDs (alphabetic senders)
        private val SUSPICIOUS_SENDER_IDS = listOf(
            "WINNER", "LUCKY", "PRIZE", "REWARD", "CLAIM", "URGENT",
            "VERIFY", "UPDATE", "BLOCK", "SUSPEND", "LEGAL"
        )

        // Known scam number patterns (prefix-based)
        private val SCAM_NUMBER_PREFIXES = listOf(
            "+234", // Nigeria
            "+233", // Ghana
            "+254", // Kenya
            "+92",  // Pakistan (common in scams)
            "+880", // Bangladesh
            "140",  // Short code scams
            "567",  // Fake numbers
            "999",  // Test numbers used by scammers
        )

        // UPI handle patterns
        private val SUSPICIOUS_UPI_PATTERNS = listOf(
            Regex(".*test.*@.*"),
            Regex(".*fake.*@.*"),
            Regex(".*scam.*@.*"),
            Regex("^\\d{10}@.*"), // Just phone number
            Regex(".*[0-9]{8,}@.*") // Too many digits
        )
    }

    /**
     * Analyze a phone number for suspicious patterns
     */
    fun analyzePhoneNumber(phoneNumber: String): List<FraudIndicator> {
        val indicators = mutableListOf<FraudIndicator>()

        // Clean phone number
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")

        // Check for scam prefixes
        for (prefix in SCAM_NUMBER_PREFIXES) {
            if (cleanNumber.startsWith(prefix)) {
                indicators.add(
                    FraudIndicator(
                        pattern = "Scam number prefix: $prefix",
                        category = FraudCategory.SUSPICIOUS_NUMBER_PATTERN,
                        severity = 8,
                        description = "Number starts with commonly used scam prefix"
                    )
                )
                break
            }
        }

        // Check for short codes (5-6 digits)
        if (cleanNumber.matches(Regex("^\\d{5,6}$"))) {
            indicators.add(
                FraudIndicator(
                    pattern = "Short code number",
                    category = FraudCategory.SUSPICIOUS_NUMBER_PATTERN,
                    severity = 5,
                    description = "Short codes are often used by bulk SMS services and scammers"
                )
            )
        }

        return indicators
    }

    /**
     * Analyze a contact name for suspicious patterns
     */
    fun analyzeContactName(name: String): List<FraudIndicator> {
        val indicators = mutableListOf<FraudIndicator>()
        val nameLower = name.lowercase()

        // Check for suspicious sender IDs
        for (senderId in SUSPICIOUS_SENDER_IDS) {
            if (nameLower.contains(senderId.lowercase())) {
                indicators.add(
                    FraudIndicator(
                        pattern = "Suspicious sender ID: $senderId",
                        category = FraudCategory.UNKNOWN_SENDER,
                        severity = 6,
                        description = "Sender ID matches known scam patterns"
                    )
                )
            }
        }

        // Check for all-caps names (common in scam messages)
        if (name.length > 3 && name == name.uppercase() && name.matches(Regex("[A-Z-]+"))) {
            indicators.add(
                FraudIndicator(
                    pattern = "All-caps sender name",
                    category = FraudCategory.UNKNOWN_SENDER,
                    severity = 4,
                    description = "All-caps names are common in automated scam messages"
                )
            )
        }

        return indicators
    }

    /**
     * Analyze message content for fraud patterns
     */
    fun analyzeMessageContent(content: String): List<FraudIndicator> {
        val indicators = mutableListOf<FraudIndicator>()
        val contentLower = content.lowercase()

        // Check each fraud category
        for ((category, keywords) in FRAUD_KEYWORDS) {
            var matchCount = 0
            val matchedKeywords = mutableListOf<String>()

            for (keyword in keywords) {
                if (contentLower.contains(keyword.lowercase())) {
                    matchCount++
                    matchedKeywords.add(keyword)
                }
            }

            if (matchCount > 0) {
                val severity = when {
                    matchCount >= 3 -> 9
                    matchCount == 2 -> 7
                    else -> 5
                }

                indicators.add(
                    FraudIndicator(
                        pattern = "Fraud keywords detected: ${matchedKeywords.joinToString()}",
                        category = category,
                        severity = severity,
                        description = "Message contains $matchCount keywords associated with $category"
                    )
                )
            }
        }

        // Check for URLs in message
        if (contentLower.matches(Regex(".*https?://.*"))) {
            indicators.add(
                FraudIndicator(
                    pattern = "Contains URL",
                    category = FraudCategory.MALICIOUS_LINK,
                    severity = 6,
                    description = "Message contains URLs which may be malicious"
                )
            )
        }

        // Check for phone numbers in message (potential callback scam)
        if (contentLower.matches(Regex(".*\\+?\\d{10,}.*"))) {
            indicators.add(
                FraudIndicator(
                    pattern = "Contains phone number",
                    category = FraudCategory.PHISHING_ATTEMPT,
                    severity = 5,
                    description = "Message contains phone numbers (potential callback scam)"
                )
            )
        }

        return indicators
    }

    /**
     * Analyze UPI handle for suspicious patterns
     */
    fun analyzeUpiHandle(upiHandle: String): List<FraudIndicator> {
        val indicators = mutableListOf<FraudIndicator>()

        for (pattern in SUSPICIOUS_UPI_PATTERNS) {
            if (upiHandle.matches(pattern)) {
                indicators.add(
                    FraudIndicator(
                        pattern = "Suspicious UPI handle pattern",
                        category = FraudCategory.FINANCIAL_SCAM,
                        severity = 7,
                        description = "UPI handle matches suspicious pattern: ${pattern.pattern}"
                    )
                )
                break
            }
        }

        return indicators
    }

    /**
     * Calculate overall risk score based on indicators
     */
    fun calculateRiskScore(indicators: List<FraudIndicator>): Int {
        if (indicators.isEmpty()) return 0

        // Sum all severity scores
        val totalSeverity = indicators.sumOf { it.severity }

        // Normalize to 0-100 scale
        // Multiple high-severity indicators compound the risk
        val riskScore = minOf(100, (totalSeverity * 10) / indicators.size)

        return riskScore
    }

    /**
     * Determine risk level from risk score
     */
    fun getRiskLevel(riskScore: Int): ContactRiskLevel {
        return when {
            riskScore >= 80 -> ContactRiskLevel.CRITICAL
            riskScore >= 60 -> ContactRiskLevel.HIGH
            riskScore >= 40 -> ContactRiskLevel.MEDIUM
            riskScore >= 20 -> ContactRiskLevel.LOW
            riskScore > 0 -> ContactRiskLevel.LOW
            else -> ContactRiskLevel.SAFE
        }
    }

    /**
     * Generate recommendation based on risk level
     */
    fun generateRecommendation(riskLevel: ContactRiskLevel, indicators: List<FraudIndicator>): String {
        return when (riskLevel) {
            ContactRiskLevel.CRITICAL -> "⚠️ CRITICAL RISK: This contact shows multiple red flags for fraud. Block immediately and do not engage."
            ContactRiskLevel.HIGH -> "⚠️ HIGH RISK: This contact exhibits several suspicious patterns. Avoid sharing personal or financial information."
            ContactRiskLevel.MEDIUM -> "⚠️ MEDIUM RISK: This contact has some suspicious indicators. Exercise caution and verify authenticity."
            ContactRiskLevel.LOW -> "ℹ️ LOW RISK: Minor suspicious indicators detected. Stay vigilant."
            ContactRiskLevel.SAFE -> "✅ SAFE: No fraud indicators detected."
            ContactRiskLevel.UNKNOWN -> "❓ UNKNOWN: Unable to analyze. Exercise normal caution."
        }
    }

    /**
     * Check if contact should be blocked
     */
    fun shouldBlock(riskScore: Int): Boolean {
        return riskScore >= 70
    }

    /**
     * Comprehensive contact analysis
     */
    fun analyzeContact(
        phoneNumber: String,
        name: String,
        messageContent: String? = null,
        upiHandle: String? = null
    ): ContactAnalysisResult {
        Log.d(TAG, "Analyzing contact: $name ($phoneNumber)")

        val allIndicators = mutableListOf<FraudIndicator>()

        // Analyze phone number
        allIndicators.addAll(analyzePhoneNumber(phoneNumber))

        // Analyze name
        allIndicators.addAll(analyzeContactName(name))

        // Analyze message content if available
        messageContent?.let {
            if (it.isNotBlank()) {
                allIndicators.addAll(analyzeMessageContent(it))
            }
        }

        // Analyze UPI handle if available
        upiHandle?.let {
            if (it.isNotBlank()) {
                allIndicators.addAll(analyzeUpiHandle(it))
            }
        }

        // Calculate risk
        val riskScore = calculateRiskScore(allIndicators)
        val riskLevel = getRiskLevel(riskScore)
        val recommendation = generateRecommendation(riskLevel, allIndicators)
        val shouldBlock = shouldBlock(riskScore)

        val contact = ContactInfo(
            id = phoneNumber,
            name = name,
            phoneNumber = phoneNumber,
            riskLevel = riskLevel,
            riskScore = riskScore,
            suspiciousIndicators = allIndicators.map { it.description }
        )

        // Confidence based on number of indicators found
        val confidence = when {
            allIndicators.size >= 5 -> 95
            allIndicators.size >= 3 -> 80
            allIndicators.size >= 2 -> 65
            allIndicators.size == 1 -> 50
            else -> 100 // Safe with high confidence
        }

        Log.d(TAG, "Analysis complete: Risk=$riskLevel, Score=$riskScore, Indicators=${allIndicators.size}")

        return ContactAnalysisResult(
            contact = contact,
            indicators = allIndicators,
            recommendation = recommendation,
            shouldBlock = shouldBlock,
            confidence = confidence
        )
    }
}
