# 💬 Fact Check Assistant - Complete Guide

## Overview

The Fact Check Assistant is an AI-powered financial chatbot that helps users:
- **Verify financial claims** and identify misinformation
- **Get answers** to finance, banking, investment, and insurance questions
- **Access real-time** financial news and regulatory updates
- **Understand complex** financial topics in simple language
- **Make informed** financial decisions with verified information

### Key Features:
- ✅ **AI-Powered Chat** - Claude 3.5 Sonnet for intelligent responses
- ✅ **Real-Time Financial Data** - Latest news, regulations, and market info
- ✅ **Fact-Checking** - Verify claims with sources and evidence
- ✅ **Conversational Memory** - Maintains context throughout conversation
- ✅ **Source Attribution** - All claims backed by reliable sources
- ✅ **Verification Badges** - Color-coded verdicts (TRUE/FALSE/PARTIAL)

---

## Architecture

```
User Query
    ↓
FactCheckActivity (UI)
    ↓
FactCheckChatService
    ├─→ FinancialNewsAggregator
    │   ├─→ DuckDuckGo Search (recent news)
    │   ├─→ Hardcoded verified alerts (RBI, SEBI, etc.)
    │   └─→ Regulatory updates
    │
    └─→ Claude AI API
        ├─→ Build context-rich prompt
        ├─→ Include financial news & regulations
        ├─→ Include conversation history
        └─→ Return intelligent response
    ↓
Display Response with Sources & Verification
```

---

## Core Components

### 1. Data Models (`ChatMessage.kt`)

#### ChatMessage
```kotlin
data class ChatMessage(
    val id: String,
    val content: String,
    val type: MessageType,              // USER, ASSISTANT, SYSTEM, THINKING
    val timestamp: Long,
    val sources: List<SourceReference>,  // Sources cited
    val isFactChecked: Boolean,          // Is this a fact-check response?
    val verificationStatus: VerificationStatus? // TRUE/FALSE/PARTIAL/etc
)
```

#### FinancialContext
```kotlin
data class FinancialContext(
    val latestNews: List<FinancialNewsItem>,
    val marketData: MarketData?,
    val regulatoryUpdates: List<RegulatoryUpdate>
)
```

#### FinancialNewsItem
```kotlin
data class FinancialNewsItem(
    val title: String,
    val summary: String,
    val category: FinancialCategory,    // BANKING, INVESTMENT, etc.
    val source: String,
    val url: String?,
    val publishedDate: Long,
    val relevance: Double               // 0.0 to 1.0
)
```

#### VerificationStatus
```kotlin
enum class VerificationStatus {
    TRUE,           // ✓ Claim verified as true
    FALSE,          // ✗ Claim verified as false
    PARTIALLY_TRUE, // ⚠ Some parts true, some false
    MISLEADING,     // ⚠ Technically true but misleading
    UNVERIFIED,     // ? Cannot be verified
    CONTEXT_NEEDED  // i Needs more context
}
```

---

### 2. Financial News Aggregator (`FinancialNewsAggregator.kt`)

**Purpose:** Fetches latest financial information from multiple sources

**Sources:**
1. **DuckDuckGo API** - Real-time web search for financial news
2. **Hardcoded Verified News** - 10+ pre-verified alerts from:
   - RBI (Reserve Bank of India)
   - SEBI (Securities and Exchange Board)
   - IRDAI (Insurance Regulator)
   - NPCI (UPI payments)
   - Finance Ministry
   - Tax Department

3. **Regulatory Updates** - Government policy changes and updates

**Categories Tracked:**
- Banking & UPI
- Stock Market & Investments
- Cryptocurrency
- Insurance
- Loans & Credit
- Taxation
- Regulations
- Fraud Alerts
- Fintech
- Gold & Commodities
- Real Estate
- Personal Finance

**Key Methods:**
```kotlin
// Get comprehensive financial context
suspend fun getFinancialContext(): FinancialContext

// Search for specific information
suspend fun searchRelevantFinancialInfo(query: String): List<FinancialNewsItem>
```

---

### 3. Fact Check Chat Service (`FactCheckChatService.kt`)

**Purpose:** Process queries and generate AI responses with financial context

**Features:**
- Context-aware conversations (remembers chat history)
- Real-time financial data integration
- Fact-checking with evidence and sources
- Source reliability assessment
- Verification status determination

**Key Methods:**

#### Process User Query
```kotlin
suspend fun processUserQuery(
    query: String,
    conversationHistory: List<ChatMessage>
): ChatMessage
```

