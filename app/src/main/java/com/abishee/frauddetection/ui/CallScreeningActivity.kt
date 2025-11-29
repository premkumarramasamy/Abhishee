package com.abishee.frauddetection.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.abishee.frauddetection.data.ScamAlert
import com.abishee.frauddetection.data.AlertSeverity
import com.abishee.frauddetection.databinding.ActivityCallScreeningBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class CallScreeningActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallScreeningBinding
    private val recentAlerts = mutableListOf<ScamAlert>()
    private lateinit var alertsAdapter: ScamAlertsAdapter

    private val scamAlertReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.abishee.frauddetection.SCAM_ALERT" -> {
                    val alertType = intent.getStringExtra("alert_type") ?: return
                    val severity = intent.getStringExtra("alert_severity") ?: return
                    val explanation = intent.getStringExtra("explanation") ?: ""
                    val recommendation = intent.getStringExtra("recommendation") ?: ""

                    // Show alert in UI
                    runOnUiThread {
                        showScamAlertDialog(alertType, severity, explanation, recommendation)
                    }
                }
                "com.abishee.frauddetection.CALL_ENDED" -> {
                    val isScam = intent.getBooleanExtra("is_scam", false)
                    val riskScore = intent.getIntExtra("risk_score", 0)

                    // Update stats
                    runOnUiThread {
                        updateStats()
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "CallScreeningActivity"
        private const val PREFS_NAME = "call_screening_prefs"
        private const val KEY_SCREENING_ENABLED = "screening_enabled"
        private const val KEY_CALLS_MONITORED = "calls_monitored"
        private const val KEY_SCAMS_DETECTED = "scams_detected"
        private const val KEY_ALERTS_TRIGGERED = "alerts_triggered"
        private const val REQUEST_PERMISSIONS = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCallScreeningBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupUI()
        loadStats()
        checkPermissions()
        registerReceivers()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupUI() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(KEY_SCREENING_ENABLED, true)

        // Only enable toggle if permissions are granted
        val hasAllPermissions = hasAllRequiredPermissions()
        if (!hasAllPermissions && isEnabled) {
            // Permissions revoked, disable the feature
            prefs.edit().putBoolean(KEY_SCREENING_ENABLED, false).apply()
            binding.switchEnableScreening.isChecked = false
            updateStatusUI(false)
        } else {
            binding.switchEnableScreening.isChecked = isEnabled
            updateStatusUI(isEnabled)
        }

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

        // Setup RecyclerView
        alertsAdapter = ScamAlertsAdapter(recentAlerts)
        binding.recyclerViewAlerts.apply {
            layoutManager = LinearLayoutManager(this@CallScreeningActivity)
            adapter = alertsAdapter
        }

        // Test button
        binding.buttonTestScreening.setOnClickListener {
            testCallScreening()
        }

        updateEmptyState()
    }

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

    private fun loadStats() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val callsMonitored = prefs.getInt(KEY_CALLS_MONITORED, 0)
        val scamsDetected = prefs.getInt(KEY_SCAMS_DETECTED, 0)
        val alertsTriggered = prefs.getInt(KEY_ALERTS_TRIGGERED, 0)

        binding.textCallsMonitored.text = callsMonitored.toString()
        binding.textScamsDetected.text = scamsDetected.toString()
        binding.textAlertsTriggered.text = alertsTriggered.toString()
    }

    private fun updateStats() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val callsMonitored = prefs.getInt(KEY_CALLS_MONITORED, 0) + 1
        prefs.edit().putInt(KEY_CALLS_MONITORED, callsMonitored).apply()

        loadStats()
    }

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

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.READ_PHONE_STATE)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.READ_CALL_LOG)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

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
        } else {
            // All permissions granted, enable the toggle
            Log.d(TAG, "All permissions granted for call screening")
            binding.switchEnableScreening.isChecked = true
            val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_SCREENING_ENABLED, true).apply()
            updateStatusUI(true)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_PERMISSIONS) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }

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

                Log.w(TAG, "Permissions denied: $deniedPermissions")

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
        }
    }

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

    private fun registerReceivers() {
        val filter = IntentFilter().apply {
            addAction("com.abishee.frauddetection.SCAM_ALERT")
            addAction("com.abishee.frauddetection.CALL_ENDED")
        }
        registerReceiver(scamAlertReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
    }

    private fun showScamAlertDialog(
        alertType: String,
        severity: String,
        explanation: String,
        recommendation: String
    ) {
        MaterialAlertDialogBuilder(this)
            .setTitle("🚨 SCAM ALERT: $alertType")
            .setMessage("$explanation\n\nRECOMMENDATION:\n$recommendation")
            .setPositiveButton("Hang Up", null)
            .setNegativeButton("Dismiss", null)
            .show()

        // Update stats
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val alertsTriggered = prefs.getInt(KEY_ALERTS_TRIGGERED, 0) + 1
        prefs.edit().putInt(KEY_ALERTS_TRIGGERED, alertsTriggered).apply()

        loadStats()
    }

    private fun testCallScreening() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Test Call Screening")
            .setMessage("This will simulate scam patterns and show how alerts work.\n\nTest scenarios:\n• Screen sharing request\n• OTP request\n• UPI details request")
            .setPositiveButton("Start Test") { _, _ ->
                simulateScamAlert()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun simulateScamAlert() {
        // Simulate a screen sharing scam alert
        val intent = Intent("com.abishee.frauddetection.SCAM_ALERT").apply {
            putExtra("alert_type", "SCREEN_SHARING")
            putExtra("alert_severity", "CRITICAL")
            putExtra("explanation", "Caller is requesting screen sharing access. This is a common scam tactic to access your banking apps.")
            putExtra("recommendation", "NEVER share your screen with unknown callers. Hang up immediately and report to cybercrime.gov.in")
        }
        sendBroadcast(intent)

        // Update alerts triggered
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val scamsDetected = prefs.getInt(KEY_SCAMS_DETECTED, 0) + 1
        prefs.edit().putInt(KEY_SCAMS_DETECTED, scamsDetected).apply()

        loadStats()
    }

    private fun updateEmptyState() {
        if (recentAlerts.isEmpty()) {
            binding.layoutEmptyState.visibility = View.VISIBLE
            binding.recyclerViewAlerts.visibility = View.GONE
        } else {
            binding.layoutEmptyState.visibility = View.GONE
            binding.recyclerViewAlerts.visibility = View.VISIBLE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(scamAlertReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering receiver", e)
        }
    }
}
