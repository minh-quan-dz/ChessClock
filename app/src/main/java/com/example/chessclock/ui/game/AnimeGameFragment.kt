package com.example.chessclock.ui.game

import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.example.chessclock.R
import com.example.chessclock.audio.SoundManager
import com.example.chessclock.ui.game.anime.Character
import com.example.chessclock.ui.game.anime.CharacterRegistry
import com.example.chessclock.ui.settings.SettingsStore
import com.example.chessclock.ui.time.TimePresetStore
import com.example.chessclock.ui.viewmodels.GameViewModel
import com.example.chessclock.ui.viewmodels.Side
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.TimeUnit
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.content.res.AppCompatResources

/**
 * Anime-themed chess clock fragment with character animations and sounds.
 */
class AnimeGameFragment : Fragment(R.layout.fragment_anime_game) {
    private val vm: GameViewModel by activityViewModels()

    private lateinit var topCharacterAvatar: ImageView
    private lateinit var topCharacterView: LottieAnimationView
    private lateinit var bottomCharacterAvatar: ImageView
    private lateinit var bottomCharacterView: LottieAnimationView

    private lateinit var topCharacter: Character
    private lateinit var bottomCharacter: Character

    private lateinit var tvTopTime: TextView
    private lateinit var tvBottomTime: TextView
    private lateinit var tvTopMoves: TextView
    private lateinit var tvBottomMoves: TextView
    private lateinit var tvTopPreset: TextView
    private lateinit var tvBottomPreset: TextView

    private lateinit var panelTop: MaterialCardView
    private lateinit var panelBottom: MaterialCardView
    private lateinit var overlayTop: View
    private lateinit var overlayBottom: View

    private lateinit var dotsTop: LinearLayout
    private lateinit var dotsBottom: LinearLayout

    private lateinit var btnAdjustTop: ImageButton
    private lateinit var btnAdjustBottom: ImageButton
    private lateinit var btnReset: ImageButton
    private lateinit var btnPlay: ImageButton
    private lateinit var btnPause: ImageButton
    private lateinit var btnCustom: ImageButton
    private lateinit var btnSound: ImageButton

    private lateinit var toolbar: MaterialToolbar
    private lateinit var settingsStore: SettingsStore

    // Debouncing state for attack animations
    private var lastRunningSide: Side? = null
    private var lastTriggerTime: Long = 0L

    // Track if attack animation is currently playing
    private var topAttackPlaying: Boolean = false
    private var bottomAttackPlaying: Boolean = false

    private var insetsController: WindowInsetsControllerCompat? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Log.d("ANIME", "onViewCreated started")

        settingsStore = SettingsStore(requireContext())

        // Initialize all views
        initializeViews(view)

        // Initialize SoundManager
        SoundManager.init(requireContext())

        // Load character set from settings
        val characterSet = settingsStore.getCharacterSet()

        Log.d("ANIME", "Character set: top=${characterSet.top}, bottom=${characterSet.bottom}")

        // Get characters from registry
        topCharacter = CharacterRegistry.get(characterSet.top)
        bottomCharacter = CharacterRegistry.get(characterSet.bottom)

        Log.d("ANIME", "Top character: ${topCharacter.id}, avatar=${topCharacter.avatarRes}")
        Log.d("ANIME", "Bottom character: ${bottomCharacter.id}, avatar=${bottomCharacter.avatarRes}")

        // Initialize from preset only once
        if (!vm.isInitialized()) {
            val store = TimePresetStore(requireContext())
            Log.d("PRESET_DUMP", store.debugDumpAll())
            val id = store.getActivePresetId()
            if (id != null) {
                val p = store.loadById(id)
                Log.d("ANIME_START", "resolve preset via ID id=$id")
                if (p != null) {
                    vm.setFromTimePreset(p)
                    Log.d("ANIME_START", "engine feed → " + (if (!p.advanced) "shared→A,B" else if (p.sameAsPlayerOne) "A→A,B" else "A→A,B→B"))
                }
            } else {
                val idx = store.getActivePresetIndex()
                val p = store.loadByIndex(idx)
                Log.d("ANIME_START", "resolve preset via INDEX index=$idx")
                if (p != null) {
                    vm.setFromTimePreset(p)
                    Log.d("ANIME_START", "engine feed → " + (if (!p.advanced) "shared→A,B" else if (p.sameAsPlayerOne) "A→A,B" else "A→A,B→B"))
                }
            }
        } else {
            Log.d("ANIME_START", "skip re-init: GameViewModel already initialized")
        }

