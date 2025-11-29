package com.abishee.frauddetection.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.abishee.frauddetection.R
import com.abishee.frauddetection.analyzer.ContactProtectionAnalyzer
import com.abishee.frauddetection.data.ContactAnalysisResult
import com.abishee.frauddetection.databinding.ActivityContactsProtectionBinding
import kotlinx.coroutines.launch

class ContactsProtectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContactsProtectionBinding
    private lateinit var analyzer: ContactProtectionAnalyzer
    private val suspiciousContacts = mutableListOf<ContactAnalysisResult>()

    companion object {
        private const val TAG = "ContactsProtection"
        private const val PERMISSION_REQUEST_CODE = 200
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactsProtectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        analyzer = ContactProtectionAnalyzer(this)

        setupToolbar()
        setupUI()
        checkPermissions()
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
            if (hasRequiredPermissions()) {
                startScan()
            } else {
                requestPermissions()
            }
        }
    }

    private fun checkPermissions() {
        if (!hasRequiredPermissions()) {
            showPermissionExplanationDialog()
        } else {
            loadQuickStats()
        }
    }

    private fun hasRequiredPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_SMS
                ) == PackageManager.PERMISSION_GRANTED
    }

    private fun showPermissionExplanationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage("To protect you from fraudulent contacts, we need permission to:\n\n" +
                    "📞 Read Contacts - Scan your contact list\n" +
                    "💬 Read SMS - Analyze message patterns\n\n" +
                    "Your data is analyzed locally and never sent to external servers.")
            .setPositiveButton("Grant Permissions") { _, _ ->
                requestPermissions()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_SMS
            ),
            PERMISSION_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Log.d(TAG, "All permissions granted")
                loadQuickStats()
            } else {
                Log.w(TAG, "Permissions denied")
                binding.textScanStatus.text = "❌ Permissions required to scan contacts"
            }
        }
    }

    private fun loadQuickStats() {
        lifecycleScope.launch {
            try {
                val stats = analyzer.getQuickStats()
                val contacts = stats["phone_contacts"] ?: 0
                val sms = stats["sms_messages"] ?: 0

                binding.textContactsScanned.text = contacts.toString()
                binding.textSmsAnalyzed.text = sms.toString()

                Log.d(TAG, "Quick stats: Contacts=$contacts, SMS=$sms")
            } catch (e: Exception) {
                Log.e(TAG, "Error loading quick stats", e)
            }
        }
    }

    private fun startScan() {
        binding.progressIndicator.visibility = View.VISIBLE
        binding.buttonScan.isEnabled = false
        binding.textScanStatus.text = "Starting scan..."
        binding.textProtectionStatus.text = "SCANNING"

        suspiciousContacts.clear()

        lifecycleScope.launch {
            try {
                val results = analyzer.performComprehensiveScan { progress ->
                    runOnUiThread {
                        binding.textScanStatus.text = progress.message
                        Log.d(TAG, "${progress.phase}: ${progress.message}")
                    }
                }

                suspiciousContacts.addAll(results)
                displayResults(results)

            } catch (e: Exception) {
                Log.e(TAG, "Error during scan", e)
                runOnUiThread {
                    binding.textScanStatus.text = "❌ Error during scan: ${e.message}"
                    binding.progressIndicator.visibility = View.GONE
                    binding.buttonScan.isEnabled = true
                }
            }
        }
    }

    private fun displayResults(results: List<ContactAnalysisResult>) {
        binding.progressIndicator.visibility = View.GONE
        binding.buttonScan.isEnabled = true

        // Update stats
        binding.textThreatsFound.text = results.size.toString()

        // Update protection status
        binding.textProtectionStatus.text = when {
            results.isEmpty() -> "SECURE"
            results.size <= 2 -> "WARNING"
            else -> "AT RISK"
        }

        if (results.isNotEmpty()) {
            // Show threat details
            val critical = results.count { it.contact.riskLevel == com.abishee.frauddetection.data.ContactRiskLevel.CRITICAL }
            val high = results.count { it.contact.riskLevel == com.abishee.frauddetection.data.ContactRiskLevel.HIGH }
            val medium = results.count { it.contact.riskLevel == com.abishee.frauddetection.data.ContactRiskLevel.MEDIUM }

            binding.textScanStatus.text = "⚠️ Found $critical critical, $high high, $medium medium risk contacts"
            binding.textSuspiciousContactsTitle.visibility = View.VISIBLE

            // Setup RecyclerView
            binding.recyclerViewSuspiciousContacts.layoutManager = LinearLayoutManager(this)
            binding.recyclerViewSuspiciousContacts.adapter = SuspiciousContactsAdapter(results) { contact ->
                showContactDetails(contact)
            }

            Log.d(TAG, "Displayed ${results.size} suspicious contacts")

        } else {
            binding.textScanStatus.text = "✅ All contacts appear safe!"
            binding.textSuspiciousContactsTitle.visibility = View.GONE
            Log.d(TAG, "No suspicious contacts found")
        }
    }

    private fun showContactDetails(result: ContactAnalysisResult) {
        val contact = result.contact
        val indicators = result.indicators.joinToString("\n") { "• ${it.description}" }

        val message = buildString {
            append("📱 Phone: ${contact.phoneNumber}\n\n")
            append("🎯 Risk Score: ${contact.riskScore}/100\n")
            append("⚠️ Risk Level: ${contact.riskLevel}\n")
            append("📊 Confidence: ${result.confidence}%\n\n")

            if (contact.sources.isNotEmpty()) {
                append("📍 Found in:\n")
                contact.sources.forEach { source ->
                    append("  • ${source.name.replace("_", " ")}\n")
                }
                append("\n")
            }

            if (contact.messageCount > 0) {
                append("💬 Messages: ${contact.messageCount}\n")
            }

            if (contact.upiTransactionCount > 0) {
                append("💰 UPI Transactions: ${contact.upiTransactionCount}\n")
            }

            if (result.indicators.isNotEmpty()) {
                append("\n⚠️ Fraud Indicators:\n$indicators\n\n")
            }

            append("💡 Recommendation:\n${result.recommendation}")
        }

        AlertDialog.Builder(this)
            .setTitle(contact.name)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNeutralButton("Block Contact") { _, _ ->
                // TODO: Implement blocking
                showBlockConfirmation(contact.name, contact.phoneNumber)
            }
            .show()
    }

    private fun showBlockConfirmation(name: String, phoneNumber: String) {
        AlertDialog.Builder(this)
            .setTitle("Block Contact?")
            .setMessage("Do you want to block $name ($phoneNumber)?\n\nNote: Blocking functionality requires additional system permissions.")
            .setPositiveButton("Block") { _, _ ->
                // TODO: Implement actual blocking
                Log.d(TAG, "User chose to block: $phoneNumber")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
