# FraudShieldAI 🛡️ - Advanced Fraud Detection & Protection

An intelligent Android application powered by Claude AI to protect users from financial scams, fraudulent calls, phishing websites, and malicious apps. Features real-time internet search integration for accurate fraud detection.

## Features

### Implemented (MVP)
- ✅ **Splash Screen** - Welcome screen with app branding
- ✅ **Onboarding Flow** - 4-screen introduction to app features
- ✅ **Permission Management** - Request and manage required permissions
- ✅ **Dashboard** - Central hub with feature cards
- ✅ **Malicious Apps Detection** - Scan installed apps for threats

### Planned Features
- 🔄 Transaction Analysis - Monitor UPI transactions for fraud patterns
- 🔄 Contacts Protection - Verify contacts against fraud databases
- 🔄 AI Call Detection - Detect fraudulent AI-generated calls
- 🔄 UPI Linked Analysis - Detect fraudulent UPI patterns
- 🔄 Fraudulent Links Detection - Verify and analyze web links
- 🔄 Social Search - Search for fraudulent handles
- 🔄 Fraud Trends - Display fraud analytics
- 🔄 Fact Check - Verify information authenticity

## Technical Stack

- **Language**: Kotlin
- **Min SDK**: 28 (Android 9.0)
- **Target SDK**: 34 (Android 14)
- **Architecture**: MVVM (planned)
- **UI**: Material Design 3
- **Build System**: Gradle with Kotlin DSL

## Project Structure

