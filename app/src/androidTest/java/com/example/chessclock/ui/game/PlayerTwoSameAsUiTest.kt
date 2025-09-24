package com.example.chessclock.ui.game

import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import com.example.chessclock.R
import com.example.chessclock.ui.MainActivity
import org.hamcrest.CoreMatchers.not
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import android.view.View
import android.view.ViewGroup
import androidx.test.espresso.ViewAssertion

@RunWith(AndroidJUnit4::class)
class PlayerTwoSameAsUiTest {

    @get:Rule
    val rule = ActivityScenarioRule(MainActivity::class.java)

    // Helpers
    private fun hasChildCount(count: Int) = ViewAssertion { view, _ ->
        val vg = view as ViewGroup
        if (vg.childCount != count) {
            throw AssertionError("Expected childCount=$count but was ${vg.childCount}")
        }
    }

    private fun activeDotIndexIs(expected: Int) = ViewAssertion { view, _ ->
        val vg = view as ViewGroup
        var idx = -1
        for (i in 0 until vg.childCount) {
            val child = vg.getChildAt(i)
            val tag = child.tag as? String
            if (tag == "active") { idx = i; break }
        }
        if (idx != expected) throw AssertionError("Expected active index=$expected but was $idx")
    }

    private fun gotoCustomTimeEditor() {
        // From Game screen -> TimeControls -> CustomTime
        onView(withId(R.id.btnCustom)).perform(click())
        onView(withId(R.id.fab_new_custom)).perform(click())
    }

    private fun addStageP1(moves: String?) {
        onView(withId(R.id.btnAddStage)).perform(click())
        if (moves != null) onView(withId(R.id.etMoves)).perform(replaceText(moves), closeSoftKeyboard())
        onView(withId(R.id.btnSaveStage)).perform(click())
    }

    private fun addStageP2(moves: String?) {
        onView(withId(R.id.btnAddStageP2)).perform(click())
        if (moves != null) onView(withId(R.id.etMoves)).perform(replaceText(moves), closeSoftKeyboard())
        onView(withId(R.id.btnSaveStage)).perform(click())
    }

    private fun saveAndStartGame() {
        onView(withId(R.id.btnSave)).perform(click())
        onView(withId(R.id.btn_start)).perform(click())
    }

    @Test
    fun case1_sameAsOn_bothSidesUseA_andTopPromotes() {
        gotoCustomTimeEditor()

        // Enable advanced
        onView(withId(R.id.switchAdvanced)).perform(click())

        // P1: add trigger stage (moves=1) and final stage
        addStageP1(moves = "1")
        addStageP1(moves = null)

        // Ensure same-as is ON
        onView(withId(R.id.switchSameAsP1)).check(matches(isDisplayed()))
        onView(withId(R.id.switchSameAsP1)).check(matches(isChecked()))

        saveAndStartGame()

        // Dots: both sides show 2
        onView(withId(R.id.dotsTop)).check(hasChildCount(2))
        onView(withId(R.id.dotsBottom)).check(hasChildCount(2))

        // Initial active index should be 0 for both
        onView(withId(R.id.dotsTop)).check(activeDotIndexIs(0))
        onView(withId(R.id.dotsBottom)).check(activeDotIndexIs(0))

        // First tap on TOP promotes TOP only (A maps to TOP in this app)
        onView(withId(R.id.panelTop)).perform(click())

        // After promotion: top index=1, bottom index=0
        onView(withId(R.id.dotsTop)).check(activeDotIndexIs(1))
        onView(withId(R.id.dotsBottom)).check(activeDotIndexIs(0))
    }

    @Test
    fun case2_sameAsOff_bottomHas3_topHas2_andPromotionIsSideSpecific() {
        gotoCustomTimeEditor()

        // Enable advanced
        onView(withId(R.id.switchAdvanced)).perform(click())

        // P1: two stages
        addStageP1(moves = "1")
        addStageP1(moves = null)

        // Turn off same-as (reveals P2 editor)
        onView(withId(R.id.switchSameAsP1)).perform(click())
        onView(withId(R.id.switchSameAsP1)).check(matches(not(isChecked())))

        // Add a third stage only for P2 (non-final intermediate stage so total becomes 3)
        addStageP2(moves = "2")

        saveAndStartGame()

        // Mapping is A->TOP, B->BOTTOM. Expect top:2, bottom:3
        onView(withId(R.id.dotsTop)).check(hasChildCount(2))
        onView(withId(R.id.dotsBottom)).check(hasChildCount(3))

        // Initial active index 0
        onView(withId(R.id.dotsTop)).check(activeDotIndexIs(0))
        onView(withId(R.id.dotsBottom)).check(activeDotIndexIs(0))

        // Tap BOTTOM once -> promotes BOTTOM only
        onView(withId(R.id.panelBottom)).perform(click())
        onView(withId(R.id.dotsTop)).check(activeDotIndexIs(0))
        onView(withId(R.id.dotsBottom)).check(activeDotIndexIs(1))
    }
}
