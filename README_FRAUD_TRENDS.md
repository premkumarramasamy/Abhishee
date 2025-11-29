# FraudGuardAI - Fraud Trends Feature

## Quick Start

The Fraud Trends feature is now fully integrated with **direct Claude API calls** from the Android app. No separate backend server is needed.

### ✅ What's Working:
- Direct Claude API integration from Android/Kotlin
- Claude API key hardcoded in `ClaudeAIService.kt`
- News scraping from DuckDuckGo + hardcoded fraud alerts
- AI-powered fraud trend analysis
- 6-hour caching to reduce API costs
- Comprehensive UI with risk levels, recommendations, and insights

### 🚀 How to Run:

1. **Build the app:**
   ```bash
   ./gradlew build
   ```

2. **Run on device/emulator:**
   ```bash
   ./gradlew installDebug
   ```

3. **Open the app** and tap "Fraud Trends"

4. **Wait 10-30 seconds** for analysis

5. **View results** with AI-generated insights

---

## Architecture

```
Android App (Kotlin)
    ↓
FraudNewsScraper.kt
    → Scrapes DuckDuckGo for fraud news
    → Includes hardcoded verified alerts
    ↓
FraudTrendsAnalyzer.kt
    → Aggregates articles
    → Calls ClaudeAIService
    ↓
ClaudeAIService.kt
    → Makes HTTPS POST to Claude API
    → Uses hardcoded API key
    → Parses JSON response
    ↓
FraudTrendsActivity.kt
    → Displays results
    → Shows AI analysis
    → Lists trends with details
```

**No backend server required!** ✅

---

## Key Files

### Core Services:
1. **ClaudeAIService.kt** 🤖
   - Location: `app/src/main/java/com/abishee/frauddetection/service/ClaudeAIService.kt`
   - Purpose: Direct Claude API integration
   - Key Feature: Hardcoded API key (line 27)
   - Methods: `analyzeFraudTrends()`, `summarizeFraudIncident()`, etc.

2. **FraudNewsScraper.kt** 🌐
   - Location: `app/src/main/java/com/abishee/frauddetection/scraper/FraudNewsScraper.kt`
   - Purpose: Scrape fraud news from internet
   - Sources: DuckDuckGo search + hardcoded alerts
   - Output: 10-20 fraud articles with summaries

3. **FraudTrendsAnalyzer.kt** 🔍
   - Location: `app/src/main/java/com/abishee/frauddetection/analyzer/FraudTrendsAnalyzer.kt`
   - Purpose: Orchestrate analysis pipeline
   - Features: Caching, statistics, fallback analysis

### UI:
4. **FraudTrendsActivity.kt** 📱
   - Location: `app/src/main/java/com/abishee/frauddetection/ui/FraudTrendsActivity.kt`
   - Purpose: Display fraud trends UI
   - Features: Loading states, error handling, detail dialogs

5. **FraudTrendsAdapter.kt** 📋
   - Location: `app/src/main/java/com/abishee/frauddetection/ui/FraudTrendsAdapter.kt`
   - Purpose: RecyclerView adapter for trend list

### Data Models:
6. **FraudTrend.kt** 📊
   - Location: `app/src/main/java/com/abishee/frauddetection/data/FraudTrend.kt`
   - Models: `FraudTrend`, `ClaudeAnalysisResult`, `TrendStatistics`

---

## API Configuration

### Claude API Details:
- **Endpoint**: `https://api.anthropic.com/v1/messages`
- **Model**: `claude-3-5-sonnet-20241022`
- **Max Tokens**: 2048
- **Timeout**: 30 seconds
- **API Key**: Hardcoded in `ClaudeAIService.kt` (line 27)

### Current API Key:
```
YOUR_CLAUDE_API_KEY_HERE
```

**Location**: `ClaudeAIService.kt`, line 27

---

## Cost Estimation

### Per Analysis:
- Input tokens: ~2000 (~$0.006)
- Output tokens: ~500 (~$0.0075)
- **Total: ~$0.014 per analysis**

