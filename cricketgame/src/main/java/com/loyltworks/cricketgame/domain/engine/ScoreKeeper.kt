package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.BallRecord
import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.MatchConfig
import com.loyltworks.cricketgame.domain.model.ShotOutcome

/** Counts the runs, the wickets and the balls of one match. */
class ScoreKeeper(private val config: MatchConfig) {

    /** Every ball that is finished, from the first to the last. */
    val finishedBalls = ArrayList<BallRecord>()

    var score = 0
        private set

    var wicketsLost = 0
        private set

    /** Adds the result of one ball. This is the only place where runs and wickets change. */
    fun addBall(delivery: Delivery, outcome: ShotOutcome) {
        score = score + outcome.runs
        if (outcome.isWicket) {
            wicketsLost = wicketsLost + 1
        }
        finishedBalls.add(BallRecord(delivery, outcome))
    }

    fun ballsLeft(): Int {
        return config.balls - finishedBalls.size
    }

    fun wicketsLeft(): Int {
        return config.wickets - wicketsLost
    }

    fun runsNeeded(): Int {
        val runs = config.target - score
        return maxOf(runs, 0)
    }

    fun isTargetReached(): Boolean {
        return score >= config.target
    }

    /** The match ends when the target is reached, or when there are no balls or wickets left. */
    fun isMatchOver(): Boolean {
        val noBallsLeft = ballsLeft() <= 0
        val noWicketsLeft = wicketsLeft() <= 0
        return isTargetReached() || noBallsLeft || noWicketsLeft
    }
}
