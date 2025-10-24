package com.example.chessclock.ui.game

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.chessclock.R
import com.example.chessclock.databinding.DialogAdjustTimeBinding
import com.example.chessclock.ui.viewmodels.Side

class TimeAdjustDialogFragment : DialogFragment() {

    private var _binding: DialogAdjustTimeBinding? = null
    private val binding get() = _binding!!

    companion object {
        private const val SIDE_ARG = "side"
        private const val MILLIS_ARG = "millis"

        fun newInstance(side: Side, currentMillis: Long): TimeAdjustDialogFragment {
            return TimeAdjustDialogFragment().apply {
                arguments = bundleOf(
                    SIDE_ARG to side.name,
                    MILLIS_ARG to currentMillis
                )
            }
        }

        // Alternative simple dialog creation method for testing
        fun showSimpleDialog(fragment: androidx.fragment.app.Fragment, side: Side, currentMillis: Long) {
            try {
                val context = fragment.requireContext()

                // Create a simple AlertDialog for testing
                val builder = AlertDialog.Builder(context)
                builder.setTitle("ADJUST TIME")
                builder.setMessage("Side: $side\nCurrent: ${currentMillis / 1000} seconds")
                builder.setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                }
                builder.setNegativeButton("Cancel") { dialog, _ ->
                    dialog.dismiss()
                }

                val dialog = builder.create()
                dialog.show()

                println("DEBUG: Simple dialog shown successfully")
            } catch (e: Exception) {
                println("DEBUG: Error showing simple dialog: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogAdjustTimeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set dialog as cancelable
        dialog?.setCancelable(true)
        dialog?.setCanceledOnTouchOutside(true)

        setupNumberPickers()
        prefillFromCurrentTime()
        setupButtons()
    }

    private fun setupNumberPickers() {
        // Hour picker: 0-23
        binding.npHour.apply {
            minValue = 0
            maxValue = 23
            wrapSelectorWheel = false
        }

        // Minute picker: 0-59
        binding.npMin.apply {
            minValue = 0
            maxValue = 59
            wrapSelectorWheel = false
        }

        // Second picker: 0-59
        binding.npSec.apply {
            minValue = 0
            maxValue = 59
            wrapSelectorWheel = false
        }
    }

    private fun prefillFromCurrentTime() {
        val currentMillis = arguments?.getLong(MILLIS_ARG, 0L) ?: 0L
        val totalSeconds = currentMillis / 1000

        val hours = (totalSeconds / 3600).toInt()
        val minutes = ((totalSeconds % 3600) / 60).toInt()
        val seconds = (totalSeconds % 60).toInt()

        binding.npHour.value = hours
        binding.npMin.value = minutes
        binding.npSec.value = seconds
    }

    private fun setupButtons() {
        binding.btnCancel.setOnClickListener {
            dismiss()
        }

        binding.btnSave.setOnClickListener {
            val hours = binding.npHour.value
            val minutes = binding.npMin.value
            val seconds = binding.npSec.value

            val totalMillis = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
            val sideString = arguments?.getString(SIDE_ARG) ?: return@setOnClickListener

            setFragmentResult(
                "adjust_time_result",
                bundleOf(
                    "side" to sideString,
                    "millis" to totalMillis
                )
            )
            dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        // Ensure dialog is properly sized and displayed
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
