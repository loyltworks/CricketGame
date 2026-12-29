package com.loyltworks.cricketgame.domain.model

enum class MatchMode {
    /** A normal match. A win opens the next tier. */
    TIER,

    /** A short practice over. It does not change the saved progress. */
    PRACTICE,
}

/** The settings of one match. They do not change while playing. */
data class MatchConfig(
    val mode: MatchMode,
    val tier: Int,

    /** Runs needed to win. */
    val target: Int,

    /** Number of balls in the match. */
    val balls: Int,

    /** The match is lost after this many wickets. */
    val wickets: Int,

    /** The same seed always gives the same balls. */
    val seed: Long,

    /** Only for practice: every ball goes to this side. */
    val focus: ShotDirection? = null,
)

/** The steps of a match. They are explained in CricketGameEngine. */
enum class MatchPhase {
    READY,
    RUN_UP,
    FLIGHT,
    BALL_RESULT,
    CELEBRATION,
    FINISHED,
}

/** One finished ball: what the bowler bowled, and what happened. */
data class BallRecord(
    val delivery: Delivery,
    val outcome: ShotOutcome,
)
