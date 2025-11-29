# Fraud Trends - Usage Guide

## Overview
The Fraud Trends feature provides AI-powered analysis of recent fraud incidents in India using Claude AI. It scrapes fraud news from the internet and analyzes patterns, risks, and recommendations.

---

## How to Use

### 1. Open Fraud Trends
- Launch the FraudGuardAI app
- Tap on the "Fraud Trends" card on the dashboard
- The app will automatically start loading trends

### 2. Wait for Analysis
The app will go through these steps:
1. **Scraping News** (5-10 seconds)
   - Searches DuckDuckGo for recent fraud news
   - Includes 10+ hardcoded real fraud alerts (RBI, SEBI, etc.)
2. **Analyzing with Claude AI** (10-20 seconds)
   - Sends articles to Claude API
   - AI analyzes patterns and trends
3. **Displaying Results** (instant)
   - Shows comprehensive fraud analysis

### 3. View Results
The screen displays:
- **Total Incidents**: Number of fraud cases analyzed
- **Last Updated**: When the data was fetched
- **Risk Level**: Current fraud risk (LOW/MEDIUM/HIGH/CRITICAL)
- **AI Summary**: Claude's analysis of trends
- **Key Findings**: Important discoveries (3-5 items)
- **Emerging Patterns**: New fraud tactics (3-5 items)
- **Recommendations**: How to stay safe (3-5 items)
- **Trend List**: Individual fraud incidents with details

### 4. Explore Details
- Tap on any trend card to see full details
- View source, affected regions, victim counts
- Click "Read Full Article" to open source URL

### 5. Refresh Data
- Tap the "Refresh" button to get latest trends
- Data is cached for 6 hours to save API costs
- Force refresh fetches new data immediately

---

## Features

### Intelligent Scraping
- **DuckDuckGo Search**: Automatically searches for "india fraud scam alert" news
- **Real-time News**: Fetches latest fraud incidents from the web
- **Hardcoded Alerts**: 10+ verified fraud alerts from RBI, SEBI, government sources
- **Smart Categorization**: Auto-categorizes fraud types (UPI, Phishing, Investment, etc.)

### AI-Powered Analysis
- **Claude AI**: Uses Claude 3.5 Sonnet model
- **Pattern Detection**: Identifies emerging fraud tactics
- **Risk Assessment**: Evaluates current fraud risk level
- **Actionable Insights**: Provides specific prevention recommendations
- **Demographic Analysis**: Identifies who's most at risk

### Caching System
- **6-Hour Cache**: Results saved for 6 hours
- **Offline Access**: View cached data without internet
- **Cost Efficient**: Reduces Claude API calls (~$0.014 per analysis)
- **Force Refresh**: Override cache when needed

---

## What You'll Learn

### 1. Current Fraud Landscape
- Most common fraud types in India
- How many people are affected
- Financial impact of fraud incidents

### 2. Emerging Threats
- New fraud tactics being used
- AI-powered scams (deepfakes, etc.)
- Digital payment vulnerabilities

### 3. How to Stay Safe
- Specific prevention tips for current threats
- What information to never share
- How to verify suspicious contacts
- Where to report fraud

### 4. Who's at Risk
- Demographics most targeted by fraudsters
- Why certain groups are vulnerable
- Tailored advice for different demographics

---

## Example Analysis

### Sample Output:

**Risk Level:** HIGH

**Summary:**
"UPI fraud cases have surged 50% in the last month, with over 95,000 cases reported. Investment scams targeting young professionals are on the rise. Phishing attacks via WhatsApp and SMS continue to be a major threat."

**Key Findings:**
- 95,000+ UPI fraud cases reported in Q4 2024
- Investment scams targeting young professionals (ages 25-35)
- WhatsApp phishing attacks increased by 40%

**Emerging Patterns:**
- AI deepfake voice scams impersonating relatives
- Fake loan apps stealing personal data and contacts
- QR code scams in digital payments

**Recommendations:**
- Never share OTP or banking credentials with anyone
- Verify UPI requests before confirming payments
- Enable two-factor authentication on all accounts
- Report suspicious activities to cybercrime.gov.in

**Affected Demographics:**
- General public (digital payment users)
- Elderly citizens (voice scams)
- Young professionals (investment scams)

---

## Technical Details

### How It Works Internally:

1. **News Scraping** (`FraudNewsScraper.kt`)
   - Queries DuckDuckGo API for fraud news
   - Includes hardcoded verified fraud alerts
   - Extracts title, summary, URL, date
   - Categorizes fraud type automatically

2. **Claude API Call** (`ClaudeAIService.kt`)
   - Builds comprehensive prompt with articles
   - Sends HTTP POST to Claude API
   - Uses hardcoded API key for authentication
   - Parses JSON response

3. **Analysis** (`FraudTrendsAnalyzer.kt`)
   - Aggregates news articles
   - Calls Claude AI for analysis
   - Generates statistics
   - Caches results

