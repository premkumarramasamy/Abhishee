package com.abishee.frauddetection.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.TelephonyManager
import android.util.Log
import com.abishee.frauddetection.service.CallScreeningService
import java.util.UUID

/**
 * Broadcast receiver to detect incoming/outgoing calls
 * Automatically starts call screening service
 */
class CallScreeningReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallScreeningReceiver"
        private const val PREFS_NAME = "call_screening_prefs"
        private const val KEY_SCREENING_ENABLED = "screening_enabled"
        private var currentCallId: String? = null
        private var isCallActive = false
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TelephonyManager.ACTION_PHONE_STATE_CHANGED -> {
                handlePhoneStateChange(context, intent)
            }
            "android.intent.action.NEW_OUTGOING_CALL" -> {
                handleOutgoingCall(context, intent)
            }
        }
    }

    /**
     * Handle phone state changes
     */
    private fun handlePhoneStateChange(context: Context, intent: Intent) {
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        // Note: Phone number may be null due to Android privacy restrictions
        val phoneNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        Log.d(TAG, "Phone state changed: $state")

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                // Incoming call ringing
                Log.d(TAG, "Incoming call detected (ringing)")
                // Don't start yet, wait for OFFHOOK
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                // Call answered/active (both incoming and outgoing)
                if (!isCallActive) {
                    Log.d(TAG, "Call is now active (answered)")
                    isCallActive = true

                    // Use "Unknown" if phone number is restricted
                    val number = if (!phoneNumber.isNullOrEmpty()) phoneNumber else "Unknown"

                    Log.d(TAG, "Starting call screening for: $number")
                    startCallScreening(context, number)
                }
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                // Call ended or rejected
                if (isCallActive) {
                    Log.d(TAG, "Call ended")
                    isCallActive = false
                    stopCallScreening(context)
                } else {
                    Log.d(TAG, "Call rejected/missed (never went to OFFHOOK)")
                }
            }
        }
    }

    /**
     * Handle outgoing calls
     */
    private fun handleOutgoingCall(context: Context, intent: Intent) {
        val phoneNumber = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER)
        Log.d(TAG, "Outgoing call to: $phoneNumber")

        // Can optionally monitor outgoing calls too
        // For scam detection, usually focus on incoming calls
    }

    /**
     * Start call screening service
     */
    private fun startCallScreening(context: Context, phoneNumber: String?) {
        // Check if screening is enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(KEY_SCREENING_ENABLED, true)

        if (!isEnabled) {
            Log.d(TAG, "Call screening disabled by user")
            return
        }

        currentCallId = UUID.randomUUID().toString()

        val serviceIntent = Intent(context, CallScreeningService::class.java).apply {
            action = CallScreeningService.ACTION_START_SCREENING
            putExtra(CallScreeningService.EXTRA_PHONE_NUMBER, phoneNumber ?: "Unknown")
            putExtra(CallScreeningService.EXTRA_CALL_ID, currentCallId)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            Log.d(TAG, "Started call screening service")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting call screening service", e)
        }
    }

    /**
     * Stop call screening service
     */
    private fun stopCallScreening(context: Context) {
        val serviceIntent = Intent(context, CallScreeningService::class.java).apply {
            action = CallScreeningService.ACTION_STOP_SCREENING
        }

        try {
            context.startService(serviceIntent)
            Log.d(TAG, "Stopped call screening service")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping call screening service", e)
        }

        currentCallId = null
    }
}
