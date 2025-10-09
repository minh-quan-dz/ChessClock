package com.example.chessclock.ui.start

import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentStartChooserBinding
import com.example.chessclock.ui.settings.ClockStyle
import com.example.chessclock.ui.settings.SettingsStore

class StartChooserFragment : Fragment(R.layout.fragment_start_chooser) {
    private var _binding: FragmentStartChooserBinding? = null
    private val binding get() = _binding!!
    private lateinit var settingsStore: SettingsStore

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentStartChooserBinding.bind(view)
        settingsStore = SettingsStore(requireContext())

        // Check if user already has a saved style preference
        val savedStyle = settingsStore.getClockStyle()
        Log.d("CHOOSER", "savedStyle=$savedStyle")

        if (savedStyle != null) {
            // User has previously saved their choice, navigate directly to that mode
            navigateToStyle(savedStyle, clearBackStack = true)
            return
        }

        // Setup click listeners for the two style options
        binding.cardDefault.setOnClickListener {
            val remember = binding.cbRememberChoice.isChecked
            Log.d("CHOOSER", "Default selected, remember=$remember")

            if (remember) {
                settingsStore.setClockStyle(ClockStyle.DEFAULT)
            }
            navigateToStyle(ClockStyle.DEFAULT, clearBackStack = remember)
        }

        binding.cardAnime.setOnClickListener {
            val remember = binding.cbRememberChoice.isChecked
            Log.d("CHOOSER", "Anime selected, remember=$remember")

            if (remember) {
                settingsStore.setClockStyle(ClockStyle.ANIME)
            }
            navigateToStyle(ClockStyle.ANIME, clearBackStack = remember)
        }
    }

    private fun navigateToStyle(style: ClockStyle, clearBackStack: Boolean) {
        val navController = findNavController()
        val actionId = when (style) {
            ClockStyle.DEFAULT -> R.id.action_start_to_default
            ClockStyle.ANIME -> R.id.action_start_to_anime
        }

        if (clearBackStack) {
            // User remembered their choice: clear back stack so back button exits app
            navController.navigate(actionId, null, androidx.navigation.navOptions {
                popUpTo(R.id.startChooserFragment) {
                    this.inclusive = true
                }
            })
        } else {
            // User didn't remember: allow back navigation to chooser
            navController.navigate(actionId)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
