# FraudGuardAI - Running & Testing Guide

## 📱 Running the App in Android Studio

### Prerequisites
1. Android Studio installed (latest stable version)
2. Android device or emulator (Android 9.0 / API 28 or higher)
3. USB debugging enabled (for physical device)

---

## 🚀 Step-by-Step: Running the App

### **Step 1: Open Project in Android Studio**

1. Launch **Android Studio**
2. Click **File → Open**
3. Navigate to: `~/Downloads/abishee`
4. Click **OK**
5. Wait for Gradle sync to complete (bottom status bar)

### **Step 2: Set Up Device/Emulator**

#### **Option A: Physical Device**
1. Enable **Developer Options** on your phone:
   - Go to Settings → About Phone
   - Tap "Build Number" 7 times
2. Enable **USB Debugging**:
   - Settings → Developer Options → USB Debugging
3. Connect phone via USB
4. Accept "Allow USB Debugging" prompt on phone

#### **Option B: Emulator**
1. Click **Device Manager** (phone icon in top right)
2. Click **Create Device**
3. Select a device (e.g., Pixel 5)
4. Select a system image (API 29 or higher recommended)
5. Click **Finish**
6. Start the emulator

### **Step 3: Run the App**

1. Make sure device/emulator shows in device dropdown (top toolbar)
2. Click the **green Run button** ▶️ (or press `Shift + F10`)
3. Wait for build to complete
4. App will install and launch automatically

---

## 🔍 Viewing Logcat Logs

### **Open Logcat Window**

1. In Android Studio, click **View → Tool Windows → Logcat**
2. Or click the **Logcat** tab at the bottom of the screen

### **Filter Logs for Transaction Monitor**

Once Logcat is open, you need to filter for our service logs:

1. **Method 1: Show All App Logs (RECOMMENDED FOR DEBUGGING)**
   ```
   In the search box at top of Logcat, type:
   package:com.abishee.frauddetection
   ```
   This will show ALL logs from the app, including:
   - `DashboardActivity` - When app starts
   - `TransactionMonitorAct` - When you go to Transaction Monitor screen
   - `TransactionMonitor` - The accessibility service logs

2. **Method 2: Tag Filter (For specific component)**
   ```
   tag:TransactionMonitor
   ```
   Shows only the accessibility service logs

3. **Method 3: Show dropdown**
   - Click the dropdown next to the search box
   - Select "Show only selected application"
   - This shows all logs from FraudGuardAI

### **What Logs to Expect**

#### **When App First Starts:**
```
DashboardActivity: ========================================
DashboardActivity: DashboardActivity started
DashboardActivity: App is running successfully
DashboardActivity: ========================================
DashboardActivity: Accessibility service enabled: false
```

#### **When You Open Transaction Monitor Screen:**
```
TransactionMonitorAct: ========================================
TransactionMonitorAct: TransactionMonitorActivity started
TransactionMonitorAct: ========================================
TransactionMonitorAct: Checking accessibility service status...
TransactionMonitorAct: Expected component: com.abishee.frauddetection/com.abishee.frauddetection.service.TransactionMonitorService
TransactionMonitorAct: Enabled services: null (or list of services)
TransactionMonitorAct: Service enabled: false
TransactionMonitorAct: ❌ SERVICE IS DISABLED - You need to enable it manually!
```

#### **After You Enable the Service in Settings:**
```
TransactionMonitor: ========================================
TransactionMonitor: TransactionMonitorService onCreate() called
TransactionMonitor: Service is being created...
TransactionMonitor: ========================================
TransactionMonitor: ========================================
TransactionMonitor: ✅ Transaction Monitor Service Connected!
TransactionMonitor: ✅ Service is now ACTIVE and monitoring
TransactionMonitor: ========================================
TransactionMonitor: Notification channel created
TransactionMonitor: Ready to monitor 25 financial apps
```

#### **When You Open Paytm (Service Enabled):**
```
TransactionMonitor: ==== FINANCIAL APP DETECTED ====
TransactionMonitor: App: Paytm
TransactionMonitor: Package: net.one97.paytm
TransactionMonitor: Event: CONTENT_CHANGED
TransactionMonitor: Screen Content:
TransactionMonitor:   → Pay
TransactionMonitor:   → Enter Amount
TransactionMonitor:   → ₹
TransactionMonitor: Input Fields Found:
TransactionMonitor:   → 500
TransactionMonitor: Transaction detected in Paytm!
```

### **Debugging: No Logs Appearing?**

Follow these steps in order:

#### **Step 1: Verify App is Running**
1. Filter Logcat with: `package:com.abishee.frauddetection`
2. You should see `DashboardActivity` logs when the app starts
3. **If you see NO logs at all:**
   - Check device dropdown in Android Studio (top toolbar)
   - Make sure your device/emulator is selected
   - Try restarting the app

