# 🔧 Call Screening - Troubleshooting Guide

## Understanding Call States

Your logs show this sequence:
```
RINGING → IDLE
```

This means the call was **rejected or missed** without being answered.

### Expected Flow for Call Screening to Start:
```
RINGING → OFFHOOK → [Service Starts] → IDLE
```

## Why Service Didn't Start

The logs show:
```
Phone state: RINGING, Number: null
Incoming call from: null
Phone state: IDLE, Number: null
```

**What Happened:**
1. ✅ Call was detected (RINGING)
2. ❌ Call was NOT answered (no OFFHOOK state)
3. ✅ Call ended/rejected (IDLE)

**Result:** Service never started because call was never answered.

---

## How to Properly Test

### ✅ CORRECT Testing Steps:

1. **Make a call to your test device**
2. **Wait for phone to ring** (RINGING state)
3. **ANSWER the call** (this triggers OFFHOOK state)
4. **Speak trigger phrases** (service is now listening)
5. **Hang up** (IDLE state, service stops)

### ❌ INCORRECT Testing (Won't Work):

1. Make a call
2. Let it ring
3. **Don't answer / Reject call**
4. Service never starts ❌

---

## Testing Checklist

### Before Making Test Call:

- [ ] Call Screening is enabled in app
- [ ] All permissions granted (Phone, Microphone, Notifications)
- [ ] Test device has internet connection
- [ ] Google Speech Services installed
- [ ] Device not in Silent/DND mode (for alert testing)

### During Test Call:

1. [ ] Make call to test device
2. [ ] Device shows incoming call screen
3. [ ] **ANSWER THE CALL** ← Most important!
4. [ ] Look for notification: "Call Screening Active"
5. [ ] Say trigger phrase clearly: "download anydesk"
6. [ ] Wait 2-3 seconds
7. [ ] Check for scam alert notification

### After Test Call:

- [ ] Hang up call
- [ ] Service stops
- [ ] Check statistics updated (Calls Monitored count increased)

---

## Understanding the Logs

### What to Look For:

**Good Flow (Service Works):**
```
CallScreeningReceiver: Phone state changed: RINGING
CallScreeningReceiver: Incoming call detected (ringing)
CallScreeningReceiver: Phone state changed: OFFHOOK  ← KEY!
CallScreeningReceiver: Call is now active (answered)
CallScreeningReceiver: Starting call screening for: Unknown
CallScreeningService: CallScreeningService created
CallScreeningService: Starting call screening for Unknown
CallScreeningService: Creating speech recognizer...
CallScreeningService: Speech recognizer initialized successfully
CallScreeningService: Started listening
CallScreeningService: Call screening started successfully
```

**What You Currently See (Call Not Answered):**
```
CallScreeningReceiver: Phone state changed: RINGING
CallScreeningReceiver: Incoming call detected (ringing)
CallScreeningReceiver: Phone state changed: IDLE  ← Missed OFFHOOK!
CallScreeningReceiver: Call rejected/missed (never went to OFFHOOK)
```

---

## Why Phone Number is "null"

**Android Privacy Restrictions:**

Starting from Android 9 (API 28), phone numbers in call broadcasts are restricted due to privacy:
- ❌ Can't get incoming caller number from broadcast
- ✅ Service still works (uses "Unknown" as placeholder)
- ✅ Scam detection works regardless of caller ID

**This is Normal:** The service uses "Unknown" when number is not available.

---

## Common Test Scenarios

### Scenario 1: Incoming Call - Answered
```
RINGING → OFFHOOK → [Service Active] → IDLE
Result: ✅ Service works, alerts will show
```

### Scenario 2: Incoming Call - Rejected
```
RINGING → IDLE
Result: ❌ Service never starts (expected behavior)
```

### Scenario 3: Incoming Call - Missed
```
RINGING → IDLE
Result: ❌ Service never starts (expected behavior)
```

### Scenario 4: Outgoing Call
```
OFFHOOK → [Service Active] → IDLE
Result: ✅ Service works (monitors outgoing calls too)
```

---

## Step-by-Step Test Instructions

### Test 1: Basic Service Start

**Goal:** Verify service starts when call is answered

1. Open app, enable Call Screening
2. Make a call to your device from another phone
3. **ANSWER the call**
4. Pull down notification shade
5. Look for: "Call Screening Active - Listening to call..."

**Expected Result:**
- ✅ Persistent notification shows "Call Screening Active"
- ✅ Log shows "Call screening started successfully"

