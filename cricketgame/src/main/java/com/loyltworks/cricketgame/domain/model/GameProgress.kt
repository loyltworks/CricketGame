package com.loyltworks.cricketgame.domain.model

/** Everything that is saved about the player. */
data class GameProgress(
    val unlockedTier: Int = 1,
    val totalFours: Int = 0,
    val totalSixes: Int = 0,
    val totalCaught: Int = 0,
    val totalBowled: Int = 0,
    val winStreak: Int = 0,
    val achievements: Set<String> = emptySet(),
)