#### **Step 2: Check if Service is Enabled**
1. Open Transaction Monitor screen in the app
2. Look for these logs in Logcat:
   ```
   TransactionMonitorAct: Service enabled: false
   ```
3. **If it says `false`:** The service is NOT enabled yet
   - Follow the instructions below to enable it manually

#### **Step 3: Enable the Service**
1. In the app, tap "Open Accessibility Settings"
2. OR manually go to: Settings → Accessibility → FraudGuardAI
3. Toggle the service ON
4. Accept the warning prompt
5. Go back to the app

#### **Step 4: Verify Service Started**
1. After enabling, you should immediately see in Logcat:
   ```
   TransactionMonitor: ✅ Transaction Monitor Service Connected!
   ```
2. **If you DON'T see this:**
   - Try restarting the app
   - Try turning the service OFF and ON again in Settings
   - Check next troubleshooting section

---

## ⚠️ IMPORTANT: Accessibility Permissions

### **Why No Automatic Prompt?**

Unlike regular permissions (Camera, Location), **Accessibility Services CANNOT show automatic prompts**. This is an Android security feature.

**You MUST manually enable it in Android Settings.**

---

## 🔧 Enabling Accessibility Service (Step-by-Step)

### **IMPORTANT: Accessibility Service Prompt**

When you first reach the Dashboard, you'll see a **dialog prompt**:
```
Enable Transaction Monitor

To monitor transactions in real-time, you need to enable
the Accessibility Service.

Would you like to enable it now?

[Enable Now]  [Later]
```

**Tap "Enable Now"** to go directly to the Transaction Monitor screen.

### **Method 1: From the App** ✅ RECOMMENDED

1. **Run the app** in Android Studio
2. Complete onboarding (splash → onboarding → permissions → dashboard)
3. **A dialog will appear** asking to enable Transaction Monitor
   - Tap **"Enable Now"** (goes directly to Transaction Monitor screen)
   - OR tap the **"Transaction Monitor"** card on Dashboard manually
4. Tap the **"Open Accessibility Settings"** button
5. In Android Settings, find **"FraudGuardAI"** in the list
6. **Toggle it ON**
7. Read the warning, tap **"Allow"** or **"OK"**
8. **IMMEDIATELY check Logcat** - You should see:
   ```
   TransactionMonitor: ✅ Transaction Monitor Service Connected!
   ```

### **Method 2: Manual Navigation**

If the button doesn't work:

1. Open **Settings** on your device/emulator
2. Navigate to:
   - **Settings → Accessibility → Installed Services → FraudGuardAI**

   OR

   - **Settings → Accessibility → FraudGuardAI**

3. **Toggle the service ON**
4. Confirm when prompted

### **Emulator-Specific Steps**

For Android Emulator:

1. Click the **three dots** (⋮) on emulator sidebar
2. Click **Settings**
3. Go to **Accessibility**
4. Find **FraudGuardAI**
5. Toggle ON

---

## ✅ Verifying the Service is Enabled

### **Check in the App**

1. Open Transaction Monitor screen
2. Look at **"Monitoring Status"**
3. Should show:
   - ✅ Green indicator
   - ✅ "Service Enabled"

### **Check in Logcat**

After enabling, you should see:
```
TransactionMonitor: Transaction Monitor Service Connected!
TransactionMonitor: Notification channel created
```

---

## 🧪 Testing Transaction Detection

### **Test with Paytm (or any UPI app)**

1. **Enable the service** (follow steps above)
2. **Keep Logcat open** with filter: `tag:TransactionMonitor`
3. **Open Paytm** (or PhonePe, Google Pay)
4. **Watch Logcat** - You should see:
   ```
   TransactionMonitor: ==== FINANCIAL APP DETECTED ====
   TransactionMonitor: App: Paytm
   ```
5. **Enter amount** in any input field
6. **Check Logcat** for:
   ```
   TransactionMonitor: Input Fields Found:
   TransactionMonitor:   → 500
   TransactionMonitor: Transaction detected in Paytm!
   ```
7. **Check notifications** - You should see a system notification

---

## 🐛 Troubleshooting

### **Problem: App won't install**

**Solution:**
1. Clean project: **Build → Clean Project**
2. Rebuild: **Build → Rebuild Project**
3. Try again

### **Problem: "Default Activity not found"**

**Solution:**
1. **File → Invalidate Caches...**
2. Check ✅ "Clear file system cache and Local History"
3. Click **"Invalidate and Restart"**

### **Problem: Service not showing in Accessibility Settings**

**Solution:**
1. Make sure app is installed
2. Restart the device/emulator
3. Check AndroidManifest has the service declared
4. Rebuild the app

