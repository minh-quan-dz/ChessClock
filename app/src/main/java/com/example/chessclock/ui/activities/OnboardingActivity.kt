package com.example.chessclock.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.chessclock.R
import com.example.chessclock.ui.adapters.OnboardingAdapter
import com.example.chessclock.ui.adapters.OnboardingPage
import com.example.chessclock.ui.base.BaseActivity
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.utils.LocaleHelper

/**
 * Onboarding Activity displays introduction screens to new users
 */
class OnboardingActivity : BaseActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var dotsIndicator: LinearLayout
    private lateinit var btnContinue: AppCompatButton
    private lateinit var adapter: OnboardingAdapter

    private val onboardingPages = listOf(
        OnboardingPage(
            R.drawable.ob1,
            R.string.onboarding_title_1,
            R.string.onboarding_desc_1
        ),
        OnboardingPage(
            R.drawable.ob2,
            R.string.onboarding_title_2,
            R.string.onboarding_desc_2
        ),
        OnboardingPage(
            R.drawable.ob3,
            R.string.onboarding_title_3,
            R.string.onboarding_desc_3
        )
    )

    override fun attachBaseContext(newBase: Context) {
        val store = SettingsStore(newBase)
        val languageCode = store.getLanguage()
        super.attachBaseContext(LocaleHelper.setLocale(newBase, languageCode))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.viewPager)
        dotsIndicator = findViewById(R.id.dotsIndicator)
        btnContinue = findViewById(R.id.btnContinue)

        // Setup ViewPager2
        adapter = OnboardingAdapter(onboardingPages)
        viewPager.adapter = adapter

        // Setup dots indicator
        setupDotsIndicator()
        setCurrentIndicator(0)

        // ViewPager page change listener
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                setCurrentIndicator(position)
                updateContinueButton(position)
            }
        })

        // Continue button click
        btnContinue.setOnClickListener {
            if (viewPager.currentItem < onboardingPages.size - 1) {
                viewPager.currentItem += 1
            } else {
                finishOnboarding()
            }
        }
    }

    private fun setupDotsIndicator() {
        dotsIndicator.removeAllViews()
        val dots = Array(onboardingPages.size) { ImageView(this) }

        dots.forEach { dot ->
            dot.setImageDrawable(
                ContextCompat.getDrawable(
                    this,
                    R.drawable.indicator_inactive
                )
            )
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(8, 0, 8, 0)
            dotsIndicator.addView(dot, params)
        }
    }

    private fun setCurrentIndicator(position: Int) {
        val childCount = dotsIndicator.childCount
        for (i in 0 until childCount) {
            val imageView = dotsIndicator.getChildAt(i) as ImageView
            if (i == position) {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(
                        this,
                        R.drawable.indicator_active
                    )
                )
            } else {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(
                        this,
                        R.drawable.indicator_inactive
                    )
                )
            }
        }
    }

    private fun updateContinueButton(position: Int) {
        if (position == onboardingPages.size - 1) {
            btnContinue.text = getString(R.string.btn_get_started)
        } else {
            btnContinue.text = getString(R.string.btn_continue)
        }
    }

    private fun finishOnboarding() {
        // Mark onboarding as completed
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_completed", true).apply()

        // Navigate to main activity
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}