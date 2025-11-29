package com.abishee.frauddetection.ui

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.BounceInterpolator
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.abishee.frauddetection.R
import com.abishee.frauddetection.analyzer.AIAppAnalyzer
import com.abishee.frauddetection.databinding.ActivityMaliciousAppsBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MaliciousAppsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMaliciousAppsBinding
    private lateinit var aiAnalyzer: AIAppAnalyzer
    private val maliciousApps = mutableListOf<AppInfo>()

    companion object {
        private const val TAG = "MaliciousAppsActivity"
        private const val PREFS_NAME = "malicious_apps_prefs"
        private const val KEY_LAST_SCAN_TIME = "last_scan_time"
        private const val KEY_LAST_SCAN_APPS_COUNT = "last_scan_apps_count"
        private const val KEY_LAST_SCAN_THREATS_COUNT = "last_scan_threats_count"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMaliciousAppsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        aiAnalyzer = AIAppAnalyzer(this)

        setupToolbar()
        setupUI()
        loadLastScanInfo()

        // Only start scan if explicitly requested or first launch
        val autoScan = intent.getBooleanExtra("auto_scan", false)
        if (autoScan) {
            startScan()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupUI() {
        binding.buttonScan.setOnClickListener {
            startScan()
        }

        binding.buttonTestApk.setOnClickListener {
            startActivity(Intent(this, TestApkDownloadActivity::class.java))
        }
    }

    private fun loadLastScanInfo() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val lastScanTime = prefs.getLong(KEY_LAST_SCAN_TIME, 0)

        if (lastScanTime > 0) {
            val lastAppsCount = prefs.getInt(KEY_LAST_SCAN_APPS_COUNT, 0)
            val lastThreatsCount = prefs.getInt(KEY_LAST_SCAN_THREATS_COUNT, 0)

            // Format timestamp
            val formattedTime = formatTimestamp(lastScanTime)
            val detailedTime = formatDetailedTimestamp(lastScanTime)

            // Update UI with last scan info
            binding.textAppsScanned.text = lastAppsCount.toString()
            binding.textThreatsCount.text = lastThreatsCount.toString()

            // Show last scan time
            binding.textScanStatus.text = "Last scan: $formattedTime"
            binding.textLastScanTime.text = detailedTime
            binding.layoutLastScanTime.visibility = View.VISIBLE

            // Update protection status
            updateProtectionStatus(lastThreatsCount)

            Log.d(TAG, "Loaded last scan: $formattedTime - $lastAppsCount apps, $lastThreatsCount threats")
        } else {
            binding.textScanStatus.text = "No previous scan"
            binding.textAppsScanned.text = "0"
            binding.textThreatsCount.text = "0"
            binding.layoutLastScanTime.visibility = View.GONE
            binding.textProtectionStatus.text = "READY"
        }
    }

    private fun updateProtectionStatus(threatsCount: Int) {
        when {
            threatsCount == 0 -> {
                binding.textProtectionStatus.text = "SECURE"
            }
            threatsCount <= 2 -> {
                binding.textProtectionStatus.text = "WARNING"
            }
            else -> {
                binding.textProtectionStatus.text = "AT RISK"
            }
        }
    }

    private fun saveLastScanInfo(appsCount: Int, threatsCount: Int) {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val currentTime = System.currentTimeMillis()

        prefs.edit().apply {
            putLong(KEY_LAST_SCAN_TIME, currentTime)
            putInt(KEY_LAST_SCAN_APPS_COUNT, appsCount)
            putInt(KEY_LAST_SCAN_THREATS_COUNT, threatsCount)
            apply()
        }

        Log.d(TAG, "Saved scan info: $appsCount apps, $threatsCount threats at ${formatTimestamp(currentTime)}")
    }

    private fun formatTimestamp(timeMillis: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timeMillis

        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "${diff / 60_000} minutes ago"
            diff < 86400_000 -> "${diff / 3600_000} hours ago"
            diff < 172800_000 -> "Yesterday"
            else -> {
                val date = java.text.SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", java.util.Locale.getDefault())
                date.format(java.util.Date(timeMillis))
            }
        }
    }

    private fun formatDetailedTimestamp(timeMillis: Long): String {
        val date = java.text.SimpleDateFormat("EEEE, MMM dd, yyyy 'at' hh:mm a", java.util.Locale.getDefault())
        return date.format(java.util.Date(timeMillis))
    }

    private fun startScan() {
        binding.progressIndicator.visibility = View.VISIBLE
        binding.textScanStatus.text = "Scanning installed apps..."
        binding.buttonScan.isEnabled = false

        lifecycleScope.launch {
            val apps = scanInstalledApps()
            displayResults(apps)
        }
    }

    private suspend fun scanInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val packageManager = packageManager
        val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)

        // Filter out system apps
        val userApps = installedApps.filter { app ->
            app.flags and ApplicationInfo.FLAG_SYSTEM == 0
        }

        Log.d(TAG, "Scanning ${userApps.size} user-installed apps")

        val scannedApps = mutableListOf<AppInfo>()
        var scannedCount = 0

        for (app in userApps) {
            try {
                scannedCount++
                val appName = packageManager.getApplicationLabel(app).toString()
                val packageName = app.packageName

                // Update UI on main thread
                withContext(Dispatchers.Main) {
                    binding.textScanStatus.text = "Scanning $scannedCount/${userApps.size}: $appName"
                }

                Log.d(TAG, "Analyzing app with AI: $appName ($packageName)")

                // Analyze with AI
                val aiResult = aiAnalyzer.analyzeInstalledApp(packageName)

                Log.d(TAG, "App: $appName - Verdict: ${aiResult.verdict}, Risk: ${aiResult.riskScore}, Confidence: ${aiResult.confidence}")

                // Add to list if malicious or suspicious
                if (aiResult.isMalicious) {
                    scannedApps.add(
                        AppInfo(
                            name = appName,
                            packageName = packageName,
                            riskLevel = RiskLevel.HIGH,
                            reasons = aiResult.threats,
                            trustScore = (100 - aiResult.riskScore),
                            sources = listOf("AI Analysis (${(aiResult.confidence * 100).toInt()}% confidence)")
                        )
                    )
                    Log.w(TAG, "⚠️ MALICIOUS APP: $appName - ${aiResult.explanation}")
                } else if (aiResult.isSuspicious) {
                    scannedApps.add(
                        AppInfo(
                            name = appName,
                            packageName = packageName,
                            riskLevel = RiskLevel.MEDIUM,
                            reasons = aiResult.threats,
                            trustScore = (100 - aiResult.riskScore),
                            sources = listOf("AI Analysis (${(aiResult.confidence * 100).toInt()}% confidence)")
                        )
                    )
                    Log.w(TAG, "⚠️ SUSPICIOUS APP: $appName - ${aiResult.explanation}")
                }

                // Rate limiting to avoid overwhelming Claude API
                delay(2000)  // 2 second delay between apps to respect API limits

            } catch (e: Exception) {
                Log.e(TAG, "Error scanning app: ${app.packageName}", e)
            }
        }

        Log.d(TAG, "Scan complete: Found ${scannedApps.size} threats out of ${userApps.size} apps")
        scannedApps
    }

    private fun displayResults(apps: List<AppInfo>) {
        binding.progressIndicator.visibility = View.GONE
        binding.buttonScan.isEnabled = true

        // Count user-installed apps only
        val userApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            .count { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }

        binding.textAppsScanned.text = userApps.toString()
        binding.textThreatsCount.text = apps.size.toString()

        // Save scan results to SharedPreferences
        saveLastScanInfo(userApps, apps.size)

        // Update last scan time display
        val currentTime = System.currentTimeMillis()
        binding.textLastScanTime.text = formatDetailedTimestamp(currentTime)
        binding.layoutLastScanTime.visibility = View.VISIBLE

        // Update protection status
        updateProtectionStatus(apps.size)

        if (apps.isNotEmpty()) {
            val maliciousCount = apps.count { it.riskLevel == RiskLevel.HIGH }
            val suspiciousCount = apps.count { it.riskLevel == RiskLevel.MEDIUM }

            binding.textScanStatus.text = "⚠️ Found $maliciousCount malicious, $suspiciousCount suspicious"
            binding.textDetectedAppsTitle.visibility = View.VISIBLE

            maliciousApps.clear()
            maliciousApps.addAll(apps)

            // Play alert sound and animate threats found
            //playAlertSound()
            animateThreatsFound()

            // Log detailed results
            Log.d(TAG, "=== SCAN RESULTS ===")
            apps.forEach { app ->
                Log.d(TAG, "${app.name} (${app.packageName})")
                Log.d(TAG, "  Risk: ${app.riskLevel}, Trust Score: ${app.trustScore}")
                app.reasons.forEach { reason ->
                    Log.d(TAG, "  - $reason")
                }
                if (app.sources.isNotEmpty()) {
                    Log.d(TAG, "  Sources:")
                    app.sources.forEach { source ->
                        Log.d(TAG, "    - $source")
                    }
                }
            }

            // Setup RecyclerView adapter
            binding.recyclerViewApps.layoutManager = LinearLayoutManager(this)
            binding.recyclerViewApps.adapter = MaliciousAppsAdapter(apps, packageManager)
        } else {
            binding.textScanStatus.text = "✅ All apps appear safe!"
            binding.textDetectedAppsTitle.visibility = View.GONE
            Log.d(TAG, "No threats detected")

            // Play success sound and animate
            //playSuccessSound()
            animateScanComplete()
        }
    }

    private fun animateThreatsFound() {
        // Animate the threats count with bounce effect
        val scaleXAnim = ObjectAnimator.ofFloat(binding.textThreatsCount, "scaleX", 0f, 1.3f, 1f)
        val scaleYAnim = ObjectAnimator.ofFloat(binding.textThreatsCount, "scaleY", 0f, 1.3f, 1f)

        AnimatorSet().apply {
            playTogether(scaleXAnim, scaleYAnim)
            duration = 600
            interpolator = BounceInterpolator()
            start()
        }

        // Shake animation for scan status
        val shakeAnim = ObjectAnimator.ofFloat(binding.textScanStatus, "translationX", 0f, -25f, 25f, -20f, 20f, -15f, 15f, -10f, 10f, 0f)
        shakeAnim.duration = 800
        shakeAnim.start()

        // Pulse animation for the card
        val pulseAnim = ObjectAnimator.ofFloat(binding.cardScanStatus, "alpha", 1f, 0.7f, 1f, 0.7f, 1f)
        pulseAnim.duration = 1000
        pulseAnim.start()

        // Fade in RecyclerView
        binding.recyclerViewApps.alpha = 0f
        binding.recyclerViewApps.animate()
            .alpha(1f)
            .setDuration(500)
            .setStartDelay(300)
            .start()
    }

    private fun animateScanComplete() {
        // Success animation - scale up with overshoot
        val scaleXAnim = ObjectAnimator.ofFloat(binding.textScanStatus, "scaleX", 0.8f, 1.2f, 1f)
        val scaleYAnim = ObjectAnimator.ofFloat(binding.textScanStatus, "scaleY", 0.8f, 1.2f, 1f)
        val rotateAnim = ObjectAnimator.ofFloat(binding.textScanStatus, "rotation", -10f, 10f, -5f, 5f, 0f)

        AnimatorSet().apply {
            playTogether(scaleXAnim, scaleYAnim, rotateAnim)
            duration = 800
            interpolator = OvershootInterpolator()
            start()
        }

        // Animate threats count to 0 with bounce
        val countScaleX = ObjectAnimator.ofFloat(binding.textThreatsCount, "scaleX", 1f, 1.5f, 1f)
        val countScaleY = ObjectAnimator.ofFloat(binding.textThreatsCount, "scaleY", 1f, 1.5f, 1f)

        AnimatorSet().apply {
            playTogether(countScaleX, countScaleY)
            duration = 600
            interpolator = BounceInterpolator()
            start()
        }

        // Flash green background on card
        binding.cardScanStatus.animate()
            .alpha(0.8f)
            .setDuration(200)
            .withEndAction {
                binding.cardScanStatus.animate()
                    .alpha(1f)
                    .setDuration(200)
                    .start()
            }
            .start()
    }


}

data class AppInfo(
    val name: String,
    val packageName: String,
    val riskLevel: RiskLevel,
    val reasons: List<String> = emptyList(),
    val trustScore: Int = 50,
    val sources: List<String> = emptyList()
)

enum class RiskLevel {
    HIGH, MEDIUM, LOW
}
