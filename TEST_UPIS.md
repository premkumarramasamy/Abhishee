# Test UPI IDs and Phone Numbers

## 🧪 Use these to test fraud detection in Paytm/PhonePe

### **From Suspicious VPAs File (1707 entries loaded):**

Try entering these UPI IDs in any payment app:

```
8472954737-1@ikwik
pronob@indus
vikash485@ptaxis
8822956960-1@ikwik
8809845254-2@ybl
9591494529@kbl
ishakumari3172@indus
```

### **From Mules File (17 entries with full details):**

These have complete mule account information:

#### **UPI ID: `8822956960-1@ikwik`**
- Phone: `8822956960`
- Business: EAFATON NESSA
- Location: Khalisabhita, Assam

#### **UPI ID: `8787862353@ikwik`**
- Phone: `8787862353`
- Business: Shahanur Selun Shop
- Location: Katmail Bazar, Meghalaya

#### **UPI ID: `7002531216-1@ikwik`**
- Phone: `7002531216`
- Business: Sukitan Hotel
- Location: Goalpara, Assam

#### **UPI ID: `8967911771-1@ikwik`**
- Phone: `8967911771`
- Business: Food Meal
- Location: Haldipara, West Bengal

#### **UPI ID: `6000959391@ikwik`**
- Phone: `6000959391`
- Business: Sultan Market
- Location: Tupamari, Assam

#### **UPI ID: `8472973379@pthdfc`**
- Phone: `8472973379`
- Business: Edwize Classes & Office
- Location: Dhubri, Assam

#### **UPI ID: `9392882974@jio`**
- Phone: `9392882974`
- Business: Eswari Ladies Hostel
- Location: Guntur, Andhra Pradesh

#### **UPI ID: `8016273983@ikwik`**
- Phone: `8016273983`
- Business: SUBHADIP SHOP
- Location: Teghara, West Bengal

---

## 🎯 How to Test:

### **Method 1: Test in Paytm**

1. Open **Paytm** app
2. Go to **"UPI Transfer"** or **"Send Money"**
3. In the UPI ID field, enter: `8822956960-1@ikwik`
4. Check **Logcat** immediately

### **Method 2: Test with Phone Number**

1. Open **PhonePe** or **Paytm**
2. Go to **"Mobile Number"** transfer
3. Enter phone: `8822956960`
4. Check **Logcat** immediately

---

## 📋 Expected Logcat Output:

```
FraudDatabase: Checking UPI: 8822956960-1@ikwik
FraudDatabase: 🚨 FRAUD ALERT: Suspicious UPI detected: 8822956960-1@ikwik

TransactionMonitor: 🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨
TransactionMonitor: ⚠️  FRAUD ALERT DETECTED!
TransactionMonitor: 🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨
TransactionMonitor: App: Paytm
TransactionMonitor: Type: UPI
TransactionMonitor: Suspicious UPI ID: 8822956960-1@ikwik
TransactionMonitor:
TransactionMonitor: ⚠️  MULE ACCOUNT DETAILS:
TransactionMonitor: Name: EAFATON NESSA
TransactionMonitor: Phone: 8822956960
TransactionMonitor: UPI: 8822956960-1@ikwik
TransactionMonitor: Bank: Khalisabhita - Satsiakhamar Rd, Khalisabhita Bazar, Charaghar, Assam 783330, India
TransactionMonitor:
TransactionMonitor: 🚨 DO NOT PROCEED WITH THIS TRANSACTION!
```

---

## ✅ What You Should See:

1. **In Logcat:**
   - Fraud database loading logs
   - Sample UPIs and phones loaded
   - Real-time checking logs
   - **FRAUD ALERT** when suspicious UPI/phone detected

2. **On Device:**
   - Persistent notification with red alert
   - Phone vibrates with pattern
   - Notification shows mule account name

---

## 🐛 If Alerts Don't Appear:

1. **Check fraud database loaded:**
   ```
   Logcat filter: FraudDatabase
   Look for: "✅ Loaded 1707 suspicious UPI IDs"
   ```

2. **Check patterns are detected:**
   ```
   Look for: "Found X UPI patterns: [...]"
   ```

3. **Check each UPI is being checked:**
   ```
   Look for: "Checking UPI: xxxxx@xxx"
   ```

4. **If UPI not found:**
   ```
   Look for: "UPI not in database: xxxxx@xxx"
   This means the UPI format doesn't match Excel data
   ```

---

## 💡 Quick Test Commands:

Use these exact UPIs that are 100% in the database:

✅ `8472954737-1@ikwik`
✅ `pronob@indus`
✅ `8822956960-1@ikwik`
✅ `9591494529@kbl`

These are from the first few rows of the Suspicious VPAs file!
