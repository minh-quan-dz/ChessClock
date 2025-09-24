package com.example.chessclock.ui.game

import org.junit.Assert.assertEquals
import org.junit.Test

class GameDotsRenderTest {

    @Test
    fun sameAsTrue_usesAStagesForBoth() {
        val countA = 3
        val countB = countA // sameAs=true
        val indexA = 1
        val indexB = 1

        val top = computeDotStyles(countA, indexA)
        val bottom = computeDotStyles(countB, indexB)

        assertEquals(listOf(DotStyle.FILLED, DotStyle.ACTIVE, DotStyle.OUTLINE), top)
        assertEquals(listOf(DotStyle.FILLED, DotStyle.ACTIVE, DotStyle.OUTLINE), bottom)
    }

    @Test
    fun sameAsFalse_eachUsesOwnCounts() {
        val countA = 4
        val countB = 2
        val indexA = 2
        val indexB = 0

        val top = computeDotStyles(countA, indexA)
        val bottom = computeDotStyles(countB, indexB)

        assertEquals(
            listOf(DotStyle.FILLED, DotStyle.FILLED, DotStyle.ACTIVE, DotStyle.OUTLINE),
            top
        )
        assertEquals(
            listOf(DotStyle.ACTIVE, DotStyle.OUTLINE),
            bottom
        )
    }
}

