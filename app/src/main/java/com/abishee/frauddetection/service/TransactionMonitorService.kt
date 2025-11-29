package com.abishee.frauddetection.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
import com.abishee.frauddetection.R
import com.abishee.frauddetection.data.FraudCheckResult
import com.abishee.frauddetection.data.FraudDatabaseManager
import com.abishee.frauddetection.data.FraudType
import com.abishee.frauddetection.ui.DashboardActivity

class TransactionMonitorService : AccessibilityService() {

    private lateinit var fraudDatabase: FraudDatabaseManager
    private val alertedTransactions = mutableSetOf<String>() // Track what we've alerted on
    private var lastEventTime = 0L

    companion object {
        private const val TAG = "TransactionMonitor"
        private const val NOTIFICATION_CHANNEL_ID = "fraud_alerts"
        private const val NOTIFICATION_ID = 9999
        private const val MIN_EVENT_INTERVAL_MS = 2000L // 2 seconds between checks

        // List of financial/payment app package names to monitor
        private val FINANCIAL_APPS = setOf(
            // Indian Payment Apps
            "com.phonepe.app",                          // PhonePe
            "com.google.android.apps.nbu.paisa.user",   // Google Pay
            "net.one97.paytm",                          // Paytm
            "in.amazon.mShop.android.shopping",         // Amazon Pay
            "com.mobikwik_new",                         // MobiKwik
            "com.freecharge.android",                   // FreeCharge
            "in.org.npci.upiapp",                       // BHIM UPI

            // Banking Apps
            "com.sbi.lotusintouch",                     // SBI Yono
            "com.axis.mobile",                          // Axis Mobile
            "com.icicibank.pockets",                    // ICICI Pockets
            "com.icicibank.imobile",                    // iMobile ICICI
            "com.hdfc.payzapp",                         // HDFC PayZapp
            "com.snapwork.hdfc",                        // HDFC Mobile Banking
            "com.finansys.mybankworld",                 // Kotak Mobile Banking

            // Investment & Trading Apps
            "com.zerodha.kite3",                        // Zerodha
            "com.msf.kworld.android",                   // Groww
            "in.co.upstox.UpstoxPro",                   // Upstox

            // E-commerce with Payment
            "com.flipkart.android"                      // Flipkart
        )

        private val APP_NAMES = mapOf(
            "net.one97.paytm" to "Paytm",
            "com.phonepe.app" to "PhonePe",
            "com.google.android.apps.nbu.paisa.user" to "Google Pay",
            "in.amazon.mShop.android.shopping" to "Amazon Pay",
            "com.mobikwik_new" to "MobiKwik",
            "in.org.npci.upiapp" to "BHIM UPI"
        )
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "========================================")
        Log.d(TAG, "TransactionMonitorService starting...")
        Log.d(TAG, "========================================")

