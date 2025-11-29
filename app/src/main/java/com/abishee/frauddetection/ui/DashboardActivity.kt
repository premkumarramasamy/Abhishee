package com.abishee.frauddetection.ui

import android.Manifest
import android.animation.ValueAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.abishee.frauddetection.R
import com.abishee.frauddetection.databinding.ActivityDashboardBinding
import com.abishee.frauddetection.service.AppInstallMonitorService
import com.abishee.frauddetection.service.ApkFileMonitor
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private var apkFileMonitor: ApkFileMonitor? = null
    private var accessibilityDialog: AlertDialog? = null

    private val rollingTextHandler = Handler(Looper.getMainLooper())
    private var currentHintIndex = 0
    private val hintTexts = listOf(
        "Is this investment scheme legitimate?",
        "Verify bank offers and promotions",
        "Check if this loan app is safe",
        "Is this UPI request genuine?",
        "Fact check financial news",
        "Verify insurance claims"
    )

    companion object {
        private const val TAG = "DashboardActivity"
        private const val STORAGE_PERMISSION_REQUEST = 100
        private const val HINT_CHANGE_INTERVAL = 3000L // 3 seconds
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        Log.d(TAG, "========================================")
        Log.d(TAG, "DashboardActivity started")
        Log.d(TAG, "App is running successfully")
        Log.d(TAG, "========================================")

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupFactSearch()
        setupFeatureCards()
        setupBottomNavigation()
        startCenterButtonAnimation()

        // Check if accessibility service is enabled
        checkAccessibilityService()

        // Start malicious app monitoring services
        startProtectionServices()
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "DashboardActivity resumed")
        checkAccessibilityService()

        // Resume rolling text if field is empty and not focused
        if (::binding.isInitialized &&
            binding.editTextFactSearch.text.isNullOrEmpty() &&
            !binding.editTextFactSearch.hasFocus()) {
            startRollingText()
        }
    }

    private fun setupUI() {
        // Apply rainbow gradient to app title
        applyRainbowGradient()

        // Profile button
        binding.buttonProfile.setOnClickListener {
            showProfileDialog()
        }

        // Notifications button
        binding.buttonNotifications.setOnClickListener {
            showNotificationsDialog()
        }

        // Menu button
        binding.buttonMenu.setOnClickListener {
            // TODO: Show navigation drawer or menu
            showMenuDialog()
        }
    }

    private fun applyRainbowGradient() {
        val paint = binding.textAppTitle.paint
        val width = paint.measureText(binding.textAppTitle.text.toString())

        val shader = android.graphics.LinearGradient(
            0f, 0f, width, 0f,
            intArrayOf(
                android.graphics.Color.parseColor("#FF6B6B"),  // Red
                android.graphics.Color.parseColor("#FFB84D"),  // Orange
                android.graphics.Color.parseColor("#F7DC6F"),  // Yellow
                android.graphics.Color.parseColor("#52C41A"),  // Green
                android.graphics.Color.parseColor("#3B82F6"),  // Blue
                android.graphics.Color.parseColor("#A855F7")   // Purple
            ),
            null,
            android.graphics.Shader.TileMode.CLAMP
        )

        binding.textAppTitle.paint.shader = shader
        binding.textAppTitle.invalidate()
    }

    private fun showProfileDialog() {
        val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
        val mobileNumber = prefs.getString("user_mobile_number", "Not set")
        val hasMobileNumber = prefs.getBoolean("mobile_number_set", false)

        val displayNumber = if (hasMobileNumber && mobileNumber != null) {
            "+91 ${mobileNumber.substring(0, 5)} ${mobileNumber.substring(5)}"
        } else {
            "Not set"
        }

        val message = """
            📱 Mobile Number
            $displayNumber

            🛡️ Protection Status
            Active

            📊 App Version
            1.0.0
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("👤 Profile")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNeutralButton("Edit Number") { _, _ ->
                // Allow user to update mobile number
                startActivity(Intent(this, MobileNumberActivity::class.java))
            }
            .show()
    }

    private fun showNotificationsDialog() {
        AlertDialog.Builder(this)
            .setTitle("🔔 Notifications")
            .setMessage("No new notifications.\n\nYou're all caught up!")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun setupFactSearch() {
        // Open FactCheckActivity when textbox is clicked
        binding.editTextFactSearch.setOnClickListener {
            startActivity(Intent(this, FactCheckActivity::class.java))
        }

        // Also open on focus
        binding.editTextFactSearch.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                // Stop rolling text and open fact check
                stopRollingText()
                startActivity(Intent(this, FactCheckActivity::class.java))
                // Clear focus to prevent keyboard from showing
                binding.editTextFactSearch.clearFocus()
            } else if (binding.editTextFactSearch.text.isNullOrEmpty()) {
                // Resume rolling text when unfocused and empty
                startRollingText()
            }
        }

        // Handle search on keyboard action (if they somehow type)
        binding.editTextFactSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performFactCheck()
                true
            } else {
                false
            }
        }

        // Start the rolling text
        startRollingText()
    }

    private fun startRollingText() {
        rollingTextHandler.removeCallbacksAndMessages(null)

        val runnable = object : Runnable {
            override fun run() {
                // Only animate if field is not focused and empty
                if (!binding.editTextFactSearch.hasFocus() && binding.editTextFactSearch.text.isNullOrEmpty()) {
                    animateHintChange()
                }
                rollingTextHandler.postDelayed(this, HINT_CHANGE_INTERVAL)
            }
        }

        rollingTextHandler.post(runnable)
    }

    private fun stopRollingText() {
        rollingTextHandler.removeCallbacksAndMessages(null)
    }

    private fun animateHintChange() {
        val textInputLayout = binding.editTextFactSearch.parent.parent as? com.google.android.material.textfield.TextInputLayout
        if (textInputLayout == null) return

        // Just change the hint text without animation for now
        // A smooth hint animation is complex with TextInputLayout, so we'll do a simple change
        currentHintIndex = (currentHintIndex + 1) % hintTexts.size
        textInputLayout.hint = hintTexts[currentHintIndex]
    }

    private fun performFactCheck() {
        val claim = binding.editTextFactSearch.text.toString().trim()

        if (claim.isEmpty()) {
            binding.editTextFactSearch.error = "Please enter a claim to verify"
            return
        }

        // Hide keyboard
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.editTextFactSearch.windowToken, 0)

        // Open FactCheckActivity with the claim
        val intent = Intent(this, FactCheckActivity::class.java)
        intent.putExtra("initial_claim", claim)
        startActivity(intent)

        // Clear the search box
        binding.editTextFactSearch.text?.clear()
    }

    private fun setupFeatureCards() {
        // Malicious Apps
        binding.cardMaliciousApps.setOnClickListener {
            startActivity(Intent(this, MaliciousAppsActivity::class.java))
        }

        // Contacts
        binding.cardContacts.setOnClickListener {
            startActivity(Intent(this, ContactsProtectionActivity::class.java))
        }

        // Trends
        binding.cardTrends.setOnClickListener {
            startActivity(Intent(this, FraudTrendsActivity::class.java))
        }

        // AI Calls
        binding.cardAICalls.setOnClickListener {
            startActivity(Intent(this, CallScreeningActivity::class.java))
        }

        // Advanced Protection (PRO)
        binding.cardAdvancedProtection.setOnClickListener {
            showProFeatureDialog("Advanced Protection")
        }

        // Transaction Analysis (PRO)
        binding.cardTransactionAnalysis.setOnClickListener {
            startActivity(Intent(this, TransactionMonitorActivity::class.java))
        }

        // Link Apps - Coming Soon (disabled)
        binding.cardLinkApps.setOnClickListener {
            showComingSoonDialog("Link Payment Apps")
        }

        // AI Doc Scanner - Coming Soon (disabled)
        binding.cardAIDocScanner.setOnClickListener {
            showComingSoonDialog("AI Doc Scanner")
        }
    }

    private fun setupBottomNavigation() {
        // Home - already here
        binding.buttonNavHome.setOnClickListener {
            // Already on home, maybe scroll to top
            binding.root.scrollTo(0, 0)
        }

        // Report
        binding.buttonNavReport.setOnClickListener {
            showReportDialog()
        }

        // Logs
        binding.buttonNavLogs.setOnClickListener {
            showLogsDialog()
        }
    }

    private fun startCenterButtonAnimation() {
        // Get views
        val centerButton = binding.root.findViewById<View>(R.id.centerButton)
        val centerGlow = binding.root.findViewById<View>(R.id.centerGlow)
        val centerIcon = binding.root.findViewById<View>(R.id.centerIcon)

        // Apply rotating glow animation to background
        val glowAnimation = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.glow_rotate)
        centerGlow?.startAnimation(glowAnimation)

        // Apply bounce and rotate animation to the icon
        val bounceAnimation = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.bounce_rotate)
        centerIcon?.startAnimation(bounceAnimation)
    }

    private fun showMenuDialog() {
        val items = arrayOf(
            "Settings",
            "Help & Support",
            "About",
            "Privacy Policy"
        )

        AlertDialog.Builder(this)
            .setTitle("Menu")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        // Settings
                        AlertDialog.Builder(this)
                            .setTitle("Settings")
                            .setMessage("Settings screen coming soon!")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                    1 -> {
                        // Help
                        AlertDialog.Builder(this)
                            .setTitle("Help & Support")
                            .setMessage("Need help? Contact us at:\nsupport@fraudguardai.com")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                    2 -> {
                        // About
                        AlertDialog.Builder(this)
                            .setTitle("About FraudShieldAI")
                            .setMessage("Version 1.0.0\n\nAI-powered fraud detection and protection for Indian users.\n\n© 2025 FraudShieldAI")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                    3 -> {
                        // Privacy Policy
                        AlertDialog.Builder(this)
                            .setTitle("Privacy Policy")
                            .setMessage("Your privacy is important to us. We don't share your data with third parties.\n\nAll analysis is done on-device or through secure APIs.")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
            .show()
    }

    private fun showAlertsDialog() {
        AlertDialog.Builder(this)
            .setTitle("🚨 Recent Alerts")
            .setMessage("No recent alerts.\n\nYou're protected!")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showReportDialog() {
        val reportTypes = arrayOf(
            "Report Scam Call",
            "Report Suspicious App",
            "Report Phishing Link",
            "Report Fraudulent Transaction",
            "Other"
        )

        AlertDialog.Builder(this)
            .setTitle("Report Fraud")
            .setItems(reportTypes) { _, which ->
                val type = reportTypes[which]
                AlertDialog.Builder(this)
                    .setTitle("Report: $type")
                    .setMessage("This feature will allow you to report fraud incidents.\n\nComing soon!")
                    .setPositiveButton("OK", null)
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showLogsDialog() {
        AlertDialog.Builder(this)
            .setTitle("📋 Activity Logs")
            .setMessage("Recent Activity:\n\n" +
                    "✓ App install monitoring: Active\n" +
                    "✓ Call screening: Ready\n" +
                    "✓ Transaction monitoring: Enabled\n\n" +
                    "No suspicious activity detected.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showProFeatureDialog(featureName: String) {
        AlertDialog.Builder(this)
            .setTitle("🔒 PRO Feature")
            .setMessage("$featureName is a PRO feature.\n\nUpgrade to PRO+ to unlock:\n\n" +
                    "• Advanced protection features\n" +
                    "• Real-time AI analysis\n" +
                    "• Priority support\n" +
                    "• Ad-free experience")
            .setPositiveButton("Upgrade Now") { _, _ ->
                showUpgradeDialog()
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun showUpgradeDialog() {
        AlertDialog.Builder(this)
            .setTitle("⭐ Upgrade to PRO+")
            .setMessage("Unlock all premium features:\n\n" +
                    "✓ Advanced Protection\n" +
                    "✓ Transaction Analysis\n" +
                    "✓ Real-time AI Monitoring\n" +
                    "✓ Priority Support\n" +
                    "✓ Ad-free Experience\n\n" +
                    "Special Price: ₹499/year")
            .setPositiveButton("Subscribe") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("Payment Integration")
                    .setMessage("Payment integration coming soon!\n\nWe'll support UPI, Cards, and Net Banking.")
                    .setPositiveButton("OK", null)
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showComingSoonDialog(featureName: String) {
        AlertDialog.Builder(this)
            .setTitle("🚀 Coming Soon!")
            .setMessage("$featureName is currently under development.\n\nThis exciting feature will be available in a future update.\n\nStay tuned for:\n• Enhanced security features\n• Seamless integration\n• Advanced AI capabilities")
            .setPositiveButton("Got it!", null)
            .show()
    }

    private fun checkAccessibilityService() {
        val isEnabled = isAccessibilityServiceEnabled()
        Log.d(TAG, "Accessibility service enabled: $isEnabled")

        if (!isEnabled) {
            // Only show prompt once per session
            val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
            val hasShownPrompt = prefs.getBoolean("shown_accessibility_prompt", false)

            if (!hasShownPrompt) {
                showAccessibilityPrompt()
                prefs.edit().putBoolean("shown_accessibility_prompt", true).apply()
            }
        }
    }

    private fun showAccessibilityPrompt() {
        // Dismiss any existing dialog first
        accessibilityDialog?.dismiss()

        // Only show dialog if activity is not finishing or destroyed
        if (!isFinishing && !isDestroyed) {
            accessibilityDialog = AlertDialog.Builder(this)
                .setTitle("Enable Transaction Monitor")
                .setMessage("To monitor transactions in real-time, you need to enable the Accessibility Service.\n\nWould you like to enable it now?")
                .setPositiveButton("Enable Now") { dialog, _ ->
                    try {
                        startActivity(Intent(this, TransactionMonitorActivity::class.java))
                    } catch (e: Exception) {
                        Log.e(TAG, "Error starting TransactionMonitorActivity", e)
                    }
                    dialog.dismiss()
                }
                .setNegativeButton("Later") { dialog, _ ->
                    dialog.dismiss()
                }
                .setOnDismissListener {
                    accessibilityDialog = null
                }
                .create()

            try {
                accessibilityDialog?.show()
            } catch (e: Exception) {
                Log.e(TAG, "Error showing accessibility dialog", e)
                accessibilityDialog = null
            }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = "${packageName}/com.abishee.frauddetection.service.TransactionMonitorService"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        return enabledServices.contains(expectedComponentName)
    }

    private fun startProtectionServices() {
        Log.d(TAG, "Starting protection services")

        // Start app install monitor service
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(Intent(this, AppInstallMonitorService::class.java))
        } else {
            startService(Intent(this, AppInstallMonitorService::class.java))
        }
        Log.d(TAG, "App install monitor service started")

        // Start APK file monitoring (requires storage permission)
        if (hasStoragePermission()) {
            startApkFileMonitoring()
        } else {
            requestStoragePermission()
        }
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ doesn't need WRITE_EXTERNAL_STORAGE
            true
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                STORAGE_PERMISSION_REQUEST
            )
        }
    }

    private fun startApkFileMonitoring() {
        try {
            apkFileMonitor = ApkFileMonitor(this)
            apkFileMonitor?.startMonitoring()
            Log.d(TAG, "APK file monitoring started")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting APK monitoring: ${e.message}", e)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            STORAGE_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    startApkFileMonitoring()
                } else {
                    Log.w(TAG, "Storage permission denied - APK monitoring disabled")
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Stop rolling text animation
        stopRollingText()

        // Dismiss dialog when activity is paused to prevent window leaks
        accessibilityDialog?.dismiss()
        accessibilityDialog = null
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "DashboardActivity stopped")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "DashboardActivity destroyed")

        // Clean up dialog
        try {
            accessibilityDialog?.dismiss()
        } catch (e: Exception) {
            Log.e(TAG, "Error dismissing dialog in onDestroy", e)
        }
        accessibilityDialog = null

        // Stop monitoring
        try {
            apkFileMonitor?.stopMonitoring()
            apkFileMonitor = null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping APK monitor", e)
        }
    }
}
