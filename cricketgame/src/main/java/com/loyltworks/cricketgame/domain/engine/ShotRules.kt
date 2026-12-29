package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.DeliveryLength
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.domain.model.ShotOutcome
import com.loyltworks.cricketgame.domain.model.ShotType
import com.loyltworks.cricketgame.domain.model.Timing
import kotlin.math.abs

/**
 * Decides how many runs you get for a swipe.
 *
 * We look at how far the ball was: 0 is the bowler's hand and 1 is the bat. The perfect moment
 * is 0.92, which is just before the ball reaches the bat. Then we check how far your swipe was
 * away from it.
 *
 * Example for Tier 1, when you swipe to the correct side:
 *
 *   0.000 to 0.037 away  ->  6 runs
 *   0.037 to 0.074 away  ->  4 runs
 *   0.074 to 0.206 away  ->  1, 2 or 3 runs
 *   0.206 to 0.268 away  ->  0 or 1 run
 *   more than 0.268      ->  you miss the ball
 *
 * In every tier these windows get a little smaller. A bigger window makes the game easier.
 */
object ShotRules {

    /** The perfect moment to swipe. */
    const val PERFECT_MOMENT = 0.92f

    // ---- The numbers from the table above ----

    /** 4 or 6 runs. */
    fun perfectWindow(tier: Int): Float {
        return windowFor(tier, firstTier = 0.074f, lastTier = 0.042f)
    }

    /** 1, 2 or 3 runs. */
    fun goodWindow(tier: Int): Float {
        return windowFor(tier, firstTier = 0.206f, lastTier = 0.158f)
    }

    /** Outside of this window you miss the ball. */
    fun hitWindow(tier: Int): Float {
        return windowFor(tier, firstTier = 0.268f, lastTier = 0.226f)
    }

    /** Goes in equal steps from the number of Tier 1 to the number of Tier 10. */
    private fun windowFor(tier: Int, firstTier: Float, lastTier: Float): Float {
        val oneStep = (lastTier - firstTier) / (Tiers.COUNT - 1)
        return firstTier + oneStep * (tier - 1)
    }

    /** 6 runs. It is the first half of the perfect window. A yorker is harder to hit for six. */
    private fun sixWindow(shot: ShotType, tier: Int): Float {
        if (shot.length == DeliveryLength.YORKER) {
            return perfectWindow(tier) * 0.3f
        }
        return perfectWindow(tier) * 0.5f
    }

    // ---- The decision ----

    /**
     * SIX STEP 5: decide the runs.
     *
     * [swipeError] is how far the swipe was from the perfect moment.
     * Minus means too early, plus means too late.
     *
     * [luck] is a random number from 0 to 1. A small number sends a bad shot high in the air,
     * and then a fielder can catch it.
     */
    fun decideResult(
        delivery: Delivery,
        direction: ShotDirection,
        swipeError: Float,
        tier: Int,
        luck: Float = 1f,
    ): ShotOutcome {
        val shot = ShotType.of(delivery.length, direction)
        val isCorrectSide = delivery.isCorrectSide(direction)

        // abs() removes the minus. Now early and late are the same.
        val distance = abs(swipeError)

        if (distance > hitWindow(tier)) {
            return miss(delivery, shot, isCorrectSide)
        }
        if (!isCorrectSide) {
            return wrongSideShot(shot, swipeError, tier, luck)
        }
        if (distance <= sixWindow(shot, tier)) {
            return six(shot)
        }
        if (distance <= perfectWindow(tier)) {
            return four(shot)
        }
        if (distance <= goodWindow(tier)) {
            return oneTwoOrThree(shot, distance, tier, luck)
        }
        return badTimingShot(shot, swipeError, tier, luck)
    }

    // ---- The results ----

    private fun six(shot: ShotType): ShotOutcome {
        return ShotOutcome(
            timing = Timing.PERFECT,
            runs = 6,
            isBowled = false,
            shot = shot,
            isCorrectSide = true,
            isHighBall = true,
        )
    }

    private fun four(shot: ShotType): ShotOutcome {
        return ShotOutcome(
            timing = Timing.PERFECT,
            runs = 4,
            isBowled = false,
            shot = shot,
            isCorrectSide = true,
            isHighBall = false,
        )
    }

    private fun oneTwoOrThree(
        shot: ShotType,
        distance: Float,
        tier: Int,
        luck: Float,
    ): ShotOutcome {
        val highBallChance = Tiers.difficulty(tier).goodShotHighBallChance
        return ShotOutcome(
            timing = Timing.GOOD,
            runs = circleRuns(distance, tier),
            isBowled = false,
            shot = shot,
            isCorrectSide = true,
            isHighBall = luck < highBallChance,
        )
    }

    /** Better timing gives more runs. The good window has three equal parts: 3, 2 and 1. */
    private fun circleRuns(distance: Float, tier: Int): Int {
        val start = perfectWindow(tier)
        val onePart = (goodWindow(tier) - start) / 3f
        if (distance <= start + onePart) {
            return 3
        }
        if (distance <= start + onePart * 2f) {
            return 2
        }
        return 1
    }

    /** Correct side, but bad timing: 0 or 1 run. */
    private fun badTimingShot(
        shot: ShotType,
        swipeError: Float,
        tier: Int,
        luck: Float,
    ): ShotOutcome {
        val middle = (goodWindow(tier) + hitWindow(tier)) / 2f
        val highBallChance = Tiers.difficulty(tier).badShotHighBallChance
        return ShotOutcome(
            timing = earlyOrLate(swipeError),
            runs = if (abs(swipeError) <= middle) 1 else 0,
            isBowled = false,
            shot = shot,
            isCorrectSide = true,
            isHighBall = luck < highBallChance,
        )
    }

    /** Wrong side: 0 or 1 run, even with perfect timing. The ball goes high more often. */
    private fun wrongSideShot(
        shot: ShotType,
        swipeError: Float,
        tier: Int,
        luck: Float,
    ): ShotOutcome {
        val highBallChance = Tiers.difficulty(tier).badShotHighBallChance + 0.15f
        return ShotOutcome(
            timing = earlyOrLate(swipeError),
            runs = if (abs(swipeError) <= perfectWindow(tier)) 1 else 0,
            isBowled = false,
            shot = shot,
            isCorrectSide = false,
            isHighBall = luck < highBallChance,
        )
    }

    /** No swipe, or a swipe that was much too early or too late. */
    fun miss(delivery: Delivery, shot: ShotType?, isCorrectSide: Boolean = false): ShotOutcome {
        return ShotOutcome(
            timing = Timing.MISS,
            runs = 0,
            isBowled = delivery.hitsStumps,
            shot = shot,
            isCorrectSide = isCorrectSide,
        )
    }

    private fun earlyOrLate(swipeError: Float): Timing {
        if (swipeError < 0f) {
            return Timing.EARLY
        }
        return Timing.LATE
    }
}
