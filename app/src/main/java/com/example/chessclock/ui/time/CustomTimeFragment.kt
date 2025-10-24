package com.example.chessclock.ui.time

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.NumberPicker
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.NavigationUI
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chessclock.R
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.databinding.FragmentCustomTimeBinding
import com.example.chessclock.ui.viewmodels.GameViewModel
import com.example.chessclock.ui.viewmodels.CustomTimeViewModel
import com.example.chessclock.ui.viewmodels.Player
import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.ui.settings.SettingsStore
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.example.chessclock.ui.time.stage.StageAdapter
import com.example.chessclock.ui.time.stage.StageEditorDialogFragment
import android.util.Log

class CustomTimeFragment : Fragment() {

    private var _binding: FragmentCustomTimeBinding? = null
    private val binding get() = _binding!!

    private val vm: CustomTimeViewModel by viewModels()
    private val gameVm: GameViewModel by activityViewModels()
    private val timeControlsVm: TimeControlsViewModel by activityViewModels()

    private var editIndex: Int? = null
    private lateinit var stageAdapter: StageAdapter
    private lateinit var stageAdapterP2: StageAdapter

    private var sameAsPlayerOne: Boolean = true
    private var editingPlayer: Player = Player.A

    private var insetsController: WindowInsetsControllerCompat? = null
    private lateinit var settingsStore: SettingsStore

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCustomTimeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Toolbar back
        val nav = findNavController()
        NavigationUI.setupWithNavController(binding.toolbarCustom, nav)
        binding.toolbarCustom.setNavigationIcon(R.drawable.ic_arrow_back_24)
        binding.toolbarCustom.setNavigationOnClickListener {
            Log.d("NAV", "CustomTime toolbar back clicked")
            val popped = runCatching { nav.popBackStack() }.getOrElse { false }
            if (!popped) requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        settingsStore = SettingsStore(requireContext())

        // Apply consistent top/bottom spacing with system bars (same as other screens)
        applyResponsiveVerticalPadding()

        // Dev long-press to run verification (debug only)
        binding.toolbarCustom.setOnLongClickListener {
            runDevVerification()
            true
        }

        // Setup toolbar menu for Save action
        binding.toolbarCustom.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_save -> {
                    handleSave()
                    true
                }
                else -> false
            }
        }

        // Pickers setup 0..59
        fun NumberPicker.std() { minValue = 0; maxValue = 59; wrapSelectorWheel = true }
        binding.npTimeMin.std(); binding.npTimeSec.std()
        binding.npIncMin.std(); binding.npIncSec.std()

        // Sync VM on change
        binding.etName.doAfterTextChanged { vm.setName(it?.toString().orEmpty()) }
        binding.npTimeMin.setOnValueChangedListener { _, _, v -> vm.setTime(v, binding.npTimeSec.value) }
        binding.npTimeSec.setOnValueChangedListener { _, _, v -> vm.setTime(binding.npTimeMin.value, v) }
        binding.npIncMin.setOnValueChangedListener { _, _, v -> vm.setInc(v, binding.npIncSec.value) }
        binding.npIncSec.setOnValueChangedListener { _, _, v -> vm.setInc(binding.npIncMin.value, v) }
        binding.switchAdvanced.setOnCheckedChangeListener { _, on -> vm.setAdvanced(on) }

        // Stages RecyclerView
        stageAdapter = StageAdapter().apply {
            setListener(object : StageAdapter.Listener {
                override fun onStageClick(stage: TimeStage) { openEditStage(stage) }
                override fun onStageDelete(stage: TimeStage, position: Int) {
                    handleDeleteStage(stage, isPlayerTwo = false)
                }
            })
        }
        binding.recyclerStages.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerStages.adapter = stageAdapter
        attachSwipeToDelete()

        binding.btnAddStage.setOnClickListener { openNewStageEditor() }

        // Player Two switch handling (available only in advanced layout section)
        binding.switchSameAsP1?.setOnCheckedChangeListener { _, checked ->
            sameAsPlayerOne = checked
            vm.setSameAsPlayerOne(checked)
            binding.groupPlayerTwoEditor?.isVisible = !checked
            if (checked) editingPlayer = Player.A
            // Refresh P2 list snapshot
            val stNow = vm.state.value
            stageAdapterP2.submit(stNow.stagesB)
        }

        // Primary (Player One) adapter already set up
        stageAdapterP2 = StageAdapter().apply {
            setListener(object : StageAdapter.Listener {
                override fun onStageClick(stage: TimeStage) {
                    if (sameAsPlayerOne) {
                        hintSameAs()
                        return
                    }
                    if (!vm.state.value.advanced) return
                    editingPlayer = Player.B
                    openStageEditorInternal(stage)
                }
                override fun onStageDelete(stage: TimeStage, position: Int) {
                    if (sameAsPlayerOne) {
                        hintSameAs()
                        return
                    }
                    handleDeleteStage(stage, isPlayerTwo = true)
                }
            })
        }
        binding.recyclerStagesP2?.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerStagesP2?.adapter = stageAdapterP2
        attachSwipeToDeleteP2()

        binding.btnAddStageP2?.setOnClickListener {
            if (sameAsPlayerOne) {
                hintSameAs(); return@setOnClickListener
            }
            if (!vm.state.value.advanced) return@setOnClickListener
            editingPlayer = Player.B
            openStageEditorInternal(null)
        }

        // Observe state to enable SAVE + gate groups + update stages list
        viewLifecycleOwner.lifecycleScope.launch {
            vm.state.collectLatest { st ->
                // Update menu item enabled state
                binding.toolbarCustom.menu.findItem(R.id.action_save)?.isEnabled = st.isValid

                // Reflect name into EditText if changed (avoid loop)
                val currentName = binding.etName.text?.toString() ?: ""
                if (currentName != st.name) binding.etName.setText(st.name)

                // Keep switch in sync
                if (binding.switchAdvanced.isChecked != st.advanced) {
                    binding.switchAdvanced.isChecked = st.advanced
                }
                binding.groupShared.isVisible = !st.advanced
                binding.groupAdvanced.isVisible = st.advanced

                // When not advanced, mirror time/inc pickers from state so edit opens prefilled
                if (!st.advanced) {
                    if (binding.npTimeMin.value != st.timeMin) binding.npTimeMin.value = st.timeMin.coerceIn(0, 59)
                    if (binding.npTimeSec.value != st.timeSec) binding.npTimeSec.value = st.timeSec.coerceIn(0, 59)
                    if (binding.npIncMin.value != st.incMin) binding.npIncMin.value = st.incMin.coerceIn(0, 59)
                    if (binding.npIncSec.value != st.incSec) binding.npIncSec.value = st.incSec.coerceIn(0, 59)
                }

                // Advanced-specific: Player Two is ALWAYS visible in advanced mode
                // Only the editor section (recycler + add button) is controlled by sameAsPlayerOne switch
                if (st.advanced) {
                    binding.groupPlayerTwo?.isVisible = true
                    binding.switchSameAsP1?.isVisible = true
                    binding.groupPlayerTwoEditor?.isVisible = !sameAsPlayerOne
                } else {
                    binding.groupPlayerTwo?.isGone = true
                    binding.switchSameAsP1?.isGone = true
                    binding.groupPlayerTwoEditor?.isGone = true
                }

                val listToShow = if (st.advanced) {
                    if (st.currentAdvancedPlayer == Player.A) st.stagesA else st.stagesB
                } else st.sharedStages
                stageAdapter.submit(listToShow)
                if (st.advanced) {
                    stageAdapterP2.submit(st.stagesB)
                }
            }
        }

        // Read edit args (if coming from edit)
        arguments?.let { b ->
            if (b.containsKey("editIndex")) {
                editIndex = b.getInt("editIndex")
                val idx = editIndex!!
                // Try get preset from VM first; fallback to store
                val presetFromVm = timeControlsVm.presets.value.getOrNull(idx)
                val preset = presetFromVm ?: runCatching { TimePresetStore(requireContext()).loadByIndex(idx) }.getOrNull()

                if (preset != null) {
                    sameAsPlayerOne = if (preset.advanced) preset.sameAsPlayerOne else true
                    vm.loadFromPreset(preset)
                    // Reflect switches immediately; collectors will render lists
                    binding.switchAdvanced.isChecked = preset.advanced
                    binding.switchSameAsP1?.isChecked = sameAsPlayerOne
                } else {
                    // Fallback legacy path (minutes/inc/name) if preset not found
                    val minutes = b.getInt("editMinutes")
                    val inc = b.getInt("editIncrement")
                    val name = b.getString("editName").orEmpty()
                    val adv = b.getBoolean("editAdvanced", false)
                    val pNow = timeControlsVm.current()
                    sameAsPlayerOne = pNow?.sameAsPlayerOne ?: true
                    binding.switchSameAsP1?.isChecked = sameAsPlayerOne
                    binding.npTimeMin.value = minutes.coerceIn(0, 59)
                    binding.npTimeSec.value = 0
                    binding.npIncMin.value = (inc / 60).coerceIn(0, 59)
                    binding.npIncSec.value = (inc % 60).coerceIn(0, 59)
                    binding.switchAdvanced.isChecked = adv
                    vm.setName(name)
                    vm.setTime(binding.npTimeMin.value, binding.npTimeSec.value)
                    vm.setInc(binding.npIncMin.value, binding.npIncSec.value)
                    vm.setAdvanced(adv)
                }
            }
        }
    }

    private fun handleSave() {
        val st = vm.state.value
        val totalSeconds = st.totalTimeSeconds
        val minutes = totalSeconds / 60
        val incSeconds = st.incrementSeconds
        val displayName = st.name.ifBlank { if (incSeconds > 0) "$minutes|$incSeconds" else "$minutes|0" }

        fun sanitize(list: List<TimeStage>, baseMinutes: Int, incSec: Int): List<TimeStage> {
            val normalized = list.map { stage ->
                val bs = stage.baseSeconds.coerceIn(0, 59)
                val inc = stage.incrementSeconds.coerceAtLeast(0)
                stage.copy(baseSeconds = bs, incrementSeconds = inc)
            }
            val nonFinal = normalized.filter { it.moves != null }
            val finals = normalized.filter { it.moves == null }
            val finalStage = finals.firstOrNull() ?: TimeStage(
                moves = null,
                baseMinutes = baseMinutes,
                baseSeconds = 0,
                incrementType = if (incSec > 0) IncrementType.FISCHER else IncrementType.NONE,
                incrementSeconds = incSec
            )
            return nonFinal + finalStage
        }

        val advancedFlag = st.advanced
        val sameAs = sameAsPlayerOne // UI flag

        // Normalize per cases A/B/C
        val cleanShared: List<TimeStage>? = if (!advancedFlag) sanitize(st.sharedStages, minutes, incSeconds) else null
        val cleanA: List<TimeStage>? = if (advancedFlag) sanitize(st.stagesA, minutes, incSeconds) else null
        val cleanB: List<TimeStage>? = if (advancedFlag && !sameAs) sanitize(st.stagesB, minutes, incSeconds) else null

        // Log normalized sizes
        Log.d("CT_SAVE", "advanced=$advancedFlag sameAs=$sameAs  shared=${cleanShared?.size}  A=${cleanA?.size}  B=${cleanB?.size}")

        val idx = editIndex
        if (idx != null) {
            when {
                // Case A
                !advancedFlag -> {
                    timeControlsVm.updatePreset(
                        index = idx,
                        minutes = minutes,
                        incrementSeconds = incSeconds,
                        name = displayName,
                        advanced = false,
                        sameAsPlayerOne = true,
                        sharedStages = cleanShared,
                        stagesA = null,
                        stagesB = null
                    )
                }
                // Case B
                advancedFlag && sameAs -> {
                    timeControlsVm.updatePreset(
                        index = idx,
                        minutes = minutes,
                        incrementSeconds = incSeconds,
                        name = displayName,
                        advanced = true,
                        sameAsPlayerOne = true,
                        sharedStages = null,
                        stagesA = cleanA,
                        stagesB = null
                    )
                }
                // Case C
                else -> {
                    timeControlsVm.updatePreset(
                        index = idx,
                        minutes = minutes,
                        incrementSeconds = incSeconds,
                        name = displayName,
                        advanced = true,
                        sameAsPlayerOne = false,
                        sharedStages = null,
                        stagesA = cleanA,
                        stagesB = cleanB
                    )
                }
            }
            timeControlsVm.select(idx)
        } else {
            when {
                // Case A
                !advancedFlag -> {
                    timeControlsVm.upsertAndSelect(
                        minutes = minutes,
                        incrementSeconds = incSeconds,
                        name = displayName,
                        advanced = false,
                        sameAsPlayerOne = true,
                        sharedStages = cleanShared,
                        stagesA = null,
                        stagesB = null
                    )
                }
                // Case B
                advancedFlag && sameAs -> {
                    timeControlsVm.upsertAndSelect(
                        minutes = minutes,
                        incrementSeconds = incSeconds,
                        name = displayName,
                        advanced = true,
                        sameAsPlayerOne = true,
                        sharedStages = null,
                        stagesA = cleanA,
                        stagesB = null
                    )
                }
                // Case C
                else -> {
                    timeControlsVm.upsertAndSelect(
                        minutes = minutes,
                        incrementSeconds = incSeconds,
                        name = displayName,
                        advanced = true,
                        sameAsPlayerOne = false,
                        sharedStages = null,
                        stagesA = cleanA,
                        stagesB = cleanB
                    )
                }
            }
        }

        // Update running game VM with correct advanced/shared configuration.
        val currentPreset = timeControlsVm.current()
        if (currentPreset != null && currentPreset.advanced) {
            gameVm.setFromTimePreset(currentPreset)
        } else {
            gameVm.setPreset(minutes = minutes, incrementSeconds = incSeconds, presetName = currentPreset?.name ?: displayName)
        }
        // Minimal active preset persistence per spec
        runCatching {
            val store = TimePresetStore(requireContext())
            val savedPresetId = currentPreset?.id
            if (savedPresetId != null) {
                store.setActivePresetId(savedPresetId)
                store.findIndexById(savedPresetId)?.let { store.setActivePresetIndex(it) }
                Log.d("PRESET", "setActive id=" + savedPresetId + " index=" + store.findIndexById(savedPresetId))
                Log.d("PRESET_DUMP", store.debugDumpAll())
            }
        }
        // Added navigation logging + ensured Toast before navigation
        Log.d("CT_SAVE", "navigateBack with presetId=${currentPreset?.id ?: editIndex}")
        // Post-save reload verification
        runCatching {
            val store = TimePresetStore(requireContext())
            val selIdx = timeControlsVm.selectedIndex.value
            val reloadIdx = if (selIdx >= 0) selIdx else 0
            val loaded = store.loadCustomConfig(reloadIdx)
            Log.d(
                "PRESET",
                "postSaveReload: idx=$reloadIdx adv=${loaded?.advanced} sameAs=${loaded?.sameAsPlayerOne} shared=${loaded?.sharedStages?.size} A=${loaded?.stagesA?.size} B=${loaded?.stagesB?.size}"
            )
        }
        Toast.makeText(requireContext(), "Saved ✓", Toast.LENGTH_SHORT).show()
        findNavController().popBackStack()
    }

    private fun openNewStageEditor() {
        editingPlayer = Player.A
        openStageEditorInternal(null)
    }
    private fun openEditStage(stage: TimeStage) {
        editingPlayer = Player.A
        openStageEditorInternal(stage)
    }
    private fun openStageEditorInternal(existing: TimeStage?) {
        val dialog = StageEditorDialogFragment.newInstance(existing)
        dialog.setCallback(object : StageEditorDialogFragment.Callback {
            override fun onStageSaved(stage: TimeStage) { applyStageResult(stage) }
        })
        dialog.show(parentFragmentManager, "StageEditorDialog")
    }

    private fun hintSameAs() {
        Toast.makeText(requireContext(), "Same as Player One", Toast.LENGTH_SHORT).show()
    }

    private fun handleDeleteStage(stage: TimeStage, isPlayerTwo: Boolean) {
        val st = vm.state.value
        val currentList = if (isPlayerTwo) st.stagesB else {
            if (st.advanced) st.stagesA else st.sharedStages
        }

        // Prevent deleting the last stage
        if (currentList.size <= 1) {
            Toast.makeText(requireContext(), "Cannot delete the last stage", Toast.LENGTH_SHORT).show()
            return
        }

        // Show custom delete confirmation dialog with white background and orange button
        val dialogView = layoutInflater.inflate(R.layout.dialog_delete_stage, null)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        val btnCancel = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancelDelete)
        val btnDelete = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnConfirmDelete)

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnDelete.setOnClickListener {
            if (isPlayerTwo) {
                vm.deleteStagePlayer(Player.B, stage.id)
            } else {
                if (st.advanced) {
                    vm.deleteStagePlayer(Player.A, stage.id)
                } else {
                    vm.deleteStageShared(stage.id)
                }
            }
            Toast.makeText(requireContext(), "Stage deleted", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun applyStageResult(stage: TimeStage) {
        val st = vm.state.value
        if (!st.advanced) {
            if (st.sharedStages.any { it.id == stage.id }) vm.updateStageShared(stage) else vm.addStageShared(stage)
        } else {
            val targetPlayer = editingPlayer
            val list = if (targetPlayer == Player.A) st.stagesA else st.stagesB
            if (list.any { it.id == stage.id }) vm.updateStagePlayer(targetPlayer, stage) else vm.addStagePlayer(targetPlayer, stage)
        }
    }

    private fun attachSwipeToDelete() {
        val helper = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(r: androidx.recyclerview.widget.RecyclerView, vh: androidx.recyclerview.widget.RecyclerView.ViewHolder, target: androidx.recyclerview.widget.RecyclerView.ViewHolder): Boolean = false
            override fun onSwiped(vh: androidx.recyclerview.widget.RecyclerView.ViewHolder, dir: Int) {
                val position = vh.bindingAdapterPosition
                val stage = stageAdapter.getItem(position)
                if (stage == null) { stageAdapter.notifyItemChanged(position); return }
                val currentList = stageAdapter.currentItems()
                if (currentList.size <= 1) {
                    // cannot delete last
                    stageAdapter.notifyItemChanged(position)
                    return
                }
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete)
                    .setMessage(R.string.reset_confirm) // reuse generic confirm string; ideally new string
                    .setPositiveButton(R.string.yes) { _, _ -> performDelete(stage) }
                    .setNegativeButton(R.string.no) { _, _ -> stageAdapter.notifyItemChanged(position) }
                    .setOnCancelListener { stageAdapter.notifyItemChanged(position) }
                    .show()
            }
        }
        ItemTouchHelper(helper).attachToRecyclerView(binding.recyclerStages)
    }

    private fun attachSwipeToDeleteP2() {
        val helper = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(r: androidx.recyclerview.widget.RecyclerView, vh: androidx.recyclerview.widget.RecyclerView.ViewHolder, target: androidx.recyclerview.widget.RecyclerView.ViewHolder): Boolean = false
            override fun onSwiped(vh: androidx.recyclerview.widget.RecyclerView.ViewHolder, dir: Int) {
                val position = vh.bindingAdapterPosition
                val st = vm.state.value
                val list = st.stagesB
                if (sameAsPlayerOne) {
                    stageAdapterP2.notifyItemChanged(position)
                    hintSameAs(); return
                }
                val stage = stageAdapterP2.getItem(position)
                if (stage == null) { stageAdapterP2.notifyItemChanged(position); return }
                if (list.size <= 1) {
                    stageAdapterP2.notifyItemChanged(position)
                    return
                }
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete)
                    .setMessage(R.string.reset_confirm)
                    .setPositiveButton(R.string.yes) { _, _ ->
                        vm.deleteStagePlayer(Player.B, stage.id)
                    }
                    .setNegativeButton(R.string.no) { _, _ -> stageAdapterP2.notifyItemChanged(position) }
                    .setOnCancelListener { stageAdapterP2.notifyItemChanged(position) }
                    .show()
            }
        }
        binding.recyclerStagesP2?.let { ItemTouchHelper(helper).attachToRecyclerView(it) }
    }

    private fun performDelete(stage: TimeStage) {
        val st = vm.state.value
        if (!st.advanced) {
            vm.deleteStageShared(stage.id)
        } else {
            vm.deleteStagePlayer(st.currentAdvancedPlayer, stage.id)
        }
    }

    private fun runDevVerification() {
        val isDebug = (requireContext().applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!isDebug) return
        val idx = timeControlsVm.selectedIndex.value.takeIf { it >= 0 } ?: 0
        val stages = listOf(
            TimeStage(moves = 40, baseMinutes = 2, baseSeconds = 0),
            TimeStage(moves = null, baseMinutes = 1, baseSeconds = 0)
        )
        val preset = TimePreset(
            name = "DevVerify",
            minutes = 1,
            incrementSeconds = 0,
            advanced = true,
            sameAsPlayerOne = true,
            sharedStages = null,
            stagesA = stages,
            stagesB = null
        )
        val store = TimePresetStore(requireContext())
        store.saveCustomConfig(idx, preset)
        val loaded = store.loadCustomConfig(idx)
        Log.d("VERIFY", "advanced=${loaded?.advanced} sameAs=${loaded?.sameAsPlayerOne} shared=${loaded?.sharedStages?.size} A=${loaded?.stagesA?.size} B=${loaded?.stagesB?.size}")
        Toast.makeText(requireContext(), "Verify logged", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        if (this::settingsStore.isInitialized && settingsStore.isFullscreenEnabled()) enterImmersive() else exitImmersive()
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
        val window = activity?.window ?: return
        val controller = insetsController ?: WindowInsetsControllerCompat(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
