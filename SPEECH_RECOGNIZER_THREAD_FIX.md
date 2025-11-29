# Speech Recognizer Thread Fix

## Bug Report

### Error Message
```
java.lang.RuntimeException: SpeechRecognizer should be used only from the application's main thread
    at android.speech.SpeechRecognizerImpl.checkIsCalledFromMainThread(SpeechRecognizerImpl.java:290)
    at android.speech.SpeechRecognizerImpl.startListening(SpeechRecognizerImpl.java:181)
    at com.abishee.frauddetection.service.CallScreeningService.startListening(CallScreeningService.kt:227)
    at com.abishee.frauddetection.service.CallScreeningService$initializeSpeechRecognizer$1$1$onError$1.invokeSuspend(CallScreeningService.kt:170)
```

### Root Cause

Android's `SpeechRecognizer` API has a strict requirement: **all operations must be performed on the main thread (UI thread)**. This includes:
- Creating the SpeechRecognizer
- Starting listening
- Stopping listening
- Destroying the instance

The error occurred because the `onError()` callback was using a coroutine with `Dispatchers.Default` (background thread) to retry speech recognition after a delay:

```kotlin
override fun onError(error: Int) {
    Log.e(TAG, "Speech recognition error: $error")
    isListening = false

    // ❌ This runs on background thread!
    serviceScope.launch {
        delay(1000)
        startListening()  // ❌ Crashes because not on main thread
    }
}
```

---

## Solution Implemented

### 1. Added Main Thread Handler

Added a `Handler` tied to the main looper for posting operations to the main thread:

**Location:** `CallScreeningService.kt:42-43`

```kotlin
// Handler for main thread operations (required for SpeechRecognizer)
private val mainHandler = Handler(Looper.getMainLooper())
```

**Imports Added:**
```kotlin
import android.os.Handler
import android.os.Looper
```

---

### 2. Fixed Error Retry Logic

Changed the error retry logic to use `Handler.postDelayed()` instead of coroutines:

**Location:** `CallScreeningService.kt:167-179`

**Before (Crashes):**
```kotlin
override fun onError(error: Int) {
    Log.e(TAG, "Speech recognition error: $error")
    isListening = false

    if (currentCallSession != null) {
        serviceScope.launch {  // ❌ Background thread
            delay(1000)
            startListening()   // ❌ Crashes
        }
    }
}
```

**After (Fixed):**
```kotlin
override fun onError(error: Int) {
    Log.e(TAG, "Speech recognition error: $error")
    isListening = false

    // Retry after delay on main thread (SpeechRecognizer requires main thread)
    if (currentCallSession != null) {
        mainHandler.postDelayed({  // ✅ Main thread
            if (currentCallSession != null) {
                startListening()   // ✅ Works
            }
        }, 1000)
    }
}
```

---

### 3. Added Thread Safety to startListening()

Added automatic thread switching to ensure `startListening()` always runs on the main thread, regardless of where it's called from:

**Location:** `CallScreeningService.kt:216-245`

```kotlin
/**
 * Start listening to audio
 * MUST be called from main thread (SpeechRecognizer requirement)
 */
private fun startListening() {
    // Ensure we're on the main thread
    if (Looper.myLooper() != Looper.getMainLooper()) {
        mainHandler.post { startListening() }
        return
    }

    if (isListening) {
        Log.d(TAG, "Already listening")
        return
    }

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN") // Indian English
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    try {
        speechRecognizer?.startListening(intent)
        Log.d(TAG, "Started listening")
    } catch (e: Exception) {
        Log.e(TAG, "Error starting speech recognition", e)
    }
}
```

**How it Works:**
1. Check if current thread is main thread using `Looper.myLooper() != Looper.getMainLooper()`
2. If not on main thread → Post the call to main thread and return
3. If on main thread → Continue with normal execution

This makes the method thread-safe and prevents crashes regardless of where it's called from.

---

### 4. Fixed Speech Recognizer Cleanup

Updated `stopCallScreening()` to destroy the SpeechRecognizer on the main thread:

**Location:** `CallScreeningService.kt:397-412`

