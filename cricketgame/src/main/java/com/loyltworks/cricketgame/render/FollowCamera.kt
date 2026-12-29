package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.util.limit
import kotlin.math.exp

/**
 * Moves and zooms the whole picture after a hit, so the ball stays in view. At the end of the
 * ball, it goes back smoothly.
 *
 * The picture is always bigger than the screen while we move it. So there are never empty edges.
 */
class FollowCamera {
    // The camera while it follows the ball.
    private var zoom = 1f
    private var moveX = 0f
    private var moveY = 0f

    /** 0 while following the ball and 1 when the camera is home again. */
    private var homeProgress = 0f

    fun reset() {
        zoom = 1f
        moveX = 0f
        moveY = 0f
        homeProgress = 0f
    }

    /**
     * Call this in every frame after a hit.
     *
     * [ballX] and [ballY] are the position of the ball on the screen.
     * [resultProgress] is 0 when the bat hits the ball and 1 when the ball is over.
     */
    fun followBall(
        seconds: Float,
        ballX: Float,
        ballY: Float,
        runs: Int,
        resultProgress: Float,
        screenWidth: Float,
        screenHeight: Float,
    ) {
        val targetZoom = zoomFor(runs)

        // Try to put the ball in the middle of the screen.
        val targetX = screenWidth / 2f - ballX * targetZoom
        val targetY = screenHeight / 2f - ballY * targetZoom

        // Fast when far from the target and slow when close, which looks smooth.
        val amount = 1f - exp(-FOLLOW_SPEED * seconds)
        zoom = zoom + (targetZoom - zoom) * amount
        moveX = moveX + (targetX - moveX) * amount
        moveY = moveY + (targetY - moveY) * amount

        // Never show anything outside of the picture.
        moveX = limit(moveX, screenWidth - screenWidth * zoom, 0f)
        moveY = limit(moveY, screenHeight - screenHeight * zoom, 0f)

        // The last 20% of the time is for the way back.
        val progress = limit((resultProgress - 0.8f) / 0.2f, 0f, 1f)
        homeProgress = progress * progress * (3f - 2f * progress)
    }

    /** Call canvas.save() before this and canvas.restore() after drawing. */
    fun applyTo(canvas: GameCanvas) {
        canvas.translate(currentX(), moveY * (1f - homeProgress))
        canvas.scale(currentZoom(), currentZoom())
    }

    private fun currentX(): Float {
        return moveX * (1f - homeProgress)
    }

    private fun currentZoom(): Float {
        return 1f + (zoom - 1f) * (1f - homeProgress)
    }

    /** A bigger hit has a bigger zoom. */
    private fun zoomFor(runs: Int): Float {
        return when (runs) {
            6 -> 1.20f
            4 -> 1.16f
            2, 3 -> 1.12f
            else -> 1.09f
        }
    }

    private companion object {
        const val FOLLOW_SPEED = 10f
    }
}
