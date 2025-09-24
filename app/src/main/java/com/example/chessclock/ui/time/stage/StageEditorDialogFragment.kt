package com.example.chessclock.ui.time.stage

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.databinding.DialogStageEditorBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class StageEditorDialogFragment : BottomSheetDialogFragment() {
    interface Callback { fun onStageSaved(stage: TimeStage) }

    private var _binding: DialogStageEditorBinding? = null
    private val binding get() = _binding!!
    private var callback: Callback? = null

    private var editId: String? = null

    fun setCallback(cb: Callback) { callback = cb }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        callback = when {
            parentFragment is Callback -> parentFragment as Callback
            context is Callback -> context
            else -> callback
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogStageEditorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupPickers()
        setupIncrementTypeSpinner()
        wireValidation()
        bindButtons()
        prefillIfEditing()
    }

    private fun prefillIfEditing() = with(binding) {
        val args = arguments ?: return
        editId = args.getString(ARG_ID)
        val baseMin = args.getInt(ARG_BASE_MIN, -1)
        if (baseMin >= 0) npBaseMin.value = baseMin
        val baseSec = args.getInt(ARG_BASE_SEC, -1)
        if (baseSec >= 0) npBaseSec.value = baseSec
        val moves = args.getString(ARG_MOVES, null)
        if (!moves.isNullOrBlank()) etMoves.setText(moves)
        val incTotal = args.getInt(ARG_INC_TOTAL, -1)
        if (incTotal >= 0) {
            npIncMin.value = (incTotal / 60).coerceIn(0, npIncMin.maxValue)
            npIncSec.value = (incTotal % 60).coerceIn(0, npIncSec.maxValue)
        }
        val typeOrdinal = args.getInt(ARG_TYPE, -1)
        if (typeOrdinal in IncrementType.values().indices) {
            spIncrementType.setSelection(typeOrdinal)
        }
    }

    private fun setupPickers() = with(binding) {
        fun conf(np: android.widget.NumberPicker, min: Int, max: Int) { np.minValue = min; np.maxValue = max; np.wrapSelectorWheel = true }
        conf(npBaseMin, 0, 600)
        conf(npBaseSec, 0, 59)
        conf(npIncMin, 0, 10)
        conf(npIncSec, 0, 59)
    }

    private fun setupIncrementTypeSpinner() = with(binding) {
        val labels = listOf("None", "Fischer", "Bronstein", "Delay")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels)
        spIncrementType.adapter = adapter
    }

    private fun wireValidation() = with(binding) {
        etMoves.doOnTextChanged { _, _, _, _ -> tilMoves.error = null }
    }

    private fun bindButtons() = with(binding) {
        btnCancel.setOnClickListener { dismissAllowingStateLoss() }
        btnSaveStage.setOnClickListener { attemptSave() }
    }

    private fun attemptSave() {
        val stage = validateOrNull() ?: return
        callback?.onStageSaved(stage)
        dismissAllowingStateLoss()
    }

    private fun validateOrNull(): TimeStage? = with(binding) {
        val movesRaw = etMoves.text?.toString()?.trim().orEmpty()
        val moves: Int? = if (movesRaw.isBlank()) null else movesRaw.toIntOrNull().also {
            if (it == null || it <= 0) {
                tilMoves.error = "Moves must be > 0"
                return null
            }
        }
        val baseMin = npBaseMin.value
        val baseSec = npBaseSec.value
        val incMin = npIncMin.value
        val incSec = npIncSec.value
        if (incSec !in 0..59) return null
        val type = when (spIncrementType.selectedItemPosition) {
            1 -> IncrementType.FISCHER
            2 -> IncrementType.BRONSTEIN
            3 -> IncrementType.DELAY
            else -> IncrementType.NONE
        }
        val incTotalSeconds = if (type == IncrementType.NONE) 0 else (incMin * 60 + incSec)
        return TimeStage(
            id = editId ?: java.util.UUID.randomUUID().toString(),
            moves = moves,
            baseMinutes = baseMin,
            baseSeconds = baseSec,
            incrementType = type,
            incrementSeconds = incTotalSeconds
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_ID = "arg_id"
        private const val ARG_MOVES = "arg_moves"
        private const val ARG_BASE_MIN = "arg_base_min"
        private const val ARG_BASE_SEC = "arg_base_sec"
        private const val ARG_TYPE = "arg_type"
        private const val ARG_INC_TOTAL = "arg_inc_total"

        fun newInstance(existing: TimeStage? = null): StageEditorDialogFragment {
            val f = StageEditorDialogFragment()
            if (existing != null) {
                val b = Bundle()
                b.putString(ARG_ID, existing.id)
                existing.moves?.let { b.putString(ARG_MOVES, it.toString()) }
                b.putInt(ARG_BASE_MIN, existing.baseMinutes)
                b.putInt(ARG_BASE_SEC, existing.baseSeconds)
                b.putInt(ARG_TYPE, existing.incrementType.ordinal)
                b.putInt(ARG_INC_TOTAL, existing.incrementSeconds)
                f.arguments = b
            }
            return f
        }
    }
}

private inline fun android.widget.TextView.doOnTextChanged(crossinline block: (text: CharSequence?, start: Int, before: Int, count: Int) -> Unit) {
    if (this is com.google.android.material.textfield.TextInputEditText) {
        addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { block(s, start, before, count) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }
}
