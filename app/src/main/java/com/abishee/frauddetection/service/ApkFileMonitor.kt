package com.abishee.frauddetection.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.FileObserver
import android.util.Log
import androidx.core.app.NotificationCompat
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.ApkScanner
import com.abishee.frauddetection.ui.DashboardActivity
import kotlinx.coroutines.*
import java.io.File

/**
 * Monitors Downloads folder for new APK files and scans them automatically
 */
class ApkFileMonitor(
    private val context: Context,
    private val downloadsPath: String = "/storage/emulated/0/Download"
) {

    private var fileObserver: FileObserver? = null
    private val monitorScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val apkScanner = ApkScanner(context)

    companion object {
        private const val TAG = "ApkFileMonitor"
        private const val NOTIFICATION_CHANNEL_ID = "apk_scan"
        private const val APK_SCAN_NOTIFICATION_ID = 3001
    }

    fun startMonitoring() {
        Log.d(TAG, "Starting APK file monitoring: $downloadsPath")

        val downloadsDir = File(downloadsPath)
        if (!downloadsDir.exists() || !downloadsDir.isDirectory) {
            Log.w(TAG, "Downloads directory not accessible: $downloadsPath")
            return
        }

        createNotificationChannel()

        fileObserver = object : FileObserver(downloadsPath, CREATE or MOVED_TO) {
            override fun onEvent(event: Int, path: String?) {
                path?.let {
                    if (it.endsWith(".apk", ignoreCase = true)) {
                        val apkFile = File(downloadsDir, it)
                        Log.d(TAG, "New APK file detected: ${apkFile.absolutePath}")
                        scanApkFile(apkFile.absolutePath)
                    }
                }
            }
        }

        fileObserver?.startWatching()
        Log.d(TAG, "APK file monitoring started")

        // Also scan existing APK files
        scanExistingApkFiles(downloadsDir)
    }

    fun stopMonitoring() {
        fileObserver?.stopWatching()
        fileObserver = null
        monitorScope.cancel()
        Log.d(TAG, "APK file monitoring stopped")
    }

    private fun scanExistingApkFiles(directory: File) {
        monitorScope.launch {
            try {
                val apkFiles = directory.listFiles { file ->
                    file.isFile && file.extension.equals("apk", ignoreCase = true)
                }

                apkFiles?.forEach { apkFile ->
                    // Only scan recent files (within last hour)
                    val oneHourAgo = System.currentTimeMillis() - (60 * 60 * 1000)
                    if (apkFile.lastModified() > oneHourAgo) {
                        Log.d(TAG, "Scanning existing APK: ${apkFile.name}")
                        scanApkFile(apkFile.absolutePath)
                        delay(1000) // Rate limit
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error scanning existing APKs: ${e.message}", e)
            }
        }
    }

    private fun scanApkFile(apkPath: String) {
        monitorScope.launch {
            try {
                showScanningNotification(File(apkPath).name)

                val result = apkScanner.scanApkFile(apkPath)

                when {
                    result.isVulnerable -> {
                        showVulnerableApkAlert(apkPath, result)
                    }
                    result.isSuspicious -> {
                        showSuspiciousApkWarning(apkPath, result)
                    }
                    else -> {
                        showSafeApkNotification(apkPath, result)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error scanning APK: ${e.message}", e)
                showScanErrorNotification(File(apkPath).name)
            }
        }
    }

    private fun showScanningNotification(fileName: String) {
        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_scan)
            .setContentTitle("Scanning APK")
            .setContentText("Analyzing $fileName...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(0, 0, true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(APK_SCAN_NOTIFICATION_ID, notification)
    }

    private fun showVulnerableApkAlert(apkPath: String, result: ApkScanner.ScanResult) {
        val fileName = File(apkPath).name
        val intent = Intent(context, DashboardActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val message = buildString {
            append("🚨 DANGEROUS APK DETECTED!\n\n")
            append("File: $fileName\n")
            result.packageInfo?.let {
                append("Package: ${it.packageName}\n")
                append("App: ${it.appName}\n")
            }
            append("\nRisk Score: ${result.riskScore}/100\n\n")
            append("Vulnerabilities:\n")
            result.vulnerabilities.take(5).forEach {
                append("• ${it.description}\n")
            }
            append("\n⚠️ DO NOT INSTALL THIS APK!")
        }

        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle("🚨 DANGEROUS APK")
            .setContentText("$fileName contains critical vulnerabilities!")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .setOngoing(true)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            .setColor(0xFFEF4444.toInt()) // Red
            .addAction(
                R.drawable.ic_uninstall,
                "Delete APK",
                createDeleteApkIntent(apkPath)
            )
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(APK_SCAN_NOTIFICATION_ID, notification)
    }

    private fun showSuspiciousApkWarning(apkPath: String, result: ApkScanner.ScanResult) {
        val fileName = File(apkPath).name
        val intent = Intent(context, DashboardActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val message = buildString {
            append("⚠️ SUSPICIOUS APK WARNING\n\n")
            append("File: $fileName\n")
            result.packageInfo?.let {
                append("Package: ${it.packageName}\n")
                append("App: ${it.appName}\n")
            }
            append("\nRisk Score: ${result.riskScore}/100\n\n")
            append("Issues found:\n")
            result.vulnerabilities.take(3).forEach {
                append("• ${it.description}\n")
            }
            append("\n⚠️ Install with caution!")
        }

        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle("⚠️ Suspicious APK")
            .setContentText("$fileName has suspicious characteristics")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setColor(0xFFF59E0B.toInt()) // Orange
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(APK_SCAN_NOTIFICATION_ID, notification)
    }

    private fun showSafeApkNotification(apkPath: String, result: ApkScanner.ScanResult) {
        val fileName = File(apkPath).name

        val message = buildString {
            append("✅ APK appears safe\n\n")
            append("File: $fileName\n")
            result.packageInfo?.let {
                append("Package: ${it.packageName}\n")
                append("App: ${it.appName}\n")
            }
            append("\nRisk Score: ${result.riskScore}/100\n")
            if (result.vulnerabilities.isNotEmpty()) {
                append("\nMinor notes:\n")
                result.vulnerabilities.take(2).forEach {
                    append("• ${it.description}\n")
                }
            }
        }

        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_check)
            .setContentTitle("✅ APK Scan Complete")
            .setContentText("$fileName - No critical issues found")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setColor(0xFF10B981.toInt()) // Green
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(APK_SCAN_NOTIFICATION_ID, notification)
    }

    private fun showScanErrorNotification(fileName: String) {
        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle("Scan Error")
            .setContentText("Unable to scan $fileName")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(APK_SCAN_NOTIFICATION_ID, notification)
    }

    private fun createDeleteApkIntent(apkPath: String): PendingIntent {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = android.net.Uri.fromFile(File(apkPath))
        }
        return PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "APK Scanner",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scans downloaded APK files for vulnerabilities"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
