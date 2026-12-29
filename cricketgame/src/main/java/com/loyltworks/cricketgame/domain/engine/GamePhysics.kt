package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.domain.model.ShotOutcome
import com.loyltworks.cricketgame.domain.model.ShotType
import com.loyltworks.cricketgame.domain.model.Timing
import kotlin.random.Random

/** Works out where the ball is, before and after the bat hits it. */
object GamePhysics {
    const val BALL_RADIUS = 0.06f

    private const val SIX_FLIGHT_SECONDS = 1.5f

    /** How strongly the ball curves between the hand and the pitch. */
    private const val FLIGHT_CURVE = 1.715f

    /** Distance from the bowler's hand to the bat. */
    private const val DELIVERY_DISTANCE = Field.RELEASE_Z - Field.CONTACT_Z

    /**
     * When the ball reaches the stumps: 1 is the bat and 1.12 is the stumps.
     * After the bat the ball is a little slower, so the player can still hit it late.
     */
    private const val STUMPS_PROGRESS = 1.12f

    // ---- Before the bat hits the ball ----

    /** Seconds from release until a missed ball reaches the stumps. */
    fun stumpsTime(delivery: Delivery): Float {
        return delivery.flightSeconds * STUMPS_PROGRESS
    }

    /** Seconds from release until the ball reaches distance [z]. */
    fun timeAtZ(delivery: Delivery, z: Float): Float {
        return delivery.flightSeconds * (Field.RELEASE_Z - z) / DELIVERY_DISTANCE
    }

    /** Seconds from release until the ball hits the pitch. */
    fun bounceTime(delivery: Delivery): Float {
        return timeAtZ(delivery, delivery.bounceZ)
    }

    /** Puts the ball position at [seconds] after release into [result]. */
    fun deliveryPosition(delivery: Delivery, seconds: Float, result: BallPosition) {
        val z = deliveryZ(delivery, seconds)
        val bounceTime = bounceTime(delivery)

        if (seconds <= bounceTime) {
            positionBeforeBounce(delivery, seconds, bounceTime, z, result)
        } else {
            positionAfterBounce(delivery, seconds, bounceTime, z, result)
        }
    }

    private fun deliveryZ(delivery: Delivery, seconds: Float): Float {
        // 0 is the bowler's hand and 1 is the bat.
        val progress = seconds / delivery.flightSeconds
        if (progress <= 1f) {
            return Field.RELEASE_Z - DELIVERY_DISTANCE * progress
        }

        // From the bat to the stumps.
        val progressToStumps = (progress - 1f) / (STUMPS_PROGRESS - 1f)
        return Field.CONTACT_Z + (Field.STUMPS_Z - Field.CONTACT_Z) * progressToStumps
    }

    private fun positionBeforeBounce(
        delivery: Delivery,
        seconds: Float,
        bounceTime: Float,
        z: Float,
        result: BallPosition,
    ) {
        val progress = seconds / bounceTime
        val curve = FLIGHT_CURVE * seconds * (bounceTime - seconds)

        val x = Field.RELEASE_X + (delivery.bounceX - Field.RELEASE_X) * progress
        val y = Field.RELEASE_Y * (1f - progress) + curve + BALL_RADIUS * progress
        result.set(x, y, z)
    }

    private fun positionAfterBounce(
        delivery: Delivery,
        seconds: Float,
        bounceTime: Float,
        z: Float,
        result: BallPosition,
    ) {
        // Progress is 0 at the bounce and 1 at the bat.
        // It goes above 1 after the ball passes the bat.
        val progress = (seconds - bounceTime) / (delivery.flightSeconds - bounceTime)

        val sidewaysProgress = minOf(progress, 1f)
        val x = delivery.bounceX + (delivery.contactX - delivery.bounceX) * sidewaysProgress

        val y = if (progress <= 1f) {
            val rise = progress * (1.25f - 0.25f * progress)
            BALL_RADIUS + (delivery.contactY - BALL_RADIUS) * rise
        } else {
            val extraHeight = (progress - 1f) * 0.12f
            delivery.contactY + minOf(extraHeight, 0.05f)
        }

        result.set(x, y, maxOf(z, Field.PASSED_Z))
    }

    // ---- After the bat hits the ball ----