        // Set up initial avatars (idle state)
        setupIdleAnimation(topCharacterView, topCharacter)
        setupIdleAnimation(bottomCharacterView, bottomCharacter)

        Log.d("ANIME", "Avatars loaded for idle state")

        // Setup UI
        applyResponsiveVerticalPadding()
        setupToolbarButtons()
        wirePanelClicks()
        addPanelRipples()
        wireAdjustButtons()
        setupFragmentResultListener()
        setupResetResultListener()

        // Observe GameViewModel state for turn changes and UI updates
        observeGameState()
    }

    private fun initializeViews(view: View) {
        topCharacterAvatar = view.findViewById(R.id.topCharacterAvatar)
        topCharacterView = view.findViewById(R.id.topCharacterView)
        bottomCharacterAvatar = view.findViewById(R.id.bottomCharacterAvatar)
        bottomCharacterView = view.findViewById(R.id.bottomCharacterView)

        tvTopTime = view.findViewById(R.id.tvTopTime)
        tvBottomTime = view.findViewById(R.id.tvBottomTime)
        tvTopMoves = view.findViewById(R.id.tvTopMoves)
        tvBottomMoves = view.findViewById(R.id.tvBottomMoves)
        tvTopPreset = view.findViewById(R.id.tvTopPreset)
        tvBottomPreset = view.findViewById(R.id.tvBottomPreset)

        panelTop = view.findViewById(R.id.panelTop)
        panelBottom = view.findViewById(R.id.panelBottom)
        overlayTop = view.findViewById(R.id.overlayTop)
        overlayBottom = view.findViewById(R.id.overlayBottom)

        dotsTop = view.findViewById(R.id.dotsTop)
        dotsBottom = view.findViewById(R.id.dotsBottom)

        btnAdjustTop = view.findViewById(R.id.btnAdjustTop)
        btnAdjustBottom = view.findViewById(R.id.btnAdjustBottom)
        btnReset = view.findViewById(R.id.btnReset)
        btnPlay = view.findViewById(R.id.btnPlay)
        btnPause = view.findViewById(R.id.btnPause)
        btnCustom = view.findViewById(R.id.btnCustom)
        btnSound = view.findViewById(R.id.btnSound)

        toolbar = view.findViewById(R.id.toolbarGame)

        Log.d("ANIME", "All views initialized")
    }

    private fun applyResponsiveVerticalPadding() {
        val rootView = view ?: return
        val base = resources.getDimensionPixelSize(R.dimen.vertical_safe_base)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, base + sys.top, v.paddingRight, base + sys.bottom)
            insets
        }
        rootView.requestApplyInsets()
    }

    private fun setupToolbarButtons() {
        btnReset.setOnClickListener { showConfirmResetDialog() }
        btnPlay.setOnClickListener { vm.togglePlayPause() }
        btnPause.setOnClickListener { vm.pause() }
        btnCustom.setOnClickListener {
            parentFragmentManager.setFragmentResult("navigate_custom", Bundle())
            findNavControllerSafely(R.id.action_animeGame_to_timeControls)
        }
        btnSound.setOnClickListener { vm.toggleSound() }

        // Nút chọn nhân vật màu cam
        view?.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSelectCharacter)?.setOnClickListener {
            findNavControllerSafely(R.id.action_animeGame_to_characterSelect)
        }
    }

    private fun findNavControllerSafely(actionId: Int) {
        try {
            findNavController().navigate(actionId)
        } catch (e: Exception) {
            Log.e("ANIME", "Navigation failed: ${e.message}")
        }
    }

    private fun observeGameState() {
        viewLifecycleOwner.lifecycleScope.launch {
            vm.state.collectLatest { st ->
                // Update timers
                tvTopTime.text = fmt(st.topMillis)
                tvBottomTime.text = fmt(st.bottomMillis)

                // Update moves
                tvTopMoves.text = getString(R.string.moves_count, st.movesTop)
                tvBottomMoves.text = getString(R.string.moves_count, st.movesBottom)

                // Dots visibility + counts per rules
                if (!st.advanced) {
                    dotsTop.isVisible = false
                    dotsBottom.isVisible = false
                } else {
                    dotsTop.isVisible = true
                    dotsBottom.isVisible = true
                    val countTop = st.stagesCountA
                    val countBottom = if (st.sameAsPlayerOne) st.stagesCountA else st.stagesCountB
                    renderStageDots(dotsTop, countTop, st.stageIndexA)
                    renderStageDots(dotsBottom, countBottom, st.stageIndexB)
                }

                // Update panel selection state
                panelTop.isSelected = st.running == Side.TOP
                panelBottom.isSelected = st.running == Side.BOTTOM

                // Apply active panel color
                applyActivePanelColor(st.running)

                // Show preset name if available
                if (st.presetName.isNotBlank()) {
                    tvTopPreset.text = st.presetName
                    tvBottomPreset.text = st.presetName
                }

                val isRunning = st.running != null
                updateUIVisibility(isRunning)
                updateOverlays(isRunning)

                // Update play/pause visibility
                btnPlay.isVisible = !isRunning
                btnPause.isVisible = isRunning

                // Update sound icon
                btnSound.setImageResource(if (st.isSoundOn) R.drawable.ic_volume_on else R.drawable.ic_volume_off)

                // Handle turn changes for attack animations
                // LOGIC: When a player presses to end their turn, they attack
                // So we trigger animation for the PREVIOUS side (the one who just pressed)
                val newRunningSide = st.running
                val now = System.currentTimeMillis()
                val shouldTrigger = newRunningSide != lastRunningSide &&
                                   (now - lastTriggerTime) >= 50L

                if (shouldTrigger) {
                    lastTriggerTime = now

                    // Trigger attack for the side that JUST ENDED (the one who pressed)
                    when (lastRunningSide) {
                        Side.TOP -> {
                            Log.d("ANIME", "TOP player pressed -> attack animation")
                            triggerAttack(Side.TOP)
                        }
                        Side.BOTTOM -> {
                            Log.d("ANIME", "BOTTOM player pressed -> attack animation")
                            triggerAttack(Side.BOTTOM)
                        }
                        null -> {
                            // First move - trigger for the side that's about to start
                            Log.d("ANIME", "First move -> no attack yet")
                        }
                    }

                    lastRunningSide = newRunningSide
                }

                // Update sound manager based on state
                SoundManager.setEnabled(st.isSoundOn)
            }
        }
    }

    private fun renderStageDots(container: ViewGroup, total: Int, activeIndex: Int) {
        container.removeAllViews()
        if (total <= 0) return
        repeat(total) { i ->
            val iv = ImageView(container.context)
            val lp = LinearLayout.LayoutParams(dp(8), dp(8))
            if (i != total - 1) lp.marginEnd = dp(8)
            iv.layoutParams = lp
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

    private fun triggerAttack(side: Side) {
        when (side) {
            Side.TOP -> {
                if (topAttackPlaying) {
                    Log.d("ANIME", "attack already playing for TOP, skipping")
                    return
                }

                Log.d("ANIME", "attack side=TOP")

                if (topCharacter.lottieAttack == 0) {
                    Log.d("ANIME", "missing attack for ${topCharacter.id}")
                    return
                }

                topAttackPlaying = true

                // Hide avatar, show animation
                topCharacterAvatar.isVisible = false
                topCharacterView.isVisible = true

                topCharacterView.cancelAnimation()
                topCharacterView.setAnimation(topCharacter.lottieAttack)
                topCharacterView.repeatCount = 0

                topCharacterView.addAnimatorUpdateListener { animator ->
                    if (animator.animatedFraction >= 1.0f) {
                        topCharacterView.removeAllUpdateListeners()
                        topAttackPlaying = false
                        // Return to idle state (show avatar, hide animation)
                        topCharacterView.isVisible = false
                        topCharacterAvatar.isVisible = true
                    }
                }

                topCharacterView.playAnimation()
                SoundManager.playSfx(topCharacter.sfxAttack)

                // Stop bottom attack if playing
                if (bottomAttackPlaying) {
                    bottomAttackPlaying = false
                    bottomCharacterView.cancelAnimation()
                    bottomCharacterView.isVisible = false
                    bottomCharacterAvatar.isVisible = true
                }
            }

            Side.BOTTOM -> {
                if (bottomAttackPlaying) {
                    Log.d("ANIME", "attack already playing for BOTTOM, skipping")
                    return
                }

                Log.d("ANIME", "attack side=BOTTOM")

                if (bottomCharacter.lottieAttack == 0) {
                    Log.d("ANIME", "missing attack for ${bottomCharacter.id}")
                    return
                }

                bottomAttackPlaying = true

                // Hide avatar, show animation
                bottomCharacterAvatar.isVisible = false
                bottomCharacterView.isVisible = true

                bottomCharacterView.cancelAnimation()
                bottomCharacterView.setAnimation(bottomCharacter.lottieAttack)
                bottomCharacterView.repeatCount = 0

                bottomCharacterView.addAnimatorUpdateListener { animator ->
                    if (animator.animatedFraction >= 1.0f) {
                        bottomCharacterView.removeAllUpdateListeners()
                        bottomAttackPlaying = false
                        // Return to idle state (show avatar, hide animation)
                        bottomCharacterView.isVisible = false
                        bottomCharacterAvatar.isVisible = true
                    }
                }

                bottomCharacterView.playAnimation()
                SoundManager.playSfx(bottomCharacter.sfxAttack)

                // Stop top attack if playing
                if (topAttackPlaying) {
                    topAttackPlaying = false
                    topCharacterView.cancelAnimation()
                    topCharacterView.isVisible = false
                    topCharacterAvatar.isVisible = true
                }
            }
        }
    }

    private fun setupIdleAnimation(view: LottieAnimationView, character: Character) {
        // Set up initial state: show avatar (ImageView), hide animation (LottieAnimationView)
        view.cancelAnimation()
        view.isVisible = false

        // Show avatar based on which character
        if (character.id == topCharacter.id) {
            topCharacterAvatar.setImageResource(character.avatarRes)
            topCharacterAvatar.isVisible = true
        } else {
            bottomCharacterAvatar.setImageResource(character.avatarRes)
            bottomCharacterAvatar.isVisible = true
        }

        Log.d("ANIME", "Showing avatar for ${character.id}")
    }

    private fun wirePanelClicks() {
        panelTop.setOnClickListener {
            vm.tapTop()
        }

        panelBottom.setOnClickListener {
            vm.tapBottom()
        }
    }

    private fun addPanelRipples() {
        val attr = android.R.attr.selectableItemBackground
        val tv = TypedValue()
        requireContext().theme.resolveAttribute(attr, tv, true)
        val ripple = AppCompatResources.getDrawable(requireContext(), tv.resourceId)

        fun apply(v: View) {
            v.isClickable = true
            v.isFocusable = true
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                v.foreground = ripple?.constantState?.newDrawable()?.mutate()
            } else {
                v.background = ripple
                ripple?.alpha = 180
            }
            v.setOnTouchListener { viewTouched, ev ->
                if (ev.action == android.view.MotionEvent.ACTION_DOWN && android.os.Build.VERSION.SDK_INT >= 21) {
                    viewTouched.drawableHotspotChanged(ev.x, ev.y)
                }
                false
            }
        }
        apply(panelTop)
        apply(panelBottom)
    }

    private fun wireAdjustButtons() {
        btnAdjustTop.setOnClickListener {
            val dialog = TimeAdjustDialogFragment.newInstance(Side.TOP, vm.state.value.topMillis)
            dialog.show(parentFragmentManager, "TimeAdjustDialog")
        }

        btnAdjustBottom.setOnClickListener {
            val dialog = TimeAdjustDialogFragment.newInstance(Side.BOTTOM, vm.state.value.bottomMillis)
            dialog.show(parentFragmentManager, "TimeAdjustDialog")
        }
    }

    private fun setupFragmentResultListener() {
        parentFragmentManager.setFragmentResultListener("adjust_time_result", viewLifecycleOwner) { _, bundle ->
            val sideString = bundle.getString("side") ?: return@setFragmentResultListener
            val millis = bundle.getLong("millis")
            val side = Side.valueOf(sideString)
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

    private fun updateUIVisibility(isRunning: Boolean) {
        btnAdjustTop.visibility = if (isRunning) View.GONE else View.VISIBLE
        btnAdjustBottom.visibility = if (isRunning) View.GONE else View.VISIBLE
        tvTopPreset.visibility = if (isRunning) View.GONE else View.VISIBLE
        tvBottomPreset.visibility = if (isRunning) View.GONE else View.VISIBLE
    }

    private fun updateOverlays(running: Boolean) {
        overlayTop.isVisible = !running
        overlayBottom.isVisible = !running
    }

    private fun applyActivePanelColor(active: Side?) {
        val activeColor = requireContext().getColor(colorForThemeIndex(settingsStore.getThemeIndex()))
        val inactiveColor = requireContext().getColor(android.R.color.white)
        val strokeColorActive = requireContext().getColor(android.R.color.white)
        val strokeColorInactive = requireContext().getColor(android.R.color.darker_gray)

        when (active) {
            Side.TOP -> {
                panelTop.setCardBackgroundColor(activeColor)
                panelTop.strokeColor = strokeColorActive
                panelTop.strokeWidth = dpToPx(4)
                panelBottom.setCardBackgroundColor(inactiveColor)
                panelBottom.strokeColor = strokeColorInactive
                panelBottom.strokeWidth = dpToPx(3)
            }
            Side.BOTTOM -> {
                panelBottom.setCardBackgroundColor(activeColor)
                panelBottom.strokeColor = strokeColorActive
                panelBottom.strokeWidth = dpToPx(4)
                panelTop.setCardBackgroundColor(inactiveColor)
                panelTop.strokeColor = strokeColorInactive
                panelTop.strokeWidth = dpToPx(3)
            }
            null -> {
                panelTop.setCardBackgroundColor(inactiveColor)
                panelTop.strokeColor = strokeColorInactive
                panelTop.strokeWidth = dpToPx(3)
                panelBottom.setCardBackgroundColor(inactiveColor)
                panelBottom.strokeColor = strokeColorInactive
                panelBottom.strokeWidth = dpToPx(3)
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

    private fun fmt(ms: Long): String {
        val sec = ms / 1000
        val m = TimeUnit.SECONDS.toMinutes(sec)
        val s = sec % 60
        return String.format(Locale.getDefault(), "%d:%02d", m, s)
    }

    private fun showConfirmResetDialog() {
        if (!isAdded) return
        val dialog = ResetConfirmDialogFragment.newInstance()
        dialog.show(parentFragmentManager, "ResetConfirmDialog")
    }

    override fun onResume() {
        super.onResume()
        enterImmersive()
        if (topCharacterView.isAnimating) {
            topCharacterView.resumeAnimation()
        }
        if (bottomCharacterView.isAnimating) {
            bottomCharacterView.resumeAnimation()
        }
    }

    override fun onPause() {
        super.onPause()
        topCharacterView.pauseAnimation()
        bottomCharacterView.pauseAnimation()
    }

    override fun onStop() {
        exitImmersive()
        super.onStop()
    }

    private fun enterImmersive() {
        val window = activity?.window ?: return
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

    override fun onDestroyView() {
        super.onDestroyView()
        topCharacterView.removeAllUpdateListeners()
        bottomCharacterView.removeAllUpdateListeners()
    }
}
