package com.example.chessclock.ui.game

enum class DotStyle { FILLED, ACTIVE, OUTLINE }

fun computeDotStyles(total: Int, activeIndex: Int): List<DotStyle> {
    if (total <= 0) return emptyList()
    val idx = when {
        activeIndex < 0 -> 0
        activeIndex >= total -> total - 1
        else -> activeIndex
    }
    return (0 until total).map { i ->
        when {
            i < idx -> DotStyle.FILLED
            i == idx -> DotStyle.ACTIVE
            else -> DotStyle.OUTLINE
        }
    }
}

