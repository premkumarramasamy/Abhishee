package com.abishee.frauddetection.service

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.AppReputationChecker
import com.abishee.frauddetection.ui.DashboardActivity
import kotlinx.coroutines.*

/**
 * Background service that monitors app installations and checks for malicious apps
 */
class AppInstallMonitorService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private lateinit var appReputationChecker: AppReputationChecker

    companion object {
        private const val TAG = "AppInstallMonitor"
        private const val NOTIFICATION_CHANNEL_ID = "app_install_monitor"
        private const val NOTIFICATION_ID = 1001
        private const val MALICIOUS_APP_NOTIFICATION_ID = 2001
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_PACKAGE_ADDED -> {
                    val packageName = intent.data?.schemeSpecificPart
                    packageName?.let {
                        Log.d(TAG, "New app installed: $packageName")
                        checkNewlyInstalledApp(it)
                    }
                }
                Intent.ACTION_PACKAGE_REPLACED -> {
                    val packageName = intent.data?.schemeSpecificPart
                    packageName?.let {
                        Log.d(TAG, "App updated: $packageName")
                        checkNewlyInstalledApp(it)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "AppInstallMonitorService created")

        try {
            appReputationChecker = AppReputationChecker(applicationContext)
            createNotificationChannel()

            // Try to start foreground - may fail if app is in background (Android 12+)
            try {
                startForeground(NOTIFICATION_ID, createForegroundNotification())
                Log.d(TAG, "Started as foreground service")
            } catch (e: Exception) {
                Log.e(TAG, "Cannot start foreground service (app may be in background)", e)
                // Continue anyway - service will run in background
            }

            registerPackageReceiver()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreate", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "AppInstallMonitorService started")
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerPackageReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)
        Log.d(TAG, "Package receiver registered")
    }

    private fun checkNewlyInstalledApp(packageName: String) {
        serviceScope.launch {
            try {
                val appName = getAppName(packageName)
                Log.d(TAG, "Checking app: $appName ($packageName)")

                // Check reputation online
                val reputationResult = appReputationChecker.checkAppReputation(packageName, appName)

                if (reputationResult.isMalicious) {
                    Log.w(TAG, "⚠️ MALICIOUS APP DETECTED: $appName")
                    showMaliciousAppAlert(appName, packageName, reputationResult)
                } else if (reputationResult.isSuspicious) {
                    Log.w(TAG, "⚠️ SUSPICIOUS APP DETECTED: $appName")
                    showSuspiciousAppWarning(appName, packageName, reputationResult)
                } else {
                    Log.d(TAG, "✅ App appears safe: $appName")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking app: ${e.message}", e)
            }
        }
    }

    private fun getAppName(packageName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    private fun showMaliciousAppAlert(appName: String, packageName: String, result: AppReputationChecker.ReputationResult) {
        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val message = buildString {
            append("🚨 MALICIOUS APP DETECTED!\n\n")
            append("App: $appName\n")
            append("Package: $packageName\n\n")
            if (result.reasons.isNotEmpty()) {
                append("Reasons:\n")
                result.reasons.forEach { append("• $it\n") }
            }
            append("\n⚠️ UNINSTALL IMMEDIATELY!")
        }

        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle("🚨 MALICIOUS APP ALERT")
            .setContentText("$appName may be malicious!")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .setOngoing(true)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            .setColor(0xFFEF4444.toInt()) // Red
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(MALICIOUS_APP_NOTIFICATION_ID, notification)
    }

    private fun showSuspiciousAppWarning(appName: String, packageName: String, result: AppReputationChecker.ReputationResult) {
        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val message = buildString {
            append("⚠️ SUSPICIOUS APP WARNING\n\n")
            append("App: $appName\n")
            append("Package: $packageName\n\n")
            if (result.reasons.isNotEmpty()) {
                append("Concerns:\n")
                result.reasons.forEach { append("• $it\n") }
            }
            append("\n⚠️ Use with caution!")
        }

        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle("⚠️ Suspicious App Installed")
            .setContentText("$appName has suspicious characteristics")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setColor(0xFFF59E0B.toInt()) // Orange
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(MALICIOUS_APP_NOTIFICATION_ID + 1, notification)
    }

    private fun createForegroundNotification(): Notification {
        val intent = Intent(this, DashboardActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_check)
            .setContentTitle("FraudShieldAI Protection Active")
            .setContentText("Monitoring app installations")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "App Install Monitor",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Monitors app installations for malicious apps"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering receiver: ${e.message}")
        }
        serviceScope.cancel()
        Log.d(TAG, "AppInstallMonitorService destroyed")
    }
}
