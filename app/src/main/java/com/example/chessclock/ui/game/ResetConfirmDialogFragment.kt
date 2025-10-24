package com.example.chessclock.ui.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.chessclock.databinding.DialogResetBinding

class ResetConfirmDialogFragment : DialogFragment() {

    private var _binding: DialogResetBinding? = null
    private val binding get() = _binding!!

    companion object {
        fun newInstance(): ResetConfirmDialogFragment {
            return ResetConfirmDialogFragment()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogResetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set dialog as cancelable
        dialog?.setCancelable(true)
        dialog?.setCanceledOnTouchOutside(true)

        setupButtons()
    }

    private fun setupButtons() {
        binding.btnNo.setOnClickListener {
            dismiss()
        }

        binding.btnYes.setOnClickListener {
            setFragmentResult(
                "reset_confirm_result",
                bundleOf("confirmed" to true)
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

