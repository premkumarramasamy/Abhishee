package com.abishee.frauddetection.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Telephony
import android.util.Log
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.abishee.frauddetection.databinding.ActivitySmsScannerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.regex.Pattern

class SMSScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySmsScannerBinding
    private lateinit var resultsAdapter: SMSResultsAdapter
    private val suspiciousMessages = mutableListOf<SuspiciousSMS>()

    companion object {
        private const val TAG = "SMSScannerActivity"
        private const val SMS_PERMISSION_REQUEST = 200

        // Phishing URL patterns
        private val SUSPICIOUS_PATTERNS = listOf(
            Pattern.compile("bit\\.ly|tinyurl\\.com|goo\\.gl", Pattern.CASE_INSENSITIVE),
            Pattern.compile("verify.*account|confirm.*identity|update.*payment", Pattern.CASE_INSENSITIVE),
            Pattern.compile("urgent|suspended|locked|expired", Pattern.CASE_INSENSITIVE),
            Pattern.compile("click.*here|click.*link", Pattern.CASE_INSENSITIVE),
            Pattern.compile("prize|winner|claim.*reward", Pattern.CASE_INSENSITIVE)
        )

        // URL extraction pattern
        private val URL_PATTERN = Pattern.compile(
            "(?:(?:https?|ftp)://)?[\\w/\\-?=%.]+\\.[\\w/\\-?=%.]+"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySmsScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupUI()
        setupRecyclerView()
        checkSmsPermission()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupUI() {
        // Scan All SMS button
        binding.buttonScanAllSMS.setOnClickListener {
            if (hasSmsPermission()) {
                scanAllSMS()
            } else {
                requestSmsPermission()
            }
        }

        // Scan Link button
        binding.buttonScanLink.setOnClickListener {
            binding.cardManualInput.visibility = View.VISIBLE
        }

        // Check Link button
        binding.buttonCheckLink.setOnClickListener {
            val link = binding.editTextLink.text.toString().trim()
            if (link.isEmpty()) {
                binding.editTextLink.error = "Enter a link to scan"
                return@setOnClickListener
            }
            checkSingleLink(link)
        }
    }

    private fun setupRecyclerView() {
        resultsAdapter = SMSResultsAdapter(suspiciousMessages)
        binding.recyclerViewResults.apply {
            layoutManager = LinearLayoutManager(this@SMSScannerActivity)
            adapter = resultsAdapter
        }
    }

    private fun checkSmsPermission() {
        if (!hasSmsPermission()) {
            showPermissionRationale()
        }
    }

    private fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestSmsPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_SMS),
            SMS_PERMISSION_REQUEST
        )
    }

    private fun showPermissionRationale() {
        AlertDialog.Builder(this)
            .setTitle("SMS Permission Required")
            .setMessage("To scan SMS messages for suspicious links, we need permission to read your SMS.\n\nYour messages are only analyzed locally and never sent to external servers.")
            .setPositiveButton("Grant Permission") { _, _ ->
                requestSmsPermission()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun scanAllSMS() {
        binding.cardScanning.visibility = View.VISIBLE
        binding.textScanStatus.text = "Scanning messages..."

        lifecycleScope.launch {
            try {
                val messages = readAllSMS()
                val suspicious = analyzeSMSMessages(messages)

                withContext(Dispatchers.Main) {
                    binding.cardScanning.visibility = View.GONE
                    updateResults(suspicious, messages.size)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error scanning SMS", e)
                withContext(Dispatchers.Main) {
                    binding.cardScanning.visibility = View.GONE
                    showError("Failed to scan messages: ${e.message}")
                }
            }
        }
    }

    private suspend fun readAllSMS(): List<SMSMessage> = withContext(Dispatchers.IO) {
        val messages = mutableListOf<SMSMessage>()

        try {
            val cursor = contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(
                    Telephony.Sms._ID,
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE
                ),
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )

            cursor?.use {
                val idIndex = it.getColumnIndex(Telephony.Sms._ID)
                val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)

                while (it.moveToNext()) {
                    val id = it.getLong(idIndex)
                    val address = it.getString(addressIndex) ?: "Unknown"
                    val body = it.getString(bodyIndex) ?: ""
                    val date = it.getLong(dateIndex)

                    messages.add(SMSMessage(id, address, body, date))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading SMS", e)
        }

        messages
    }

    private suspend fun analyzeSMSMessages(messages: List<SMSMessage>): List<SuspiciousSMS> =
        withContext(Dispatchers.Default) {
            val suspicious = mutableListOf<SuspiciousSMS>()

            for (message in messages) {
                val urls = extractUrls(message.body)
                if (urls.isNotEmpty()) {
                    val suspiciousUrls = urls.filter { isSuspiciousLink(it) }
                    if (suspiciousUrls.isNotEmpty()) {
                        val reasons = detectSuspiciousPatterns(message.body)
                        suspicious.add(
                            SuspiciousSMS(
                                sender = message.address,
                                message = message.body,
                                urls = suspiciousUrls,
                                reasons = reasons,
                                timestamp = message.date
                            )
                        )
                    }
                }
            }

            suspicious
        }

    private fun extractUrls(text: String): List<String> {
        val urls = mutableListOf<String>()
        val matcher = URL_PATTERN.matcher(text)

        while (matcher.find()) {
            var url = matcher.group()
            // Add protocol if missing
            if (!url.startsWith("http")) {
                url = "http://$url"
            }
            urls.add(url)
        }

        return urls
    }

    private fun isSuspiciousLink(url: String): Boolean {
        try {
            val uri = Uri.parse(url)
            val host = uri.host?.toLowerCase() ?: return false

            // Check for URL shorteners
            if (host.contains("bit.ly") || host.contains("tinyurl.com") ||
                host.contains("goo.gl") || host.contains("t.co")) {
                return true
            }

            // Check for suspicious TLDs
            val suspiciousTLDs = listOf(".tk", ".ml", ".ga", ".cf", ".gq", ".xyz")
            if (suspiciousTLDs.any { host.endsWith(it) }) {
                return true
            }

            // Check for IP addresses
            if (host.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+"))) {
                return true
            }

            // Check for multiple dots (subdomain obfuscation)
            if (host.count { it == '.' } > 3) {
                return true
            }

            return false
        } catch (e: Exception) {
            return false
        }
    }

    private fun detectSuspiciousPatterns(text: String): List<String> {
        val reasons = mutableListOf<String>()

        for (pattern in SUSPICIOUS_PATTERNS) {
            if (pattern.matcher(text).find()) {
                reasons.add(getReasonForPattern(pattern))
            }
        }

        return reasons
    }

    private fun getReasonForPattern(pattern: Pattern): String {
        return when {
            pattern.pattern().contains("bit.ly") -> "Contains URL shortener"
            pattern.pattern().contains("verify") -> "Account verification request"
            pattern.pattern().contains("urgent") -> "Uses urgency tactics"
            pattern.pattern().contains("click") -> "Requests clicking link"
            pattern.pattern().contains("prize") -> "Prize/reward claim"
            else -> "Suspicious pattern detected"
        }
    }

    private fun checkSingleLink(link: String) {
        binding.cardScanning.visibility = View.VISIBLE
        binding.textScanStatus.text = "Analyzing link..."

        lifecycleScope.launch {
            try {
                val isSuspicious = withContext(Dispatchers.Default) {
                    isSuspiciousLink(link)
                }

                withContext(Dispatchers.Main) {
                    binding.cardScanning.visibility = View.GONE
                    binding.cardManualInput.visibility = View.GONE
                    binding.editTextLink.text?.clear()

                    if (isSuspicious) {
                        val reasons = detectSuspiciousPatterns(link)
                        showLinkResult(link, true, reasons)
                    } else {
                        showLinkResult(link, false, emptyList())
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking link", e)
                withContext(Dispatchers.Main) {
                    binding.cardScanning.visibility = View.GONE
                    showError("Failed to analyze link: ${e.message}")
                }
            }
        }
    }

    private fun showLinkResult(link: String, suspicious: Boolean, reasons: List<String>) {
        val title = if (suspicious) "⚠️ Suspicious Link" else "✅ Link Appears Safe"
        val message = buildString {
            append("Link: $link\n\n")
            if (suspicious) {
                append("Potential Issues:\n")
                reasons.forEach { append("• $it\n") }
                append("\nCaution: Do not click this link unless you trust the source.")
            } else {
                append("No obvious red flags detected.\n\n")
                append("Note: This is a basic analysis. Always verify the sender before clicking links.")
            }
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun updateResults(suspicious: List<SuspiciousSMS>, totalScanned: Int) {
        suspiciousMessages.clear()
        suspiciousMessages.addAll(suspicious)
        resultsAdapter.notifyDataSetChanged()

        // Update statistics
        binding.textTotalScanned.text = totalScanned.toString()
        binding.textSuspiciousFound.text = suspicious.size.toString()
        binding.textSafeFound.text = (totalScanned - suspicious.size).toString()

        // Show/hide results
        if (suspicious.isNotEmpty()) {
            binding.textResultsTitle.visibility = View.VISIBLE
            binding.recyclerViewResults.visibility = View.VISIBLE
            binding.layoutEmptyState.visibility = View.GONE
        } else {
            binding.textResultsTitle.visibility = View.GONE
            binding.recyclerViewResults.visibility = View.GONE
            binding.layoutEmptyState.visibility = View.VISIBLE

            AlertDialog.Builder(this)
                .setTitle("✅ All Clear!")
                .setMessage("No suspicious messages found.\n\nScanned $totalScanned messages.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            SMS_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    scanAllSMS()
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("Permission Denied")
                        .setMessage("SMS scanning requires permission to read messages.\n\nYou can still scan individual links manually.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        }
    }
}

// Data classes
data class SMSMessage(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long
)

data class SuspiciousSMS(
    val sender: String,
    val message: String,
    val urls: List<String>,
    val reasons: List<String>,
    val timestamp: Long
)
