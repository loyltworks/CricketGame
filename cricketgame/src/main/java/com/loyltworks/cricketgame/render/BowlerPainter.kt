package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.GameTiming
import com.loyltworks.cricketgame.util.color
import com.loyltworks.cricketgame.util.limit
import com.loyltworks.cricketgame.util.withAlpha
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Draws the bowler, who runs towards us and bowls. */
class BowlerPainter {
    private val body = BodyCanvas()
    private val player = PlayerPainter(
        PlayerImages(
            body = PlayerImage.BOWLER_BODY,
            upperArm = PlayerImage.BOWLER_UPPER_ARM,
            lowerArm = PlayerImage.BOWLER_LOWER_ARM,
            upperLeg = PlayerImage.BOWLER_UPPER_LEG,
            lowerLeg = PlayerImage.BOWLER_LOWER_LEG,
        ),
    )

    // Animation values for this frame.
    private var hasReleased = false

    /** 0 while running and 1 while he stands still with hanging arms. */
    private var rest = 0f

    /** 0 to 1 during the jump at the end of the run-up. */
    private var jump = 0f

    /** Swings between -1 and 1 while running. */
    private var stride = 0f

    /** Height above the ground. */
    private var lift = 0f

    /** 0 to 1 while the arm comes down after the release. */
    private var followThrough = 0f

    /**
     * [runUp] is 0 before the run-up and 1 at its end.
     * [secondsAfterRelease] is negative before the ball was released.
     */
    fun draw(
        canvas: GameCanvas,
        screenX: Float,
        screenY: Float,
        unit: Float,
        runUp: Float,
        secondsAfterRelease: Float,
        clock: Float,
    ) {
        body.start(canvas, screenX, screenY, unit)
        updateAnimation(runUp, secondsAfterRelease)

        val breathing = sin(clock * 2.4f) * 0.4f * rest
        // He bends forward after the release, and then stands up again.
        val bend = sin(followThrough * PI.toFloat()) * 7f
        val hipY = 55.8f + lift - bend * 0.5f
        val chestX = bend * 0.4f
        val chestY = hipY + 24.9f + breathing - bend

        body.oval(1f, 1f, 24f - lift * 0.4f, 4.6f, withAlpha(0.3f, SHADOW))
        drawLegs(hipY)
        player.drawBody(body, 0f, hipY, chestX, chestY)
        drawFrontArm(chestX, chestY)
        drawBowlingArm(chestX, chestY)
    }

    private fun updateAnimation(runUp: Float, secondsAfterRelease: Float) {
        hasReleased = secondsAfterRelease >= 0f
        rest = 0f
        jump = 0f
        stride = 0f
        lift = 0f
        followThrough = 0f

        if (hasReleased) {
            followThrough = limit(secondsAfterRelease / GameTiming.FOLLOW_THROUGH_SECONDS, 0f, 1f)
            rest = limit((followThrough - 0.6f) / 0.4f, 0f, 1f)
        } else if (runUp <= 0f) {
            rest = 1f
        } else {
            // The last 20% of the run-up is the jump.
            jump = limit((runUp - 0.8f) / 0.2f, 0f, 1f)
            if (jump > 0f) {
                lift = sin(jump * PI.toFloat()) * 12f
            } else {
                stride = sin(runUp * 34f)
                lift = abs(stride) * 3f
            }
        }
    }

    /** A value between running and standing still. */
    private fun restBlend(moving: Float, resting: Float): Float {
        return moving + (resting - moving) * rest
    }

    // ---- Legs ----

    private fun drawLegs(hipY: Float) {
        // One knee goes up while the other leg is on the ground.
        drawLeg(side = -1f, hipY = hipY, kneeUp = maxOf(0f, stride) + jump * 0.3f)
        drawLeg(side = 1f, hipY = hipY, kneeUp = maxOf(0f, -stride) + jump * 0.8f)
    }

    private fun drawLeg(side: Float, hipY: Float, kneeUp: Float) {
        val ankleX = side * restBlend(8f + jump * 4f + followThrough * 5f, 13.5f)
        val ankleY = 8.6f + lift + kneeUp * 17f
        val kneeX = side * restBlend(8.6f + jump * 2f + followThrough * 2f, 11f)
        val kneeY = 34f + lift + kneeUp * 9f
        player.drawLeg(
            body = body,
            side = side,
            hipX = side * 6.8f,
            hipY = hipY - 2f,
            kneeX = kneeX,
            kneeY = kneeY,
            ankleX = ankleX,
            ankleY = ankleY,
        )
    }

    // ---- Arms ----

    /** The arm without the ball. It reaches up during the jump. */
    private fun drawFrontArm(chestX: Float, chestY: Float) {
        val movingElbowY = chestY - 15f + jump * 24f - stride * 4f
        val movingHandX = chestX + 13f + jump * 2f
        val movingHandY = chestY - 14f + jump * 44f + stride * 9f - followThrough * 14f
        player.drawArm(
            body = body,
            side = 1f,
            shoulderX = chestX + SHOULDER_X,
            shoulderY = chestY - SHOULDER_DOWN,
            elbowX = chestX + restBlend(20f, 17.3f),
            elbowY = restBlend(movingElbowY, chestY - 22.4f),
            handX = restBlend(movingHandX, chestX + 16.6f),
            handY = restBlend(movingHandY, chestY - 36f),
        )
    }

    /** The arm with the ball. It is on the left of the screen because he faces us. */
    private fun drawBowlingArm(chestX: Float, chestY: Float) {
        val shoulderX = chestX - SHOULDER_X
        val shoulderY = chestY - SHOULDER_DOWN

        // While running, the hand with the ball is in front of the chest.
        var elbowX = chestX - 20f
        var elbowY = chestY - 15f + stride * 4f
        var handX = chestX - 11f
        var handY = chestY - 13f - stride * 9f

        val isArmTurning = jump > 0f || hasReleased
        if (isArmTurning) {
            // 90 degrees is straight up. The arm goes up in the jump and down after the release.
            val angle = if (hasReleased) 90f - followThrough * 150f else -90f + jump * 180f
            val radians = angle * DEGREES_TO_RADIANS
            val sideways = if (hasReleased) 0.45f else -0.35f
            val directionX = cos(radians) * sideways
            val directionY = sin(radians)
            elbowX = shoulderX + directionX * 19f - 1f
            elbowY = shoulderY + directionY * 19f
            handX = shoulderX + directionX * 33f
            handY = shoulderY + directionY * 33f
        }

        elbowX = restBlend(elbowX, chestX - 17.3f)
        elbowY = restBlend(elbowY, chestY - 22.4f)
        handX = restBlend(handX, chestX - 16.6f)
        handY = restBlend(handY, chestY - 36f)
        player.drawArm(body, -1f, shoulderX, shoulderY, elbowX, elbowY, handX, handY)

        if (!hasReleased) {
            // The ball is in the fingers, at the end of the arm.
            val ballX = handX + (handX - elbowX) * 0.32f
            val ballY = handY + (handY - elbowY) * 0.32f
            body.oval(ballX, ballY, 3.6f, 3.6f, BALL_OUTLINE)
            body.oval(ballX, ballY, 3.1f, 3.1f, GameColors.WHITE)
        }
    }

    private companion object {
        const val DEGREES_TO_RADIANS = (PI / 180.0).toFloat()
        /** The shoulders, measured from the neck. */
        const val SHOULDER_X = 13.5f
        const val SHOULDER_DOWN = 1.7f

        const val SHADOW = 0x000000
        val BALL_OUTLINE = color(0xFF1F2937)
    }
}
