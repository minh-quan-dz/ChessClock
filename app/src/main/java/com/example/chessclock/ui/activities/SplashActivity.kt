package com.example.chessclock.ui.activities

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.chessclock.R
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.utils.LocaleHelper
import java.util.Locale

/**
 * Splash screen activity that displays app branding and loading progress
 * before navigating to the main activity.
 */
class SplashActivity : AppCompatActivity() {

    private lateinit var progressBar: ProgressBar
    private lateinit var tvLoading: TextView
    private lateinit var centerContent: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private var progressStatus = 0

    override fun attachBaseContext(newBase: Context) {
        // Force English as default language on first launch
        val store = SettingsStore(newBase)
        var languageCode = store.getLanguage()

        // If no language saved yet, default to English
        if (languageCode.isEmpty() || languageCode == "default") {
            languageCode = "en"
            store.setLanguage(languageCode)
        }

        val context = updateBaseContextLocale(newBase, languageCode)
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Apply saved language BEFORE setContentView
        val store = SettingsStore(this)
        var languageCode = store.getLanguage()

        // Ensure default is English
        if (languageCode.isEmpty() || languageCode == "default") {
            languageCode = "en"
            store.setLanguage(languageCode)
        }

        applyLocale(languageCode)
        setContentView(R.layout.activity_splash)

        progressBar = findViewById(R.id.progressBar)
        tvLoading = findViewById(R.id.tvLoading)
        centerContent = findViewById(R.id.centerContent)

        // Apply fade-in animation to center content
        val fadeInAnim = AnimationUtils.loadAnimation(this, R.anim.splash_fade_in)
        centerContent.startAnimation(fadeInAnim)

        // Start loading animation
        startLoadingAnimation()

        // Animate progress bar
        animateProgressBar()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Prevent Android from auto-switching language
        val store = SettingsStore(this)
        val savedLang = store.getLanguage()
        applyLocale(savedLang)
    }

    private fun updateBaseContextLocale(context: Context, languageCode: String): Context {
        val locale = LocaleHelper.getLocaleFromCode(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)

        return context.createConfigurationContext(config)
    }

    private fun applyLocale(languageCode: String) {
        val locale = LocaleHelper.getLocaleFromCode(languageCode)
        Locale.setDefault(locale)

        val config = Configuration(resources.configuration)
        config.setLocale(locale)

        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    private fun startLoadingAnimation() {
        // Create blinking animation for "Loading..." text
        val blinkAnimation = AlphaAnimation(1.0f, 0.3f).apply {
            duration = 800
            interpolator = AccelerateDecelerateInterpolator()
            repeatCount = Animation.INFINITE
            repeatMode = Animation.REVERSE
        }
        tvLoading.startAnimation(blinkAnimation)
    }

    private fun animateProgressBar() {
        Thread {
            while (progressStatus < 100) {
                progressStatus += 2
                handler.post {
                    progressBar.progress = progressStatus
                }
                try {
                    Thread.sleep(30)
                } catch (e: InterruptedException) {
                    e.printStackTrace()
                }
            }
            handler.post {
                navigateToNext()
            }
        }.start()
    }

    private fun navigateToNext() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val onboardingCompleted = prefs.getBoolean("onboarding_completed", false)

        val intent = if (onboardingCompleted) {
            Intent(this, MainActivity::class.java)
        } else {
            Intent(this, OnboardingActivity::class.java)
        }

        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}