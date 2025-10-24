package com.example.chessclock.ui.fragments.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentAppSettingsBinding
import com.example.chessclock.ui.viewmodels.AppSettingsViewModel
import com.example.chessclock.ui.settings.SettingsStore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppSettingsFragment : Fragment() {

    private var _binding: FragmentAppSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AppSettingsViewModel by viewModels()
    private lateinit var settingsStore: SettingsStore

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAppSettingsBinding.inflate(inflater, container, false)
        settingsStore = SettingsStore(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupObservers()
        setupClickListeners()
        loadCurrentSettings()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.soundEnabled.collectLatest { enabled ->
                binding.switchSoundFx.isChecked = enabled
            }
        }
    }

    private fun setupClickListeners() {
        // Music switch
        binding.switchMusic.setOnCheckedChangeListener { _, isChecked ->
            settingsStore.setMusicEnabled(isChecked)
        }

        // Sound FX switch
        binding.switchSoundFx.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleSound()
        }

        // Language row - navigate to language fragment
        binding.rowLanguage.setOnClickListener {
            // Direct navigation without action (using fragment ID)
            findNavController().navigate(R.id.languageFragment)
        }
    }

    private fun loadCurrentSettings() {
        binding.switchMusic.isChecked = settingsStore.isMusicEnabled()
        binding.switchSoundFx.isChecked = settingsStore.isSoundEnabled()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}