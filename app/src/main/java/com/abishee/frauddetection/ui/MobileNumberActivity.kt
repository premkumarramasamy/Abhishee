package com.abishee.frauddetection.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.abishee.frauddetection.databinding.ActivityMobileNumberBinding
import com.google.android.material.snackbar.Snackbar

class MobileNumberActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMobileNumberBinding

    companion object {
        private const val TAG = "MobileNumberActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        Log.d(TAG, "MobileNumberActivity started")
        binding = ActivityMobileNumberBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
    }

    private fun setupUI() {
        // Auto-format mobile number input
        binding.editTextMobile.addTextChangedListener(object : TextWatcher {
            private var isFormatting = false
            private var deletingHyphen = false
            private var hyphenStart = 0

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                if (count == 1 && after == 0 && s?.get(start) == ' ') {
                    deletingHyphen = true
                    hyphenStart = start
                }
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (isFormatting) return

                isFormatting = true

                // Remove all non-digits
                val digits = s.toString().replace(Regex("[^0-9]"), "")

                // Format as: XXXXX XXXXX (5 digits, space, 5 digits)
                val formatted = when {
                    digits.length <= 5 -> digits
                    digits.length <= 10 -> "${digits.substring(0, 5)} ${digits.substring(5)}"
                    else -> "${digits.substring(0, 5)} ${digits.substring(5, 10)}"
                }

                if (formatted != s.toString()) {
                    s?.replace(0, s.length, formatted)
                }

                isFormatting = false
            }
        })

        // Continue button
        binding.buttonContinue.setOnClickListener {
            val mobileNumber = binding.editTextMobile.text.toString().replace(" ", "")

            if (validateMobileNumber(mobileNumber)) {
                saveMobileNumber(mobileNumber)
                navigateToDashboard()
            } else {
                Snackbar.make(
                    binding.root,
                    "Please enter a valid 10-digit mobile number",
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }

        // Skip button
        binding.buttonSkip.setOnClickListener {
            navigateToDashboard()
        }
    }

    private fun validateMobileNumber(number: String): Boolean {
        // Check if it's exactly 10 digits and starts with 6-9 (Indian mobile numbers)
        return number.length == 10 && number[0] in '6'..'9'
    }

    private fun saveMobileNumber(number: String) {
        val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
        prefs.edit().apply {
            putString("user_mobile_number", number)
            putBoolean("mobile_number_set", true)
            apply()
        }
        Log.d(TAG, "Mobile number saved: ${number.substring(0, 2)}********")
    }

    private fun navigateToDashboard() {
        Log.d(TAG, "Navigating to PIN Setup")
        startActivity(Intent(this, PinSetupActivity::class.java))
        finish()
    }
}
