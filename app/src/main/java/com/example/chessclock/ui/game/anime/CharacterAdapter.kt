package com.example.chessclock.ui.game.anime

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.example.chessclock.R

/**
 * Adapter for displaying anime characters in a grid layout.
 * Each item shows character preview animation and buttons to set for top/bottom player.
 */
class CharacterAdapter(
    private val characters: List<Character>,
    private val onSetTop: (Character) -> Unit,
    private val onSetBottom: (Character) -> Unit
) : RecyclerView.Adapter<CharacterAdapter.CharacterViewHolder>() {

    inner class CharacterViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val animationView: LottieAnimationView = view.findViewById(R.id.lottieCharacterPreview)
        val nameText: TextView = view.findViewById(R.id.tvCharacterName)
        val btnSetTop: Button = view.findViewById(R.id.btnSetTop)
        val btnSetBottom: Button = view.findViewById(R.id.btnSetBottom)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CharacterViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_character, parent, false)
        return CharacterViewHolder(view)
    }

    override fun onBindViewHolder(holder: CharacterViewHolder, position: Int) {
        val character = characters[position]

        // Set character name
        holder.nameText.text = holder.itemView.context.getString(character.nameRes)

        // Load and play idle animation
        holder.animationView.setAnimation(character.lottieIdle)
        holder.animationView.playAnimation()
        holder.animationView.loop(true)

        // Set button click listeners
        holder.btnSetTop.setOnClickListener {
            onSetTop(character)
        }

        holder.btnSetBottom.setOnClickListener {
            onSetBottom(character)
        }
    }

    override fun getItemCount(): Int = characters.size
}

