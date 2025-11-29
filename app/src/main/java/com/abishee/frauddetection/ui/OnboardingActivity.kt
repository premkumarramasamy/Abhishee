package com.abishee.frauddetection.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.abishee.frauddetection.R
import com.abishee.frauddetection.databinding.ActivityOnboardingBinding
import com.google.android.material.button.MaterialButton

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var adapter: OnboardingAdapter

    private val onboardingItems = listOf(
        OnboardingItem(
            R.drawable.ic_shield_check,
            R.string.onboarding_title_1,
            R.string.onboarding_desc_1
        ),
        OnboardingItem(
            R.drawable.ic_monitor,
            R.string.onboarding_title_2,
            R.string.onboarding_desc_2
        ),
        OnboardingItem(
            R.drawable.ic_security,
            R.string.onboarding_title_3,
            R.string.onboarding_desc_3
        ),
        OnboardingItem(
            R.drawable.ic_ai_brain,
            R.string.onboarding_title_4,
            R.string.onboarding_desc_4
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewPager()
        setupIndicators()
        setupButtons()
    }

    private fun setupViewPager() {
        adapter = OnboardingAdapter(onboardingItems)
        binding.viewPager.adapter = adapter

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateIndicators(position)
                updateButton(position)
            }
        })
    }

    private fun setupIndicators() {
        val indicators = arrayOfNulls<View>(onboardingItems.size)
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        layoutParams.setMargins(8, 0, 8, 0)

        for (i in indicators.indices) {
            indicators[i] = View(this).apply {
                setBackgroundResource(R.drawable.indicator_inactive)
            }
            binding.indicator.addView(indicators[i])
        }
        updateIndicators(0)
    }

    private fun updateIndicators(position: Int) {
        for (i in 0 until binding.indicator.childCount) {
            val indicator = binding.indicator.getChildAt(i)
            indicator.setBackgroundResource(
                if (i == position) R.drawable.indicator_active
                else R.drawable.indicator_inactive
            )
        }
    }

    private fun updateButton(position: Int) {
        if (position == onboardingItems.size - 1) {
            binding.buttonNext.text = getString(R.string.get_started)
        } else {
            binding.buttonNext.text = getString(R.string.next)
        }
    }

    private fun setupButtons() {
        binding.buttonNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < onboardingItems.size - 1) {
                binding.viewPager.currentItem = current + 1
            } else {
                finishOnboarding()
            }
        }

        binding.buttonSkip.setOnClickListener {
            finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        val prefs = getSharedPreferences("abishee_prefs", MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_complete", true).apply()

        startActivity(Intent(this, PermissionActivity::class.java))
        finish()
    }
}

data class OnboardingItem(
    val iconRes: Int,
    val titleRes: Int,
    val descriptionRes: Int
)
