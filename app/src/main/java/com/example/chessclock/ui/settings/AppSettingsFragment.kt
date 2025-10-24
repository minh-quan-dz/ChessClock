package com.example.chessclock.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentAppSettingsBinding

class AppSettingsFragment : Fragment() {

    private var _binding: FragmentAppSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var store: SettingsStore

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAppSettingsBinding.inflate(inflater, container, false)
        store = SettingsStore(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupToolbar()
        applyResponsiveVerticalPadding()
        setupMusicSwitch()
        setupSoundFxSwitch()
        setupLanguageRow()
        setupShareRow()
        setupRateRow()
        setupFeedbackRow()
        setupPolicyRow()
        setupCmpSettingRow()
        setupCheckUpdateRow()
    }

    private fun applyResponsiveVerticalPadding() {
        val base = resources.getDimensionPixelSize(R.dimen.vertical_safe_base)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, base + sys.top, v.paddingRight, base + sys.bottom)
            insets
        }
        binding.root.requestApplyInsets()
    }

    private fun setupToolbar() { binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() } }

    private fun setupMusicSwitch() {
        binding.switchMusic.isChecked = store.isMusicEnabled()
        binding.switchMusic.setOnCheckedChangeListener { _, isChecked ->
            binding.switchMusic.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            store.setMusicEnabled(isChecked)
        }
    }

    private fun setupSoundFxSwitch() {
        binding.switchSoundFx.isChecked = store.isSoundEnabled()
        binding.switchSoundFx.setOnCheckedChangeListener { _, isChecked ->
            binding.switchSoundFx.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            store.setSoundEnabled(isChecked)
        }
    }

    private fun setupLanguageRow() {
        binding.rowLanguage.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            findNavController().navigate(R.id.action_appSettings_to_language)
        }
    }

    private fun setupShareRow() {
        binding.rowShare.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            shareApp()
        }
    }

    private fun setupRateRow() {
        binding.rowRate.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            rateApp()
        }
    }

    private fun setupFeedbackRow() {
        binding.rowFeedback.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            sendFeedback()
        }
    }

    private fun setupPolicyRow() {
        binding.rowPolicy.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            openPolicy()
        }
    }

    private fun setupCmpSettingRow() {
        binding.rowCmpSetting.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            openCmpSettings()
        }
    }

    private fun setupCheckUpdateRow() {
        binding.rowCheckUpdate.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            checkForUpdate()
        }
    }

    private fun shareApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
            putExtra(Intent.EXTRA_TEXT, "Check out this awesome Chess Clock app: https://play.google.com/store/apps/details?id=${requireContext().packageName}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share via"))
    }

    private fun rateApp() {
        try {
            val uri = Uri.parse("market://details?id=${requireContext().packageName}")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            val uri = Uri.parse("https://play.google.com/store/apps/details?id=${requireContext().packageName}")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }

    private fun sendFeedback() {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:support@chessclock.com")
            putExtra(Intent.EXTRA_SUBJECT, "Feedback for ${getString(R.string.app_name)}")
        }
        try {
            startActivity(emailIntent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "No email app found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openPolicy() {
        val policyUrl = "https://your-privacy-policy-url.com"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(policyUrl))
        startActivity(intent)
    }

    private fun openCmpSettings() {
        Toast.makeText(requireContext(), "CMP Settings coming soon", Toast.LENGTH_SHORT).show()
    }

    private fun checkForUpdate() {
        try {
            val uri = Uri.parse("market://details?id=${requireContext().packageName}")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            val uri = Uri.parse("https://play.google.com/store/apps/details?id=${requireContext().packageName}")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
