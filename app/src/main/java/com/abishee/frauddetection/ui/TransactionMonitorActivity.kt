package com.abishee.frauddetection.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.abishee.frauddetection.R
import com.abishee.frauddetection.databinding.ActivityTransactionMonitorBinding

class TransactionMonitorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTransactionMonitorBinding

    companion object {
        private const val TAG = "TransactionMonitorAct"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "========================================")
        Log.d(TAG, "TransactionMonitorActivity started")
        Log.d(TAG, "========================================")
        binding = ActivityTransactionMonitorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupUI()
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "TransactionMonitorActivity resumed, checking status...")
        updateStatus()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupUI() {
        binding.buttonEnableService.setOnClickListener {
            openAccessibilitySettings()
        }
    }

    private fun updateStatus() {
        val isEnabled = isAccessibilityServiceEnabled()

        Log.d(TAG, "========================================")
        Log.d(TAG, "Checking accessibility service status...")
        Log.d(TAG, "Service enabled: $isEnabled")
        Log.d(TAG, "========================================")

        if (isEnabled) {
            binding.statusIndicator.setBackgroundResource(R.color.status_safe)
            binding.statusText.text = getString(R.string.service_enabled)
            binding.instructionsText.text = "✓ Transaction monitoring is active. You'll receive alerts when transactions are detected in payment apps."
            binding.buttonEnableService.text = getString(R.string.open_accessibility_settings)
            Log.d(TAG, "✅ SERVICE IS ENABLED - Monitoring active!")
        } else {
            binding.statusIndicator.setBackgroundResource(R.color.status_danger)
            binding.statusText.text = getString(R.string.service_disabled)
            binding.instructionsText.text = getString(R.string.service_instructions)
            binding.buttonEnableService.text = getString(R.string.open_accessibility_settings)
            Log.d(TAG, "❌ SERVICE IS DISABLED - You need to enable it manually!")
            Log.d(TAG, "INSTRUCTIONS:")
            Log.d(TAG, "1. Tap 'Open Accessibility Settings' button")
            Log.d(TAG, "2. Find 'FraudShieldAI' in the list")
            Log.d(TAG, "3. Toggle it ON")
            Log.d(TAG, "4. Grant permission when prompted")
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = "${packageName}/com.abishee.frauddetection.service.TransactionMonitorService"
        Log.d(TAG, "Expected component: $expectedComponentName")

        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )

        Log.d(TAG, "Enabled services: $enabledServices")

        if (enabledServices == null) {
            Log.d(TAG, "No accessibility services enabled")
            return false
        }

        val isEnabled = enabledServices.contains(expectedComponentName)
        Log.d(TAG, "Component found in enabled services: $isEnabled")
        return isEnabled
    }

    private fun openAccessibilitySettings() {
        Log.d(TAG, "Opening accessibility settings...")
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
    }
}
