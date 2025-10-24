package com.example.chessclock.ui.game

import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.view.*
import android.util.Log
import android.media.ToneGenerator
import android.media.AudioManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentGameBinding
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.ui.time.TimePresetStore
import com.example.chessclock.ui.viewmodels.GameViewModel
import com.example.chessclock.ui.viewmodels.Side
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import java.util.Locale
import java.io.File
import java.io.FileOutputStream
import java.io.FileInputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import android.content.Context
import android.view.ViewGroup
import android.widget.ImageView
import android.util.TypedValue
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

class GameFragment : Fragment(R.layout.fragment_game) {
    private var _binding: FragmentGameBinding? = null
    private val binding get() = _binding!!
    private val vm: GameViewModel by activityViewModels()

    private var soundPool: SoundPool? = null
    private var clockSwitchSoundId = 0 // legacy single sound id (fallback)
    private var clickLowId = 0
    private var clickHighId = 0
    private var useHighNext = false

    private lateinit var settingsStore: SettingsStore

    private val loadedSamples = mutableSetOf<Int>()
    private var pendingFirstPlay = false

    private val TAG = "GameFragmentSound"

    // Added new light switch sound ids
    private var lightSwitchIdA = 0
    private var lightSwitchIdB = 0
    private var lightLoadedA = false
    private var lightLoadedB = false

    private var insetsController: WindowInsetsControllerCompat? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentGameBinding.bind(view)
        settingsStore = SettingsStore(requireContext())

        // Initialize from preset only once. If already initialized, keep current state intact.
        if (!vm.isInitialized()) {
            val store = TimePresetStore(requireContext())
            Log.d("PRESET_DUMP", store.debugDumpAll())
            val id = store.getActivePresetId()
            if (id != null) {
                val p = store.loadById(id)
                Log.d("START", "resolve preset via ID id=" + id)
                if (p != null) {
                    vm.setFromTimePreset(p)
                    Log.d("START", "engine feed → " + (if (!p.advanced) "shared→A,B" else if (p.sameAsPlayerOne) "A→A,B" else "A→A,B→B"))
                }
            } else {
                val idx = store.getActivePresetIndex()
                val p = store.loadByIndex(idx)
                Log.d("START", "resolve preset via INDEX index=" + idx)
                if (p != null) {
                    vm.setFromTimePreset(p)
                    Log.d("START", "engine feed → " + (if (!p.advanced) "shared→A,B" else if (p.sameAsPlayerOne) "A→A,B" else "A→A,B→B"))
                }
            }
        } else {
            Log.d("START", "skip re-init: GameViewModel already initialized")
        }

        applyResponsiveVerticalPadding()
        setupToolbarButtons()
        prepareSound()
        wirePanelClicks()
        addPanelRipples() // new: visual wave feedback on tap
        wireAdjustButtons()
        setupFragmentResultListener()
        setupResetResultListener()

