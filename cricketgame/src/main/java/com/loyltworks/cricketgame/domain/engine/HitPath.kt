package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.util.limit
import kotlin.math.abs
import kotlin.math.sin

/** The path of the ball after the bat hits it. */
class HitPath(
    private val startX: Float,
    private val startY: Float,
    private val endX: Float,
    private val endZ: Float,

    /** Seconds from the bat to the end of the path. */
    val duration: Float,

    /** True for a four or a six. */
    val isBoundary: Boolean,

    /** Seconds until the ball lands. Zero means that it stays on the ground all the time. */
    val landingSeconds: Float = 0f,

    /** Extra height in the middle of the flight. */
    private val peakHeight: Float = 0f,

    /** Height at the end of the flight. A six ends high up in the crowd. */
    private val landingHeight: Float = 0f,
) {
    /** True when the ball flies through the air. False when it stays on the ground. */
    val isHighBall: Boolean
        get() = landingSeconds > 0f

    /** Only a ball in the air can be caught. */
    fun isInAir(seconds: Float): Boolean {
        return seconds < landingSeconds
    }

    /** Puts the ball position at [seconds] after contact into [result]. */
    fun positionAt(seconds: Float, result: BallPosition) {
        val progress = limit(seconds / duration, 0f, 1f)
        val distance = distanceTravelled(progress)

        val x = startX + (endX - startX) * distance
        val z = Field.CONTACT_Z + (endZ - Field.CONTACT_Z) * distance
        val y = when {
            isInAir(seconds) -> heightInAir(seconds)
            isHighBall -> heightAfterLanding(seconds)
            else -> heightOnGround(progress)
        }
        result.set(x, y, z)
    }

    /** Boundaries keep their speed. All other balls slow down. */
    private fun distanceTravelled(progress: Float): Float {
        if (isBoundary) {
            return progress
        }
        val remaining = 1f - progress
        return 1f - remaining * remaining
    }

    /** A curve that goes up and comes down again. */
    private fun heightInAir(seconds: Float): Float {
        val progress = seconds / landingSeconds
        val straightLine = startY + (landingHeight - startY) * progress
        val curve = 4f * peakHeight * progress * (1f - progress)
        return straightLine + curve
    }

    /** Small bounces that get lower and lower. */
    private fun heightAfterLanding(seconds: Float): Float {
        val rollSeconds = maxOf(duration - landingSeconds, 0.01f)
        val progress = limit((seconds - landingSeconds) / rollSeconds, 0f, 1f)
        val bounce = abs(sin(progress * 9f)) * 0.5f * (1f - progress)
        return landingHeight + GamePhysics.BALL_RADIUS + bounce
    }

    /** The ball drops quickly to the grass, then makes small skips. */
    private fun heightOnGround(progress: Float): Float {
        val drop = maxOf(1f - progress * 6f, 0f)
        val skip = abs(sin(progress * 14f)) * 0.22f * (1f - progress)
        return GamePhysics.BALL_RADIUS + startY * drop + skip
    }
}