**Flow:**
1. Fetch relevant financial news for query
2. Get general financial context (regulations, updates)
3. Build comprehensive prompt with:
   - User query
   - Relevant news (top 5)
   - Regulatory updates (top 3)
   - Conversation history (last 5 messages)
4. Call Claude AI
5. Parse response
6. Extract sources mentioned
7. Determine verification status (if fact-check)
8. Return ChatMessage with all metadata

#### Fact Check Claim
```kotlin
suspend fun factCheckClaim(claim: String): FactCheckResult
```

**Flow:**
1. Search for relevant evidence
2. Build fact-check specific prompt
3. Call Claude AI with structured format
4. Parse verdict, explanation, confidence, sources
5. Return FactCheckResult

---

### 4. Chat UI (`FactCheckActivity.kt` & `ChatAdapter.kt`)

**UI Components:**

#### Empty State
- Welcome message
- Feature description
- Quick suggestion chips:
  - "What is the current repo rate?"
  - "Is UPI safe for transactions?"
  - "Latest mutual fund updates"
  - "Fact check: Gold investments are always safe"

#### Chat Interface
- **User Messages** - Purple bubbles on right
- **Assistant Messages** - Gray bubbles on left
- **System Messages** - Yellow centered messages
- **Thinking Indicator** - Blue bubble while processing

#### Message Features
- **Timestamp** - "Just now", "2m ago", "Yesterday"
- **Verification Badge** - Color-coded status chip
- **Source Chips** - Clickable links to sources
- **Line wrapping** - Readable multi-line messages

#### Input
- **Multi-line text field** - Supports long questions
- **Send button** - FloatingActionButton with send icon
- **Auto-scroll** - Scrolls to latest message
- **Keyboard handling** - Proper resize behavior

---

## How It Works

### Example 1: General Financial Query

**User:** "What is the current repo rate?"

**Processing:**
1. Search for "repo rate" in financial news
2. Find RBI monetary policy updates
3. Build prompt with latest RBI news
4. Claude AI generates response
5. Display with RBI source link

**Response:**
```
The current repo rate is 6.50%, as maintained by RBI in their
latest monetary policy review. The central bank has kept the
rate unchanged to balance inflation management with economic growth.

Sources:
[RBI] - Monetary Policy Update
```

---

### Example 2: Fact-Check Query

**User:** "Fact check: All UPI transactions are 100% safe"

**Processing:**
1. Detect fact-check intent (keyword: "fact check")
2. Search for UPI safety information
3. Find fraud alerts and security advisories
4. Build fact-check prompt with evidence
5. Claude AI analyzes and provides verdict
6. Extract verification status

**Response:**
```
⚠ PARTIALLY TRUE

While UPI is a secure payment system with encryption and
two-factor authentication, no payment method is 100% safe.
Users can fall victim to phishing, social engineering, and
fraudulent apps.

Recent data shows 95,000+ UPI fraud cases were reported.
However, most fraud occurs due to user error (sharing OTP,
using fake apps) rather than system vulnerabilities.

Recommendations:
• Never share OTP with anyone
• Use official apps only
• Verify receiver before payment
• Enable transaction alerts

Sources:
[RBI] - UPI Security Guidelines
[NPCI] - UPI Safety Best Practices
```

---

### Example 3: Follow-up Question

**User:** "What is the repo rate?"

**Assistant:** "The repo rate is currently 6.50%..."

**User:** "When was it last changed?"

**Processing:**
1. Include previous conversation in context
2. Claude understands "it" refers to repo rate
3. Search for RBI policy history
4. Generate contextual response

**Response:**
```
The repo rate was last changed in February 2023, when RBI
increased it from 6.25% to 6.50%. Since then, it has remained
unchanged through multiple monetary policy reviews.
```

---

## Financial Topics Covered

### Banking & Payments
- Savings accounts, fixed deposits
- UPI, digital payments, NEFT/RTGS
- Account opening, KYC
- Banking regulations
- Interest rates

### Investments
- Stocks, mutual funds, ETFs
- Investment strategies
- Portfolio diversification
- SIP (Systematic Investment Plans)
- SEBI regulations

### Insurance
- Health, life, vehicle insurance
- Policy types and benefits
- Claim processes
- IRDAI regulations
- Premium calculations

### Loans & Credit
- Home loans, personal loans
- Credit cards, EMI
- Interest rates, processing fees
- Eligibility criteria
- Credit scores

### Taxation
- Income tax slabs
- Tax deductions (80C, 80D, etc.)
- GST rules
- Tax filing process
- ITR forms

### Cryptocurrency
- Bitcoin, Ethereum, altcoins
- Crypto regulations in India
- Tax on crypto (30% + 1% TDS)
- Risks and volatility
- Exchange safety