**Before:**
```kotlin
private fun stopCallScreening() {
    Log.d(TAG, "Stopping call screening")
    isListening = false

    // Stop speech recognizer
    try {
        speechRecognizer?.stopListening()  // Could be called from any thread
        speechRecognizer?.destroy()
        speechRecognizer = null
    } catch (e: Exception) {
        Log.e(TAG, "Error stopping speech recognizer", e)
    }
}
```

**After:**
```kotlin
private fun stopCallScreening() {
    Log.d(TAG, "Stopping call screening")
    isListening = false

    // Stop speech recognizer on main thread
    mainHandler.post {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
            speechRecognizer = null
            Log.d(TAG, "Speech recognizer stopped and destroyed")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping speech recognizer", e)
        }
    }

    // ... rest of method
}
```

---

## Why These Changes Work

### Android Threading Model

Android UI components (including SpeechRecognizer) must run on the **main thread (UI thread)**. This is because:

1. **UI Thread Safety:** The main thread is the only thread that can safely update UI components
2. **Event Loop:** Android's event loop runs on the main thread
3. **Callbacks:** Many Android callbacks are designed to run on the main thread
4. **Native Code:** SpeechRecognizer uses native code that expects main thread context

### Handler vs Coroutines

**Why Handler?**
- `Handler` is specifically designed for thread-to-thread communication
- `Handler(Looper.getMainLooper())` guarantees execution on main thread
- Lightweight and doesn't require coroutine context
- Perfect for simple "run this on main thread" operations

**Why Not Coroutines?**
```kotlin
// ❌ This doesn't guarantee main thread
serviceScope.launch {
    startListening()  // Runs on Dispatchers.Default (background)
}

// ✅ This guarantees main thread
mainHandler.post {
    startListening()  // Runs on main thread
}

// ✅ Alternative with coroutines (but more overhead)
CoroutineScope(Dispatchers.Main).launch {
    startListening()  // Runs on main thread
}
```

We chose `Handler` because:
- More efficient (less overhead)
- Standard Android pattern for this use case
- Simpler code
- Direct and explicit

---

## Code Changes Summary

### Files Modified
1. `CallScreeningService.kt`

### Lines Changed
- **Imports:** Added `Handler` and `Looper` imports
- **Line 42-43:** Added `mainHandler` property
- **Line 167-179:** Fixed `onError()` to use `mainHandler.postDelayed()`
- **Line 220-225:** Added thread check in `startListening()`
- **Line 402-412:** Fixed `stopCallScreening()` to use `mainHandler.post()`

### Total Changes
- 3 imports added
- 1 property added
- 3 methods modified
- ~15 lines of code changed

---

## Testing Instructions

### Test 1: Basic Speech Recognition

1. Install the updated app
2. Enable Call Screening with all permissions
3. Make a test call and answer it
4. Check logcat for these logs:

**Expected Logs (Success):**
```
CallScreeningService: Creating speech recognizer...
CallScreeningService: Speech recognizer initialized successfully
CallScreeningService: Started listening
CallScreeningService: Ready for speech
```

**Should NOT see:**
```
❌ java.lang.RuntimeException: SpeechRecognizer should be used only from the application's main thread
```

---

### Test 2: Error Recovery

Speech recognition errors are common (network issues, no speech detected, etc.). The service should automatically retry.

1. Answer a test call
2. Stay silent for 10-15 seconds
3. Speech recognizer will timeout with error code 7
4. Check logcat:

**Expected Logs:**
```
CallScreeningService: Speech recognition error: 7
CallScreeningService: Started listening  ← Should restart after 1 second
CallScreeningService: Ready for speech
```

**Should NOT crash** - service should automatically restart listening on main thread.

---

### Test 3: Continuous Listening

The service restarts listening after each recognition result to continuously monitor the call.

1. Answer a test call
2. Say something: "Hello testing"
3. Wait 2 seconds
4. Say something else: "Download AnyDesk"
5. Check logcat:

**Expected Flow:**
```
CallScreeningService: Recognized: hello testing
CallScreeningService: Speech ended
CallScreeningService: Started listening  ← Automatically restarts
CallScreeningService: Recognized: download anydesk
⚠️ SCAM ALERT: Screen sharing request
CallScreeningService: Speech ended
CallScreeningService: Started listening  ← Continues monitoring
```

