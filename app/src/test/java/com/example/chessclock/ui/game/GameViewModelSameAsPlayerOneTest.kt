package com.example.chessclock.ui.game

import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimePreset
import com.example.chessclock.data.model.TimeStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameViewModelSameAsPlayerOneTest {

    @Test
    fun whenSameAsTrue_playerTwoGetsAStages() {
        val vm = GameViewModel()
        vm.disableTickerForTests()

        val stagesA = listOf(
            TimeStage(moves = 20, baseMinutes = 3, baseSeconds = 0, incrementType = IncrementType.FISCHER, incrementSeconds = 2),
            TimeStage(moves = null, baseMinutes = 5, baseSeconds = 0, incrementType = IncrementType.FISCHER, incrementSeconds = 2)
        )
        val stagesBDifferent = listOf(
            TimeStage(moves = 10, baseMinutes = 10, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0),
            TimeStage(moves = 30, baseMinutes = 2, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0),
            TimeStage(moves = null, baseMinutes = 1, baseSeconds = 30, incrementType = IncrementType.NONE, incrementSeconds = 0)
        )
        val preset = TimePreset(
            name = "AdvSameAs",
            minutes = 5,
            incrementSeconds = 2,
            advanced = true,
            sameAsPlayerOne = true,
            stagesA = stagesA,
            stagesB = stagesBDifferent // should be ignored when sameAsPlayerOne=true
        )

        vm.setFromTimePreset(preset)
        val s = vm.state.value

        assertTrue(s.advanced)
        assertTrue(s.sameAsPlayerOne)
        // Player Two must receive Player One's stages; counts should match A's size
        assertEquals(stagesA.size, s.stagesCountA)
        assertEquals(stagesA.size, s.stagesCountB)
        // Initial times should be based on A's first stage on both sides
        val expectedFirstMillis = (stagesA.first().baseMinutes * 60_000L) + (stagesA.first().baseSeconds * 1000L)
        assertEquals(expectedFirstMillis, s.topMillis)
        assertEquals(expectedFirstMillis, s.bottomMillis)
    }
}

