package com.example.chessclock.ui.game.anime

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.chessclock.R
import com.example.chessclock.databinding.FragmentCharacterSelectBinding
import com.example.chessclock.ui.settings.SettingsStore

/**
 * Fragment for selecting anime characters for top and bottom players.
 * Displays characters in a grid with preview animations.
 */
class CharacterSelectFragment : Fragment(R.layout.fragment_character_select) {

    private var _binding: FragmentCharacterSelectBinding? = null
    private val binding get() = _binding!!
    private lateinit var settingsStore: SettingsStore
    private lateinit var adapter: CharacterAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCharacterSelectBinding.bind(view)
        settingsStore = SettingsStore(requireContext())

        setupToolbar()
        setupRecyclerView()
        displayCurrentSelection()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }

        // Xử lý nút Play Now - quay về màn game
        binding.btnPlayNow.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupRecyclerView() {
        val characters = CharacterRegistry.all()

        adapter = CharacterAdapter(
            characters = characters,
            onSetTop = { character ->
                val currentSet = settingsStore.getCharacterSet()
                settingsStore.setCharacterSet(currentSet.copy(top = character.id))
                displayCurrentSelection()
                Toast.makeText(
                    requireContext(),
                    getString(R.string.character_set_top, getString(character.nameRes)),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onSetBottom = { character ->
                val currentSet = settingsStore.getCharacterSet()
                settingsStore.setCharacterSet(currentSet.copy(bottom = character.id))
                displayCurrentSelection()
                Toast.makeText(
                    requireContext(),
                    getString(R.string.character_set_bottom, getString(character.nameRes)),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        binding.rvCharacters.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvCharacters.adapter = adapter
    }

    private fun displayCurrentSelection() {
        val characterSet = settingsStore.getCharacterSet()
        val topChar = CharacterRegistry.get(characterSet.top)
        val bottomChar = CharacterRegistry.get(characterSet.bottom)

        binding.tvCurrentTop.text = getString(
            R.string.current_top_character,
            getString(topChar.nameRes)
        )
        binding.tvCurrentBottom.text = getString(
            R.string.current_bottom_character,
            getString(bottomChar.nameRes)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
