package com.example.chessclock.ui.time.stage

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.data.model.IncrementType

class StageAdapter : RecyclerView.Adapter<StageAdapter.VH>() {
    interface Listener {
        fun onStageClick(stage: TimeStage)
        fun onStageDelete(stage: TimeStage, position: Int)
    }
    private var listener: Listener? = null
    fun setListener(l: Listener?) { listener = l }

    private var items: List<TimeStage> = emptyList()
    fun submit(list: List<TimeStage>) { items = list; notifyDataSetChanged() }
    fun getItem(position: Int): TimeStage? = items.getOrNull(position)
    fun currentItems(): List<TimeStage> = items

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(com.example.chessclock.R.layout.item_stage, parent, false)
        return VH(v, listener)
    }

    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    class VH(itemView: View, private val listener: Listener?) : RecyclerView.ViewHolder(itemView) {
        private val t1: TextView = itemView.findViewById(android.R.id.text1)
        private val t2: TextView = itemView.findViewById(android.R.id.text2)
        private val tvNumber: TextView = itemView.findViewById(com.example.chessclock.R.id.tvStageNumber)
        private val btnDelete: android.widget.ImageButton = itemView.findViewById(com.example.chessclock.R.id.btnDeleteStage)
        private var bound: TimeStage? = null

        init {
            itemView.setOnClickListener { bound?.let { listener?.onStageClick(it) } }
            btnDelete.setOnClickListener {
                bound?.let { stage ->
                    listener?.onStageDelete(stage, bindingAdapterPosition)
                }
            }
        }

        fun bind(s: TimeStage) {
            bound = s
            // Set stage number (position + 1)
            tvNumber.text = (bindingAdapterPosition + 1).toString()

            val context = itemView.context
            t1.text = if (s.moves == null) {
                context.getString(com.example.chessclock.R.string.final_stage)
            } else {
                context.getString(com.example.chessclock.R.string.after_moves, s.moves)
            }

            val base = String.format("%d:%02d", s.baseMinutes, s.baseSeconds)
            val inc = when (s.incrementType) {
                IncrementType.NONE -> context.getString(com.example.chessclock.R.string.no_increment)
                IncrementType.FISCHER -> context.getString(com.example.chessclock.R.string.fischer_increment, s.incrementSeconds)
                IncrementType.BRONSTEIN -> context.getString(com.example.chessclock.R.string.bronstein_increment, s.incrementSeconds)
                IncrementType.DELAY -> context.getString(com.example.chessclock.R.string.delay_increment, s.incrementSeconds)
            }
            t2.text = "$base  |  $inc"
        }
    }
}
