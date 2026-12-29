package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Difficulty
import com.loyltworks.cricketgame.domain.model.FieldPosition

/**
 * Moves the fielders and checks for catches.
 *
 * After every hit we choose ONE fielder: the one who is closest to the ball. Only he runs and
 * dives. All others stay in their places and only look at the ball.
 */
class FieldingTeam(positions: List<FieldPosition>, difficulty: Difficulty) {
    val fielders: List<Fielder> = positions.map { position -> Fielder(position) }

    /** The fielder who runs to the current ball, or null when nobody is close enough. */
    var runner: Fielder? = null
        private set

    /** The fielder who caught the current ball, or null. */
    var catcher: Fielder? = null
        private set

    // The numbers in Difficulty are screen units. Here we change them to metres.
    private val reactionRadius = difficulty.reactionRadius * METRES_PER_UNIT
    private val catchRadius = difficulty.catchRadius * METRES_PER_UNIT
    private val runSpeed = difficulty.runSpeed * METRES_PER_UNIT
    private val maxCatchHeight = difficulty.maxCatchHeight * METRES_PER_UNIT

    /** The place where the runner wants to go. */
    private val runTarget = BallPosition()

    // Used again and again, so no new objects are created while playing.
    private val futureBall = BallPosition()
    private val closestPoint = BallPosition()

    // ---- Between two balls ----

    /** The runner goes back while the bowler gets ready. */
    fun returnToPositions(seconds: Float) {
        runner = null
        catcher = null
        for (fielder in fielders) {
            fielder.runTo(fielder.position.x, fielder.position.z, RETURN_SPEED, seconds)
        }
    }

    /** Called when the ball is bowled, in case somebody is still on the way back. */
    fun takePositions() {
        runner = null
        catcher = null
        for (fielder in fielders) {
            fielder.goToOwnPosition()
        }
    }

    // ---- After a hit ----

    /** Chooses the one fielder who runs. Call this once, when the bat hits the ball. */
    fun chooseRunner(path: HitPath) {
        runner = null
        var smallestDistance = reactionRadius

        for (fielder in fielders) {
            findClosestPoint(fielder, path)
            val distance = fielder.distanceTo(closestPoint.x, closestPoint.z)
            if (distance <= smallestDistance) {
                smallestDistance = distance
                runner = fielder
                runTarget.set(closestPoint.x, 0f, closestPoint.z)
            }
        }
    }

    /**
     * Finds the point of the path that is closest to this fielder, and stores it in [closestPoint].
     * For a high ball this is always the place where it lands.
     */
    private fun findClosestPoint(fielder: Fielder, path: HitPath) {
        if (path.isHighBall) {
            path.positionAt(path.landingSeconds, closestPoint)
            return
        }

        var smallestDistance = Float.MAX_VALUE
        var time = 0f
        while (time <= path.duration) {
            path.positionAt(time, futureBall)
            val distance = fielder.distanceTo(futureBall.x, futureBall.z)
            if (distance < smallestDistance) {
                smallestDistance = distance
                closestPoint.set(futureBall.x, 0f, futureBall.z)
            }
            time = time + LOOK_AHEAD_STEP
        }
    }

    /**
     * Moves the runner. All others only turn to the ball.
     * [hitSeconds] is the time since the hit.
     */
    fun chaseBall(ball: BallPosition, hitSeconds: Float, seconds: Float) {
        for (fielder in fielders) {
            val shouldRun = fielder === runner && hitSeconds >= REACTION_SECONDS
            if (shouldRun) {
                fielder.runTo(runTarget.x, runTarget.z, runSpeed, seconds)
            } else {
                fielder.lookAt(ball.x)
                fielder.stand(seconds)
            }
        }
    }

    /**
     * Returns the runner when he catches the ball now. Otherwise returns null.
     *
     * A ball that has touched the ground can never be caught.
     */
    fun findCatch(path: HitPath, hitSeconds: Float, ball: BallPosition): Fielder? {
        val fielder = runner
        if (fielder == null || hitSeconds < REACTION_SECONDS) {
            return null
        }

        val isLowEnough = ball.y <= maxCatchHeight
        val isCloseEnough = fielder.distanceTo(ball.x, ball.z) <= catchRadius
        if (path.isInAir(hitSeconds) && isLowEnough && isCloseEnough) {
            fielder.startCatch(ball.x)
            catcher = fielder
            return fielder
        }
        return null
    }

    /** The catcher finishes the dive and everybody else stops. */
    fun celebrateCatch(seconds: Float) {
        for (fielder in fielders) {
            if (fielder === catcher) {
                fielder.continueCatch(seconds)
            } else {
                fielder.stand(seconds)
            }
        }
    }

    private companion object {
        /** A fielder is 46 screen units tall, which is about 1.15 metres here. */
        const val METRES_PER_UNIT = 0.025f

        /** The runner needs a moment before he starts to run. */
        const val REACTION_SECONDS = 0.15f

        const val RETURN_SPEED = 11f
        const val LOOK_AHEAD_STEP = 0.05f
    }
}
