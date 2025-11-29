# 🚨 Fraud Detection System - Testing Guide

## 🎯 Overview

The ABISHEE app now includes **real-time fraud detection** that monitors all financial apps for suspicious UPI IDs and phone numbers. When you enter a fraudulent UPI ID or phone number in any payment app, you'll receive an immediate alert.

---

## ✨ Key Features

### 1. **In-Memory Fraud Database**
- Loads suspicious UPI IDs and phone numbers from Excel files on app startup
- Stored in `/app/src/main/assets/`:
  - `suspicious_vpas.xlsx` - List of suspicious UPI IDs
  - `mules.xlsx` - Detailed mule account information (name, phone, UPI, bank, account)

### 2. **Real-Time Monitoring**
- Service runs continuously in the background
- Monitors 25+ financial apps (Paytm, PhonePe, Google Pay, etc.)
- Checks every screen change for UPI IDs and phone numbers
- Automatically detects patterns: `username@bank` (UPI) and 10-12 digit phone numbers

### 3. **Instant Fraud Alerts**
- **Critical Logcat alerts** with full mule details
- **Persistent notification** that won't auto-dismiss
- **Vibration pattern** to grab attention
- Shows mule account name, phone, UPI, bank details

---

## 🔧 How It Works

### **Step 1: Service Initialization**
When you enable the accessibility service, it automatically loads the fraud database:

```
TransactionMonitor: ========================================
TransactionMonitor: ✅ Transaction Monitor Service Connected!
TransactionMonitor: ========================================
FraudDatabase: ========================================
FraudDatabase: Initializing Fraud Database Manager...
FraudDatabase: ========================================
FraudDatabase: Loading Suspicious VPAs from Excel...
FraudDatabase: ✅ Loaded 150 suspicious UPI IDs
FraudDatabase: Loading Mule Details from Excel...
FraudDatabase: ✅ Loaded 75 mule records
FraudDatabase: ========================================
FraudDatabase: ✅ Fraud Database Loaded Successfully!
FraudDatabase: Total suspicious UPIs: 150
FraudDatabase: Total suspicious phones: 75
FraudDatabase: Total mule records: 75
FraudDatabase: ========================================
```

### **Step 2: Financial App Detection**
When you open a payment app (Paytm, PhonePe, etc.), the service detects it:

```
TransactionMonitor: ==== FINANCIAL APP DETECTED ====
TransactionMonitor: App: Paytm
TransactionMonitor: Package: net.one97.paytm
```

### **Step 3: Fraud Detection**
When you enter a suspicious UPI ID or phone number:

```
FraudDatabase: 🚨 FRAUD ALERT: Suspicious UPI detected: scammer@paytm

TransactionMonitor:
TransactionMonitor: 🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨
TransactionMonitor: ⚠️  FRAUD ALERT DETECTED!
TransactionMonitor: 🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨
TransactionMonitor: App: Paytm
TransactionMonitor: Type: UPI
TransactionMonitor: Suspicious UPI ID: scammer@paytm
TransactionMonitor:
TransactionMonitor: ⚠️  MULE ACCOUNT DETAILS:
TransactionMonitor: Name: Ram Kumar
TransactionMonitor: Phone: 9876543210
TransactionMonitor: UPI: scammer@paytm
TransactionMonitor: Bank: HDFC Bank
TransactionMonitor: Account: 12345678901234
TransactionMonitor:
TransactionMonitor: 🚨 DO NOT PROCEED WITH THIS TRANSACTION!
TransactionMonitor: 🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨
TransactionMonitor:
TransactionMonitor: 🚨 Fraud alert notification sent!
```

### **Step 4: User Alert**
You'll receive a **persistent notification** on your phone:

```
🚨 FRAUD ALERT - Paytm

⚠️ Suspicious UPI ID detected!
scammer@paytm

Mule Account: Ram Kumar

DO NOT PROCEED WITH THIS TRANSACTION!
```

---

## 🧪 Testing Instructions

### **Method 1: Test with Real Payment App**

1. **Open Logcat** with filter: `package:com.abishee.frauddetection`

2. **Make sure service is enabled** - You should see:
   ```
   TransactionMonitor: ✅ Transaction Monitor Service Connected!
   FraudDatabase: ✅ Fraud Database Loaded Successfully!
   ```

3. **Open Paytm** (or any payment app)

4. **Go to "Send Money" or "UPI Transfer" screen**

5. **Enter a suspicious UPI ID from the Excel file**
   - Example: Look at the `suspicious_vpas.xlsx` file for UPI IDs
   - Or `mules.xlsx` for UPI IDs with full details

6. **Check Logcat** - You should see the fraud alert

7. **Check Notification Bar** - You'll see the persistent alert

### **Method 2: Create Test Entry**

If you want to test with a specific UPI ID:

1. Open `/Users/apple/Downloads/abishee/app/src/main/assets/mules.xlsx`
2. Add a test row:
   - Column A (Name): `Test Fraudster`
   - Column B (Phone): `9999999999`
   - Column C (UPI): `testfraud@paytm`
   - Column D (Bank): `Test Bank`
   - Column E (Account): `999999999999`
