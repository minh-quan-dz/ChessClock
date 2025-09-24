package com.example.chessclock.ui.time

import com.example.chessclock.data.model.TimeStage
import com.example.chessclock.data.model.IncrementType
import org.junit.Assert.assertEquals
import org.junit.Test

class InsertStageHelperTest {

    private fun stage(moves: Int?, label: Int): TimeStage = TimeStage(
        moves = moves,
        baseMinutes = label, // use label to distinguish
        baseSeconds = 0,
        incrementType = IncrementType.NONE,
        incrementSeconds = 0
    )

    @Test
    fun addNonFinalNoExistingFinal_appends() {
        val initial = listOf(stage(40, 5))
        val added = insertStageKeepingFinalLast(initial, stage(60, 6))
        assertEquals(listOf(5, 6), added.map { it.baseMinutes })
    }

    @Test
    fun addFinalWithExistingNonFinal_putsFinalLast() {
        val initial = listOf(stage(40, 4), stage(60, 6))
        val added = insertStageKeepingFinalLast(initial, stage(null, 99))
        assertEquals(listOf(4, 6, 99), added.map { it.baseMinutes })
    }

    @Test
    fun addNonFinalWhenFinalExists_insertsBeforeFinal() {
        val initial = listOf(stage(20, 2), stage(null, 99))
        val added = insertStageKeepingFinalLast(initial, stage(40, 4))
        assertEquals(listOf(2, 4, 99), added.map { it.baseMinutes })
    }

    @Test
    fun addFinalWhenFinalExists_replacesFinal() {
        val initial = listOf(stage(20, 2), stage(null, 50))
        val added = insertStageKeepingFinalLast(initial, stage(null, 77))
        assertEquals(listOf(2, 77), added.map { it.baseMinutes })
    }
}