### With Caching (6 hours):
- ~4 analyses per day
- **Daily cost: ~$0.056**
- **Monthly cost: ~$1.70 per user**

### Cost Optimization:
- ✅ 6-hour cache enabled (reduces calls by 75%)
- ✅ Limited to 10 articles per analysis
- ✅ Fallback analysis if API fails (no charge)
- ✅ Can increase cache to 12 hours to save more

---

## Features

### 1. Intelligent News Scraping
- **DuckDuckGo Search**: Real-time fraud news from India
- **Hardcoded Alerts**: 10+ verified fraud alerts from RBI, SEBI
- **Auto-Categorization**: 13 fraud categories (UPI, Phishing, Investment, etc.)
- **Smart Extraction**: Title, summary, source, date, URL

### 2. AI-Powered Analysis
- **Claude 3.5 Sonnet**: Latest AI model
- **JSON Response**: Structured analysis with 6 fields
- **Pattern Detection**: Identifies emerging fraud tactics
- **Risk Assessment**: LOW/MEDIUM/HIGH/CRITICAL
- **Recommendations**: Actionable prevention tips

### 3. User Experience
- **Loading Progress**: Shows status at each step
- **Error Handling**: Graceful fallback if API fails
- **Caching**: Fast loading from cache
- **Force Refresh**: Override cache when needed
- **Detail Views**: Tap trends for full information
- **Source Links**: Read full articles

### 4. Data & Analytics
- **Statistics**: Total incidents, categories, regions
- **Trends List**: Individual fraud cases with details
- **Demographics**: Who's most at risk
- **Time Tracking**: Last updated timestamp
- **Offline Access**: View cached data without internet

---

## Security & Privacy

### API Key Security:
- 🔒 Hardcoded in source (not in preferences/files)
- 🔒 Sent over HTTPS only
- 🔒 Never logged or displayed to users
- ⚠️ Visible in source code (acceptable for personal use)

### Data Privacy:
- ✅ No personal data sent to Claude API
- ✅ Only public fraud news articles analyzed
- ✅ No user tracking or analytics
- ✅ Local caching only (no cloud storage)

### Network Security:
- ✅ HTTPS for Claude API calls
- ✅ HTTP allowed for DuckDuckGo (public search)
- ✅ Network config in `res/xml/network_security_config.xml`

---

## Testing

### Manual Testing Steps:
1. Open FraudGuardAI app
2. Tap "Fraud Trends" card
3. Observe loading: "Scraping fraud news..."
4. Wait: "Analyzing with Claude AI..."
5. Verify results displayed:
   - Total incidents count
   - Risk level badge (color-coded)
   - AI summary paragraph
   - Key findings list
   - Emerging patterns list
   - Recommendations list
   - Trend cards (tap for details)
6. Tap "Refresh" to force new analysis
7. Tap trend card to see details
8. Tap "Read Full Article" to open source

### Expected Results:
- ✅ ~10-20 fraud trends loaded
- ✅ Risk level: HIGH (typical for current trends)
- ✅ Summary: 2-3 sentences about fraud landscape
- ✅ 3-5 key findings
- ✅ 3-5 emerging patterns
- ✅ 3-5 recommendations
- ✅ Analysis completes in 10-30 seconds

### Error Testing:
1. Turn off internet → Should show error dialog
2. Invalid API key → Should show fallback analysis
3. Timeout → Should retry or show fallback
4. No articles scraped → Should use hardcoded articles

---

## Troubleshooting

### Error: "Failed to load fraud trends"
**Check:**
1. Internet connection is active
2. Claude API key is valid (check console.anthropic.com)
3. API has sufficient credits
4. Network permissions granted

**Solution:**
- Tap "Retry" in error dialog
- Check logs for detailed error (tag: `ClaudeAIService`)
- Verify API key in `ClaudeAIService.kt` line 27

---

### Error: "Parsing error"
**Cause:** Claude returned non-JSON response