**If Not Working:**
- Check permissions granted
- Check internet connection
- View logs: `adb logcat CallScreeningService:D *:S`

---

### Test 2: Trigger Phrase Detection

**Goal:** Verify scam pattern detection works

1. Complete Test 1 (service running)
2. Speaker says: "Please download AnyDesk"
3. Wait 2-3 seconds
4. Pull down notification shade

**Expected Result:**
- ✅ New notification: "⚠️ SCAM ALERT: Screen Sharing Request"
- ✅ Notification has explanation and recommendation
- ✅ Phone vibrates

**If Not Working:**
- Speak clearly and loudly
- Check microphone working (test with voice recorder)
- Speak in English (en-IN model)
- Check internet connection (needed for speech recognition)

---

### Test 3: Multiple Patterns

**Goal:** Test different scam types

**During Same Call, Say Each:**
1. "Share your OTP" → Expect: OTP Request Alert
2. "Scan this QR code" → Expect: QR Scam Alert
3. "I'm calling from RBI" → Expect: Impersonation Alert

**Expected Result:**
- ✅ Multiple notifications for different patterns
- ✅ Each has unique alert type and color

---

### Test 4: Statistics Update

**Goal:** Verify stats tracking

1. Note current stats (Calls Monitored count)
2. Make and answer a test call
3. Hang up
4. Return to Call Screening activity

**Expected Result:**
- ✅ "Calls Monitored" count increased by 1
- ✅ If alert triggered: "Alerts Triggered" increased

---

## Debugging Commands

### Check Service Status:
```bash
# See if service is running
adb shell dumpsys activity services | grep CallScreeningService

# If service is running, you'll see:
# ServiceRecord{...CallScreeningService}
```

### Monitor Real-Time Logs:
```bash
# All call screening logs
adb logcat CallScreeningReceiver:D CallScreeningService:D CallScamAnalyzer:D *:S

# Just errors
adb logcat CallScreeningService:E CallScreeningReceiver:E *:S
```

### Check Permissions:
```bash
# See all app permissions
adb shell dumpsys package com.abishee.frauddetection | grep permission

# Should show:
# android.permission.RECORD_AUDIO: granted=true
# android.permission.READ_PHONE_STATE: granted=true
```

### Force Stop and Restart:
```bash
# Stop app
adb shell am force-stop com.abishee.frauddetection

# Start app
adb shell am start -n com.abishee.frauddetection/.ui.SplashActivity
```

---

## Quick Diagnostic

**Run this to see current state:**
```bash
# Check everything at once
adb logcat -d | grep -E "CallScreening|PHONE_STATE"
```

**Look for:**
- `RINGING` → Call incoming
- `OFFHOOK` → Call answered (service should start)
- `IDLE` → Call ended (service should stop)

---

## Important Notes

### Why OFFHOOK is Critical:

**OFFHOOK State Means:**
- ✅ Call is connected and active
- ✅ Microphone is accessible
- ✅ Audio can be captured
- ✅ Speech recognition can work

**Without OFFHOOK:**
- ❌ Call not answered
- ❌ No audio to capture
- ❌ Service won't start (by design)

### This is Expected Behavior:

The service **intentionally** only starts when call is answered (OFFHOOK), because:
1. No point monitoring calls that aren't answered
2. Can't access audio until call is connected
3. Saves battery and resources

---

## Next Test Steps

1. **Answer the call** when testing (don't reject/miss)
2. Look for "Call Screening Active" notification
3. Speak trigger phrases clearly
4. Wait for alerts to appear
5. Check statistics after hanging up

**The key is: You MUST answer the call for the service to start!**

---

## Success Criteria

✅ **Service is Working If:**
1. Notification shows "Call Screening Active" when call answered
2. Speaking trigger phrases generates alerts
3. Statistics update after call ends
4. Logs show OFFHOOK state

❌ **Service Won't Start If:**
1. Call not answered (stays in RINGING → IDLE)
2. Permissions not granted
3. Device doesn't support speech recognition

---

## Final Notes

Your current logs show:
```
RINGING → IDLE (no OFFHOOK)
```

**This means:** Call was never answered, so service correctly didn't start.

**Solution:** Answer the call in your next test! 📞

When you answer the call, you should see:
```
RINGING → OFFHOOK → "Call Screening Active" notification appears
```

Then the service will be actively listening for scam patterns! 🎯
