# FraudGuardAI - Fraud Detection & Protection App

A comprehensive Android fraud detection and protection application using AI/ML to protect users from malicious apps, fraudulent calls, fake contacts, UPI scams, and phishing links.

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

### Building the App

#### Option 1: Using Android Studio
1. Open Android Studio
2. Click "Open an Existing Project"
3. Navigate to `/Users/apple/Downloads/abishee`
4. Wait for Gradle sync to complete
5. Click "Run" or press Shift+F10

#### Option 2: Using Command Line
```bash
cd ~/Downloads/abishee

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

## Known Issues

- Malicious app detection uses basic heuristics
- No actual ML model integration yet
- Permission handling can be improved
- Some features are placeholder implementations

## Contributing

This is a hackathon/prototype project. For production use:
1. Add comprehensive error handling
2. Implement proper MVVM/MVI architecture
3. Add unit and instrumented tests
4. Integrate real ML models
5. Add proper analytics and crash reporting
6. Implement secure storage for sensitive data

## License

[Add your license here]

## Contact

[Add contact information]
