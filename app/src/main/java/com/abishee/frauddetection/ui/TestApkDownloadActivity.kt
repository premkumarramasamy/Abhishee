package com.abishee.frauddetection.ui

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.abishee.frauddetection.databinding.ActivityTestApkDownloadBinding
import java.io.File
import java.io.FileOutputStream

class TestApkDownloadActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTestApkDownloadBinding
    private var downloadId: Long = -1

    companion object {
        private const val TAG = "TestApkDownload"

        // Test APK sources (legitimate open-source APKs for testing)
        private val TEST_APKS = listOf(
            TestApk(
                name = "F-Droid (Safe)",
                description = "Official F-Droid app - Safe open source app store",
                url = "https://f-droid.org/F-Droid.apk",
                expectedResult = "SAFE"
            ),
            TestApk(
                name = "Termux (Safe)",
                description = "Terminal emulator - Safe open source app",
                url = "https://f-droid.org/repo/com.termux_118.apk",
                expectedResult = "SAFE"
            )
        )
    }

    data class TestApk(
        val name: String,
        val description: String,
        val url: String,
        val expectedResult: String
    )

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (id == downloadId) {
                Toast.makeText(this@TestApkDownloadActivity, "Download complete! APK scanner will run automatically", Toast.LENGTH_LONG).show()
                binding.progressDownload.visibility = View.GONE
                binding.textDownloadStatus.text = "Download complete! Check notifications for scan results."
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestApkDownloadBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupUI()
        registerReceiver(downloadReceiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(downloadReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering receiver: ${e.message}")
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
        // Setup download buttons for test APKs
        binding.buttonDownloadSafe.setOnClickListener {
            downloadTestApk(TEST_APKS[0])
        }

        binding.buttonDownloadTermux.setOnClickListener {
            downloadTestApk(TEST_APKS[1])
        }

        // Create suspicious test APK locally
        binding.buttonCreateSuspicious.setOnClickListener {
            createSuspiciousTestApk()
        }

        // Create malicious test APK locally
        binding.buttonCreateMalicious.setOnClickListener {
            createMaliciousTestApk()
        }
    }

    private fun downloadTestApk(testApk: TestApk) {
        try {
            binding.progressDownload.visibility = View.VISIBLE
            binding.textDownloadStatus.text = "Downloading ${testApk.name}..."

            val request = DownloadManager.Request(Uri.parse(testApk.url))
                .setTitle(testApk.name)
                .setDescription("Test APK for malicious app detection")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "${testApk.name}.apk")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadId = downloadManager.enqueue(request)

            Toast.makeText(this, "Downloading ${testApk.name}...", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "Started download for ${testApk.name}")
        } catch (e: Exception) {
            Log.e(TAG, "Error downloading APK: ${e.message}", e)
            binding.progressDownload.visibility = View.GONE
            binding.textDownloadStatus.text = "Download failed: ${e.message}"
            Toast.makeText(this, "Download failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun createSuspiciousTestApk() {
        try {
            binding.textDownloadStatus.text = "Creating suspicious test APK..."

            // Create a dummy APK file with suspicious name
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val testFile = File(downloadsDir, "hack-tool-mod-cracked.apk")

            // Write a minimal APK structure (just for testing detection)
            FileOutputStream(testFile).use { fos ->
                // Write minimal ZIP/APK header (PK signature)
                fos.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
                // Write some dummy data
                fos.write("This is a test file for malicious app detection".toByteArray())
            }

            binding.textDownloadStatus.text = "Created: ${testFile.name}\nScanner should detect this as SUSPICIOUS"
            Toast.makeText(this, "Created suspicious test APK! Check notifications.", Toast.LENGTH_LONG).show()
            Log.d(TAG, "Created suspicious test APK: ${testFile.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Error creating test APK: ${e.message}", e)
            binding.textDownloadStatus.text = "Failed to create test APK: ${e.message}"
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun createMaliciousTestApk() {
        try {
            binding.textDownloadStatus.text = "Creating malicious test APK..."

            // Create a dummy APK file with malicious name patterns
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val testFile = File(downloadsDir, "fake-whatsapp-trojan.apk")

            // Write a minimal APK structure (just for testing detection)
            FileOutputStream(testFile).use { fos ->
                // Write minimal ZIP/APK header (PK signature)
                fos.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
                // Write some dummy data
                fos.write("This is a test file to trigger malicious detection".toByteArray())
            }

            binding.textDownloadStatus.text = "Created: ${testFile.name}\nScanner should detect this as MALICIOUS"
            Toast.makeText(this, "Created malicious test APK! Check notifications.", Toast.LENGTH_LONG).show()
            Log.d(TAG, "Created malicious test APK: ${testFile.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Error creating test APK: ${e.message}", e)
            binding.textDownloadStatus.text = "Failed to create test APK: ${e.message}"
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