        viewLifecycleOwner.lifecycleScope.launch {
            vm.state.collectLatest { st ->
                binding.tvTopTime.text = fmt(st.topMillis)
                binding.tvBottomTime.text = fmt(st.bottomMillis)

                // Dots visibility + counts per rules
                if (!st.advanced) {
                    binding.dotsTop.isVisible = false
                    binding.dotsBottom.isVisible = false
                } else {
                    binding.dotsTop.isVisible = true
                    binding.dotsBottom.isVisible = true
                    val countTop = st.stagesCountA
                    val countBottom = if (st.sameAsPlayerOne) st.stagesCountA else st.stagesCountB
                    renderStageDots(binding.dotsTop, countTop, st.stageIndexA)
                    renderStageDots(binding.dotsBottom, countBottom, st.stageIndexB)
                }
                binding.tvTopMoves.text = getString(R.string.moves_count, st.movesTop)
                binding.tvBottomMoves.text = getString(R.string.moves_count, st.movesBottom)
                binding.panelTop.isSelected = st.running == Side.TOP
                binding.panelBottom.isSelected = st.running == Side.BOTTOM

                applyActivePanelColor(st.running)

                // Show preset name if available
                if (st.presetName.isNotBlank()) {
                    binding.tvTopPreset.text = st.presetName
                    binding.tvBottomPreset.text = st.presetName
                }

                val isRunning = st.running != null
                updateUIVisibility(isRunning)
                updateOverlays(isRunning)

                // Update play/pause visibility
                binding.btnPlay.isVisible = !isRunning
                binding.btnPause.isVisible = isRunning

                // Update sound icon
                binding.btnSound.setImageResource(if (st.isSoundOn) R.drawable.ic_volume_on else R.drawable.ic_volume_off)
            }
        }
    }

    // Stub replaced with implementation
    private fun renderStageDots(container: ViewGroup, total: Int, activeIndex: Int) {
        container.removeAllViews()
        if (total <= 0) return
        repeat(total) { i ->
            val iv = ImageView(container.context)
            val lp = android.widget.LinearLayout.LayoutParams(dp(8), dp(8))
            if (i != total - 1) lp.marginEnd = dp(8)
            iv.layoutParams = lp
            // Updated: make every stage <= activeIndex bold (active style) so just-finished stage stays bold together with current.
            val (resId, tag) = when {
                i <= activeIndex -> R.drawable.dot_filled_active to "active_chain"
                else -> R.drawable.dot_outline to "outline"
            }
            iv.setImageResource(resId)
            iv.tag = tag
            container.addView(iv)
        }
    }

    private fun dp(px: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, px.toFloat(), resources.displayMetrics
    ).toInt()

    private fun applyResponsiveVerticalPadding() {
        val base = resources.getDimensionPixelSize(R.dimen.vertical_safe_base)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, base + sys.top, v.paddingRight, base + sys.bottom)
            insets
        }
        // Force initial apply for current insets
        binding.root.requestApplyInsets()
    }

    // Replaces old menu host logic with direct button handling
    private fun setupToolbarButtons() {
        binding.btnReset.setOnClickListener { showConfirmResetDialog() }
        binding.btnPlay.setOnClickListener { vm.togglePlayPause() }
        binding.btnPause.setOnClickListener { vm.pause() }
        binding.btnCustom.setOnClickListener {
            parentFragmentManager.setFragmentResult("navigate_custom", Bundle())
            findNavControllerSafely(R.id.action_game_to_timeControls)
        }
        binding.btnSound.setOnClickListener { vm.toggleSound() }
    }

    private fun findNavControllerSafely(actionId: Int) {
        try { findNavController().navigate(actionId) } catch (_: Exception) { }
    }

    private fun prepareSound() {
        val aa = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        // Request transient audio focus to ensure sound not muted by other streams
        runCatching {
            val am = requireContext().getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
        soundPool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(aa).build()
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSamples.add(sampleId)
                if (sampleId == lightSwitchIdA) lightLoadedA = true
                if (sampleId == lightSwitchIdB) lightLoadedB = true
                if (pendingFirstPlay) {
                    pendingFirstPlay = false
                    playSwitchClick(null, vm.state.value.running)
                } else if (vm.state.value.running == null && vm.state.value.isSoundOn) {
                    playTestClick()
                }
            }
        }
        var haveAny = false
        runCatching {
            val res = resources
            val pkg = requireContext().packageName
            val lowResId = res.getIdentifier("switch_click_low", "raw", pkg)
            val highResId = res.getIdentifier("switch_click_high", "raw", pkg)
            if (lowResId != 0 && highResId != 0) {
                clickLowId = soundPool!!.load(requireContext(), lowResId, 1)
                clickHighId = soundPool!!.load(requireContext(), highResId, 1)
                haveAny = true
            } else {
                val singleResId = res.getIdentifier("switch_click", "raw", pkg)
                if (singleResId != 0) {
                    clockSwitchSoundId = soundPool!!.load(requireContext(), singleResId, 1)
                    haveAny = true
                }
            }
            // NEW: load user-provided light switch sounds if present
            val lightA = res.getIdentifier("light_switch", "raw", pkg)
            val lightB = res.getIdentifier("light_switch_on", "raw", pkg)
            if (lightA != 0) {
                lightSwitchIdA = soundPool!!.load(requireContext(), lightA, 1)
            }
            if (lightB != 0) {
                lightSwitchIdB = soundPool!!.load(requireContext(), lightB, 1)
            }
        }
        if (!haveAny) {
            runCatching {
                clockSwitchSoundId = soundPool!!.load(requireContext(), R.raw.clock_switch, 1)
                haveAny = true
            }
        }
        if (!haveAny) {
            generateSyntheticClicks()
        }
    }

    private fun generateSyntheticClicks() {
        val cache = requireContext().cacheDir
        val lowFile = File(cache, "synth_click_low.wav")
        val highFile = File(cache, "synth_click_high.wav")
        writeClickWave(lowFile, freq = 1600.0, ms = 40, amp = 0.9)
        writeClickWave(highFile, freq = 2500.0, ms = 40, amp = 0.9)
        clickLowId = loadWavFile(lowFile)
        clickHighId = loadWavFile(highFile)
    }

    private fun loadWavFile(file: File): Int {
        val sp = soundPool ?: return 0
        return try {
            FileInputStream(file).use { fis ->
                sp.load(fis.fd, 0L, file.length(), 1)
            }
        } catch (_: Exception) { 0 }
    }

    private fun writeClickWave(file: File, freq: Double, ms: Int = 30, sampleRate: Int = 44100, amp: Double = 0.55) {
        val samples = (sampleRate * ms / 1000.0).toInt()
        val pcm = ByteArray(samples * 2)
        val tau = ms / 5.0
        for (i in 0 until samples) {
            val tMs = i * 1000.0 / sampleRate
            val env = exp(-tMs / tau)
            val v = (sin(2 * PI * freq * (i.toDouble() / sampleRate)) * env * amp)
            val s = (v * 32767).toInt().coerceIn(-32767, 32767)
            val idx = i * 2
            pcm[idx] = (s and 0xFF).toByte()
            pcm[idx + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        val wav = buildWav(pcm, sampleRate, 1, 16)
        runCatching { FileOutputStream(file).use { it.write(wav) } }
    }

    private fun buildWav(pcm: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val dataSize = pcm.size
        val chunkSize = 36 + dataSize
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, chunkSize)
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16)
        writeShortLE(header, 20, 1)
        writeShortLE(header, 22, channels.toShort())
        writeIntLE(header, 24, sampleRate)
        writeIntLE(header, 28, byteRate)
        writeShortLE(header, 32, blockAlign)
        writeShortLE(header, 34, bitsPerSample.toShort())
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, dataSize)
        return header + pcm
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Short) {
        buf[offset] = (value.toInt() and 0xFF).toByte()
        buf[offset + 1] = ((value.toInt() ushr 8) and 0xFF).toByte()
    }

    private fun fallbackTone() { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70).startTone(ToneGenerator.TONE_PROP_BEEP, 40) } }

    private fun playTestClick() {
        val sp = soundPool ?: return
        val id = when {
            clickLowId != 0 -> clickLowId
            clockSwitchSoundId != 0 -> clockSwitchSoundId
            clickHighId != 0 -> clickHighId
            else -> 0
        }
        if (id == 0) { fallbackTone(); return }
        if (sp.play(id, 1f, 1f, 1, 0, 1f) == 0) fallbackTone()
    }

    @Suppress("UNUSED_PARAMETER")
    private fun playSwitchClick(prev: Side?, now: Side?) {
        if (now == null || !vm.state.value.isSoundOn) return
        val sp = soundPool ?: return
        // Prefer new light switch sounds if both loaded
        if (lightLoadedA && lightLoadedB) {
            val idToUse = when {
                prev == Side.TOP && now == Side.BOTTOM -> lightSwitchIdA
                prev == Side.BOTTOM && now == Side.TOP -> lightSwitchIdB
                prev == null && now == Side.BOTTOM -> lightSwitchIdA
                prev == null && now == Side.TOP -> lightSwitchIdB
                else -> lightSwitchIdA
            }
            if (idToUse != 0) {
                val stream = sp.play(idToUse, 1f, 1f, 1, 0, 1f)
                if (stream != 0) return // suppress legacy logic if played successfully
            }
        }
        // Wait until at least one usable sample fully loaded
        val lowReady = clickLowId != 0 && loadedSamples.contains(clickLowId)
        val highReady = clickHighId != 0 && loadedSamples.contains(clickHighId)
        val legacyReady = clockSwitchSoundId != 0 && loadedSamples.contains(clockSwitchSoundId)
        if (!lowReady && !highReady && !legacyReady) {
            pendingFirstPlay = true
            Log.d(TAG, "Deferring click: samples not ready (loaded=${loadedSamples.size})")
            return
        }
        var attempted = false
        when {
            lowReady && highReady -> {
                val id = if (useHighNext) clickHighId else clickLowId
                val rate = if (useHighNext) 1.06f else 0.94f
                attempted = true
                val stream = sp.play(id, 1f, 1f, 1, 0, rate)
                if (stream == 0) {
                    Log.w(TAG, "SoundPool play returned 0 for ready synthetic id=$id")
                    pendingFirstPlay = true
                } else {
                    useHighNext = !useHighNext
                }
            }
            legacyReady -> {
                val rate = if (useHighNext) 1.05f else 0.95f
                attempted = true
                val stream = sp.play(clockSwitchSoundId, 1f, 1f, 1, 0, rate)
                if (stream == 0) {
                    Log.w(TAG, "SoundPool play returned 0 for legacy id=$clockSwitchSoundId")
                    pendingFirstPlay = true
                } else {
                    useHighNext = !useHighNext
                }
            }
        }
        if (!attempted || pendingFirstPlay) fallbackTone()
    }

    private fun wirePanelClicks() {
        binding.panelTop.setOnClickListener {
            val before = vm.state.value.running
            vm.tapTop()
            val after = vm.state.value.running
            if (before != after) playSwitchClick(before, after)
        }

        binding.panelBottom.setOnClickListener {
            val before = vm.state.value.running
            vm.tapBottom()
            val after = vm.state.value.running
            if (before != after) playSwitchClick(before, after)
        }
    }

    private fun addPanelRipples() {
        val attr = android.R.attr.selectableItemBackground
        val tv = TypedValue()
        requireContext().theme.resolveAttribute(attr, tv, true)
        val ripple = AppCompatResources.getDrawable(requireContext(), tv.resourceId)
        fun apply(v: View) {
            v.isClickable = true // ensure ripple triggers
            v.isFocusable = true
            // Preserve existing background; place ripple as foreground if possible
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                v.foreground = ripple?.constantState?.newDrawable()?.mutate()
            } else {
                // Fallback: replace background if no foreground support
                val bg = v.background
                v.background = ripple
                ripple?.alpha = 180
                // Could layer drawables, but keep simple for pre-23
            }
            // Improve ripple origin (hotspot) from touch point
            v.setOnTouchListener { viewTouched, ev ->
                if (ev.action == android.view.MotionEvent.ACTION_DOWN && android.os.Build.VERSION.SDK_INT >= 21) {
                    viewTouched.drawableHotspotChanged(ev.x, ev.y)
                }
                false // allow normal click to proceed
            }
        }
        apply(binding.panelTop)
        apply(binding.panelBottom)
    }

    private fun updateOverlays(running: Boolean) {
        binding.overlayTop.isVisible = !running
        binding.overlayBottom.isVisible = !running
    }

    private fun wireAdjustButtons() {
        // Find adjust buttons in layout
        val topBtn = view?.findViewById<android.widget.ImageButton>(R.id.btnAdjustTop)
        val bottomBtn = view?.findViewById<android.widget.ImageButton>(R.id.btnAdjustBottom)

        topBtn?.setOnClickListener {
            // Open adjust time dialog for TOP side using TimeAdjustDialogFragment
            val dialog = TimeAdjustDialogFragment.newInstance(Side.TOP, vm.state.value.topMillis)
            dialog.show(parentFragmentManager, "TimeAdjustDialog")
        }

        bottomBtn?.setOnClickListener {
            // Open adjust time dialog for BOTTOM side using TimeAdjustDialogFragment
            val dialog = TimeAdjustDialogFragment.newInstance(Side.BOTTOM, vm.state.value.bottomMillis)
            dialog.show(parentFragmentManager, "TimeAdjustDialog")
        }
    }

    private fun setupFragmentResultListener() {
        // Listen for result from AdjustTimeDialog
        parentFragmentManager.setFragmentResultListener("adjust_time_result", viewLifecycleOwner) { _, bundle ->
            val sideString = bundle.getString("side") ?: return@setFragmentResultListener
            val millis = bundle.getLong("millis")
            val side = Side.valueOf(sideString)

            // Update time for the corresponding side
            vm.setSideTime(side, millis)
        }
    }

    private fun setupResetResultListener() {
        parentFragmentManager.setFragmentResultListener("reset_confirm_result", viewLifecycleOwner) { _, bundle ->
            val confirmed = bundle.getBoolean("confirmed", false)
            if (confirmed) {
                vm.reset()
            }
        }
    }

    private fun fmt(ms: Long): String {
        val sec = ms / 1000
        val m = TimeUnit.SECONDS.toMinutes(sec)
        val s = sec % 60
        return String.format(Locale.getDefault(), "%d:%02d", m, s)
    }

    private fun applyActivePanelColor(active: Side?) {
        val activeColor = requireContext().getColor(colorForThemeIndex(settingsStore.getThemeIndex()))
        val inactiveColor = requireContext().getColor(android.R.color.white)
        val strokeColorActive = requireContext().getColor(android.R.color.white)
        val strokeColorInactive = requireContext().getColor(android.R.color.darker_gray)

        when (active) {
            Side.TOP -> {
                binding.panelTop.setCardBackgroundColor(activeColor)
                binding.panelTop.strokeColor = strokeColorActive
                binding.panelTop.strokeWidth = dpToPx(4)
                binding.panelBottom.setCardBackgroundColor(inactiveColor)
                binding.panelBottom.strokeColor = strokeColorInactive
                binding.panelBottom.strokeWidth = dpToPx(3)
            }
            Side.BOTTOM -> {
                binding.panelBottom.setCardBackgroundColor(activeColor)
                binding.panelBottom.strokeColor = strokeColorActive
                binding.panelBottom.strokeWidth = dpToPx(4)
                binding.panelTop.setCardBackgroundColor(inactiveColor)
                binding.panelTop.strokeColor = strokeColorInactive
                binding.panelTop.strokeWidth = dpToPx(3)
            }
            null -> {
                binding.panelTop.setCardBackgroundColor(inactiveColor)
                binding.panelTop.strokeColor = strokeColorInactive
                binding.panelTop.strokeWidth = dpToPx(3)
                binding.panelBottom.setCardBackgroundColor(inactiveColor)
                binding.panelBottom.strokeColor = strokeColorInactive
                binding.panelBottom.strokeWidth = dpToPx(3)
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun colorForThemeIndex(index: Int): Int = when(index) {
        0 -> R.color.swatchGreen
        1 -> R.color.swatchBlue
        2 -> R.color.swatchOrange
        3 -> R.color.swatchTeal
        4 -> R.color.swatchKhaki
        5 -> R.color.swatchSalmon
        else -> R.color.swatchOrange
    }

    private fun updateUIVisibility(isRunning: Boolean) {
        // Find adjust buttons and preset labels
        val topBtn = view?.findViewById<android.widget.ImageButton>(R.id.btnAdjustTop)
        val bottomBtn = view?.findViewById<android.widget.ImageButton>(R.id.btnAdjustBottom)
        val topPreset = view?.findViewById<android.widget.TextView>(R.id.tvTopPreset)
        val bottomPreset = view?.findViewById<android.widget.TextView>(R.id.tvBottomPreset)

        // When running: hide adjust buttons and preset labels
        // When paused: show them
        topBtn?.visibility = if (isRunning) View.GONE else View.VISIBLE
        bottomBtn?.visibility = if (isRunning) View.GONE else View.VISIBLE
        topPreset?.visibility = if (isRunning) View.GONE else View.VISIBLE
        bottomPreset?.visibility = if (isRunning) View.GONE else View.VISIBLE
    }

    private fun showConfirmResetDialog() {
        if (!isAdded) return
        val dialog = ResetConfirmDialogFragment.newInstance()
        dialog.show(parentFragmentManager, "ResetConfirmDialog")
    }

    private fun enterImmersive() {
        val window = activity?.window ?: return
        // Edge-to-edge already enabled in MainActivity; just hide bars here
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        insetsController = controller
    }

    private fun exitImmersive() {
        val controller = insetsController ?: run {
            val window = activity?.window ?: return
            WindowInsetsControllerCompat(window, window.decorView)
        }
        controller.show(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        enterImmersive()
    }

    override fun onStop() {
        // Restore bars when leaving Game
        exitImmersive()
        super.onStop()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        soundPool?.release()
        soundPool = null
        _binding = null
    }
}
