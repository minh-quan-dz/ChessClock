package com.example.chessclock.ui.time

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentTimeControlsBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TimeSettingsFragment : Fragment() {

    private var _binding: FragmentTimeControlsBinding? = null
    private val binding get() = _binding!!

    private val vm: TimeSettingsViewModel by viewModels()

    private lateinit var adapter: TimePresetAdapter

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

        applyResponsiveVerticalPadding()

        // In settings we always edit, so selection is not critical
        adapter = TimePresetAdapter(
            onSelect = { /* ignore selection in settings */ },
            onCheck = { id, _ -> vm.toggleChecked(id.toString()) },
            onEdit = { /* could navigate to editor if exists */ runCatching { findNavController().navigate(R.id.customTimeFragment) } }
        )

        binding.recyclerPresets.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerPresets.adapter = adapter

        // Hide start button in settings context
        binding.btnStart.visibility = View.GONE

        // Repurpose FAB to add a new custom preset
        binding.fabNewCustom.setOnClickListener {
            runCatching { findNavController().navigate(R.id.customTimeFragment) }
        }

        // Collect state
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.presets.collectLatest { list ->
                        val selectedIndex = vm.selectedIndex.value
                        adapter.submitList(list, selectedIndex)
                    }
                }
                launch {
                    vm.checked.collectLatest { /* no UI for multi-select now */ }
                }
            }
        }

        vm.load()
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