```
fraudguardai/
├── app/
│   ├── src/main/
│   │   ├── java/com/abishee/frauddetection/
│   │   │   ├── ui/                    # Activity classes
│   │   │   │   ├── SplashActivity.kt
│   │   │   │   ├── OnboardingActivity.kt
│   │   │   │   ├── PermissionActivity.kt
│   │   │   │   ├── DashboardActivity.kt
│   │   │   │   ├── MaliciousAppsActivity.kt
│   │   │   │   └── Adapters (OnboardingAdapter, FeaturesAdapter)
│   │   │   ├── data/                  # Data models (planned)
│   │   │   └── utils/                 # Utility classes (planned)
│   │   ├── res/
│   │   │   ├── layout/                # XML layouts
│   │   │   ├── values/                # Strings, colors, themes
│   │   │   ├── values-night/          # Dark theme
│   │   │   ├── drawable/              # Vector icons
│   │   │   └── xml/                   # Backup rules
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Setup Instructions

### Prerequisites
1. Install Android Studio (latest stable version)
2. Install JDK 11 or higher
3. Android SDK API 34
4. **Anthropic Claude API Key** (required for Fact Check feature)

### Getting Your Claude API Key

1. Visit [Anthropic Console](https://console.anthropic.com/)
2. Sign up or log in to your account
3. Navigate to the API Keys section
4. Generate a new API key
5. Copy the API key (starts with `sk-ant-api03-...`)

### Configuring the API Key

⚠️ **IMPORTANT**: The API key must be configured before building the app.

1. Copy the example file to the correct location:
   ```bash
   cp app/src/main/res-example/api_keys.xml app/src/main/res/values/api_keys.xml
   ```
2. Open `app/src/main/res/values/api_keys.xml` and replace `YOUR_CLAUDE_API_KEY_HERE` with your actual API key:
   ```xml
   <?xml version="1.0" encoding="utf-8"?>
   <resources>
       <string name="claude_api_key">sk-ant-api03-YOUR_ACTUAL_KEY_HERE</string>
   </resources>
   ```

**Security Note**: The `api_keys.xml` file is in `.gitignore` and will NOT be committed to version control.

### Building the App

#### Option 1: Using Android Studio
1. Open Android Studio
2. Click "Open an Existing Project"
3. Navigate to the project directory
4. Wait for Gradle sync to complete
5. Click "Run" or press Shift+F10

#### Option 2: Using Command Line
```bash
# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Build release APK
./gradlew assembleRelease
```

## App Flow

1. **Splash Screen** → Displays app logo and loads preferences
2. **Onboarding** → (First launch only) Introduces app features
3. **Permissions** → Requests necessary permissions
4. **Dashboard** → Main screen with protection status and feature cards
5. **Feature Screens** → Individual screens for each protection feature

## Permissions Required

- `READ_PHONE_STATE` - Verify mobile number
- `READ_CONTACTS` / `WRITE_CONTACTS` - Scan contacts for fraud
- `CAMERA` - Verify documents and detect AI content
- `ACCESS_FINE_LOCATION` - Analyze regional fraud patterns
- `POST_NOTIFICATIONS` - Alert users about threats
- `SYSTEM_ALERT_WINDOW` - Overlay protection alerts
- `QUERY_ALL_PACKAGES` - Scan installed apps
- `PACKAGE_USAGE_STATS` - Monitor app usage patterns

## Design System

### Material Design 3 Color Scheme
- **Primary**: #006C4C (Teal Green)
- **Secondary**: #4D6357 (Sage Green)
- **Tertiary**: #3D6373 (Blue Grey)
- **Surface**: Dynamic based on system theme
- **Error**: #BA1A1A (Red)

### Status Colors
- **Safe**: #4CAF50 (Green)
- **Warning**: #FF9800 (Orange)
- **Danger**: #F44336 (Red)

## Current Implementation

### Malicious Apps Detection
The app scans installed applications and flags suspicious ones based on:
- App name patterns (keywords: hack, crack, fake, clone, mod)
- Package name analysis
- Risk level classification (High, Medium, Low)

**Note**: This is a basic heuristic implementation. Production version should use:
- Machine learning models
- Known malware signature databases
- Real-time threat intelligence feeds
- Behavior analysis

## Next Steps

1. Implement Transaction Monitoring with accessibility service
2. Add Contacts Protection with TrueCaller-like functionality
3. Integrate AI/ML models for call detection
4. Build UPI transaction analysis engine
5. Add link verification service
6. Create fraud trends dashboard
7. Implement fact-checking module

## Development Notes

- ViewBinding is enabled for all activities
- Coroutines are used for async operations
- SharedPreferences store onboarding/permission state
- RecyclerView with GridLayoutManager for feature grid
- Material Components throughout the UI

## API Usage & Costs

This app uses the Anthropic Claude API which may incur costs:
- Charges based on tokens used (input + output)
- Fact Check queries typically use 2,000-5,000 tokens per query
- Monitor your usage at [Anthropic Console](https://console.anthropic.com/)
- Consider implementing usage limits for production

## Security Best Practices

⚠️ **CRITICAL**: Never commit your API key to version control!

- ✅ `api_keys.xml` is already in `.gitignore`
- ✅ Example file is in `app/src/main/res-example/` (separate from build resources)
- ✅ Rotate your API key immediately if accidentally exposed
- ✅ Use environment variables or build configs for CI/CD
- ✅ Monitor API usage for unusual activity

## Features Deep Dive

### 🔍 Fact Check Assistant with Real-Time Search

The Fact Check assistant provides accurate fraud detection by:
1. **Searching the Internet** - Fetches current information from multiple sources
2. **Claude AI Analysis** - Analyzes results with fraud detection expertise
3. **Domain Validation** - Detects phishing websites and fake domains
4. **Source Citation** - Provides references for all claims

### 📞 AI Call Screening

- Monitors incoming calls for fraud patterns
- Detects suspicious keywords and behaviors
- Provides real-time alerts during calls
- **Note**: Requires speakerphone for speech recognition

### 🔐 PIN Security

- 4-digit PIN protection for app access
- Secure registration and verification flow
- PIN storage using Android SharedPreferences

## Known Issues

- Malicious app detection uses basic heuristics
- Call screening requires speakerphone to be enabled
- Web search uses DuckDuckGo (limited results)
- Some features are still under development

## Contributing

Contributions are welcome! Please:
1. Fork the repository
2. Create a feature branch
3. Make your changes (never include API keys!)
4. Submit a pull request

**Remember**: Run `git status` before committing to ensure `api_keys.xml` is not staged.

## Privacy & Data Protection

- API keys are stored locally on device only
- No user data is collected or transmitted except API calls
- All fraud detection happens locally or via secure Claude API
- Transaction monitoring data stays on device
- No third-party analytics or tracking

## Disclaimer

This app is designed to help identify potential fraud but should not be relied upon as the sole method of fraud prevention. Always verify suspicious activities with:
- Official government websites (RBI, SEBI, IRDAI)
- Your bank or financial institution
- Cybercrime reporting: [cybercrime.gov.in](https://cybercrime.gov.in)

## License

[Add your license here]

## Support & Issues

For issues or questions:
- Create an issue on GitHub
- Check existing issues for solutions
- Provide logs and steps to reproduce

---

**Built with ❤️ for financial security in India**