4. **UI Display** (`FraudTrendsActivity.kt`)
   - Shows loading progress
   - Displays AI analysis
   - Lists individual trends
   - Handles errors gracefully

### API Details:
- **Claude Model**: claude-3-5-sonnet-20241022
- **Max Tokens**: 2048 per request
- **Timeout**: 30 seconds
- **API Endpoint**: https://api.anthropic.com/v1/messages

### Cost Estimation:
- **Per Analysis**: ~$0.014 (2000 input + 500 output tokens)
- **With 6-hour Cache**: ~4 analyses per day = $0.056/day
- **Monthly Cost**: ~$1.70/month per user

---

## Troubleshooting

### Problem: "Error Loading Trends"

**Possible Causes:**
1. No internet connection
2. Claude API key invalid or expired
3. Network permission denied
4. API rate limit exceeded

**Solutions:**
1. Check internet connection
2. Verify API key has credits at https://console.anthropic.com
3. Ensure INTERNET permission in AndroidManifest.xml
4. Wait a few minutes if rate limited
5. Use cached data (if available)

---

### Problem: "Analysis Taking Too Long"

**Possible Causes:**
1. Slow internet connection
2. Claude API is slow/busy
3. Large number of articles to analyze

**Solutions:**
1. Wait up to 30 seconds for results
2. Check network speed
3. Retry with "Refresh" button
4. App will show fallback analysis if Claude times out

---

### Problem: "Generic Analysis Shown"

**Possible Causes:**
1. Claude API returned non-JSON response
2. JSON parsing failed
3. API call failed entirely

**What Happens:**
- App displays fallback analysis with generic fraud trends
- You still get useful information, just not AI-customized
- Retry later for AI-powered analysis

**Solutions:**
1. Tap "Refresh" to try again
2. Check logs for detailed error
3. Verify API key is valid
4. Check Claude API status

---

## Privacy & Security

### What Data is Sent:
- ✅ Fraud news article summaries (public information)
- ✅ Context ("India")
- ❌ No personal information
- ❌ No contacts or messages
- ❌ No device identifiers

### API Key Security:
- 🔒 Hardcoded in app (not visible to users)
- 🔒 Sent over HTTPS only
- 🔒 Never logged or displayed
- ⚠️ Visible in source code (for personal use, this is OK)

### Data Storage:
- 💾 Analysis cached locally for 6 hours
- 💾 No cloud storage
- 💾 Cache cleared on force refresh
- 💾 No user tracking

---

## Advanced Usage

### Customize Cache Duration:
Edit `FraudTrendsAnalyzer.kt`:
```kotlin
private const val CACHE_DURATION = 6 * 60 * 60 * 1000L // 6 hours
```
Change `6` to any number of hours.

### Customize Max Articles:
Edit `FraudTrendsAnalyzer.kt`:
```kotlin
val articles = scraper.scrapeRecentFraudNews(maxArticles = 20)
```
Change `20` to any number (more = slower + more expensive).

### Change AI Model:
Edit `ClaudeAIService.kt`:
```kotlin
private const val MODEL = "claude-3-5-sonnet-20241022"
```
Options:
- `claude-3-5-sonnet-20241022` - Best quality (current)
- `claude-3-haiku-20240307` - Faster, cheaper

### Increase Timeout:
Edit `ClaudeAIService.kt`:
```kotlin
connection.connectTimeout = 30000  // milliseconds
connection.readTimeout = 30000     // milliseconds
```

---

## Best Practices

### For Regular Users:
1. Check trends daily to stay informed
2. Read recommendations carefully
3. Share important alerts with family
4. Report fraud to cybercrime.gov.in
5. Don't panic - be informed and vigilant

### For Developers:
1. Monitor API usage/costs
2. Increase cache duration if needed
3. Implement error logging (Sentry, etc.)
4. Add analytics to track feature usage
5. Consider rate limiting for production

---

## Credits

- **AI Model**: Claude 3.5 Sonnet by Anthropic
- **Search**: DuckDuckGo
- **News Sources**: RBI, SEBI, Government of India, News Media
- **Development**: FraudGuardAI Team

---

## Support

For issues or questions:
1. Check this guide first
2. Review `DIRECT_CLAUDE_API_CHANGES.md` for technical details
3. Check logs in Android Studio (tag: `FraudTrendsActivity`, `ClaudeAIService`)
4. Verify API key at https://console.anthropic.com

---

## Future Enhancements (Planned)

- 🔔 Push notifications for critical new threats
- 📊 Historical trend charts
- 🔍 Search/filter trends by category
- 🌍 Multi-language support
- 💬 Share trends on social media
- 📍 Location-based fraud alerts
- 🎯 Personalized recommendations based on user profile

---

**Stay Safe. Stay Informed. Use FraudGuardAI.** 🛡️
