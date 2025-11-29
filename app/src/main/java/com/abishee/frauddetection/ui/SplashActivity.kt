package com.abishee.frauddetection.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.abishee.frauddetection.R

class SplashActivity : AppCompatActivity() {

    private val splashDelay: Long = 1500 // 1.5 seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Start animations
        startAnimations()

        // Navigate to permission/dashboard after delay
        Handler(Looper.getMainLooper()).postDelayed({
            navigateToNext()
        }, splashDelay)
    }

    private fun startAnimations() {
        // Get views
        val logoIcon = findViewById<View>(R.id.logoIcon)
        val ripple1 = findViewById<View>(R.id.ripple1)
        val ripple2 = findViewById<View>(R.id.ripple2)
        val ripple3 = findViewById<View>(R.id.ripple3)

        // Apply pulse animation to logo
        val pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse_animation)
        logoIcon.startAnimation(pulseAnimation)

        // Apply ripple animations with delays
        val rippleAnimation1 = AnimationUtils.loadAnimation(this, R.anim.ripple_expand)
        val rippleAnimation2 = AnimationUtils.loadAnimation(this, R.anim.ripple_expand)
        val rippleAnimation3 = AnimationUtils.loadAnimation(this, R.anim.ripple_expand)

        // Start ripples with staggered delays for wave effect
        ripple1.postDelayed({
            ripple1.startAnimation(rippleAnimation1)
        }, 0)

        ripple2.postDelayed({
            ripple2.startAnimation(rippleAnimation2)
        }, 500)

        ripple3.postDelayed({
            ripple3.startAnimation(rippleAnimation3)
        }, 1000)
    }

    private fun navigateToNext() {
        // Check setup status
        val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
        val hasGrantedPermissions = prefs.getBoolean("permissions_granted", false)
        val hasMobileNumber = prefs.getBoolean("mobile_number_set", false)
        val hasPinSetup = prefs.getBoolean("pin_setup_complete", false)

        val intent = when {
            !hasGrantedPermissions -> Intent(this, PermissionActivity::class.java)
            !hasMobileNumber -> Intent(this, MobileNumberActivity::class.java)
            !hasPinSetup -> Intent(this, PinSetupActivity::class.java)
            else -> {
                // User is returning - show PIN verification
                Intent(this, PinSetupActivity::class.java).apply {
                    putExtra(PinSetupActivity.EXTRA_IS_VERIFICATION, true)
                }
            }
        }

        startActivity(intent)
        finish()
    }
}