        // Initialize fraud database
        fraudDatabase = FraudDatabaseManager.getInstance(applicationContext)
        fraudDatabase.debugDumpData()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()

        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                        AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                   AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            notificationTimeout = 100
        }

        serviceInfo = info
        createNotificationChannel()

        Log.d(TAG, "========================================")
        Log.d(TAG, "✅ Transaction Monitor Service Connected!")
        Log.d(TAG, "Monitoring ${FINANCIAL_APPS.size} financial apps")
        Log.d(TAG, "========================================")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return

        // Only monitor financial apps
        if (!FINANCIAL_APPS.contains(packageName)) return

        // Rate limiting - don't check too frequently
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastEventTime < MIN_EVENT_INTERVAL_MS) return
        lastEventTime = currentTime

        // Get screen content
        val rootNode = rootInActiveWindow ?: return

        try {
            val screenText = extractAllText(rootNode)
            val inputFields = findEditTextValues(rootNode)

            // Check for fraud
            val allText = (screenText + inputFields).joinToString(" ")
            checkForFraud(packageName, allText)

        } finally {
            rootNode.recycle()
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Service interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
    }

    /**
     * Check if text contains fraud UPI/phone and alert if found
     */
    private fun checkForFraud(packageName: String, text: String) {
        val fraudResult = fraudDatabase.checkTransaction(text)

        if (fraudResult.isFraud) {
            val identifier = fraudResult.identifier ?: return

            // Create unique key for this transaction
            val transactionKey = "$packageName:$identifier"

            // Only alert once per transaction
            if (alertedTransactions.contains(transactionKey)) {
                return // Already alerted for this transaction
            }

            // Mark as alerted
            alertedTransactions.add(transactionKey)

            // Log fraud details
            logFraudAlert(packageName, fraudResult)

            // Show notification
            showFraudNotification(packageName, fraudResult)

            // Clean up old alerts (keep last 50)
            if (alertedTransactions.size > 50) {
                val toRemove = alertedTransactions.take(alertedTransactions.size - 50)
                alertedTransactions.removeAll(toRemove.toSet())
            }
        }
    }

    /**
     * Log fraud alert details
     */
    private fun logFraudAlert(packageName: String, fraudResult: FraudCheckResult) {
        Log.d(TAG, "")
        Log.d(TAG, "🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨")
        Log.d(TAG, "⚠️  FRAUD ALERT DETECTED!")
        Log.d(TAG, "🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨")
        Log.d(TAG, "App: ${getAppName(packageName)}")
        Log.d(TAG, "Type: ${fraudResult.type}")
        Log.d(TAG, "Suspicious ${if (fraudResult.type == FraudType.UPI) "UPI ID" else "Phone"}: ${fraudResult.identifier}")

        fraudResult.muleInfo?.let { info ->
            Log.d(TAG, "")
            Log.d(TAG, "⚠️  MULE ACCOUNT DETAILS:")
            if (info.name.isNotEmpty()) Log.d(TAG, "Name: ${info.name}")
            if (info.phone.isNotEmpty()) Log.d(TAG, "Phone: ${info.phone}")
            if (info.upi.isNotEmpty()) Log.d(TAG, "UPI: ${info.upi}")
            if (info.bank.isNotEmpty()) Log.d(TAG, "Location: ${info.bank}")
        }

        Log.d(TAG, "")
        Log.d(TAG, "🚨 DO NOT PROCEED WITH THIS TRANSACTION!")
        Log.d(TAG, "🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨🚨")
        Log.d(TAG, "")
    }

    /**
     * Show persistent fraud notification
     */
    private fun showFraudNotification(packageName: String, fraudResult: FraudCheckResult) {
        val appName = getAppName(packageName)
        val identifier = fraudResult.identifier ?: "unknown"

        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        // Build detailed message
        val message = buildString {
            append("⚠️ Suspicious ${if (fraudResult.type == FraudType.UPI) "UPI ID" else "phone number"} detected!\n\n")
            append("$identifier\n\n")
            fraudResult.muleInfo?.let { info ->
                if (info.name.isNotEmpty()) {
                    append("Mule Account: ${info.name}\n")
                }
            }
            append("\n🚨 DO NOT PROCEED WITH THIS TRANSACTION!")
        }

        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_security)
            .setContentTitle("🚨 FRAUD ALERT - $appName")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false) // Don't auto-dismiss
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            .setOngoing(true) // Make it persistent
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Extract all text from the screen
     */
    private fun extractAllText(node: AccessibilityNodeInfo): List<String> {
        val textList = mutableListOf<String>()

        node.text?.toString()?.takeIf { it.isNotEmpty() }?.let { textList.add(it) }
        node.contentDescription?.toString()?.takeIf { it.isNotEmpty() }?.let { textList.add(it) }

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { childNode ->
                textList.addAll(extractAllText(childNode))
                childNode.recycle()
            }
        }

        return textList
    }

    /**
     * Find all EditText field values
     */
    private fun findEditTextValues(node: AccessibilityNodeInfo): List<String> {
        val values = mutableListOf<String>()

        if (node.className == "android.widget.EditText") {
            node.text?.toString()?.takeIf { it.isNotEmpty() }?.let { values.add(it) }
        }

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { childNode ->
                values.addAll(findEditTextValues(childNode))
                childNode.recycle()
            }
        }

        return values
    }

    /**
     * Create notification channel for fraud alerts
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Fraud Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical fraud detection alerts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Get friendly app name
     */
    private fun getAppName(packageName: String): String {
        return APP_NAMES[packageName] ?: packageName.split(".").lastOrNull()?.capitalize() ?: packageName
    }
}
