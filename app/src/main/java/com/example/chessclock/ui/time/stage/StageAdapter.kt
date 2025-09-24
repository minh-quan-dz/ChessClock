package com.example.chessclock.ui.time.stage

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.data.model.IncrementType

class StageAdapter : RecyclerView.Adapter<StageAdapter.VH>() {
    interface Listener { fun onStageClick(stage: TimeStage) }
    private var listener: Listener? = null
    fun setListener(l: Listener?) { listener = l }

    private var items: List<TimeStage> = emptyList()
    fun submit(list: List<TimeStage>) { items = list; notifyDataSetChanged() }
    fun getItem(position: Int): TimeStage? = items.getOrNull(position)
    fun currentItems(): List<TimeStage> = items

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false)
        return VH(v, listener)
    }

    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    class VH(itemView: View, private val listener: Listener?) : RecyclerView.ViewHolder(itemView) {
        private val t1: TextView = itemView.findViewById(android.R.id.text1)
        private val t2: TextView = itemView.findViewById(android.R.id.text2)
        private var bound: TimeStage? = null
        init { itemView.setOnClickListener { bound?.let { listener?.onStageClick(it) } } }
        fun bind(s: TimeStage) {
            bound = s
            t1.text = if (s.moves == null) "Final Stage" else "After ${s.moves} moves"
            val base = String.format("%d:%02d", s.baseMinutes, s.baseSeconds)
            val inc = when (s.incrementType) {
                IncrementType.NONE -> "No inc"
                IncrementType.FISCHER -> "Fischer ${s.incrementSeconds}s"
                IncrementType.BRONSTEIN -> "Bronstein ${s.incrementSeconds}s"
                IncrementType.DELAY -> "Delay ${s.incrementSeconds}s"
            }
            t2.text = "$base  |  $inc"
        }
    }
}
