package com.abishee.frauddetection.data

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Scans APK files for vulnerabilities and malicious patterns
 */
class ApkScanner(private val context: Context) {

    companion object {
        private const val TAG = "ApkScanner"

        // Dangerous permissions that malware commonly requests
        private val DANGEROUS_PERMISSIONS = setOf(
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_SMS",
            "android.permission.CALL_PHONE",
            "android.permission.READ_CALL_LOG",
            "android.permission.WRITE_CALL_LOG",
            "android.permission.PROCESS_OUTGOING_CALLS",
            "android.permission.READ_CONTACTS",
            "android.permission.WRITE_CONTACTS",
            "android.permission.GET_ACCOUNTS",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.BIND_ACCESSIBILITY_SERVICE"
        )

        // Highly suspicious permissions
        private val HIGH_RISK_PERMISSIONS = setOf(
            "android.permission.SEND_SMS",
            "android.permission.CALL_PHONE",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.BIND_DEVICE_ADMIN",
            "android.permission.SYSTEM_ALERT_WINDOW"
        )

        // Malicious package name patterns
        private val MALICIOUS_PATTERNS = listOf(
            "hack", "crack", "cheat", "fake", "trojan",
            "backdoor", "keylog", "stealer", "rat"
        )
    }

    data class ScanResult(
        val isVulnerable: Boolean = false,
        val isSuspicious: Boolean = false,
        val riskScore: Int = 0, // 0-100, higher = more dangerous
        val vulnerabilities: List<Vulnerability> = emptyList(),
        val packageInfo: ApkPackageInfo? = null
    )

    data class Vulnerability(
        val severity: Severity,
        val category: Category,
        val description: String,
        val details: String = ""
    )

    enum class Severity {
        CRITICAL, HIGH, MEDIUM, LOW
    }

    enum class Category {
        PERMISSIONS,
        PACKAGE_NAME,
        CODE_ANALYSIS,
        SIGNATURE,
        REPUTATION
    }

    data class ApkPackageInfo(
        val packageName: String,
        val appName: String,
        val versionName: String,
        val versionCode: Long,
        val minSdkVersion: Int,
        val targetSdkVersion: Int,
        val permissions: List<String>,
        val fileSizeBytes: Long,
        val sha256: String
    )

    suspend fun scanApkFile(apkFilePath: String): ScanResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Scanning APK: $apkFilePath")

            val apkFile = File(apkFilePath)
            if (!apkFile.exists()) {
                return@withContext ScanResult(
                    isVulnerable = false,
                    vulnerabilities = listOf(
                        Vulnerability(
                            Severity.LOW,
                            Category.CODE_ANALYSIS,
                            "APK file not found"
                        )
                    )
                )
            }

            // Get package info
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageArchiveInfo(
                apkFilePath,
                PackageManager.GET_PERMISSIONS or PackageManager.GET_META_DATA
            )

            if (packageInfo == null) {
                return@withContext ScanResult(
                    isVulnerable = true,
                    riskScore = 70,
                    vulnerabilities = listOf(
                        Vulnerability(
                            Severity.HIGH,
                            Category.CODE_ANALYSIS,
                            "Invalid or corrupted APK file",
                            "Unable to parse APK structure"
                        )
                    )
                )
            }

            val vulnerabilities = mutableListOf<Vulnerability>()
            var riskScore = 0

            // Extract APK info
            val apkInfo = extractApkInfo(packageInfo, apkFile)

            // 1. Check package name
            val packageVulns = checkPackageName(apkInfo.packageName)
            vulnerabilities.addAll(packageVulns)
            riskScore += packageVulns.sumOf { getSeverityScore(it.severity) }

            // 2. Check permissions
            val permissionVulns = checkPermissions(apkInfo.permissions)
            vulnerabilities.addAll(permissionVulns)
            riskScore += permissionVulns.sumOf { getSeverityScore(it.severity) }

            // 3. Check for code patterns (basic)
            val codeVulns = checkCodePatterns(apkFile)
            vulnerabilities.addAll(codeVulns)
            riskScore += codeVulns.sumOf { getSeverityScore(it.severity) }

            // 4. Check signature
            val signatureVulns = checkSignature(packageInfo)
            vulnerabilities.addAll(signatureVulns)
            riskScore += signatureVulns.sumOf { getSeverityScore(it.severity) }

            // 5. Check SDK versions
            val sdkVulns = checkSdkVersions(apkInfo)
            vulnerabilities.addAll(sdkVulns)
            riskScore += sdkVulns.sumOf { getSeverityScore(it.severity) }

            // Determine if vulnerable or suspicious
            val isVulnerable = vulnerabilities.any { it.severity == Severity.CRITICAL || it.severity == Severity.HIGH }
            val isSuspicious = vulnerabilities.any { it.severity == Severity.MEDIUM } || riskScore > 30

