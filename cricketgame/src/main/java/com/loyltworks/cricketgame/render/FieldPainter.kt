package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.FieldView
import com.loyltworks.cricketgame.util.color
import com.loyltworks.cricketgame.util.withAlpha
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** Draws the stadium picture, the boundary rope and the white lines on the pitch. */
class FieldPainter {

    fun draw(canvas: GameCanvas, projection: Projection, effects: Effects) {
        // One picture with the crowd, the PLAYZONE boards, the grass and the pitch.
        canvas.stadiumImage(projection.width, projection.height)
        drawRope(canvas, projection, effects)
        drawCreases(canvas, projection)
    }

    // ---- Rope ----

    /** Short red and white lines, one after the other, around the whole field. */
    private fun drawRope(canvas: GameCanvas, projection: Projection, effects: Effects) {
        for (part in 0 until ROPE_PARTS) {
            val startAngle = FULL_CIRCLE * part / ROPE_PARTS
            val endAngle = FULL_CIRCLE * (part + 1) / ROPE_PARTS
            val startX = ropeX(projection, startAngle)
            var startY = ropeY(projection, startAngle)
            val endX = ropeX(projection, endAngle)
            var endY = ropeY(projection, endAngle)

            // The ball always crosses the far half of the rope, so only this half moves.
            val isFarHalf = part >= ROPE_PARTS / 2
            if (isFarHalf) {
                startY = startY - ropeWaveHeight(projection, startX, effects)
                endY = endY - ropeWaveHeight(projection, endX, effects)
            }

            // The rope is thicker when it is closer to us.
            val lineWidth = 2.4f + 2.4f * startY / projection.height
            val color = if (part % 2 == 0) ROPE_RED else GameColors.WHITE
            canvas.line(startX, startY + 1.4f, endX, endY + 1.4f, lineWidth, ROPE_SHADOW)
            canvas.line(startX, startY, endX, endY, lineWidth, color)
        }
    }

    private fun ropeX(projection: Projection, angle: Float): Float {
        val share = FieldView.ROPE_CENTER_X + cos(angle) * FieldView.ROPE_RADIUS_X
        return projection.width * share
    }

    private fun ropeY(projection: Projection, angle: Float): Float {
        val share = FieldView.ROPE_CENTER_Y + sin(angle) * FieldView.ROPE_RADIUS_Y
        return projection.height * share
    }

    /** After a four, the rope jumps up where the ball crossed it. */
    private fun ropeWaveHeight(projection: Projection, x: Float, effects: Effects): Float {
        val wave = effects.ropeWave
        if (!wave.isRunning || effects.isReduceMotionEnabled) {
            return 0f
        }

        val waveX = projection.screenX(effects.ropeWaveX, effects.ropeWaveZ)
        val distance = (x - waveX) / 45f
        val closeness = exp(-distance * distance)
        val movement = abs(sin(wave.seconds * 15f - abs(distance) * 3f))
        val remaining = 1f - wave.progress
        return closeness * movement * remaining * 12f
    }

    // ---- White lines on the pitch ----

    private fun drawCreases(canvas: GameCanvas, projection: Projection) {
        val white = withAlpha(0.92f, GameColors.WHITE)

        // Batter's end: one line across the pitch and two at the sides.
        drawGroundRect(canvas, projection, -1.6f, 1.6f, -0.55f, -0.5f, white)
        drawGroundRect(canvas, projection, -1.36f, -1.3f, -1.55f, -0.5f, white)
        drawGroundRect(canvas, projection, 1.3f, 1.36f, -1.55f, -0.5f, white)

        // Two small marks next to the stumps.
        drawGroundRect(canvas, projection, -0.54f, -0.5f, -1.25f, -1.1f, white)
        drawGroundRect(canvas, projection, 0.5f, 0.54f, -1.25f, -1.1f, white)

        // Bowler's end.
        drawGroundRect(canvas, projection, -1.6f, 1.6f, 18.1f, 18.5f, white)
        drawGroundRect(canvas, projection, -1.4f, 1.4f, 21.8f, 21.6f, white)
        drawGroundRect(canvas, projection, -1.4f, -1.3f, 18.1f, 22.3f, white)
        drawGroundRect(canvas, projection, 1.3f, 1.4f, 18.1f, 22.3f, white)
    }

    /** A rectangle lying flat on the ground. */
    private fun drawGroundRect(
        canvas: GameCanvas,
        projection: Projection,
        leftX: Float,
        rightX: Float,
        nearZ: Float,
        farZ: Float,
        color: Int,
    ) {
        canvas.begin()
        canvas.moveTo(projection.screenX(leftX, nearZ), projection.groundY(nearZ))
        canvas.lineTo(projection.screenX(rightX, nearZ), projection.groundY(nearZ))
        canvas.lineTo(projection.screenX(rightX, farZ), projection.groundY(farZ))
        canvas.lineTo(projection.screenX(leftX, farZ), projection.groundY(farZ))
        canvas.close()
        canvas.fill(color)
    }

    private companion object {
        const val FULL_CIRCLE = (2.0 * PI).toFloat()
        const val ROPE_PARTS = 120

        val ROPE_RED = color(0xFFDC3B40)
        val ROPE_SHADOW = color(0x38000000)
    }
}
