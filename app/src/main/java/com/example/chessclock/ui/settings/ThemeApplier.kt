package com.example.chessclock.ui.settings

import android.app.Activity
import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.example.chessclock.R

object ThemeApplier {
    private val themeMap = listOf(
        R.style.Theme_ChessClock_Swatch0,
        R.style.Theme_ChessClock_Swatch1,
        R.style.Theme_ChessClock_Swatch2,
        R.style.Theme_ChessClock_Swatch3,
        R.style.Theme_ChessClock_Swatch4,
        R.style.Theme_ChessClock_Swatch5,
    )

    fun applyBaseTheme(activity: Activity, index: Int) {
        val style = themeMap.getOrNull(index) ?: R.style.Theme_ChessClock_Swatch2
        activity.setTheme(style)
    }

    fun applyBaseTheme(context: Context, index: Int) {
        // Overload for non-activity context if needed
    }
}

