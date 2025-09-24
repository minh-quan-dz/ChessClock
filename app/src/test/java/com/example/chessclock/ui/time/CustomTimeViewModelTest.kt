package com.example.chessclock.ui.time

import org.junit.Assert.*
import org.junit.Test

class CustomTimeViewModelTest {

    @Test
    fun deepCopyOnEnableAdvancedCopiesSharedIntoAandB() {
        val vm = CustomTimeViewModel()
        // Add two shared stages
        vm.addSharedStage(moves = 40, baseMinutes = 5, incrementSeconds = 3)
        vm.addSharedStage(moves = 80, baseMinutes = 3, incrementSeconds = 2)
        val before = vm.state.value
        assertFalse(before.advanced)
        assertEquals(2, before.sharedStages.size)
        assertTrue(before.stagesA.isEmpty())
        assertTrue(before.stagesB.isEmpty())

        vm.setAdvanced(true)
        val after = vm.state.value
        assertTrue(after.advanced)
        assertEquals(2, after.stagesA.size)
        assertEquals(2, after.stagesB.size)
        // Ensure deep copy: ids differ from shared, but field values match
        after.stagesA.forEachIndexed { idx, sA ->
            val shared = after.sharedStages[idx]
            assertNotEquals("IDs must differ for deep copy", shared.id, sA.id)
            assertEquals(shared.moves, sA.moves)
            assertEquals(shared.baseMinutes, sA.baseMinutes)
            assertEquals(shared.incrementSeconds, sA.incrementSeconds)
        }
    }

    @Test
    fun reEnableAdvancedDoesNotOverwriteExistingPerPlayerLists() {
        val vm = CustomTimeViewModel()
        vm.addSharedStage(moves = 30, baseMinutes = 10, incrementSeconds = 0)
        vm.setAdvanced(true)
        val firstEnable = vm.state.value
        val originalAIds = firstEnable.stagesA.map { it.id }
        val originalBIds = firstEnable.stagesB.map { it.id }
        // Disable advanced
        vm.setAdvanced(false)
        val disabled = vm.state.value
        assertFalse(disabled.advanced)
        // Re-enable advanced
        vm.setAdvanced(true)
        val reEnabled = vm.state.value
        assertTrue(reEnabled.advanced)
        // Should not have re-copied; IDs should remain the same
        assertEquals(originalAIds, reEnabled.stagesA.map { it.id })
        assertEquals(originalBIds, reEnabled.stagesB.map { it.id })
    }
}

