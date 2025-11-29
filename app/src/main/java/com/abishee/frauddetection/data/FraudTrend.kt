package com.abishee.frauddetection.data

/**
 * Represents a fraud trend or incident
 */
data class FraudTrend(
    val id: String,
    val title: String,
    val description: String,
    val category: FraudTrendCategory,
    val severity: TrendSeverity,
    val sourceUrl: String?,
    val sourceName: String,
    val timestamp: Long,
    val affectedRegions: List<String> = emptyList(),
    val victimCount: Int? = null,
    val financialImpact: String? = null,
    val preventionTips: List<String> = emptyList(),
    val relatedKeywords: List<String> = emptyList(),
    val imageUrl: String? = null
)

/**
 * Categories of fraud trends
 */
enum class FraudTrendCategory {
    DIGITAL_PAYMENT_FRAUD,
    PHISHING_SCAM,
    INVESTMENT_FRAUD,
    LOTTERY_SCAM,
    ROMANCE_SCAM,
    ONLINE_SHOPPING_FRAUD,
    IDENTITY_THEFT,
    CRYPTOCURRENCY_SCAM,
    JOB_SCAM,
    LOAN_FRAUD,
    BANKING_FRAUD,
    SOCIAL_MEDIA_SCAM,
    FAKE_CHARITY,
    TECH_SUPPORT_SCAM,
    OTHER
}

/**
 * Severity levels for trends
 */
enum class TrendSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

/**
 * Aggregated trend statistics
 */
data class TrendStatistics(
    val totalIncidents: Int,
    val categoryCounts: Map<FraudTrendCategory, Int>,
    val mostAffectedRegions: List<String>,
    val averageImpact: Double,
    val trendingCategories: List<FraudTrendCategory>,
    val recentIncidents: List<FraudTrend>
)

/**
 * News article about fraud
 */
data class FraudNewsArticle(
    val title: String,
    val summary: String,
    val url: String,
    val source: String,
    val publishedDate: Long,
    val category: FraudTrendCategory
)

/**
 * Claude AI analysis result
 */
data class ClaudeAnalysisResult(
    val summary: String,
    val keyFindings: List<String>,
    val emergingPatterns: List<String>,
    val recommendations: List<String>,
    val riskLevel: TrendSeverity,
    val affectedDemographics: List<String>
)
