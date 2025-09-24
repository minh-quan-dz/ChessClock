package com.example.chessclock.ui.time

import com.example.chessclock.data.model.IncrementType
import com.example.chessclock.data.model.TimeStage
import org.junit.Assert.assertEquals
import org.junit.Test

class StageDeletionTest {

    @Test
    fun cannotDeleteLastSharedStage() {
        val vm = CustomTimeViewModel()
        // Add two stages
        vm.addStageShared(TimeStage(baseMinutes = 5, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0))
        vm.addStageShared(TimeStage(baseMinutes = 3, baseSeconds = 30, incrementType = IncrementType.FISCHER, incrementSeconds = 2))
        val firstState = vm.state.value
        assertEquals(2, firstState.sharedStages.size)
        val secondId = firstState.sharedStages[1].id
        vm.deleteStageShared(secondId)
        val afterOneDelete = vm.state.value
        assertEquals(1, afterOneDelete.sharedStages.size)
        val remainingId = afterOneDelete.sharedStages[0].id
        vm.deleteStageShared(remainingId) // should be prevented
        val afterAttempt = vm.state.value
        assertEquals("Last stage should not be deleted", 1, afterAttempt.sharedStages.size)
    }

    @Test
    fun cannotDeleteLastAdvancedPlayerStage() {
        val vm = CustomTimeViewModel()
        // Add shared then enable advanced (deep copy into A/B)
        vm.addStageShared(TimeStage(baseMinutes = 10, baseSeconds = 0, incrementType = IncrementType.NONE, incrementSeconds = 0))
        vm.addStageShared(TimeStage(baseMinutes = 8, baseSeconds = 15, incrementType = IncrementType.DELAY, incrementSeconds = 5))
        vm.setAdvanced(true) // copies into both A and B
        // Delete one from player A
        val aList = vm.state.value.stagesA
        val toDelete = aList[0].id
        vm.deleteStagePlayer(Player.A, toDelete)
        val afterDelete = vm.state.value
        assertEquals(1, afterDelete.stagesA.size)
        val lastId = afterDelete.stagesA[0].id
        vm.deleteStagePlayer(Player.A, lastId) // should not delete
        val finalState = vm.state.value
        assertEquals("Last advanced stage should not be deleted", 1, finalState.stagesA.size)
    }
}

