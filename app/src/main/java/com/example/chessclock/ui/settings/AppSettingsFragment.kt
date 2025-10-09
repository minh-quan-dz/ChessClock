package com.example.chessclock.ui.settings

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentAppSettingsBinding
import com.example.chessclock.ui.time.TimePresetStore

class AppSettingsFragment : Fragment() {

    private var _binding: FragmentAppSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var store: SettingsStore
    private val swatchColorRes = listOf(
        R.color.swatchGreen,
        R.color.swatchBlue,
        R.color.swatchOrange,
        R.color.swatchTeal,
        R.color.swatchKhaki,
        R.color.swatchSalmon,
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAppSettingsBinding.inflate(inflater, container, false)
        store = SettingsStore(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupToolbar()
        applyResponsiveVerticalPadding()
        setupSwatches()
        setupSwitches()
        setupRestoreButton()
        setupCharacterSelection()
        applySelection(store.getThemeIndex(), initial = true)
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

    private fun setupSwatches() {
        val triples = listOf(
            Triple(binding.swatch0, binding.dot0, binding.check0),
            Triple(binding.swatch1, binding.dot1, binding.check1),
            Triple(binding.swatch2, binding.dot2, binding.check2),
            Triple(binding.swatch3, binding.dot3, binding.check3),
            Triple(binding.swatch4, binding.dot4, binding.check4),
            Triple(binding.swatch5, binding.dot5, binding.check5),
        )
        triples.forEachIndexed { index, (container, dot, _) ->
            container.isClickable = true
            container.isFocusable = true
            container.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                applySelection(index)
            }
            // initial plain circle; selection ring added later
            dot.background = makeCircle(requireContext().getColor(swatchColorRes[index]), false)
        }
    }

    private fun applySelection(index: Int, initial: Boolean = false) {
        val dots = listOf(binding.dot0, binding.dot1, binding.dot2, binding.dot3, binding.dot4, binding.dot5)
        val checks = listOf(binding.check0, binding.check1, binding.check2, binding.check3, binding.check4, binding.check5)
        val containers = listOf(binding.swatch0, binding.swatch1, binding.swatch2, binding.swatch3, binding.swatch4, binding.swatch5)
        dots.forEachIndexed { i, v ->
            val color = requireContext().getColor(swatchColorRes[i])
            v.background = makeCircle(color, i == index)
        }
        checks.forEachIndexed { i, img ->
            if (i == index) {
                img.visibility = View.VISIBLE
                val base = requireContext().getColor(swatchColorRes[i])
                val lum = ColorUtils.calculateLuminance(base)
                img.setColorFilter(if (lum < 0.5) 0xFFFFFFFF.toInt() else 0xFF000000.toInt())
            } else img.visibility = View.GONE
        }
        containers.forEachIndexed { i, v ->
            val baseLabel = resources.getStringArray(R.array.swatch_names)[i]
            v.contentDescription = baseLabel + if (i == index) ", selected" else ""
        }
        store.setThemeIndex(index)
        if (!initial) {
            ThemeApplier.applyBaseTheme(requireActivity(), index)
            requireActivity().recreate()
        }
    }

    private fun makeCircle(color: Int, ring: Boolean): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setSize(dp(40), dp(40))
        if (ring) setStroke(dp(2), 0xFFFFFFFF.toInt())
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun setupSwitches() {
        binding.switchSound.isChecked = store.isSoundEnabled()
        binding.switchFullscreen.isChecked = store.isFullscreenEnabled()
        binding.switchSound.setOnCheckedChangeListener { _, b -> store.setSoundEnabled(b) }
        binding.switchFullscreen.setOnCheckedChangeListener { _, b ->
            store.setFullscreenEnabled(b)
            applyFullscreen(b)
        }
        applyFullscreen(binding.switchFullscreen.isChecked)
    }

    private fun setupRestoreButton() {
        binding.btnRestoreDefaults.setOnClickListener {
            TimePresetStore(requireContext()).restoreDefaults()
            Toast.makeText(requireContext(), getString(R.string.restore_defaults), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupCharacterSelection() {
        binding.rowCharacterSelect.setOnClickListener {
            findNavController().navigate(R.id.action_appSettings_to_characterSelect)
        }
    }

    private fun applyFullscreen(full: Boolean) {
        val window = requireActivity().window
        val controller = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
        if (full) {
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
