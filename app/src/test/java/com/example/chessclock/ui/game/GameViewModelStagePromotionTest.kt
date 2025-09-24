package com.example.chessclock.ui.game

import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.data.model.IncrementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameViewModelStagePromotionTest {

    @Test
    fun firstMovePromotesOnlyTopSide() {
        val vm = GameViewModel()
        vm.disableTickerForTests()

        val stagesA = listOf(
            TimeStage(moves = 1, baseMinutes = 5, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0),
            TimeStage(moves = null, baseMinutes = 2, baseSeconds = 30, incrementType = IncrementType.NONE, incrementSeconds = 0)
        )
        val stagesB = listOf(
            TimeStage(moves = 3, baseMinutes = 5, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0),
            TimeStage(moves = null, baseMinutes = 1, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0)
        )

        vm.setStagesPreset(
            advanced = true,
            sharedStages = null,
            stagesA = stagesA,
            stagesB = stagesB,
            presetName = "Test"
        )

        val initial = vm.state.value
        val initialTop = initial.topMillis
        val additionTop = (stagesA[1].baseMinutes * 60_000L) + (stagesA[1].baseSeconds * 1000L)

        // First tap on TOP (counts as a move for TOP, then starts bottom clock) -> should promote TOP
        vm.tapTop()
        val after = vm.state.value

        // Stage indices: TOP advanced to 1, BOTTOM stays 0
        assertEquals(1, after.topStageIndex)
        assertEquals(0, after.bottomStageIndex)
        // Moves updated correctly
        assertEquals(1, after.movesTop)
        assertEquals(0, after.movesBottom)
        // Top time gained next stage base
        assertEquals(initialTop + additionTop, after.topMillis)
        // Bottom time unchanged
        assertEquals(initial.bottomMillis, after.bottomMillis)
        // Running side should now be BOTTOM after the first tap
        assertTrue(after.running == Side.BOTTOM)
    }
}