3. Save the file
4. Rebuild the app in Android Studio
5. Reinstall and test with `testfraud@paytm`

---

## 📋 Logcat Filters

Use these filters to see different log types:

### **1. See Everything (Recommended)**
```
package:com.abishee.frauddetection
```

### **2. Only Fraud Alerts**
```
FraudDatabase
```

### **3. Only Transaction Monitor**
```
tag:TransactionMonitor
```

### **4. Search for Specific UPI**
```
package:com.abishee.frauddetection scammer@paytm
```

---

## 🔥 What Makes This Powerful

### **1. Background Monitoring**
- Service runs 24/7 once enabled
- No need to manually open the app
- Works across ALL financial apps

### **2. Instant Detection**
- Checks every screen change
- Pattern matching for UPI IDs: `[username]@[bank]`
- Phone number detection: 10-12 digit sequences
- Real-time fraud database lookup

### **3. Comprehensive Database**
- Loads from Excel files (easy to update)
- Supports both UPI IDs and phone numbers
- Includes mule account details (name, bank, account)
- In-memory storage for instant lookups

### **4. User-Friendly Alerts**
- Clear Logcat messages with full details
- Persistent notification (won't disappear)
- Vibration pattern to grab attention
- Shows mule account information

---

## 🎯 Expected Workflow

```
User opens Paytm
    ↓
Service detects financial app
    ↓
User enters UPI ID in payment field
    ↓
Service extracts screen text and input fields
    ↓
FraudDatabaseManager checks against in-memory database
    ↓
FRAUD DETECTED!
    ↓
Show critical Logcat alert with full details
    ↓
Show persistent notification to user
    ↓
User sees warning and cancels transaction
```

---

## 🚨 Important Notes

### **Service Must Be Enabled**
The accessibility service MUST be turned ON in Android Settings. If not enabled:
- No monitoring occurs
- No fraud detection
- No alerts

### **Excel Files Location**
The fraud data files are stored in:
```
/Users/apple/Downloads/abishee/app/src/main/assets/
- mules.xlsx
- suspicious_vpas.xlsx
```

To update the fraud list:
1. Edit the Excel files
2. Rebuild the app
3. Reinstall on device
4. The new data will be loaded on next service start

### **Supported Apps**
Currently monitors 25+ financial apps:
- PhonePe, Paytm, Google Pay
- Amazon Pay, MobiKwik, FreeCharge
- BHIM UPI
- Bank apps (SBI, ICICI, HDFC, Axis, Kotak)
- Investment apps (Zerodha, Groww, Upstox)

---

## 🐛 Troubleshooting

### **Problem: No fraud database loaded**
**Solution:**
1. Check Logcat for errors: `FraudDatabase`
2. Verify Excel files exist in `app/src/main/assets/`
3. Check file permissions
4. Try rebuilding the app

### **Problem: Fraud not detected**
**Solution:**
1. Make sure UPI ID exactly matches what's in Excel (case-insensitive)
2. Check UPI format: must contain `@` symbol
3. Phone numbers must be 10-12 digits
4. Verify service is enabled in Settings

### **Problem: Too many "Financial app detected" logs**
**Solution:**
This is normal! The service checks every screen change. The detailed logs only show when:
- Fraud is detected (full alert)
- Normal transaction activity (limited logs)

### **Problem: Notification doesn't appear**
**Solution:**
1. Grant notification permission to ABISHEE
2. Check Settings → Apps → Abishee → Notifications → Enabled
3. For fraud alerts, check if Do Not Disturb is blocking alarms

---

## 📊 Sample Test Data

Here are some example entries you can add to test:

**suspicious_vpas.xlsx:**
```
UPI ID
fraud123@paytm
scammer@phonepe
fake.user@okaxis
mule.account@oksbi
```

**mules.xlsx:**
```
Name              | Phone      | UPI                    | Bank        | Account
Ram Kumar        | 9876543210 | ram.kumar@paytm        | HDFC Bank   | 12345678901234
Vijay Singh      | 8765432109 | vijay.singh@phonepe    | SBI         | 98765432109876
Fake Account     | 7654321098 | fake.acc@okaxis        | Axis Bank   | 11223344556677
```

---

## ✅ Success Criteria

Your fraud detection is working correctly when:

1. ✅ Service loads fraud database on startup
2. ✅ Financial apps are detected when opened
3. ✅ Entering suspicious UPI triggers fraud alert
4. ✅ Logcat shows detailed mule information
5. ✅ Persistent notification appears on device
6. ✅ Phone vibrates with alert pattern

---

## 🎓 Next Steps

1. **Test with real payment app** (Paytm recommended)
2. **Add your own test entries** to the Excel files
3. **Verify notifications appear** correctly
4. **Check Logcat for fraud alerts**
5. **Confirm alerts prevent transactions**

Happy Testing! 🚀
