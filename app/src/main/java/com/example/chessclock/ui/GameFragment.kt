package com.example.chessclock.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.chessclock.R

/**
 * Legacy (unused) GameFragment kept only to avoid breaking references.
 * Actual active fragment is com.example.chessclock.ui.game.GameFragment.
 * Safe to delete this file after confirming no navigation/action refers to it.
 */
@Deprecated("Use com.example.chessclock.ui.game.GameFragment")
class GameFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Returns the shared layout but no logic here.
        return inflater.inflate(R.layout.fragment_game, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Intentionally left blank.
    }
}
