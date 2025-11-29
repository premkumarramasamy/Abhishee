# ABISHEE App Icons Documentation

This document provides an overview of all icons created for the ABISHEE fraud detection app.

## App Launcher Icons

### ic_launcher_foreground.xml
- **Usage:** App launcher icon (adaptive icon foreground)
- **Design:** Shield with letter "A" and checkmark
- **Colors:** Primary color (#006C4C) background with white shield
- **Size:** 108dp x 108dp (adaptive icon)
- **Location:** `res/drawable/ic_launcher_foreground.xml`

### Adaptive Icon Configuration
- **ic_launcher.xml** - Standard adaptive icon
- **ic_launcher_round.xml** - Round adaptive icon
- **Location:** `res/mipmap-anydpi-v26/`

---

## Feature Icons (Dashboard Cards)

### 1. ic_malicious_apps.xml
- **Usage:** Malicious Apps Detection feature
- **Design:** Shield with warning/exclamation mark
- **Color:** Primary color
- **Size:** 24dp x 24dp
- **Description:** Represents security scanning and threat detection

### 2. ic_transaction_monitor.xml
- **Usage:** Transaction Monitor feature
- **Design:** Wallet/money card with monitoring indicator
- **Color:** Primary color
- **Size:** 24dp x 24dp
- **Description:** Represents financial transaction tracking

### 3. ic_contacts_protection.xml
- **Usage:** Contacts Protection feature
- **Design:** Contact book with small shield overlay
- **Colors:** Primary (main), Secondary (shield)
- **Size:** 24dp x 24dp
- **Description:** Represents contact verification and protection

### 4. ic_ai_call_detection.xml
- **Usage:** AI Call Detection feature
- **Design:** Phone icon with AI indicator dots
- **Colors:** Primary (phone), Secondary (AI dots)
- **Size:** 24dp x 24dp
- **Description:** Represents AI-powered call fraud detection

### 5. ic_fraud_trends.xml
- **Usage:** Fraud Trends feature
- **Design:** Bar chart with warning arrow trending up
- **Colors:** Primary (chart), Error/Red (warning arrow)
- **Size:** 24dp x 24dp
- **Description:** Represents fraud analytics and trends

### 6. ic_fact_check.xml
- **Usage:** Fact Check feature
- **Design:** Document with large checkmark
- **Colors:** Primary (document), Green (checkmark)
- **Size:** 24dp x 24dp
- **Description:** Represents information verification

---

## Onboarding Screen Icons

### 1. ic_shield_check.xml
- **Usage:** Onboarding screen 1 - "Detect Malicious Apps"
- **Design:** Large shield with checkmark
- **Colors:** Primary container (shield), Primary (checkmark)
- **Size:** 48dp x 48dp
- **Description:** Main security icon for app introduction

### 2. ic_monitor.xml
- **Usage:** Onboarding screen 2 - "Monitor Transactions"
- **Design:** Monitor/screen with transaction graph
- **Colors:** Primary container (monitor), Primary (graph)
- **Size:** 48dp x 48dp
- **Description:** Represents real-time monitoring

### 3. ic_security.xml
- **Usage:** Onboarding screen 3 - "Protect Contacts"
- **Design:** Shield with lock symbol
- **Colors:** Primary container (shield), Primary (lock)
- **Size:** 48dp x 48dp
- **Description:** Represents data protection and security

### 4. ic_ai_brain.xml
- **Usage:** Onboarding screen 4 - "AI-Powered Security"
- **Design:** Brain/head shape with AI indicators
- **Colors:** Primary container (brain), Primary (details)
- **Size:** 48dp x 48dp
- **Description:** Represents artificial intelligence and smart detection

---

## UI Navigation & Action Icons

### ic_back.xml
- **Usage:** Toolbar back navigation
- **Design:** Left arrow
- **Color:** OnSurface color (adapts to theme)
- **Size:** 24dp x 24dp
- **Description:** Standard back navigation icon

### ic_scan.xml
- **Usage:** Scan button on dashboard
- **Design:** Radar/scanner with concentric circles
- **Color:** OnPrimary (white on primary button)
- **Size:** 24dp x 24dp
- **Description:** Represents scanning/searching action

### ic_uninstall.xml
- **Usage:** Uninstall button in malicious apps screen
- **Design:** Trash/delete bin
- **Color:** Error color (red)
- **Size:** 24dp x 24dp
- **Description:** Represents app removal action

### ic_app.xml
- **Usage:** Generic app icon placeholder
- **Design:** Document/app window with text lines
- **Color:** Surface variant
- **Size:** 24dp x 24dp
- **Description:** Used for app listings

---

## Indicator Icons (Onboarding)

### indicator_active.xml
- **Usage:** Active page indicator in onboarding
- **Design:** Rounded rectangle
- **Color:** Primary color
- **Size:** 24dp x 8dp

### indicator_inactive.xml
- **Usage:** Inactive page indicator in onboarding
- **Design:** Small circle
- **Color:** Surface variant
- **Size:** 8dp x 8dp

---

## Icon Categories Summary

| Category | Count | Purpose |
|----------|-------|---------|
| App Launcher | 3 | Main app icon |
| Feature Cards | 6 | Dashboard feature icons |
| Onboarding | 4 | Introduction screens |
| Navigation/Action | 4 | UI interactions |
| Indicators | 2 | Page indicators |
| **Total** | **19** | **All icons** |

---

## Design Guidelines

### Color Usage
- **Primary Color (#006C4C):** Main feature icons, shields, security elements
- **Secondary Color (#4D6357):** Accent elements, overlays
- **Error Color (#BA1A1A):** Warnings, threats, delete actions
- **Success Color (#4CAF50):** Checkmarks, verified items
- **OnSurface:** Navigation icons that adapt to theme
- **OnPrimary:** Icons on colored buttons (white)

### Size Standards
- **24dp:** Standard feature/action icons
- **48dp:** Large onboarding icons
- **108dp:** Adaptive launcher icon

### Padding
- Feature icons: 8dp internal padding
- Onboarding icons: 24dp internal padding
- No padding needed for navigation icons

### Format
- All icons are **vector drawables** (XML format)
- Scalable to any size without quality loss
- Support dynamic theming (Material Design 3)
- Compatible with Android API 28+

---

## Implementation Notes

### How Icons Are Used

1. **Onboarding Screen:**
   ```kotlin
   binding.icon.setImageResource(item.iconRes)
   ```

2. **Dashboard Feature Cards:**
   ```kotlin
   binding.iconView.setImageResource(feature.iconRes)
   ```

3. **Buttons with Icons:**
   ```xml
   <com.google.android.material.button.MaterialButton
       app:icon="@drawable/ic_scan" />
   ```

4. **Toolbar Navigation:**
   ```xml
   <MaterialToolbar
       app:navigationIcon="@drawable/ic_back" />
   ```

### Adding New Icons

1. Create vector drawable XML in `res/drawable/`
2. Follow naming convention: `ic_[feature]_[description].xml`
3. Use Material Design 3 color attributes (e.g., `?attr/colorPrimary`)
4. Set appropriate viewportWidth and viewportHeight
5. Add icon to relevant data models (Feature, OnboardingItem)

---

## Icon Assets

All icon source files are located in:
```
app/src/main/res/
├── drawable/               # Vector drawables (all icons)
│   ├── ic_*.xml           # Feature and UI icons
│   └── indicator_*.xml    # Onboarding indicators
└── mipmap-anydpi-v26/     # Adaptive launcher icons
    ├── ic_launcher.xml
    └── ic_launcher_round.xml
```

---

## Credits

All icons designed using Material Design principles and vector graphics for optimal scalability and theme compatibility.
