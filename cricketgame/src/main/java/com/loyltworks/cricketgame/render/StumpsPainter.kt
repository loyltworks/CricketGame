package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.util.withAlpha
import com.loyltworks.cricketgame.util.color

/** Draws three blue stumps and two white bails. */
class StumpsPainter {

    fun drawStanding(canvas: GameCanvas, x: Float, y: Float, scale: Float) {
        drawShadow(canvas, x, y, scale)
        for (position in -1..1) {
            drawStump(canvas, x + position * GAP * scale, y, scale, tilt = 0f)
        }

        val bailY = y - HEIGHT * scale - stumpWidth(scale) * 0.4f
        drawBail(canvas, x - GAP * scale * 0.5f, bailY, scale, rotation = 0f)
        drawBail(canvas, x + GAP * scale * 0.5f, bailY, scale, rotation = 0f)
    }

    /** The stumps fall over and the bails fly away. [seconds] is the time since the ball hit them. */
    fun drawBroken(
        canvas: GameCanvas,
        x: Float,
        y: Float,
        scale: Float,
        seconds: Float,
        isReduceMotionEnabled: Boolean,
    ) {
        drawShadow(canvas, x, y, scale)

        val fall = minOf(seconds / 0.18f, 1f)
        drawStump(canvas, x - GAP * scale, y, scale, tilt = -11f * fall)
        drawStump(canvas, x, y, scale, tilt = -26f * fall)
        drawStump(canvas, x + GAP * scale, y, scale, tilt = 11f * fall)

        // With Reduce Motion the bails are simply shown off the stumps.
        val flightSeconds = if (isReduceMotionEnabled) 0.12f else seconds
        drawFlyingBail(canvas, x, y, scale, flightSeconds, side = -1f)
        drawFlyingBail(canvas, x, y, scale, flightSeconds, side = 1f)
    }

    private fun drawFlyingBail(
        canvas: GameCanvas,
        x: Float,
        y: Float,
        scale: Float,
        seconds: Float,
        side: Float,
    ) {
        // Up first, then down again because of gravity.
        val rise = (2.6f * seconds - 3.1f * seconds * seconds) * scale
        val sideways = side * seconds * 0.9f * scale
        drawBail(
            canvas = canvas,
            x = x + side * GAP * scale * 0.5f + sideways,
            y = y - HEIGHT * scale - rise,
            scale = scale,
            rotation = side * seconds * 720f,
        )
    }

    private fun drawShadow(canvas: GameCanvas, x: Float, y: Float, scale: Float) {
        canvas.oval(x, y, GAP * scale * 1.9f, 0.05f * scale, withAlpha(0.25f, 0x000000))
    }

    private fun drawStump(canvas: GameCanvas, x: Float, y: Float, scale: Float, tilt: Float) {
        val height = HEIGHT * scale
        val width = stumpWidth(scale)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(tilt)

        // Dark edge with round ends.
        canvas.line(0f, 0f, 0f, -height, width + 1.2f, NAVY)

        // Light blue at the top and dark blue at the bottom.
        val left = -width / 2f
        val half = height / 2f
        canvas.gradient(left, -height, width, half, LIGHT_BLUE, BLUE)
        canvas.gradient(left, -half, width, half, BLUE, DARK_BLUE)

        // A thin white line makes it look glossy.
        val shineX = -width * 0.2f
        val shineColor = withAlpha(0.3f, GameColors.WHITE)
        canvas.line(shineX, -height * 0.95f, shineX, -height * 0.3f, width * 0.16f, shineColor)
        canvas.restore()
    }

    private fun drawBail(canvas: GameCanvas, x: Float, y: Float, scale: Float, rotation: Float) {
        val halfLength = GAP * scale * 0.42f
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotation)
        canvas.line(-halfLength, 0f, halfLength, 0f, stumpWidth(scale) * 0.7f, GameColors.WHITE)
        canvas.restore()
    }

    private fun stumpWidth(scale: Float): Float {
        return maxOf(0.05f * scale, 1.6f)
    }

    private companion object {
        // World units.
        const val HEIGHT = 0.54f
        const val GAP = 0.125f

        val LIGHT_BLUE = color(0xFF2B97E8)
        val BLUE = color(0xFF1F7AD6)
        val DARK_BLUE = color(0xFF14559F)
        val NAVY = color(0xFF0B1F4B)
    }
}