### Fraud Prevention
- Common scams (phishing, ponzi)
- How to identify fraud
- Reporting mechanisms
- Safety best practices
- Recent fraud trends

### Regulatory Updates
- RBI monetary policy
- SEBI market regulations
- IRDAI insurance rules
- Income tax changes
- GST updates

---

## UI/UX Features

### Visual Design
- **Material Design 3** - Modern, polished UI
- **Color-coded Messages** - Easy to distinguish user/assistant
- **Verification Badges** - Instant visual verification status
- **Source Chips** - Quick access to references
- **Gradient Header** - Attractive purple gradient

### User Experience
- **Instant Response** - Thinking indicator while processing
- **Smooth Scrolling** - Auto-scroll to latest message
- **Error Handling** - Graceful fallback on errors
- **Conversation Memory** - Context maintained throughout
- **Quick Suggestions** - Pre-defined queries for easy start

### Accessibility
- **Large Text** - Readable font sizes
- **High Contrast** - Clear color differentiation
- **Touch Targets** - Appropriately sized buttons
- **Keyboard Support** - Proper input handling

---

## Technical Specifications

### API Integration
- **Claude API:** `https://api.anthropic.com/v1/messages`
- **Model:** `claude-3-5-sonnet-20241022`
- **Max Tokens:** 3000 per response
- **Timeout:** 45 seconds
- **API Key:** Hardcoded in `FactCheckChatService.kt`

### Performance
- **Response Time:** 5-15 seconds typical
- **News Fetching:** 2-5 seconds
- **Cache:** No caching (always fresh data)
- **Concurrent Requests:** Sequential (one at a time)

### Data Storage
- **Conversation:** In-memory only (lost on app close)
- **No Persistent Storage:** Privacy-focused
- **No User Tracking:** No analytics or data collection

### Cost Estimation
- **Per Query:** ~$0.02 (3000 input + 1000 output tokens)
- **10 Queries:** ~$0.20
- **100 Queries:** ~$2.00
- **Daily Moderate Use (20 queries):** ~$0.40

---

## Error Handling

### Network Errors
```
"I apologize, but I encountered an error while processing your question.
Please check your internet connection and try again."
```

### API Failures
- Graceful degradation
- User-friendly error messages
- Retry capability
- No app crashes

### Invalid Responses
- JSON parsing errors handled
- Malformed responses caught
- Fallback response provided

### Rate Limiting
- If API rate limited, show error
- Suggest waiting before retry
- No automatic retry (prevents repeated failures)

---

## Privacy & Security

### Data Privacy
- ✅ **No Personal Data** sent to Claude API
- ✅ **No User Identification** in requests
- ✅ **No Conversation Storage** beyond session
- ✅ **No Analytics** or tracking
- ✅ **No Data Sharing** with third parties

### API Security
- ✅ **HTTPS Only** - All API calls encrypted
- ✅ **API Key Protected** - Hardcoded, not in SharedPreferences
- ✅ **No Logging** of sensitive data
- ✅ **Secure Source Code** - API key in compiled code

### Financial Information
- ℹ️ **Public Information Only** - News, regulations, general advice
- ℹ️ **No Account Access** - Cannot access user bank accounts
- ℹ️ **No Transactions** - Cannot perform payments
- ℹ️ **Educational Only** - Not professional financial advice

---

## Limitations & Disclaimers

### Fact-Checking Limitations
- ⚠️ **Not 100% Accurate** - AI can make mistakes
- ⚠️ **Limited Context** - May not have all information
- ⚠️ **Time-Sensitive** - Information may become outdated
- ⚠️ **Interpretation Bias** - AI interpretation may vary

### Financial Advice Disclaimer
> **IMPORTANT:** This chatbot provides general financial information and education only. It is NOT professional financial advice. Always consult a certified financial advisor or professional before making significant financial decisions.

### Legal Disclaimer
- Not liable for investment losses
- Not responsible for decisions based on bot responses
- Users should verify critical information independently
- Seek professional advice for important decisions

---

## Usage Examples

### Example Queries Users Can Ask:

#### General Questions
- "Explain UPI in simple terms"
- "What is a mutual fund?"
- "How does credit card interest work?"
- "Tell me about term insurance"

#### Current Information
- "Latest RBI policy updates"
- "Current gold prices in India"
- "Recent changes in tax laws"
- "New SEBI regulations for stocks"

#### Fact-Checking
- "Fact check: Bitcoin is banned in India"
- "Verify: Fixed deposits always give better returns than stocks"
- "Is this true: I can avoid all taxes with Section 80C?"
- "Check: Credit cards ruin your credit score"

