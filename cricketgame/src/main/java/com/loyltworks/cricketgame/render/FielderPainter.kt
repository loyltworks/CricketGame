package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.Fielder
import com.loyltworks.cricketgame.domain.engine.FielderState
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.util.color
import com.loyltworks.cricketgame.util.limit
import com.loyltworks.cricketgame.util.withAlpha
import kotlin.math.abs
import kotlin.math.sin

/** Draws one fielder: waiting, running or diving for a catch. */
class FielderPainter {
    private val body = BodyCanvas()
    private val player = PlayerPainter(
        PlayerImages(
            body = PlayerImage.FIELDER_BODY,
            upperArm = PlayerImage.FIELDER_UPPER_ARM,
            lowerArm = PlayerImage.FIELDER_LOWER_ARM,
            upperLeg = PlayerImage.FIELDER_UPPER_LEG,
            lowerLeg = PlayerImage.FIELDER_LOWER_LEG,
        ),
    )

    fun draw(
        canvas: GameCanvas,
        screenX: Float,
        screenY: Float,
        unit: Float,
        fielder: Fielder,
        clock: Float,
        isReduceMotionEnabled: Boolean,
    ) {
        body.start(canvas, screenX, screenY, unit)
        body.oval(0f, 1f, 27f, 5f, withAlpha(0.3f, SHADOW))

        // 1 when he moves to the right of the screen, -1 when he moves to the left.
        val side = if (fielder.facing == ShotDirection.OFF) 1f else -1f
        when (fielder.state) {
            FielderState.READY -> drawReady(fielder, clock, isReduceMotionEnabled)
            FielderState.RUNNING -> drawRunning(fielder, side)
            FielderState.CATCHING -> {
                drawCatching(canvas, screenX, screenY, unit, fielder, side, isReduceMotionEnabled)
            }
        }
    }

    // ---- The three states ----

    /** Legs apart, knees bent and both hands in front of him. This is one whole picture. */
    private fun drawReady(fielder: Fielder, clock: Float, isReduceMotionEnabled: Boolean) {
        // Every fielder starts at another moment, so they do not all move together.
        val ownRhythm = fielder.position.ordinal * 0.9f
        val bounce = if (isReduceMotionEnabled) 0f else abs(sin(clock * 2.4f + ownRhythm)) * 1.5f
        body.image(
            image = PlayerImage.FIELDER_IDLE,
            startX = 0f,
            startY = 0f,
            endX = 0f,
            endY = IDLE_HEIGHT - bounce,
        )
    }

    private fun drawRunning(fielder: Fielder, side: Float) {
        val stride = sin(fielder.stateSeconds * 15f)
        val hipY = 55.8f + abs(stride) * 3f
        val chestX = side * 6f
        val chestY = hipY + 24f

        // The legs and arms move in opposite directions.
        drawRunningLeg(-1f, side, hipY, -stride)
        drawRunningLeg(1f, side, hipY, stride)
        player.drawBody(body, 0f, hipY, chestX, chestY)
        drawRunningArm(-1f, side, chestX, chestY, stride)
        drawRunningArm(1f, side, chestX, chestY, -stride)
    }

    /** [step] is 1 when the leg is in front and -1 when it is behind him. */
    private fun drawRunningLeg(legSide: Float, side: Float, hipY: Float, step: Float) {
        val stepX = step * side
        val footUp = maxOf(0f, -step) * 16f
        player.drawLeg(
            body = body,
            side = side,
            hipX = legSide * 4f,
            hipY = hipY - 2f,
            kneeX = legSide * 4f + stepX * 13f + side * 3f,
            kneeY = 34f + maxOf(0f, step) * 6f,
            ankleX = legSide * 3f + stepX * 21f,
            ankleY = 8.6f + footUp,
        )
    }

    private fun drawRunningArm(
        armSide: Float,
        side: Float,
        chestX: Float,
        chestY: Float,
        step: Float,
    ) {
        drawArm(
            side = armSide,
            chestX = chestX,
            chestY = chestY,
            elbowX = chestX + armSide * 16f + step * side * 5f,
            elbowY = chestY - 16f,
            handX = chestX + armSide * 10f + step * side * 13f,
            handY = chestY - 13f + step * 6f,
        )
    }

    /** He jumps to the side of the ball with both arms stretched out. */
    private fun drawCatching(
        canvas: GameCanvas,
        screenX: Float,
        screenY: Float,
        unit: Float,
        fielder: Fielder,
        side: Float,
        isReduceMotionEnabled: Boolean,
    ) {
        // Dive for a moment, then stand up again with the ball.
        val diveIn = limit(fielder.stateSeconds / 0.14f, 0f, 1f)
        val standUp = limit((fielder.stateSeconds - 0.55f) / 0.35f, 0f, 1f)
        val dive = if (isReduceMotionEnabled) 0f else diveIn * (1f - standUp)

        canvas.save()
        canvas.translate(screenX, screenY - dive * 16f * unit)
        canvas.rotate(side * dive * 30f)
        val diveScale = 1f + 0.14f * dive
        body.start(canvas, 0f, 0f, unit * diveScale)

        val hipY = 55.8f
        val chestY = 80.7f
        for (legSide in SIDES) {
            // The leg on the other side of the ball is pulled up.
            val pull = if (legSide == side) 0f else dive
            player.drawLeg(
                body = body,
                side = legSide,
                hipX = legSide * 6.8f,
                hipY = hipY - 2f,
                kneeX = legSide * (8.5f + dive * 3f),
                kneeY = 34f + pull * 5f,
                ankleX = legSide * (9f + dive * 6f),
                ankleY = 8.6f + pull * 9f,
            )
        }
        player.drawBody(body, 0f, hipY, 0f, chestY)
        for (armSide in SIDES) {
            drawArm(
                side = armSide,
                chestX = 0f,
                chestY = chestY,
                elbowX = armSide * 14f,
                elbowY = chestY + 17f,
                handX = armSide * 5f,
                handY = chestY + 29f,
            )
        }

        // The caught ball, safe in both hands.
        body.oval(0f, chestY + 37f, 5.4f, 5.4f, BALL_OUTLINE)
        body.oval(0f, chestY + 37f, 4.8f, 4.8f, GameColors.WHITE)
        canvas.restore()
    }

    // ---- Helper ----

    private fun drawArm(
        side: Float,
        chestX: Float,
        chestY: Float,
        elbowX: Float,
        elbowY: Float,
        handX: Float,
        handY: Float,
    ) {
        player.drawArm(
            body = body,
            side = side,
            shoulderX = chestX + side * 13.5f,
            shoulderY = chestY - 1.7f,
            elbowX = elbowX,
            elbowY = elbowY,
            handX = handX,
            handY = handY,
        )
    }

    private companion object {
        /** Left and right. */
        val SIDES = floatArrayOf(-1f, 1f)

        const val SHADOW = 0x000000
        val BALL_OUTLINE = color(0xFF1F2937)

        /** From the feet to the top of the head, in body units. */
        const val IDLE_HEIGHT = 90.8f
    }
}
