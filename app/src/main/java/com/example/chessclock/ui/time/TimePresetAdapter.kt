package com.example.chessclock.ui.time

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.chessclock.R
import com.example.chessclock.data.model.TimePreset

class TimePresetAdapter(
    private val onSelect: (Int) -> Unit,
    private val onCheck: (Int, Boolean) -> Unit,
    private val onEdit: (Int) -> Unit,
    private val onStartDrag: ((RecyclerView.ViewHolder) -> Unit)? = null,
    private var mode: Mode = Mode.NORMAL
) : RecyclerView.Adapter<TimePresetAdapter.ViewHolder>() {

    private var presets: List<TimePreset> = emptyList()
    private var selectedIndex: Int = -1
    private var checkedSet: Set<Int> = emptySet()

    enum class Mode {
        NORMAL,
        EDIT
    }

    fun submitList(newPresets: List<TimePreset>, newSelectedIndex: Int) {
        val oldPresets = presets
        presets = newPresets
        val diffResult = androidx.recyclerview.widget.DiffUtil.calculateDiff(object : androidx.recyclerview.widget.DiffUtil.Callback() {
            override fun getOldListSize() = oldPresets.size
            override fun getNewListSize() = newPresets.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                oldPresets[oldItemPosition].id == newPresets[newItemPosition].id
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                oldPresets[oldItemPosition] == newPresets[newItemPosition]
        })
        diffResult.dispatchUpdatesTo(this)
        selectedIndex = newSelectedIndex
    }

    fun setSelected(index: Int) {
        selectedIndex = index
        notifyDataSetChanged()
    }

    fun updateMode(newMode: Mode) {
        if (mode != newMode) {
            mode = newMode
            notifyDataSetChanged()
        }
    }

    fun setCheckedSet(set: Set<Int>) {
        checkedSet = set
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_time_preset, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val preset = presets[position]
        holder.bind(
            preset = preset,
            isSelected = position == selectedIndex,
            mode = mode,
            isChecked = checkedSet.contains(position),
            onSelect = { onSelect(position) },
            onCheck = { checked -> onCheck(position, checked) },
            onEditClick = { onEdit(position) },
            onStartDrag = { if (mode == Mode.EDIT) onStartDrag?.invoke(holder) }
        )
    }

    override fun getItemCount(): Int = presets.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.tvTitle)
        private val subtitle: TextView = itemView.findViewById(R.id.tvSubtitle)
        private val radioButton: RadioButton = itemView.findViewById(R.id.radio)
        private val checkBox: android.widget.CheckBox = itemView.findViewById(R.id.cbSelect)
        private val btnEdit: android.widget.ImageButton = itemView.findViewById(R.id.btnEdit)

        fun bind(
            preset: TimePreset,
            isSelected: Boolean,
            mode: Mode,
            isChecked: Boolean,
            onSelect: () -> Unit,
            onCheck: (Boolean) -> Unit,
            onEditClick: () -> Unit,
            onStartDrag: () -> Unit
        ) {
            title.text = preset.name
            subtitle.text = itemView.context.getString(R.string.preset_details, preset.minutes, preset.incrementSeconds)
            if (mode == Mode.NORMAL) {
                radioButton.visibility = View.VISIBLE
                checkBox.visibility = View.GONE
                btnEdit.visibility = View.GONE
                radioButton.isChecked = isSelected
                itemView.setOnClickListener { onSelect() }
                radioButton.setOnClickListener { onSelect() }
                itemView.setOnLongClickListener { false }
            } else {
                radioButton.visibility = View.GONE
                checkBox.visibility = View.VISIBLE
                btnEdit.visibility = View.VISIBLE
                checkBox.setOnCheckedChangeListener(null)
                checkBox.isChecked = isChecked
                checkBox.setOnCheckedChangeListener { _, checked -> onCheck(checked) }
                itemView.setOnClickListener {
                    // toggle once
                    val newState = !checkBox.isChecked
                    checkBox.isChecked = newState // listener will invoke onCheck
                }
                itemView.setOnLongClickListener { onStartDrag(); true }
                btnEdit.setOnClickListener { onEditClick() }
            }
        }
    }
}
