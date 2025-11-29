# Call Screening - Permission Handling Improvements

## Problem Summary

The CallScreeningService was crashing when started because the RECORD_AUDIO permission was not granted at runtime, even though it was declared in the manifest and requested in the activity.

### Root Cause

The previous implementation had a timing issue:
1. User opens CallScreeningActivity
2. User toggles call screening ON
3. Permission dialog is shown but user might dismiss it or partially grant permissions
4. Toggle stays ON even if permissions were not granted
5. Call comes in → User answers → Service tries to start
6. `startForeground()` fails with SecurityException because RECORD_AUDIO not granted
7. Service crashes (now fixed with try-catch, but feature still doesn't work)

---

## Solution Implemented

### 1. Added Permission Check Helper Method

Created `hasAllRequiredPermissions()` to check all required permissions:
- READ_PHONE_STATE
- RECORD_AUDIO
- READ_CALL_LOG
- POST_NOTIFICATIONS (Android 13+)

**Location:** `CallScreeningActivity.kt:160-182`

```kotlin
private fun hasAllRequiredPermissions(): Boolean {
    val phoneStateGranted = ContextCompat.checkSelfPermission(
        this, Manifest.permission.READ_PHONE_STATE
    ) == PackageManager.PERMISSION_GRANTED

    val recordAudioGranted = ContextCompat.checkSelfPermission(
        this, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val callLogGranted = ContextCompat.checkSelfPermission(
        this, Manifest.permission.READ_CALL_LOG
    ) == PackageManager.PERMISSION_GRANTED

    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true // Not required on older versions
    }

    return phoneStateGranted && recordAudioGranted && callLogGranted && notificationsGranted
}
```

---

### 2. Improved Toggle Behavior

Updated `setupUI()` to enforce permission requirements:

**Before:**
- Toggle could be enabled even without permissions
- Permission request only shown after toggle was already ON

**After:**
- Toggle checks permissions BEFORE allowing enable
- If user tries to enable without permissions, toggle stays OFF and permission dialog shows
- Toggle only turns ON after all permissions are granted

**Location:** `CallScreeningActivity.kt:85-114`

```kotlin
binding.switchEnableScreening.setOnCheckedChangeListener { _, isChecked ->
    if (isChecked) {
        // Check permissions before enabling
        if (!hasAllRequiredPermissions()) {
            // Prevent toggle from changing
            binding.switchEnableScreening.isChecked = false
            checkPermissions()
            return@setOnCheckedChangeListener
        }
    }

    prefs.edit().putBoolean(KEY_SCREENING_ENABLED, isChecked).apply()
    updateStatusUI(isChecked)
}
```

---

### 3. Enhanced Permission Request Dialog

Improved `checkPermissions()` to better handle user actions:

**Changes:**
- Dialog is now non-cancelable (must choose Grant or Cancel)
- If user clicks Cancel, toggle is explicitly set to OFF
- If all permissions already granted, toggle automatically turns ON
- Cancel button shows feedback that toggle will stay OFF

**Location:** `CallScreeningActivity.kt:184-234`

```kotlin
if (permissions.isNotEmpty()) {
    MaterialAlertDialogBuilder(this)
        .setTitle("Permissions Required")
        .setMessage("Call screening requires:\n\n• Phone state access (to detect calls)\n• Microphone access (to listen during calls)\n• Call log access (for analysis)\n• Notifications (for alerts)\n\nThese permissions are only used during active calls for scam detection.")
        .setPositiveButton("Grant") { _, _ ->
            ActivityCompat.requestPermissions(
                this,
                permissions.toTypedArray(),
                REQUEST_PERMISSIONS
            )
        }
        .setNegativeButton("Cancel") { _, _ ->
            // User canceled, keep toggle off
            binding.switchEnableScreening.isChecked = false
        }
        .setCancelable(false)
        .show()
}
```

---

### 4. Improved Permission Result Handling

Enhanced `onRequestPermissionsResult()` to provide better feedback:

**New Features:**
- If all permissions granted → Toggle turns ON automatically
- If any permissions denied → Shows which specific permissions were denied
- Offers "Try Again" button to re-request permissions
- Prevents enabling feature until all permissions granted

**Location:** `CallScreeningActivity.kt:236-275`

```kotlin
if (allGranted) {
    // All permissions granted, enable the feature
    Log.d(TAG, "All permissions granted by user")
    binding.switchEnableScreening.isChecked = true
    val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
    prefs.edit().putBoolean(KEY_SCREENING_ENABLED, true).apply()
    updateStatusUI(true)
} else {
    // Some permissions denied
    val deniedPermissions = permissions.filterIndexed { index, _ ->
        grantResults[index] != PackageManager.PERMISSION_GRANTED
    }

    MaterialAlertDialogBuilder(this)
        .setTitle("Permissions Required")
        .setMessage("Call screening requires all permissions to work properly.\n\nDenied permissions:\n${deniedPermissions.joinToString("\n") { "• ${it.substringAfterLast(".")}" }}\n\nYou can grant them later from Settings.")
        .setPositiveButton("Try Again") { _, _ ->
            checkPermissions()
        }
        .setNegativeButton("Cancel") { _, _ ->
            binding.switchEnableScreening.isChecked = false
        }
        .show()

    binding.switchEnableScreening.isChecked = false
}
```

---

### 5. Added Runtime Permission Monitoring

Added `onResume()` override to detect permission changes:

**Why Important:**
User might:
- Grant permissions initially
- Leave app and go to Android Settings
- Revoke RECORD_AUDIO permission
- Return to app

Without this check, toggle would still show ON even though feature can't work.

**Solution:**
When activity resumes, check if permissions were revoked and automatically disable feature with explanation.

**Location:** `CallScreeningActivity.kt:277-296`

```kotlin
override fun onResume() {
    super.onResume()
    // Re-check permissions when activity resumes (user might have changed them in Settings)
    val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
    val isEnabled = prefs.getBoolean(KEY_SCREENING_ENABLED, false)

    if (isEnabled && !hasAllRequiredPermissions()) {
        // Permissions were revoked, disable the feature
        Log.w(TAG, "Permissions revoked, disabling call screening")
        prefs.edit().putBoolean(KEY_SCREENING_ENABLED, false).apply()
        binding.switchEnableScreening.isChecked = false
        updateStatusUI(false)

        MaterialAlertDialogBuilder(this)
            .setTitle("Permissions Revoked")
            .setMessage("Call screening has been disabled because required permissions were revoked.\n\nEnable the toggle again to grant permissions.")
            .setPositiveButton("OK", null)
            .show()
    }
}
```

---

### 6. Updated Status UI

Enhanced `updateStatusUI()` to show permission status:

**Location:** `CallScreeningActivity.kt:131-146`

```kotlin
private fun updateStatusUI(isEnabled: Boolean) {
    if (isEnabled) {
        val hasAllPermissions = hasAllRequiredPermissions()
        if (hasAllPermissions) {
            binding.textStatusTitle.text = "Call Screening Active"
            binding.textStatusDescription.text = "AI is monitoring your calls for scams"
        } else {
            // Enabled but missing permissions (shouldn't happen with new logic)
            binding.textStatusTitle.text = "Permissions Required"
            binding.textStatusDescription.text = "Grant all permissions to enable call screening"
        }
    } else {
        binding.textStatusTitle.text = "Call Screening Disabled"
        binding.textStatusDescription.text = "Enable to protect against scam calls"
    }
}
```

---

### 7. Service-Side Error Handling

Previously fixed in `CallScreeningService.kt` to handle permission errors gracefully:

**Location:** `CallScreeningService.kt:56-73`

```kotlin
override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
        ACTION_START_SCREENING -> {
            val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: "Unknown"
            val callId = intent.getStringExtra(EXTRA_CALL_ID) ?: UUID.randomUUID().toString()

            try {
                startForeground(NOTIFICATION_ID, createNotification("Monitoring call..."))
                Log.d(TAG, "Started as foreground service")
                startCallScreening(callId, phoneNumber)
            } catch (e: SecurityException) {
                Log.e(TAG, "Cannot start foreground service - permissions not granted", e)
                stopSelf()
            } catch (e: Exception) {
                Log.e(TAG, "Error starting call screening", e)
                stopSelf()
            }
        }
    }
    return START_STICKY
}
```

---

## User Experience Flow (After Fix)

### Scenario 1: First Time User

1. User opens CallScreeningActivity
2. Toggle is OFF by default
3. User taps toggle to enable
4. **Permission dialog appears immediately** (can't cancel)
5. User grants all permissions
6. **Toggle automatically turns ON**
7. Status shows: "Call Screening Active - AI is monitoring your calls"
8. Feature is now ready to work

### Scenario 2: User Denies Permissions

1. User taps toggle to enable
2. Permission dialog appears
3. User denies RECORD_AUDIO permission
4. **Toggle automatically returns to OFF**
5. Dialog shows: "Permissions Required - Denied permissions: • RECORD_AUDIO"
6. User can click "Try Again" to re-request
7. Status shows: "Call Screening Disabled"

### Scenario 3: User Revokes Permissions Later

1. Call screening is enabled and working
2. User leaves app → Goes to Android Settings
3. User revokes RECORD_AUDIO permission
4. User returns to app
5. **onResume() detects permission change**
6. Toggle automatically turns OFF
7. Dialog shows: "Permissions Revoked - Call screening has been disabled"
8. Status updates to: "Call Screening Disabled"

### Scenario 4: User Tries to Enable Without Permissions

1. Call screening disabled, permissions not granted
2. User taps toggle
3. **Toggle doesn't turn ON yet**
4. Permission dialog appears
5. User must grant all permissions for toggle to turn ON
6. If permissions denied, toggle stays OFF

---

## Technical Benefits

### 1. **No More Crashes**
Service has try-catch to prevent SecurityException crashes

### 2. **Enforced Permission Requirements**
Toggle can only be ON when all permissions are granted

### 3. **Clear User Feedback**
User knows exactly which permissions are missing and why they're needed

### 4. **Automatic Detection**
System automatically detects if permissions are revoked and disables feature

### 5. **Persistent State Management**
SharedPreferences ensure correct state even after app restart

### 6. **Better UX**
- Can't enable feature without permissions
- Clear error messages
- "Try Again" option for denied permissions
- Automatic re-checking on activity resume

---

## Testing Instructions

### Test 1: Enable Call Screening (Happy Path)

1. Open app → Go to Call Screening
2. Tap toggle to enable
3. **Verify:** Permission dialog appears
4. Grant all permissions
5. **Verify:** Toggle turns ON automatically
6. **Verify:** Status shows "Call Screening Active"
7. Make a test call and answer it
8. **Verify:** Service starts without crashing
9. **Verify:** Notification shows "Call Screening Active"

**Expected Result:** ✅ Feature works, no crashes

---

### Test 2: Deny Permissions

1. Open app → Go to Call Screening
2. Tap toggle to enable
3. Permission dialog appears
4. Deny RECORD_AUDIO permission
5. **Verify:** Toggle returns to OFF
6. **Verify:** Dialog shows denied permission
7. **Verify:** Status shows "Call Screening Disabled"

**Expected Result:** ✅ Toggle stays OFF, clear feedback

---

### Test 3: Revoke Permissions

1. Enable call screening (grant all permissions)
2. **Verify:** Toggle is ON
3. Leave app → Go to Android Settings → Apps → FraudGuardAI → Permissions
4. Revoke RECORD_AUDIO permission
5. Return to app
6. **Verify:** Dialog appears "Permissions Revoked"
7. **Verify:** Toggle is now OFF
8. **Verify:** Status shows "Call Screening Disabled"

**Expected Result:** ✅ Feature automatically disabled

---

### Test 4: Partial Permissions

1. Tap toggle to enable
2. Grant PHONE permission but deny MICROPHONE
3. **Verify:** Toggle stays OFF
4. **Verify:** Dialog shows "Denied permissions: • RECORD_AUDIO"
5. Tap "Try Again"
6. **Verify:** Permission dialog appears again
7. Grant all permissions
8. **Verify:** Toggle turns ON

**Expected Result:** ✅ Requires all permissions

---

### Test 5: Service Start with Permissions

1. Enable call screening (all permissions granted)
2. Make a call to test device
3. **Answer the call** (important!)
4. Check logcat:
   ```
   Phone state changed: OFFHOOK
   Call is now active (answered)
   Starting call screening for: Unknown
   Started call screening service
   CallScreeningService created
   Started as foreground service ← Should see this!
   Call screening started successfully
   ```
5. **Verify:** No SecurityException
6. **Verify:** Notification shows "Call Screening Active - Listening to call..."

**Expected Result:** ✅ Service starts successfully

---

## Build Status

✅ **Build Successful**

```
BUILD SUCCESSFUL in 2s
35 actionable tasks: 10 executed, 25 up-to-date
```

**Warnings (non-critical):**
- Unused variables in broadcast receiver (doesn't affect functionality)
- Unused parameter in dialog method (doesn't affect functionality)

---

## Summary

The permission handling improvements ensure that:

1. ✅ **Feature can't be enabled without all required permissions**
2. ✅ **No crashes when service starts**
3. ✅ **Clear feedback to user about permission status**
4. ✅ **Automatic detection of permission changes**
5. ✅ **Persistent and correct toggle state**
6. ✅ **Better user experience with retry options**

The call screening feature is now ready for proper testing with all permissions properly managed!

---

## Next Steps for User

To test the complete flow:

1. **Build and install the updated app**
2. **Open Call Screening screen**
3. **Enable the toggle** → Grant all permissions when prompted
4. **Make a test call** to your device from another phone
5. **ANSWER THE CALL** (important - don't reject!)
6. **Speak trigger phrases**: "Please download AnyDesk", "Share your OTP", etc.
7. **Check for scam alerts** in notifications
8. **Verify statistics update** after hanging up

The permission improvements ensure the feature will work reliably! 🎯
