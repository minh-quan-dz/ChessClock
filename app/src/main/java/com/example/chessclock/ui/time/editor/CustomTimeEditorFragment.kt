package com.example.chessclock.ui.time.editor

import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.chessclock.R
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CustomTimeEditorFragment : Fragment() {

    private val vm: CustomTimeEditorViewModel by viewModels()

    private var nameEt: EditText? = null
    private var minutesNp: NumberPicker? = null
    private var incrementNp: NumberPicker? = null
    private var minutesEt: EditText? = null
    private var incrementEt: EditText? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val layoutId = resources.getIdentifier("fragment_custom_time_editor", "layout", requireContext().packageName)
        return if (layoutId != 0) inflater.inflate(layoutId, container, false) else buildFallbackLayout(inflater, container)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = arguments?.getString("id")
        vm.load(id)

        // Try wire back navigation if a toolbar exists in provided layout
        (view.findViewById<View>(resources.getIdentifier("toolbar", "id", requireContext().packageName)) as? MaterialToolbar)?.let { tb ->
            tb.setNavigationIcon(R.drawable.ic_arrow_back_24)
            tb.setNavigationOnClickListener { findNavController().navigateUp() }
        }

        bindViews(view)
        bindActions(view)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.name.collectLatest { name -> nameEt?.setTextIfChanged(name) } }
                launch { vm.minutes.collectLatest { m ->
                    minutesNp?.value = m
                    minutesEt?.setTextIfChanged(m.toString())
                } }
                launch { vm.increment.collectLatest { inc ->
                    incrementNp?.value = inc
                    incrementEt?.setTextIfChanged(inc.toString())
                } }
                launch {
                    vm.saved.collect { runCatching { findNavController().navigateUp() } }
                }
            }
        }
    }

    private fun bindViews(root: View) {
        nameEt = find<EditText>(root, "name", "et_name")

        minutesNp = find<NumberPicker>(root, "minutes", "np_minutes", "minutesPicker")?.apply {
            minValue = 1; maxValue = 180
            setOnValueChangedListener { _, _, newVal -> vm.setMinutes(newVal) }
        }
        incrementNp = find<NumberPicker>(root, "increment", "np_increment", "incrementPicker")?.apply {
            minValue = 0; maxValue = 60
            setOnValueChangedListener { _, _, newVal -> vm.setIncrement(newVal) }
        }

        // Fallback to EditTexts if pickers not present
        if (minutesNp == null) {
            minutesEt = find<EditText>(root, "minutes", "et_minutes")?.apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                filters = arrayOf(InputFilter.LengthFilter(3))
                addTextChangedListener { s -> s?.toString()?.toIntOrNull()?.let { if (it > 0) vm.setMinutes(it) } }
            }
        }
        if (incrementNp == null) {
            incrementEt = find<EditText>(root, "increment", "et_increment")?.apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                filters = arrayOf(InputFilter.LengthFilter(2))
                addTextChangedListener { s -> s?.toString()?.toIntOrNull()?.let { vm.setIncrement(it) } }
            }
        }

        nameEt?.addTextChangedListener { vm.setName(it?.toString() ?: "") }
    }

    private fun bindActions(root: View) {
        // SAVE button
        find<View>(root, "btn_save", "save", "action_save")?.setOnClickListener { vm.save() }
    }

    private fun buildFallbackLayout(inflater: LayoutInflater, container: ViewGroup?): View {
        val ctx = requireContext()
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()

            // Top toolbar with back button
            val toolbar = MaterialToolbar(ctx).apply {
                setBackgroundColor(resources.getColor(R.color.cc_toolbar_dark, ctx.theme))
                setTitle(R.string.custom_time_title)
                setTitleTextColor(resources.getColor(R.color.cc_white, ctx.theme))
                setNavigationIcon(R.drawable.ic_arrow_back_24)
                setNavigationOnClickListener { findNavController().navigateUp() }
            }
            addView(toolbar, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (56 * resources.displayMetrics.density).toInt()
            ))

            setPadding(pad, pad, pad, pad)
            nameEt = EditText(ctx).also { it.hint = "Name"; addView(it) }
            minutesEt = EditText(ctx).also { it.hint = "Minutes"; it.inputType = InputType.TYPE_CLASS_NUMBER; addView(it) }
            incrementEt = EditText(ctx).also { it.hint = "Increment (s)"; it.inputType = InputType.TYPE_CLASS_NUMBER; addView(it) }
            val save = Button(ctx).also { it.text = "Save"; addView(it) }
            save.setOnClickListener { vm.save() }
        }
    }

    private fun EditText.setTextIfChanged(textValue: String) {
        if (text.toString() != textValue) setText(textValue)
    }

    private fun <T : View> find(root: View, vararg names: String): T? {
        val pkg = requireContext().packageName
        for (n in names) {
            val id = resources.getIdentifier(n, "id", pkg)
            if (id != 0) return root.findViewById(id)
        }
        return null
    }
}