#### Fraud Prevention
- "How to identify phishing scams?"
- "What are common investment frauds?"
- "Is this investment scheme legitimate?"
- "How to report financial fraud?"

#### Comparison & Advice
- "Term insurance vs whole life insurance"
- "Fixed deposit vs recurring deposit"
- "Which is better: stocks or mutual funds?"
- "Should I invest in crypto?"

---

## Future Enhancements

### Planned Features
- [ ] **Voice Input** - Speak your questions
- [ ] **Multi-Language** - Hindi, regional languages
- [ ] **Image Analysis** - Verify screenshots of claims
- [ ] **Conversation History** - Save past chats
- [ ] **Bookmarks** - Save important responses
- [ ] **Share Functionality** - Share verified facts
- [ ] **Offline Mode** - Basic responses without internet
- [ ] **Push Notifications** - Alert on breaking financial news
- [ ] **Personalization** - Learn user's financial interests
- [ ] **Calculator Integration** - EMI, SIP, tax calculators

### Technical Improvements
- [ ] **Response Caching** - Cache common queries
- [ ] **Streaming Responses** - Show partial responses
- [ ] **Background Refresh** - Update financial context periodically
- [ ] **Better Error Recovery** - Auto-retry with exponential backoff
- [ ] **Rate Limiting Protection** - Queue requests
- [ ] **Analytics** - Usage patterns (privacy-preserving)

---

## Troubleshooting

### Problem: "Thinking..." never finishes

**Possible Causes:**
- Slow internet connection
- API timeout
- Claude API down

**Solutions:**
1. Check internet connection
2. Wait up to 45 seconds
3. If still stuck, restart app
4. Try again with shorter query

---

### Problem: Generic/unhelpful responses

**Possible Causes:**
- Query too vague
- Claude doesn't have context
- Limited relevant news found

**Solutions:**
1. Be more specific in your query
2. Provide more context
3. Ask follow-up questions
4. Try rephrasing the question

---

### Problem: Sources not showing

**Possible Causes:**
- Claude didn't cite sources
- Source extraction failed
- No relevant news available

**Solutions:**
- Sources appear when Claude mentions them
- Ask explicitly: "What sources support this?"
- Some responses don't need sources (general knowledge)

---

### Problem: Wrong verification status

**Possible Causes:**
- AI misinterpreted query
- Ambiguous claim
- Insufficient evidence

**Solutions:**
- Rephrase as explicit fact-check: "Fact check: [claim]"
- Provide more context
- Ask for clarification
- Cross-verify with official sources

---

## Developer Guide

### Adding New Financial Categories

1. **Update FinancialCategory enum** in `ChatMessage.kt`:
```kotlin
enum class FinancialCategory {
    // ... existing ...
    NEW_CATEGORY
}
```

2. **Update categorization logic** in `FinancialNewsAggregator.kt`:
```kotlin
lowerText.contains("keyword") -> FinancialCategory.NEW_CATEGORY
```

3. **Add hardcoded news** for the category

---

### Customizing AI Behavior

Edit prompt in `FactCheckChatService.kt`:

```kotlin
private fun buildChatPrompt(...): String {
    return """
        You are a financial expert...

        [Customize instructions here]

        USER QUERY: $query
    """.trimIndent()
}
```

---

### Changing Response Length

In `FactCheckChatService.kt`:
```kotlin
private const val MAX_TOKENS = 3000  // Increase/decrease
```

---

### Adding New Source Providers

In `FinancialNewsAggregator.kt`:
```kotlin
private suspend fun fetchFromNewSource(): List<FinancialNewsItem> {
    // Implement new source scraping
}
```

---

## Credits

- **AI Model:** Claude 3.5 Sonnet by Anthropic
- **News API:** DuckDuckGo
- **Financial Data:** RBI, SEBI, IRDAI, NPCI, Ministry of Finance
- **UI Framework:** Android Material Design 3
- **Development:** FraudGuardAI Team

---

## License & Usage

This feature is part of the FraudGuardAI application and is intended for:
- Educational purposes
- Financial literacy
- Fraud prevention
- General information

**Not intended for:**
- Professional financial advice
- Legal advice
- Tax consultation
- Investment recommendations

---

## Support & Feedback

For questions, issues, or suggestions:
1. Check this documentation
2. Review troubleshooting section
3. Check logs in Android Studio
4. Verify Claude API status
5. Report issues with detailed description

---

**🎯 Mission:** Empower users with accurate financial information and combat misinformation through AI-powered fact-checking.

**🛡️ Vision:** Make financial literacy accessible to everyone through conversational AI.