### **Problem: No logs appearing**

**Solution:**

**First, verify the app is running:**
1. Use Logcat filter: `package:com.abishee.frauddetection` (NOT just `tag:TransactionMonitor`)
2. You should see `DashboardActivity: App is running successfully`
3. If you see NOTHING, your Logcat filter or device selection is wrong

**If app logs appear but NO TransactionMonitor logs:**
1. The service is NOT enabled yet
2. Go to Transaction Monitor screen in the app
3. Look for: `TransactionMonitorAct: Service enabled: false`
4. If false, you need to enable it in Settings (follow steps above)
5. After enabling, you'll see: `TransactionMonitor: ✅ Transaction Monitor Service Connected!`

**If still no logs after enabling:**
1. Make sure you're running in Debug mode (not Release)
2. Try restarting the app completely
3. Try toggling the service OFF and ON in Settings
4. Check the device/emulator settings for accessibility services

### **Problem: Logs show but no notifications**

**Solution:**
1. Grant notification permission:
   - Settings → Apps → FraudGuardAI → Permissions → Notifications → Allow
2. Check notification settings:
   - Settings → Apps → FraudGuardAI → Notifications → Make sure enabled
3. For emulator: Check "Show notifications" is enabled

### **Problem: Service keeps turning off**

**Solution:**
1. Disable battery optimization:
   - Settings → Apps → FraudGuardAI → Battery → Unrestricted
2. Enable autostart (on some phones):
   - Settings → Apps → FraudGuardAI → Autostart → Enable

---

## 📊 Understanding the Logs

### **Log Levels**

- **D** (Debug) - Normal operation logs
- **I** (Info) - Important events
- **W** (Warning) - Potential issues
- **E** (Error) - Errors occurred

### **Key Log Tags**

- `TransactionMonitor` - Main service logs
- `FraudGuardAI` - General app logs

### **Important Log Messages**

| Message | Meaning |
|---------|---------|
| `Service Connected!` | Service started successfully |
| `Notification channel created` | Ready to show notifications |
| `FINANCIAL APP DETECTED` | Detected a payment app opened |
| `Input Fields Found` | Found amount or data entry |
| `Transaction detected` | Will show notification |

---

## 🎯 Complete Testing Workflow

### **Full End-to-End Test**

1. **Launch app in Android Studio** (Run button)
2. **Complete onboarding flow**
3. **Open Logcat** → Filter: `tag:TransactionMonitor`
4. **Go to Transaction Monitor** (from dashboard)
5. **Enable service** → Open Accessibility Settings → Toggle ON
6. **Verify in app** → Status should be green "Service Enabled"
7. **Check Logcat** → Should see "Service Connected!"
8. **Open Paytm** (or any payment app)
9. **Watch Logcat** → Should see "FINANCIAL APP DETECTED"
10. **Enter amount** in Paytm
11. **Check Logcat** → Should see "Transaction detected"
12. **Check notification bar** → Should see "Paytm Transaction Detected"

---

## 📱 Tested Payment Apps

The service monitors these apps:

✅ **Working/Tested:**
- Paytm (`net.one97.paytm`)
- PhonePe (`com.phonepe.app`)
- Google Pay (`com.google.android.apps.nbu.paisa.user`)
- Amazon Pay
- BHIM UPI

✅ **Should Work (untested):**
- MobiKwik
- FreeCharge
- Banking apps (SBI, ICICI, HDFC, Axis, Kotak)

---

## 🔐 Privacy & Security Notes

**What the service does:**
- ✅ Monitors payment app screens
- ✅ Detects transaction activity
- ✅ Shows local notifications
- ✅ Logs to Logcat (for debugging)

**What the service DOES NOT do:**
- ❌ Send data to internet
- ❌ Store transaction details
- ❌ Capture passwords or OTPs
- ❌ Modify app behavior

---

## 💡 Pro Tips

1. **Keep Logcat running** - Filter by tag for cleaner logs
2. **Test on real device** - Emulators may behave differently
3. **Install payment apps** - Paytm, PhonePe for testing
4. **Check battery settings** - Prevent service from being killed
5. **Use Debug build** - Logs are more verbose

---

## 📞 Quick Reference

### **Run App**
`Shift + F10` or Click ▶️

### **Open Logcat**
`Alt + 6` (Windows/Linux) or `Cmd + 6` (Mac)

### **Rebuild Project**
`Ctrl + Shift + F9` (Windows/Linux) or `Cmd + Shift + F9` (Mac)

### **Logcat Filter**
```
tag:TransactionMonitor
```

---

## 🎓 Next Steps

1. Run the app following this guide
2. Enable the accessibility service
3. Test with payment apps
4. Monitor Logcat for transaction events
5. Verify notifications appear

Happy Testing! 🚀
