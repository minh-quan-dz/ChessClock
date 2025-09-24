package com.example.chessclock.ui

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
import androidx.fragment.app.FragmentContainerView
import androidx.navigation.fragment.NavHostFragment
import com.example.chessclock.R
import com.example.chessclock.databinding.ActivityMainBinding
import com.example.chessclock.ui.shared.SessionViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Shared across fragments via activityViewModels()
    val sessionViewModel: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val containerId = ensureNavHostContainer()
        if (supportFragmentManager.findFragmentById(containerId) == null) {
            val navHost = NavHostFragment.create(R.navigation.app_nav)
            supportFragmentManager.beginTransaction()
                .replace(containerId, navHost)
                .setPrimaryNavigationFragment(navHost)
                .commitNow()
        }
    }

    private fun ensureNavHostContainer(): Int {
        // Try to find an existing view with id "nav_host_fragment" if present
        val existingId = resources.getIdentifier("nav_host_fragment", "id", packageName)
        val existing = if (existingId != 0) binding.root.findViewById<View?>(existingId) else null
        if (existing is FragmentContainerView) {
            return existing.id
        }

        // Create a full-screen FragmentContainerView programmatically and add it to the root
        val containerId = View.generateViewId()
        val container = FragmentContainerView(this).apply {
            id = containerId
            layoutParams = if (binding.root is ConstraintLayout) {
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply {
                    topToTop = LayoutParams.PARENT_ID
                    bottomToBottom = LayoutParams.PARENT_ID
                    startToStart = LayoutParams.PARENT_ID
                    endToEnd = LayoutParams.PARENT_ID
                }
            } else {
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        }
        when (val root = binding.root) {
            is ConstraintLayout -> root.addView(container)
            is ViewGroup -> root.addView(
                container,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        return containerId
    }
}
