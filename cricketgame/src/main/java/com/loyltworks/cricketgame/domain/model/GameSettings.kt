package com.loyltworks.cricketgame.domain.model

/** The three switches in the settings dialog. */
data class GameSettings(
    val isSoundEnabled: Boolean = true,
    val isHapticsEnabled: Boolean = true,
    val isReduceMotionEnabled: Boolean = false,
)
