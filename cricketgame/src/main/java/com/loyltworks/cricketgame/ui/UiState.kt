package com.loyltworks.cricketgame.ui

import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.MatchResult

/**
 * The state of the current match, for the screens.
 *
 * Which screen or dialog is open is not stored here. The Navigation component knows that.
 */
data class UiState(
    /** False only until the saved progress is loaded and the first match begins. */
    val isInMatch: Boolean = false,

    /** True while a dialog is open or the game waits for "Tap to resume". */
    val isPaused: Boolean = false,

    /** True while the Cricket Chase popup is open before a match. */
    val isWaitingForStart: Boolean = false,

    /** True when "Tap to resume" is shown over the field. */
    val isWaitingForTap: Boolean = false,

    /** Goes up by one when the scoreboard must be drawn again. */
    val scoreboardVersion: Int = 0,

    /** The finished match, or null while it is still being played. */
    val result: MatchResult? = null,

    /** Achievements that were unlocked by the finished match. */
    val newAchievements: List<Achievement> = emptyList(),
) {
    /** True while the ball, the bowler and all timers are moving. */
    val isRunning: Boolean
        get() = isInMatch && !isPaused

    /** True when the result dialog can be opened. */
    val isResultReady: Boolean
        get() = result != null
}
