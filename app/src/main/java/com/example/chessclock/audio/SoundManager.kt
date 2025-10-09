package com.example.chessclock.audio

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import androidx.annotation.RawRes

/**
 * Manages sound effects for the chess clock.
 * Handles playing attack sounds and other SFX.
 */
object SoundManager {
    private var mediaPlayer: MediaPlayer? = null
    private var context: Context? = null
    private var enabled: Boolean = true

    /**
     * Initialize the SoundManager with application context.
     */
    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    /**
     * Set whether sound is enabled.
     */
    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            stop()
        }
    }

    /**
     * Play a sound effect from raw resources.
     * @param resId The raw resource ID. If 0, this is a no-op.
     */
    fun playSfx(@RawRes resId: Int) {
        if (resId == 0 || !enabled || context == null) {
            return
        }

        try {
            // Stop and release any currently playing sound
            stop()

            // Create and start new MediaPlayer
            mediaPlayer = MediaPlayer.create(context, resId)
            mediaPlayer?.apply {
                setOnCompletionListener {
                    release()
                    mediaPlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Error playing SFX: ${e.message}")
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    /**
     * Stop any currently playing sound.
     */
    private fun stop() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
    }

    /**
     * Release all resources.
     */
    fun release() {
        stop()
        context = null
    }
}
