package com.example.chessclock.ui.settings

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentLanguageBinding

class LanguageFragment : Fragment() {

    private var _binding: FragmentLanguageBinding? = null
    private val binding get() = _binding!!

    private lateinit var store: SettingsStore

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLanguageBinding.inflate(inflater, container, false)
        store = SettingsStore(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupLanguageSelection()
        updateSelectedLanguage()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupLanguageSelection() {
        binding.rowEnglish.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("en")
        }

        binding.rowSpanish.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("es")
        }

        binding.rowFrench.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("fr")
        }

        binding.rowIndonesian.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("id")
        }

        binding.rowHindi.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("hi")
        }

        binding.rowVietnamese.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("vi")
        }

        binding.rowKorean.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            selectLanguage("ko")
        }
    }

    private fun selectLanguage(languageCode: String) {
        store.setLanguage(languageCode)
        updateSelectedLanguage()

        // Apply language change
        setLocale(languageCode)
    }

    private fun updateSelectedLanguage() {
        val currentLang = store.getLanguage()

        // Hide all checkmarks first
        binding.checkEnglish.visibility = View.GONE
        binding.checkSpanish.visibility = View.GONE
        binding.checkFrench.visibility = View.GONE
        binding.checkIndonesian.visibility = View.GONE
        binding.checkHindi.visibility = View.GONE
        binding.checkVietnamese.visibility = View.GONE
        binding.checkKorean.visibility = View.GONE

        // Show checkmark for selected language
        when (currentLang) {
            "en" -> binding.checkEnglish.visibility = View.VISIBLE
            "es" -> binding.checkSpanish.visibility = View.VISIBLE
            "fr" -> binding.checkFrench.visibility = View.VISIBLE
            "id" -> binding.checkIndonesian.visibility = View.VISIBLE
            "hi" -> binding.checkHindi.visibility = View.VISIBLE
            "vi" -> binding.checkVietnamese.visibility = View.VISIBLE
            "ko" -> binding.checkKorean.visibility = View.VISIBLE
        }
    }

    private fun setLocale(languageCode: String) {
        val locale = when (languageCode) {
            "en" -> java.util.Locale.ENGLISH
            "es" -> java.util.Locale("es")
            "fr" -> java.util.Locale.FRENCH
            "id" -> java.util.Locale("id")
            "hi" -> java.util.Locale("hi")
            "vi" -> java.util.Locale("vi")
            "ko" -> java.util.Locale.KOREAN
            else -> java.util.Locale.ENGLISH
        }

        java.util.Locale.setDefault(locale)
        val config = requireContext().resources.configuration
        config.setLocale(locale)
        requireContext().resources.updateConfiguration(config, requireContext().resources.displayMetrics)

        // Recreate activity to apply language change
        requireActivity().recreate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
