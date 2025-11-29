package com.abishee.frauddetection.data

/**
 * Chat message data models for Fact Check feature
 */

/**
 * Represents a single chat message
 */
data class ChatMessage(
    val id: String,
    val content: String,
    val type: MessageType,
    val timestamp: Long,
    val sources: List<SourceReference> = emptyList(),
    val isFactChecked: Boolean = false,
    val verificationStatus: VerificationStatus? = null
)

/**
 * Type of message
 */
enum class MessageType {
    USER,           // Message from user
    ASSISTANT,      // Response from AI
    SYSTEM,         // System message
    THINKING        // AI is processing
}

/**
 * Verification status for fact-checked claims
 */
enum class VerificationStatus {
    TRUE,           // Claim is verified as true
    FALSE,          // Claim is verified as false
    PARTIALLY_TRUE, // Claim is partially true
    MISLEADING,     // Claim is misleading
    UNVERIFIED,     // Cannot be verified
    CONTEXT_NEEDED  // Needs more context
}

/**
 * Reference to a source
 */
data class SourceReference(
    val title: String,
    val url: String,
    val source: String,      // e.g., "RBI", "SEBI", "Economic Times"
    val publishedDate: String?,
    val reliability: SourceReliability
)

/**
 * Reliability rating for sources
 */
enum class SourceReliability {
    OFFICIAL,       // Government, RBI, SEBI, etc.
    HIGH,           // Reputed news, financial institutions
    MEDIUM,         // General news sites
    LOW,            // Blogs, social media
    UNKNOWN         // Cannot determine
}

/**
 * Financial context data for enriching responses
 */
data class FinancialContext(
    val latestNews: List<FinancialNewsItem>,
    val marketData: MarketData?,
    val regulatoryUpdates: List<RegulatoryUpdate>
)

/**
 * Financial news item
 */
data class FinancialNewsItem(
    val title: String,
    val summary: String,
    val category: FinancialCategory,
    val source: String,
    val url: String?,
    val publishedDate: Long,
    val relevance: Double = 0.0  // 0.0 to 1.0
)

/**
 * Financial categories
 */
enum class FinancialCategory {
    BANKING,
    INVESTMENT,
    INSURANCE,
    CRYPTOCURRENCY,
    STOCK_MARKET,
    MUTUAL_FUNDS,
    LOANS,
    CREDIT_CARDS,
    TAX,
    REGULATIONS,
    FRAUD_ALERT,
    ECONOMIC_POLICY,
    FINTECH,
    PERSONAL_FINANCE,
    REAL_ESTATE,
    GOLD_COMMODITIES,
    OTHER
}

/**
 * Market data snapshot
 */
data class MarketData(
    val sensexValue: Double?,
    val niftyValue: Double?,
    val usdInrRate: Double?,
    val goldPrice: Double?,
    val lastUpdated: Long
)

/**
 * Regulatory update from RBI, SEBI, etc.
 */
data class RegulatoryUpdate(
    val title: String,
    val summary: String,
    val authority: RegulatoryAuthority,
    val effectiveDate: String?,
    val url: String?,
    val publishedDate: Long
)

/**
 * Regulatory authorities
 */
enum class RegulatoryAuthority {
    RBI,            // Reserve Bank of India
    SEBI,           // Securities and Exchange Board of India
    IRDAI,          // Insurance Regulatory and Development Authority
    PFRDA,          // Pension Fund Regulatory and Development Authority
    FINANCE_MINISTRY,
    INCOME_TAX,
    GST_COUNCIL,
    NPCI,           // National Payments Corporation of India
    OTHER
}

/**
 * Conversation for context management
 */
data class Conversation(
    val id: String,
    val messages: MutableList<ChatMessage>,
    val createdAt: Long,
    val lastUpdated: Long,
    val context: MutableMap<String, String> = mutableMapOf()  // For maintaining conversation context
)

/**
 * Fact check result
 */
data class FactCheckResult(
    val claim: String,
    val verdict: VerificationStatus,
    val explanation: String,
    val sources: List<SourceReference>,
    val confidence: Double  // 0.0 to 1.0
)
