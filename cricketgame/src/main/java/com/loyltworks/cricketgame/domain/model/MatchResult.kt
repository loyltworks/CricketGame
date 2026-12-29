package com.loyltworks.cricketgame.domain.model

/** The summary of a match. The result screen, the statistics and the achievements use it. */
data class MatchResult(
    val config: MatchConfig,
    val isWon: Boolean,
    val score: Int,
    val wicketsLost: Int,
    val ballsUsed: Int,
    val fours: Int,
    val sixes: Int,
    val perfectShots: Int,

    /** How many balls were timed well, from 0 to 100. */
    val accuracyPercent: Int,
    val lastTwoBallsRuns: Int,

    /** Missed or mistimed balls on each side. */
    val poorOffSide: Int,
    val poorLegSide: Int,
    val earlyCount: Int,
    val lateCount: Int,
    val caughtCount: Int,
    val bowledCount: Int,
) {
    /** How many runs were missing after a loss. */
    val runsShort: Int
        get() {
            val missingRuns = config.target - score
            return maxOf(missingRuns, 0)
        }

    /** The side where the player missed or mistimed more balls. */
    val weakSide: ShotDirection
        get() {
            if (poorOffSide >= poorLegSide) {
                return ShotDirection.OFF
            }
            return ShotDirection.LEG
        }

    /** A short tip for the result screen after a loss. */
    val coachingTip: String
        get() {
            if (caughtCount >= 2) {
                return caughtTip()
            }
            if (poorOffSide > 0 || poorLegSide > 0) {
                return weakSideTip()
            }
            if (earlyCount > lateCount) {
                return "You swung early $earlyCount times. Wait until the ball is closer to the bat."
            }
            if (lateCount > 0) {
                return "You swung late $lateCount times. Start your shot a touch sooner."
            }
            return "Good contact. Swipe just before the ball reaches the bat to find the boundary."
        }

    private fun caughtTip(): String {
        val times = if (caughtCount == 2) "twice" else "$caughtCount times"
        return "You were caught out $times — play later into the gaps or time sweet-spot shots."
    }

    private fun weakSideTip(): String {
        if (weakSide == ShotDirection.OFF) {
            return "You missed $poorOffSide off-side ${deliveryWord(poorOffSide)}."
        }
        return "You missed $poorLegSide leg-side ${deliveryWord(poorLegSide)}."
    }

    private fun deliveryWord(count: Int): String {
        return if (count == 1) "delivery" else "deliveries"
    }

    companion object {
        /** Creates the summary from all balls of a match. */
        fun from(config: MatchConfig, balls: List<BallRecord>): MatchResult {
            val score = balls.sumOf { ball -> ball.outcome.runs }
            val lastTwoBalls = balls.takeLast(2)

            return MatchResult(
                config = config,
                isWon = score >= config.target,
                score = score,
                wicketsLost = balls.count { ball -> ball.outcome.isWicket },
                ballsUsed = balls.size,
                fours = countRuns(balls, 4),
                sixes = countRuns(balls, 6),
                perfectShots = countTiming(balls, Timing.PERFECT),
                accuracyPercent = accuracyPercent(balls),
                lastTwoBallsRuns = lastTwoBalls.sumOf { ball -> ball.outcome.runs },
                poorOffSide = countPoorBalls(balls, ShotDirection.OFF),
                poorLegSide = countPoorBalls(balls, ShotDirection.LEG),
                earlyCount = countTiming(balls, Timing.EARLY),
                lateCount = countTiming(balls, Timing.LATE),
                caughtCount = balls.count { ball -> ball.outcome.isCaught },
                bowledCount = balls.count { ball -> ball.outcome.isBowled },
            )
        }

        private fun accuracyPercent(balls: List<BallRecord>): Int {
            if (balls.isEmpty()) {
                return 0
            }
            val wellTimedBalls = balls.count { ball -> isWellTimed(ball) }
            return wellTimedBalls * 100 / balls.size
        }

        private fun isWellTimed(ball: BallRecord): Boolean {
            val timing = ball.outcome.timing
            return timing == Timing.PERFECT || timing == Timing.GOOD
        }

        private fun countRuns(balls: List<BallRecord>, runs: Int): Int {
            return balls.count { ball -> ball.outcome.runs == runs }
        }

        private fun countTiming(balls: List<BallRecord>, timing: Timing): Int {
            return balls.count { ball -> ball.outcome.timing == timing }
        }

        private fun countPoorBalls(balls: List<BallRecord>, side: ShotDirection): Int {
            return balls.count { ball ->
                val isThisSide = ball.delivery.line.side == side
                isThisSide && !isWellTimed(ball)
            }
        }
    }
}
