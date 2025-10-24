package com.example.chessclock.ui.game

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.NumberPicker
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.chessclock.ui.viewmodels.Side

class AdjustTimeDialog : DialogFragment() {

    companion object {
        private const val ARG_SIDE = "side"
        private const val ARG_MILLIS = "millis"

        fun newInstance(side: Side, millis: Long): AdjustTimeDialog {
            return AdjustTimeDialog().apply {
                arguments = bundleOf(
                    ARG_SIDE to side.name,
                    ARG_MILLIS to millis
                )
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val side = arguments?.getString(ARG_SIDE) ?: "TOP"
        val millis = arguments?.getLong(ARG_MILLIS) ?: 0L

        // Convert millis to hours, minutes, seconds
        val totalSeconds = millis / 1000
        val hours = (totalSeconds / 3600).toInt()
        val minutes = ((totalSeconds % 3600) / 60).toInt()
        val seconds = (totalSeconds % 60).toInt()

        // Create dialog view programmatically
        val context = requireContext()
        val container = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }

        // Create horizontal container for NumberPickers
        val pickersContainer = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
        }

        // Hour picker
        val hourContainer = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val hourLabel = android.widget.TextView(context).apply {
            text = "Hour"
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }
        val hourPicker = NumberPicker(context).apply {
            minValue = 0
            maxValue = 12
            value = hours
            wrapSelectorWheel = false
        }
        hourContainer.addView(hourLabel)
        hourContainer.addView(hourPicker)

        // Minute picker
        val minuteContainer = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minuteLabel = android.widget.TextView(context).apply {
            text = "Minute"
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }
        val minutePicker = NumberPicker(context).apply {
            minValue = 0
            maxValue = 59
            value = minutes
            wrapSelectorWheel = false
        }
        minuteContainer.addView(minuteLabel)
        minuteContainer.addView(minutePicker)

        // Second picker
        val secondContainer = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val secondLabel = android.widget.TextView(context).apply {
            text = "Second"
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }
        val secondPicker = NumberPicker(context).apply {
            minValue = 0
            maxValue = 59
            value = seconds
            wrapSelectorWheel = false
        }
        secondContainer.addView(secondLabel)
        secondContainer.addView(secondPicker)

        // Add all containers
        pickersContainer.addView(hourContainer)
        pickersContainer.addView(minuteContainer)
        pickersContainer.addView(secondContainer)
        container.addView(pickersContainer)

        return AlertDialog.Builder(context)
            .setTitle("Adjust Time")
            .setView(container)
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton("Save") { _, _ ->
                val totalMillis = ((hourPicker.value * 3600L) + (minutePicker.value * 60L) + secondPicker.value) * 1000L

                setFragmentResult(
                    "adjust_time_result",
                    bundleOf(
                        "side" to side,
                        "millis" to totalMillis
                    )
                )
            }
            .create()
    }
}