---

### Test 4: Service Cleanup

When call ends, service should cleanly stop and destroy speech recognizer.

1. Answer a test call
2. Hang up
3. Check logcat:

**Expected Logs:**
```
CallScreeningService: Stopping call screening
CallScreeningService: Speech recognizer stopped and destroyed
CallScreeningService: Call session saved: ...
```

**Should NOT see:**
```
❌ RuntimeException
❌ IllegalStateException
```

---

## Common Speech Recognition Errors

The `onError()` callback receives these error codes:

| Error Code | Meaning | Handling |
|------------|---------|----------|
| 1 | NETWORK_TIMEOUT | Retry after delay ✅ |
| 2 | NETWORK | Check internet connection |
| 3 | AUDIO | Check microphone permission |
| 5 | CLIENT | Internal error, retry ✅ |
| 6 | INSUFFICIENT_PERMISSIONS | Permission issue |
| 7 | NO_MATCH | No speech detected, retry ✅ |
| 8 | RECOGNIZER_BUSY | Wait and retry ✅ |
| 9 | SERVER | Google server error |

Our implementation automatically retries on errors, which handles most transient issues.

---

## Technical Details

### Thread Identification

```kotlin
// Check current thread
if (Looper.myLooper() != Looper.getMainLooper()) {
    // Not on main thread
}
```

- `Looper.myLooper()` - Returns the Looper of the current thread
- `Looper.getMainLooper()` - Returns the Looper of the main thread
- If they're different → We're on a background thread

### Handler Posting

```kotlin
// Post to main thread (runs immediately when possible)
mainHandler.post {
    // This code runs on main thread
}

// Post with delay
mainHandler.postDelayed({
    // This code runs on main thread after delay
}, 1000) // 1 second delay
```

### Why RecognitionListener Callbacks Work

Some callbacks like `onResults()`, `onEndOfSpeech()` are already called on the main thread by the Android system, so they don't need special handling:

```kotlin
override fun onEndOfSpeech() {
    // Already on main thread
    startListening() // ✅ Safe to call directly
}

override fun onError(error: Int) {
    // Already on main thread, but we use coroutine to delay
    serviceScope.launch { // ❌ Switches to background thread
        delay(1000)
        startListening() // ❌ Now on background thread - CRASH!
    }
}
```

---

## Build Status

✅ **BUILD SUCCESSFUL**

```
BUILD SUCCESSFUL in 1s
35 actionable tasks: 10 executed, 25 up-to-date
```

No errors, no warnings related to threading.

---

## Benefits of This Fix

1. ✅ **No More Crashes:** All SpeechRecognizer operations guaranteed to run on main thread
2. ✅ **Automatic Recovery:** Speech recognition errors are handled gracefully with retry
3. ✅ **Thread Safety:** `startListening()` can be called from any thread safely
4. ✅ **Clean Cleanup:** Proper destruction of SpeechRecognizer on service stop
5. ✅ **Continuous Monitoring:** Service keeps listening throughout the call
6. ✅ **Proper Android Patterns:** Uses standard Handler pattern for thread communication

---

## What Was Not Changed

These operations were already correct:
- ✅ `onStartCommand()` - Already runs on main thread
- ✅ `initializeSpeechRecognizer()` - Called from main thread via `onStartCommand()`
- ✅ `onResults()` callback - Android calls it on main thread
- ✅ `onEndOfSpeech()` callback - Android calls it on main thread

Only the error retry logic and cleanup needed fixing.

---

## Summary

The bug was caused by using a coroutine with background dispatcher to retry speech recognition after errors. Android's SpeechRecognizer strictly requires all operations to run on the main thread.

**Fix:** Use `Handler(Looper.getMainLooper())` to ensure all SpeechRecognizer operations run on the main thread, including:
- Starting listening
- Stopping listening
- Destroying the instance
- Error recovery retries

The service now handles speech recognition errors gracefully and continuously monitors calls without crashing! 🎯
