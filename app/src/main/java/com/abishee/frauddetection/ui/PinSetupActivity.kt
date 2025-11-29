package com.abishee.frauddetection.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.abishee.frauddetection.databinding.ActivityPinSetupBinding
import com.google.android.material.snackbar.Snackbar

class PinSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPinSetupBinding
    private var isConfirmMode = false
    private var firstPin = ""

    companion object {
        private const val TAG = "PinSetupActivity"
        const val EXTRA_IS_VERIFICATION = "is_verification"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        Log.d(TAG, "PinSetupActivity started")
        binding = ActivityPinSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isVerification = intent.getBooleanExtra(EXTRA_IS_VERIFICATION, false)

        if (isVerification) {
            setupVerificationMode()
        } else {
            setupRegistrationMode()
        }
    }

    private fun setupRegistrationMode() {
        binding.textTitle.text = "Create Your PIN"
        binding.textSubtitle.text = "Choose a 4-digit PIN to secure your app"

        setupPinInputs()
        updateIndicators(0)
    }

    private fun setupVerificationMode() {
        binding.textTitle.text = "Enter Your PIN"
        binding.textSubtitle.text = "Enter your 4-digit PIN to unlock"
        binding.layoutConfirmIndicators.visibility = View.GONE

        setupPinInputs()
        updateIndicators(0)
    }

    private fun setupPinInputs() {
        val pinInputs = listOf(
            binding.pin1, binding.pin2, binding.pin3, binding.pin4
        )

        pinInputs.forEachIndexed { index, editText ->
            editText.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1) {
                        // Move to next input
                        if (index < pinInputs.size - 1) {
                            pinInputs[index + 1].requestFocus()
                        } else {
                            // All digits entered
                            handlePinComplete()
                        }
                        updateIndicators(index + 1)
                    } else if (s?.isEmpty() == true && index > 0) {
                        // Move to previous input on delete
                        pinInputs[index - 1].requestFocus()
                        updateIndicators(index - 1)
                    } else {
                        updateIndicators(index)
                    }
                }
            })

            // Handle backspace
            editText.setOnKeyListener { _, keyCode, event ->
                if (keyCode == android.view.KeyEvent.KEYCODE_DEL && editText.text.isEmpty() && index > 0) {
                    pinInputs[index - 1].requestFocus()
                    pinInputs[index - 1].setText("")
                }
                false
            }
        }
    }

    private fun updateIndicators(filledCount: Int) {
        val indicators = listOf(
            binding.indicator1, binding.indicator2, binding.indicator3, binding.indicator4
        )

        indicators.forEachIndexed { index, view ->
            view.alpha = if (index < filledCount) 1.0f else 0.3f
        }
    }

    private fun updateConfirmIndicators(filledCount: Int) {
        val indicators = listOf(
            binding.indicatorConfirm1, binding.indicatorConfirm2,
            binding.indicatorConfirm3, binding.indicatorConfirm4
        )

        indicators.forEachIndexed { index, view ->
            view.alpha = if (index < filledCount) 1.0f else 0.3f
        }
    }

    private fun handlePinComplete() {
        val enteredPin = getPinValue()
        val isVerification = intent.getBooleanExtra(EXTRA_IS_VERIFICATION, false)

        if (isVerification) {
            // Verify PIN
            verifyPin(enteredPin)
        } else {
            // Registration mode
            if (!isConfirmMode) {
                // First entry - ask for confirmation
                firstPin = enteredPin
                isConfirmMode = true
                switchToConfirmMode()
            } else {
                // Confirm entry
                if (enteredPin == firstPin) {
                    savePin(enteredPin)
                    navigateToDashboard()
                } else {
                    showError("PINs don't match. Please try again.")
                    resetToFirstEntry()
                }
            }
        }
    }

    private fun switchToConfirmMode() {
        binding.textTitle.text = "Confirm Your PIN"
        binding.textSubtitle.text = "Enter the same 4-digit PIN again"
        binding.layoutConfirmIndicators.visibility = View.VISIBLE

        // Clear inputs
        clearPinInputs()
        binding.pin1.requestFocus()
    }

    private fun resetToFirstEntry() {
        isConfirmMode = false
        firstPin = ""
        binding.textTitle.text = "Create Your PIN"
        binding.textSubtitle.text = "Choose a 4-digit PIN to secure your app"
        binding.layoutConfirmIndicators.visibility = View.GONE

        clearPinInputs()
        binding.pin1.requestFocus()
    }

    private fun clearPinInputs() {
        binding.pin1.setText("")
        binding.pin2.setText("")
        binding.pin3.setText("")
        binding.pin4.setText("")
        updateIndicators(0)
        updateConfirmIndicators(0)
    }

    private fun getPinValue(): String {
        return "${binding.pin1.text}${binding.pin2.text}${binding.pin3.text}${binding.pin4.text}"
    }

    private fun verifyPin(enteredPin: String) {
        val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
        val savedPin = prefs.getString("user_pin", "")

        if (enteredPin == savedPin) {
            Log.d(TAG, "PIN verified successfully")
            navigateToDashboard()
        } else {
            showError("Incorrect PIN. Please try again.")
            clearPinInputs()
            binding.pin1.requestFocus()
        }
    }

    private fun savePin(pin: String) {
        val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
        prefs.edit().apply {
            putString("user_pin", pin)
            putBoolean("pin_setup_complete", true)
            apply()
        }
        Log.d(TAG, "PIN saved successfully")
    }

    private fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun navigateToDashboard() {
        Log.d(TAG, "Navigating to Dashboard")
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    override fun onBackPressed() {
        // Prevent going back during PIN setup
        if (intent.getBooleanExtra(EXTRA_IS_VERIFICATION, false)) {
            // In verification mode, allow back to exit app
            finishAffinity()
        }
    }
}
