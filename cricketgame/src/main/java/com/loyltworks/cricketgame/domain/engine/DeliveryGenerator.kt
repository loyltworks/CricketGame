package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.DeliveryLength
import com.loyltworks.cricketgame.domain.model.DeliveryLine
import com.loyltworks.cricketgame.domain.model.MatchConfig
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.Pace
import com.loyltworks.cricketgame.domain.model.ShotDirection
import kotlin.random.Random

/**
 * Decides which balls the bowler bowls.
 *
 * The same seed always gives the same balls. "Today's Over" uses this to give everybody the
 * same over all day.
 */
class DeliveryGenerator(private val config: MatchConfig) {
    private val random = Random(config.seed)

    fun next(): Delivery {
        val length = chooseLength()
        val pace = choosePace()
        val line = chooseLine()
        val sidewaysMovement = chooseMovement(pace)

        return Delivery(
            length = length,
            line = line,
            pace = pace,
            flightSeconds = flightSeconds(length, pace),
            bounceX = bounceX(line, sidewaysMovement),
            contactX = contactX(line),
        )
    }

    // ---- Length, pace and line ----

    /*
     * How the choice works: we take a random number from 0 to 99.
     *
     *   number < 44  ->  Good length   (44 of 100 balls)
     *   number < 88  ->  Full          (the next 44 balls)
     *   else         ->  Yorker        (the last 12 balls)
     */

    private fun chooseLength(): DeliveryLength {
        if (config.mode == MatchMode.PRACTICE) {
            return chooseAnyLength(random.nextInt(5))
        }

        val number = random.nextInt(100)
        return when (Tiers.environment(config.tier)) {
            StadiumEnvironment.LOCAL_GROUND -> when {
                number < 50 -> DeliveryLength.GOOD
                else -> DeliveryLength.FULL
            }
            StadiumEnvironment.AFTERNOON -> when {
                number < 44 -> DeliveryLength.GOOD
                number < 88 -> DeliveryLength.FULL
                else -> DeliveryLength.YORKER
            }
            StadiumEnvironment.SUNSET -> when {
                number < 32 -> DeliveryLength.GOOD
                number < 62 -> DeliveryLength.FULL
                number < 90 -> DeliveryLength.SHORT
                else -> DeliveryLength.YORKER
            }
            StadiumEnvironment.FLOODLIT -> when {
                number < 18 -> DeliveryLength.GOOD
                number < 34 -> DeliveryLength.FULL
                number < 50 -> DeliveryLength.SHORT
                number < 75 -> DeliveryLength.BOUNCER
                else -> DeliveryLength.YORKER
            }
            // Every length has the same chance.
            StadiumEnvironment.CHAMPIONSHIP -> chooseAnyLength(number / 20)
        }
    }

    /** [number] goes from 0 to 4. */
    private fun chooseAnyLength(number: Int): DeliveryLength {
        return when (number) {
            0 -> DeliveryLength.YORKER
            1 -> DeliveryLength.FULL
            2 -> DeliveryLength.GOOD
            3 -> DeliveryLength.SHORT
            else -> DeliveryLength.BOUNCER
        }
    }

    private fun choosePace(): Pace {
        val number = random.nextInt(100)
        return when (Tiers.environment(config.tier)) {
            StadiumEnvironment.LOCAL_GROUND -> Pace.MEDIUM
            StadiumEnvironment.AFTERNOON -> when {
                number < 82 -> Pace.MEDIUM
                else -> Pace.SLOWER
            }
            StadiumEnvironment.SUNSET -> when {
                number < 52 -> Pace.FAST
                number < 78 -> Pace.SPIN
                else -> Pace.SLOWER
            }
            StadiumEnvironment.FLOODLIT -> when {
                number < 80 -> Pace.FAST
                else -> Pace.SLOWER
            }
            StadiumEnvironment.CHAMPIONSHIP -> when {
                number < 48 -> Pace.FAST
                number < 62 -> Pace.MEDIUM
                number < 80 -> Pace.SPIN
                else -> Pace.SLOWER
            }
        }
    }

    private fun chooseLine(): DeliveryLine {
        // Practice for one side: every ball goes to that side.
        if (config.focus == ShotDirection.OFF) {
            return DeliveryLine.OUTSIDE_OFF
        }
        if (config.focus == ShotDirection.LEG) {
            return DeliveryLine.LEG
        }

        val number = random.nextInt(100)
        return when {
            number < 38 -> DeliveryLine.OUTSIDE_OFF
            number < 72 -> DeliveryLine.LEG
            else -> DeliveryLine.STUMPS
        }
    }

    // ---- Position and speed ----

    /** Spin and slower balls move more, but they never cross to the other side. */
    private fun chooseMovement(pace: Pace): Float {
        val largestMovement = when (pace) {
            Pace.SPIN -> 0.2f
            Pace.SLOWER -> 0.12f
            else -> 0.05f
        }
        val randomDirection = random.nextFloat() * 2f - 1f
        return largestMovement * randomDirection
    }

    /** Sideways position where the ball hits the pitch. */
    private fun bounceX(line: DeliveryLine, movement: Float): Float {
        return when (line) {
            DeliveryLine.OUTSIDE_OFF -> 0.62f + movement
            DeliveryLine.STUMPS -> movement * 0.4f
            DeliveryLine.LEG -> -0.52f + movement
        }
    }

    /** Sideways position where the ball meets the bat. */
    private fun contactX(line: DeliveryLine): Float {
        return when (line) {
            DeliveryLine.OUTSIDE_OFF -> 0.52f
            DeliveryLine.STUMPS -> 0.05f
            DeliveryLine.LEG -> -0.28f
        }
    }

    /** A higher tier has a higher speed, so the ball needs less time. */
    private fun flightSeconds(length: DeliveryLength, pace: Pace): Float {
        val normalSeconds = when (length) {
            DeliveryLength.YORKER -> YORKER_SECONDS
            DeliveryLength.BOUNCER -> BOUNCER_SECONDS
            else -> pace.flightSeconds
        }
        val seconds = normalSeconds / Tiers.ballSpeed(config.tier)
        return maxOf(seconds, SHORTEST_SECONDS)
    }

    private companion object {
        const val YORKER_SECONDS = 0.74f
        const val BOUNCER_SECONDS = 0.76f

        /** No ball is faster than this. */
        const val SHORTEST_SECONDS = 0.46f
    }
}
