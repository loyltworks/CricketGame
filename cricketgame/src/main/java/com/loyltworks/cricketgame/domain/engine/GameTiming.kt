package com.loyltworks.cricketgame.domain.engine

/**
 * All timing numbers of a match, in seconds.
 *
 * Change the numbers in this file to make the match faster or slower.
 */
object GameTiming {

    // ---- Gap between two balls ----

    /**
     * The time from the end of one ball until the bowler releases the next ball.
     * A smaller number means that the bowler bowls faster.
     * It must be bigger than RUN_UP_SECONDS.
     */
    const val GAP_BETWEEN_BALLS = 2.45f

    /** The bowler runs during this part of the gap. */
    const val RUN_UP_SECONDS = 0.62f

    /** After the release, the bowler needs this time to finish his action. */
    const val FOLLOW_THROUGH_SECONDS = 0.38f

    /** The bowler stands and waits during the rest of the gap. */
    const val WAIT_SECONDS = GAP_BETWEEN_BALLS - RUN_UP_SECONDS

    // ---- How long the result of a ball is shown ----

    const val SIX_SECONDS = 1.56f
    const val FOUR_SECONDS = 1.38f
    const val HIGH_BALL_SECONDS = 1.46f

    /** For 1, 2 and 3 runs. */
    const val RUNS_SECONDS = 1.24f
    const val NO_RUN_SECONDS = 0.88f

    /** For bowled, and after a catch. */
    const val WICKET_SECONDS = 1.14f

    // ---- End of the match ----

    const val MATCH_END_SECONDS = 1.1f

    /** Longer, because of the fireworks after the last tier. */
    const val CHAMPION_SECONDS = 5f

    // ---- Swiping ----

    /** The bat needs this time to reach the ball after a swipe. */
    const val SWING_TO_CONTACT = 0.05f

    /** Swipes in the first 40% of the ball's flight do nothing. */
    const val IGNORED_PART_OF_FLIGHT = 0.4f

    // ---- Simulation ----

    /** The match is calculated 120 times per second. */
    const val STEP = 1f / 120f

    /** One frame can never add more time than this, so a slow phone cannot skip a ball. */
    const val MAX_FRAME = 0.033f

    /** The value of a timer that has not started yet. */
    const val NOT_STARTED = -1f
}