            ScanResult(
                isVulnerable = isVulnerable,
                isSuspicious = isSuspicious && !isVulnerable,
                riskScore = riskScore.coerceIn(0, 100),
                vulnerabilities = vulnerabilities,
                packageInfo = apkInfo
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning APK: ${e.message}", e)
            ScanResult(
                isVulnerable = false,
                isSuspicious = true,
                riskScore = 50,
                vulnerabilities = listOf(
                    Vulnerability(
                        Severity.MEDIUM,
                        Category.CODE_ANALYSIS,
                        "Scan error: ${e.message}"
                    )
                )
            )
        }
    }

    private fun extractApkInfo(packageInfo: PackageInfo, apkFile: File): ApkPackageInfo {
        val permissions = packageInfo.requestedPermissions?.toList() ?: emptyList()
        val sha256 = calculateSha256(apkFile)

        return ApkPackageInfo(
            packageName = packageInfo.packageName,
            appName = packageInfo.applicationInfo?.loadLabel(context.packageManager)?.toString() ?: packageInfo.packageName,
            versionName = packageInfo.versionName ?: "unknown",
            versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            },
            minSdkVersion = packageInfo.applicationInfo?.minSdkVersion ?: 0,
            targetSdkVersion = packageInfo.applicationInfo?.targetSdkVersion ?: 0,
            permissions = permissions,
            fileSizeBytes = apkFile.length(),
            sha256 = sha256
        )
    }

    private fun checkPackageName(packageName: String): List<Vulnerability> {
        val vulnerabilities = mutableListOf<Vulnerability>()
        val lowercasePackage = packageName.lowercase()

        // Check for malicious patterns
        MALICIOUS_PATTERNS.forEach { pattern ->
            if (lowercasePackage.contains(pattern)) {
                vulnerabilities.add(
                    Vulnerability(
                        Severity.HIGH,
                        Category.PACKAGE_NAME,
                        "Suspicious package name",
                        "Package name contains '$pattern'"
                    )
                )
            }
        }

        // Check for fake apps mimicking popular ones
        if ((lowercasePackage.contains("whatsapp") && !lowercasePackage.startsWith("com.whatsapp")) ||
            (lowercasePackage.contains("facebook") && !lowercasePackage.startsWith("com.facebook")) ||
            (lowercasePackage.contains("instagram") && !lowercasePackage.startsWith("com.instagram"))) {
            vulnerabilities.add(
                Vulnerability(
                    Severity.CRITICAL,
                    Category.PACKAGE_NAME,
                    "Potential fake app",
                    "Package name mimics popular app but from different source"
                )
            )
        }

        return vulnerabilities
    }

    private fun checkPermissions(permissions: List<String>): List<Vulnerability> {
        val vulnerabilities = mutableListOf<Vulnerability>()

        val highRiskPerms = permissions.filter { it in HIGH_RISK_PERMISSIONS }
        val dangerousPerms = permissions.filter { it in DANGEROUS_PERMISSIONS }

        if (highRiskPerms.isNotEmpty()) {
            vulnerabilities.add(
                Vulnerability(
                    Severity.HIGH,
                    Category.PERMISSIONS,
                    "Requests high-risk permissions",
                    "Permissions: ${highRiskPerms.joinToString(", ")}"
                )
            )
        }

        if (dangerousPerms.size >= 5) {
            vulnerabilities.add(
                Vulnerability(
                    Severity.MEDIUM,
                    Category.PERMISSIONS,
                    "Requests many dangerous permissions",
                    "Total dangerous permissions: ${dangerousPerms.size}"
                )
            )
        }

        // Check for SMS + Call permissions together (common in fraud)
        val hasSMS = permissions.any { it.contains("SMS") }
        val hasCall = permissions.any { it.contains("CALL") }
        if (hasSMS && hasCall) {
            vulnerabilities.add(
                Vulnerability(
                    Severity.CRITICAL,
                    Category.PERMISSIONS,
                    "Requests both SMS and Call permissions",
                    "This combination is commonly used by fraud/spyware apps"
                )
            )
        }

        return vulnerabilities
    }

    private fun checkCodePatterns(apkFile: File): List<Vulnerability> {
        val vulnerabilities = mutableListOf<Vulnerability>()

        try {
            ZipFile(apkFile).use { zip ->
                val entries = zip.entries()
                val hasNativeLibs = entries.asSequence().any { it.name.contains(".so") }
                val hasDex = entries.asSequence().any { it.name.endsWith(".dex") }

                if (hasNativeLibs) {
                    vulnerabilities.add(
                        Vulnerability(
                            Severity.LOW,
                            Category.CODE_ANALYSIS,
                            "Contains native libraries",
                            "Native code can hide malicious behavior"
                        )
                    )
                }

                if (!hasDex) {
                    vulnerabilities.add(
                        Vulnerability(
                            Severity.HIGH,
                            Category.CODE_ANALYSIS,
                            "Missing DEX files",
                            "Unusual APK structure - may be packed/obfuscated"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking code patterns: ${e.message}")
        }

        return vulnerabilities
    }

    private fun checkSignature(packageInfo: PackageInfo): List<Vulnerability> {
        val vulnerabilities = mutableListOf<Vulnerability>()

        // Check if app is signed (basic check)
        val signatures = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures
        }

        if (signatures == null || signatures.isEmpty()) {
            vulnerabilities.add(
                Vulnerability(
                    Severity.CRITICAL,
                    Category.SIGNATURE,
                    "App is not properly signed",
                    "Unsigned apps are extremely dangerous"
                )
            )
        }

        return vulnerabilities
    }

    private fun checkSdkVersions(apkInfo: ApkPackageInfo): List<Vulnerability> {
        val vulnerabilities = mutableListOf<Vulnerability>()

        // Check for outdated target SDK
        if (apkInfo.targetSdkVersion < 28) { // Android 9.0
            vulnerabilities.add(
                Vulnerability(
                    Severity.MEDIUM,
                    Category.CODE_ANALYSIS,
                    "Outdated target SDK version",
                    "Target SDK ${apkInfo.targetSdkVersion} - may have security vulnerabilities"
                )
            )
        }

        return vulnerabilities
    }

    private fun calculateSha256(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating SHA-256: ${e.message}")
            "unknown"
        }
    }

    private fun getSeverityScore(severity: Severity): Int {
        return when (severity) {
            Severity.CRITICAL -> 30
            Severity.HIGH -> 20
            Severity.MEDIUM -> 10
            Severity.LOW -> 5
        }
    }
}