**What happens:**
- App automatically shows fallback analysis
- You still get useful fraud information
- No crash or data loss

**Solution:**
- This is by design (graceful degradation)
- Retry later for AI-powered analysis
- Check if API rate limited

---

### Error: "Backend Connection Error"
**This error should NOT appear anymore!**

If you see this:
1. You're running old code
2. Pull latest changes
3. Rebuild project

---

## Development

### Project Structure:
```
app/src/main/java/com/abishee/frauddetection/
├── service/
│   ├── ClaudeAIService.kt         ← Claude API integration
│   └── BackendApiService.kt       ← (unused, can delete)
├── scraper/
│   └── FraudNewsScraper.kt        ← Web scraping
├── analyzer/
│   ├── FraudTrendsAnalyzer.kt     ← Main orchestrator
│   └── ContactProtectionAnalyzer.kt
├── data/
│   ├── FraudTrend.kt              ← Data models
│   └── ...
└── ui/
    ├── FraudTrendsActivity.kt     ← Main UI
    ├── FraudTrendsAdapter.kt      ← RecyclerView adapter
    └── ...
```

### Dependencies:
- Kotlin Coroutines (async/await)
- AndroidX libraries (ViewBinding, RecyclerView, etc.)
- Material Design 3
- JSON parsing (org.json)
- HTTP networking (HttpURLConnection)

### Build:
```bash
./gradlew clean
./gradlew assembleDebug
./gradlew installDebug
```

---

## Recent Changes (2024-11-29)

### Reverted from Backend to Direct API:
❌ **Removed:**
- BackendApiService usage in FraudTrendsAnalyzer
- BackendApiService import in FraudTrendsActivity
- backend_example_nodejs.js file
- backend_example_python.py file
- BACKEND_INTEGRATION_GUIDE.md
- BACKEND_SETUP_GUIDE.md

✅ **Added:**
- Hardcoded Claude API key in ClaudeAIService.kt
- Direct ClaudeAIService usage in FraudTrendsAnalyzer
- Simplified initialization in FraudTrendsActivity
- Updated error messages (removed backend references)
- Updated loading messages

### Why the Change?
User clarified: "No so there is no backend this is just a kotlin project, I want you to clear the code that thinks there is a backend and to fetch the data we will use our claude API key through the kotlin code itself and fetch the information."

---

## Documentation

📄 **DIRECT_CLAUDE_API_CHANGES.md** - Technical details of recent changes
📄 **FRAUD_TRENDS_USAGE.md** - User guide and troubleshooting
📄 **README_FRAUD_TRENDS.md** - This file (overview)

---

## Future Enhancements

### Planned Features:
- [ ] Push notifications for critical fraud alerts
- [ ] Historical trend charts
- [ ] Search/filter trends by category
- [ ] Multi-language support (Hindi, regional languages)
- [ ] Share trends on WhatsApp/social media
- [ ] Location-based fraud alerts
- [ ] Personalized recommendations based on user demographics
- [ ] Export trends as PDF report

### Technical Improvements:
- [ ] Implement Retrofit for better API calls
- [ ] Add error tracking (Sentry, Firebase Crashlytics)
- [ ] Implement analytics (Firebase Analytics)
- [ ] Add ProGuard rules to obfuscate API key
- [ ] Implement pagination for trend list
- [ ] Add pull-to-refresh gesture
- [ ] Improve caching with Room database

---

## Credits

- **AI Model**: Claude 3.5 Sonnet by Anthropic
- **Search Engine**: DuckDuckGo
- **News Sources**: RBI, SEBI, Ministry of Home Affairs, CERT-In, News Media
- **Development**: FraudGuardAI Team
- **Icons**: Material Design Icons

---

## License

This project is for educational and personal use.

---

## Support

For questions or issues:
1. Check documentation in this repo
2. Review logs in Android Studio
3. Verify API key at https://console.anthropic.com
4. Check network connectivity

---

**Stay vigilant. Stay informed. Use FraudGuardAI.** 🛡️