    /**
     * Chooses the ball's path for an outcome.
     * [random] decides where a mistimed ball in the air comes down.
     */
    fun createHitPath(outcome: ShotOutcome, start: BallPosition, random: Random): HitPath {
        val shot = requireNotNull(outcome.shot)
        return when {
            outcome.runs == 6 -> sixPath(shot, start)
            outcome.runs == 4 -> fourPath(shot, start)
            outcome.timing == Timing.GOOD -> circlePath(shot, outcome, start)
            outcome.isHighBall -> highMistimedPath(shot, start, random)
            else -> lowMistimedPath(shot, outcome.runs, start)
        }
    }

    /** High over all fielders and into the crowd. */
    private fun sixPath(shot: ShotType, start: BallPosition): HitPath {
        val direction = boundaryDirection(shot)
        val endZ = Field.ropeZ(direction) * 1.1f
        return HitPath(
            startX = start.x,
            startY = start.y,
            endX = Field.sidewaysAt(direction, endZ),
            endZ = endZ,
            duration = SIX_FLIGHT_SECONDS,
            isBoundary = true,
            landingSeconds = SIX_FLIGHT_SECONDS,
            peakHeight = 2.5f + 0.07f * endZ,
            landingHeight = 1f + 0.055f * endZ,
        )
    }

    /** Fast along the ground, just past the rope. */
    private fun fourPath(shot: ShotType, start: BallPosition): HitPath {
        val direction = boundaryDirection(shot)
        val endZ = Field.ropeZ(direction) + 0.6f
        return HitPath(
            startX = start.x,
            startY = start.y,
            endX = Field.sidewaysAt(direction, endZ),
            endZ = endZ,
            duration = 1.25f,
            isBoundary = true,
        )
    }

    /** Through a scoring circle and a little further. A ball in the air lands before the circle. */
    private fun circlePath(
        shot: ShotType,
        outcome: ShotOutcome,
        start: BallPosition,
    ): HitPath {
        val circle = Field.circleFor(outcome.runs, shot.direction)
        val overrun = 1.22f
        val duration = if (outcome.isHighBall) 1.4f else 1.1f
        return HitPath(
            startX = start.x,
            startY = start.y,
            endX = start.x + (circle.x - start.x) * overrun,
            endZ = Field.CONTACT_Z + (circle.z - Field.CONTACT_Z) * overrun,
            duration = duration,
            isBoundary = false,
            landingSeconds = if (outcome.isHighBall) duration * 0.45f else 0f,
            peakHeight = 2f,
        )
    }

    /** A weak hit along the ground that stops close to the pitch. */
    private fun lowMistimedPath(shot: ShotType, runs: Int, start: BallPosition): HitPath {
        val distance = if (runs == 1) 4f else 2f
        return HitPath(
            startX = start.x,
            startY = start.y,
            endX = sideOf(shot) * distance * 0.35f,
            endZ = distance,
            duration = 0.85f,
            isBoundary = false,
        )
    }

    /** A weak hit high in the air. It comes down somewhere in the field, maybe near a fielder. */
    private fun highMistimedPath(shot: ShotType, start: BallPosition, random: Random): HitPath {
        val distance = 3f + 19f * random.nextFloat()
        val direction = sideOf(shot) * (0.08f + 0.16f * random.nextFloat())
        val flightSeconds = 0.85f + 0.02f * distance
        return HitPath(
            startX = start.x,
            startY = start.y,
            endX = Field.sidewaysAt(direction, distance),
            endZ = distance,
            duration = flightSeconds + 0.15f,
            isBoundary = false,
            landingSeconds = flightSeconds,
            peakHeight = 2f + 0.1f * distance,
        )
    }

    private fun sideOf(shot: ShotType): Float {
        return if (shot.direction == ShotDirection.OFF) 1f else -1f
    }

    /**
     * Every shot sends the ball to its own part of the boundary.
     * 0 is straight ahead. The numbers are small enough that the ball stays on the screen.
     */
    private fun boundaryDirection(shot: ShotType): Float {
        return when (shot) {
            ShotType.DIG_OUT -> -0.06f
            ShotType.DEFENSIVE_DRIVE -> 0.06f
            ShotType.FLICK -> -0.11f
            ShotType.COVER_DRIVE -> 0.13f
            ShotType.GLANCE -> -0.24f
            ShotType.BACK_FOOT_PUNCH -> 0.16f
            ShotType.PULL -> -0.2f
            ShotType.SQUARE_CUT -> 0.24f
            ShotType.HOOK -> -0.17f
            ShotType.UPPER_CUT -> 0.19f
        }
    }
}
