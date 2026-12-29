package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.ShotOutcome
import com.loyltworks.cricketgame.domain.model.ShotType

/**
 * Everything we know about the ball that is played now.
 *
 * The engine creates a new CurrentBall for every ball, so nothing has to be reset by hand.
 */
class CurrentBall(val delivery: Delivery) {

    /** Where the ball is now. It starts in the bowler's hand. */
    val position = BallPosition(Field.RELEASE_X, Field.RELEASE_Y, Field.RELEASE_Z)

    var isVisible = false

    /** The shot that the player chose, or null when there was no swipe yet. */
    var shot: ShotType? = null

    /** The result of the ball, or null when it is not decided yet. */
    var outcome: ShotOutcome? = null

    /** The path after the bat hits the ball, or null when the ball was not hit. */
    var hitPath: HitPath? = null

    /** Seconds since the bat started to move. */
    var swingTime = GameTiming.NOT_STARTED

    /** Seconds since the bat hit the ball. */
    var hitTime = GameTiming.NOT_STARTED

    /** How long the ball was flying when the batter missed it. */
    var flightTimeWhenMissed = 0f

    /** How long the result is shown before the next ball. */
    var resultSeconds = 0f

    /** True when the ball has touched the pitch. */
    var hasBounced = false

    /** True when the runs or the wicket were already added to the score. */
    var isCounted = false
}
