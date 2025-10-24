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
import com.example.chessclock.ui.viewmodels.GameViewModel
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
        Log.d("TimeControlsFragment", "onCreateView: starting to inflate layout")
        try {
            _binding = FragmentTimeControlsBinding.inflate(inflater, container, false)
            Log.d("TimeControlsFragment", "onCreateView: layout inflated successfully")

            Log.d("TimeControlsFragment", "onCreateView: About to access TimeControlsViewModel...")
            val testVm = vm // Force ViewModel initialization here
            Log.d("TimeControlsFragment", "onCreateView: TimeControlsViewModel accessed successfully")

            Log.d("TimeControlsFragment", "onCreateView: About to access GameViewModel...")
            val testGameVm = gameVm // Force GameViewModel initialization here
            Log.d("TimeControlsFragment", "onCreateView: GameViewModel accessed successfully")

            Log.d("TimeControlsFragment", "onCreateView: About to return binding.root")
            return binding.root
        } catch (e: Exception) {
            Log.e("TimeControlsFragment", "onCreateView: FATAL error", e)
            // Print full stack trace
            e.printStackTrace()
            throw e
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        Log.d("TimeControlsFragment", "onViewCreated: START")
        super.onViewCreated(view, savedInstanceState)
        Log.d("TimeControlsFragment", "onViewCreated: after super.onViewCreated")

        try {
            Log.d("TimeControlsFragment", "onViewCreated: about to init settingsStore")
            settingsStore = SettingsStore(requireContext())
            Log.d("TimeControlsFragment", "onViewCreated: settingsStore initialized")

            // Setup toolbar with navigation icon and menu
            Log.d("TimeControlsFragment", "onViewCreated: setting up toolbar")
            binding.toolbarTimeControls.setNavigationIcon(R.drawable.ic_back_arrow)
            binding.toolbarTimeControls.setNavigationOnClickListener { findNavController().navigateUp() }
            binding.toolbarTimeControls.inflateMenu(R.menu.menu_custom_toolbar)
            Log.d("TimeControlsFragment", "onViewCreated: toolbar setup complete")

            applyResponsiveVerticalPadding()
            Log.d("TimeControlsFragment", "onViewCreated: vertical padding applied")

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

            // Setup RecyclerView với 2 cột như Figma
            binding.recyclerPresets.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 2)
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
                if (preset == null) {
                    Toast.makeText(requireContext(), "Preset not found", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Show reset confirmation dialog using new ResetConfirmDialogFragment
                val dialog = com.example.chessclock.ui.game.ResetConfirmDialogFragment.newInstance()
                dialog.show(parentFragmentManager, "ResetConfirmDialog")
            }

            // Setup listener for reset confirmation result
            parentFragmentManager.setFragmentResultListener("reset_confirm_result", viewLifecycleOwner) { _, bundle ->
                val confirmed = bundle.getBoolean("confirmed", false)
                if (!confirmed) {
                    // User clicked No - just go back to game
                    findNavController().popBackStack()
                    return@setFragmentResultListener
                }

                // User clicked Yes - proceed with starting preset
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
                if (preset == null) {
                    Toast.makeText(requireContext(), "Preset not found", Toast.LENGTH_SHORT).show()
                    return@setFragmentResultListener
                }

                // Persist as active for future loads
                runCatching {
                    store.setActivePresetId(preset.id)
                    store.findIndexById(preset.id)?.let { store.setActivePresetIndex(it) }
                }

                fun toEngineStages(app: List<com.example.chessclock.data.model.TimeStage>): List<com.example.chessclock.ui.viewmodels.GameViewModel.TimeStageEngine> {
                    val mapped = app.map { s ->
                        val baseMs = s.baseMinutes * 60_000L + s.baseSeconds * 1_000L
                        val incMs = s.incrementSeconds * 1_000L
                        val type = when (s.incrementType) {
                            com.example.chessclock.data.model.IncrementType.NONE -> com.example.chessclock.ui.viewmodels.GameViewModel.IncTypeEngine.NONE
                            com.example.chessclock.data.model.IncrementType.FISCHER -> com.example.chessclock.ui.viewmodels.GameViewModel.IncTypeEngine.FISCHER
                            com.example.chessclock.data.model.IncrementType.BRONSTEIN -> com.example.chessclock.ui.viewmodels.GameViewModel.IncTypeEngine.BRONSTEIN
                            com.example.chessclock.data.model.IncrementType.DELAY -> com.example.chessclock.ui.viewmodels.GameViewModel.IncTypeEngine.DELAY
                        }
                        com.example.chessclock.ui.viewmodels.GameViewModel.TimeStageEngine(
                            moves = s.moves,
                            baseMs = baseMs,
                            incMs = incMs,
                            type = type
                        )
                    }
                    val first = mapped.firstOrNull()
                    if (first == null || first.baseMs == 0L) {
                        return listOf(
                            com.example.chessclock.ui.viewmodels.GameViewModel.TimeStageEngine(
                                moves = null,
                                baseMs = 5 * 60_000L,
                                incMs = 0L,
                                type = com.example.chessclock.ui.viewmodels.GameViewModel.IncTypeEngine.NONE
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
                        if (eng.first().baseMs == 0L) {
                            Toast.makeText(requireContext(), "Invalid time control: base time is 0.", Toast.LENGTH_SHORT).show()
                            return@setFragmentResultListener
                        }
                        Log.d("START", "confirm start → shared→A,B")
                        gameVm.startEngine(eng, eng, preset.name, advanced = false, sameAs = true)
                    }
                    preset.advanced && preset.sameAsPlayerOne -> {
                        val a = requireNotNull(preset.stagesA) { "A list required when advanced=true" }
                        val engA = toEngineStages(a)
                        if (engA.first().baseMs == 0L) {
                            Toast.makeText(requireContext(), "Invalid time control: base time is 0.", Toast.LENGTH_SHORT).show()
                            return@setFragmentResultListener
                        }
                        Log.d("START", "confirm start → A→A,B")
                        gameVm.startEngine(engA, engA, preset.name, advanced = true, sameAs = true)
                    }
                    // Case C: advanced split
                    else -> {
                        val a = requireNotNull(preset.stagesA) { "A list required when advanced=true" }
                        val b = requireNotNull(preset.stagesB) { "B list required when sameAs=false" }
                        val engA = toEngineStages(a)
                        val engB = toEngineStages(b)
                        if (engA.first().baseMs == 0L || engB.first().baseMs == 0L) {
                            Toast.makeText(requireContext(), "Invalid time control: base time is 0.", Toast.LENGTH_SHORT).show()
                            return@setFragmentResultListener
                        }
                        Log.d("START", "confirm start → A→A, B→B")
                        gameVm.startEngine(engA, engB, preset.name, advanced = true, sameAs = false)
                    }
                }
                findNavController().popBackStack()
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
                            updateToolbarMenu(edit) // Update toolbar menu based on edit mode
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
        } catch (e: Exception) {
            Log.e("TimeControlsFragment", "Error in onViewCreated", e)
            Toast.makeText(requireContext(), "Error loading Time Controls: ${e.message}", Toast.LENGTH_LONG).show()
            findNavController().navigateUp()
        }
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
                    // Show custom delete confirmation popup (delete_popup.xml)
                    val dialogView = layoutInflater.inflate(R.layout.delete_popup, null)
                    val dialog = MaterialAlertDialogBuilder(requireContext())
                        .setView(dialogView)
                        .setCancelable(true)
                        .create()

                    val btnCancel = dialogView.findViewById<android.widget.ImageButton>(R.id.btnCancel)
                    val btnDelete = dialogView.findViewById<android.widget.ImageButton>(R.id.btnDelete)

                    btnCancel.setOnClickListener {
                        dialog.dismiss()
                    }
                    btnDelete.setOnClickListener {
                        vm.deleteChecked()
                        dialog.dismiss()
                    }

                    dialog.show()
                    true
                }
                R.id.action_settings -> {
                    findNavController().navigate(R.id.action_timeControls_to_appSettings)
                    true
                }
                else -> false
            }
        }
    }

    private fun updateToolbarMenu(isEditMode: Boolean) {
        val menu = binding.toolbarTimeControls.menu
        menu.findItem(R.id.action_delete)?.isVisible = isEditMode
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
