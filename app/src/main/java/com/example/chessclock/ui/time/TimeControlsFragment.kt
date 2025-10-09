package com.example.chessclock.ui.time

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.util.Log
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentTimeControlsBinding
import com.example.chessclock.ui.game.GameViewModel
import com.example.chessclock.ui.settings.SettingsStore
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TimeControlsFragment : Fragment() {

    private var _binding: FragmentTimeControlsBinding? = null
    private val binding get() = _binding!!

    private val vm: TimeControlsViewModel by activityViewModels()
    private val gameVm: GameViewModel by activityViewModels()

    private lateinit var adapter: TimePresetAdapter
    private var touchHelper: ItemTouchHelper? = null

    private var insetsController: WindowInsetsControllerCompat? = null
    private lateinit var settingsStore: SettingsStore

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTimeControlsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        settingsStore = SettingsStore(requireContext())

        // Add back navigation to toolbar
        binding.toolbarTimeControls.setNavigationIcon(R.drawable.ic_arrow_back_24)
        binding.toolbarTimeControls.setNavigationOnClickListener { findNavController().navigateUp() }

        applyResponsiveVerticalPadding()

        adapter = TimePresetAdapter(
            onSelect = { index ->
                vm.select(index)
                val list = vm.presets.value
                if (index in list.indices) {
                    val p = list[index]
                    // Keep logs for debugging, but DO NOT mutate GameViewModel here.
                    runCatching {
                        val store = TimePresetStore(requireContext())
                        val raw = store.dumpPresetRaw(index)
                        Log.d("PRESET_RAW", raw)
                    }
                    Log.d(
                        "START",
                        "(preview select only) activeIndex=$index advanced=${p.advanced} sameAs=${p.sameAsPlayerOne} counts: shared=${p.sharedStages?.size} A=${p.stagesA?.size} B=${p.stagesB?.size}"
                    )
                    // Removed: gameVm.setFromTimePreset / setPreset to preserve current game time until Start is pressed.
                }
            },
            onCheck = { index, checked -> vm.setChecked(index, checked) },
            onEdit = { index ->
                val list = vm.presets.value
                val p = list.getOrNull(index) ?: return@TimePresetAdapter
                val args = bundleOf(
                    "editIndex" to index,
                    "editMinutes" to p.minutes,
                    "editIncrement" to p.incrementSeconds,
                    "editName" to p.name
                )
                findNavController().navigate(R.id.customTimeFragment, args)
            }
        )

        binding.recyclerPresets.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerPresets.adapter = adapter

        binding.fabNewCustom.setOnClickListener {
            findNavController().navigate(R.id.customTimeFragment)
        }

        binding.btnStart.setOnClickListener {
            val list = vm.presets.value
            val sel = vm.selectedIndex.value
            val selectedPreset = list.getOrNull(sel)

            val store = TimePresetStore(requireContext())
            val fallbackPreset = run {
                val id = store.getActivePresetId()
                val legacyIndex = store.getActivePresetIndex()
                var p = id?.let { store.loadById(it) }
                if (p == null) p = store.loadByIndex(legacyIndex)
                p
            }

            val preset = selectedPreset ?: fallbackPreset
            if (preset == null) { Toast.makeText(requireContext(), "Preset not found", Toast.LENGTH_SHORT).show(); return@setOnClickListener }

            // Confirm reset before starting a new game
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.reset)
                .setMessage(R.string.reset_confirm)
                .setPositiveButton(R.string.yes) { _, _ ->
                    // Persist as active for future loads
                    runCatching {
                        store.setActivePresetId(preset.id)
                        store.findIndexById(preset.id)?.let { store.setActivePresetIndex(it) }
                    }

                    fun toEngineStages(app: List<com.example.chessclock.data.model.TimeStage>): List<com.example.chessclock.ui.game.GameViewModel.TimeStageEngine> {
                        val mapped = app.map { s ->
                            val baseMs = s.baseMinutes * 60_000L + s.baseSeconds * 1_000L
                            val incMs = s.incrementSeconds * 1_000L
                            val type = when (s.incrementType) {
                                com.example.chessclock.data.model.IncrementType.NONE -> com.example.chessclock.ui.game.GameViewModel.IncTypeEngine.NONE
                                com.example.chessclock.data.model.IncrementType.FISCHER -> com.example.chessclock.ui.game.GameViewModel.IncTypeEngine.FISCHER
                                com.example.chessclock.data.model.IncrementType.BRONSTEIN -> com.example.chessclock.ui.game.GameViewModel.IncTypeEngine.BRONSTEIN
                                com.example.chessclock.data.model.IncrementType.DELAY -> com.example.chessclock.ui.game.GameViewModel.IncTypeEngine.DELAY
                            }
                            com.example.chessclock.ui.game.GameViewModel.TimeStageEngine(
                                moves = s.moves,
                                baseMs = baseMs,
                                incMs = incMs,
                                type = type
                            )
                        }
                        val first = mapped.firstOrNull()
                        if (first == null || first.baseMs == 0L) {
                            return listOf(
                                com.example.chessclock.ui.game.GameViewModel.TimeStageEngine(
                                    moves = null,
                                    baseMs = 5 * 60_000L,
                                    incMs = 0L,
                                    type = com.example.chessclock.ui.game.GameViewModel.IncTypeEngine.NONE
                                )
                            )
                        }
                        return mapped
                    }

                    when {
                        // Case A: simple shared
                        !preset.advanced -> {
                            val shared = requireNotNull(preset.sharedStages) { "Shared list required in simple mode" }
                            val eng = toEngineStages(shared)
                            if (eng.first().baseMs == 0L) { Toast.makeText(requireContext(), "Invalid time control: base time is 0.", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                            Log.d("START", "confirm start → shared→A,B")
                            gameVm.startEngine(eng, eng, preset.name, advanced = false, sameAs = true)
                        }
                        preset.advanced && preset.sameAsPlayerOne -> {
                            val a = requireNotNull(preset.stagesA) { "A list required when advanced=true" }
                            val engA = toEngineStages(a)
                            if (engA.first().baseMs == 0L) { Toast.makeText(requireContext(), "Invalid time control: base time is 0.", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                            Log.d("START", "confirm start → A→A,B")
                            gameVm.startEngine(engA, engA, preset.name, advanced = true, sameAs = true)
                        }
                        // Case C: advanced split
                        else -> {
                            val a = requireNotNull(preset.stagesA) { "A list required when advanced=true" }
                            val b = requireNotNull(preset.stagesB) { "B list required when sameAs=false" }
                            val engA = toEngineStages(a)
                            val engB = toEngineStages(b)
                            if (engA.first().baseMs == 0L || engB.first().baseMs == 0L) { Toast.makeText(requireContext(), "Invalid time control: base time is 0.", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                            Log.d("START", "confirm start → A→A, B→B")
                            gameVm.startEngine(engA, engB, preset.name, advanced = true, sameAs = false)
                        }
                    }
                    findNavController().popBackStack()
                }
                .setNegativeButton(R.string.no) { _, _ ->
                    // Do not change anything; go back to Game as requested
                    findNavController().popBackStack()
                }
                .show()
        }

        // Helper to enable/disable Start based on selected preset first stage baseMs
        fun evaluateStartEnabled() {
            val sel = vm.selectedIndex.value
            val list = vm.presets.value
            val enabled = if (sel !in list.indices) {
                false
            } else {
                val p = list[sel]
                fun baseMsOf(stage: com.example.chessclock.data.model.TimeStage?): Long =
                    stage?.let { it.baseMinutes * 60_000L + it.baseSeconds * 1_000L } ?: 0L
                when {
                    !p.advanced -> baseMsOf(p.sharedStages?.firstOrNull())
                    p.sameAsPlayerOne -> baseMsOf(p.stagesA?.firstOrNull())
                    else -> {
                        val a = baseMsOf(p.stagesA?.firstOrNull())
                        val b = baseMsOf(p.stagesB?.firstOrNull())
                        minOf(a, b)
                    }
                } > 0L
            }
            binding.btnStart.isEnabled = enabled
        }

        // Observers
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.presets.collectLatest { list ->
                        val selectedIndex = vm.selectedIndex.value
                        adapter.submitList(list, selectedIndex)
                        evaluateStartEnabled()
                    }
                }
                launch {
                    vm.selectedIndex.collectLatest { sel ->
                        if (sel >= 0) adapter.setSelected(sel) else adapter.setSelected(-1)
                        evaluateStartEnabled()
                    }
                }
                launch {
                    vm.editMode.collectLatest { edit ->
                        adapter.updateMode(if (edit) TimePresetAdapter.Mode.EDIT else TimePresetAdapter.Mode.NORMAL)
                        touchHelper?.attachToRecyclerView(if (edit) binding.recyclerPresets else null)
                    }
                }
                launch {
                    vm.checked.collectLatest { set -> adapter.setCheckedSet(set) }
                }
            }
        }
        vm.load()

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun onMove(
                recyclerView: androidx.recyclerview.widget.RecyclerView,
                viewHolder: androidx.recyclerview.widget.RecyclerView.ViewHolder,
                target: androidx.recyclerview.widget.RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from != androidx.recyclerview.widget.RecyclerView.NO_POSITION && to != androidx.recyclerview.widget.RecyclerView.NO_POSITION) {
                    vm.move(from, to)
                    return true
                }
                return false
            }

            override fun onSwiped(viewHolder: androidx.recyclerview.widget.RecyclerView.ViewHolder, direction: Int) { }

            override fun isLongPressDragEnabled(): Boolean = true
        }
        touchHelper = ItemTouchHelper(callback)
        touchHelper?.attachToRecyclerView(if (vm.editMode.value) binding.recyclerPresets else null)

        setupToolbar()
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

    private fun setupToolbar() {
        binding.toolbarTimeControls.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit -> {
                    vm.toggleEditMode()
                    true
                }
                R.id.action_delete -> {
                    vm.deleteChecked()
                    true
                }
                R.id.action_settings -> {
                    runCatching { findNavController().navigate(R.id.action_timeControls_to_appSettings) }
                    true
                }
                else -> false
            }
        }
        // Observe edit mode to toggle visibility of delete action
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.editMode.collectLatest { edit ->
                    val menu = binding.toolbarTimeControls.menu
                    menu.findItem(R.id.action_delete)?.isVisible = edit
                }
            }
        }
    }

    private fun setupRecycler() {
        binding.recyclerPresets.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@TimeControlsFragment.adapter
        }
    }

    private fun setupFab() {
        binding.fabNewCustom.setOnClickListener {
            findNavController().navigate(R.id.customTimeFragment)
        }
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
