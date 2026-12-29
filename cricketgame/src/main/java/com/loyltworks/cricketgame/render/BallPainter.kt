package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.engine.GamePhysics
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.BounceMark
import com.loyltworks.cricketgame.domain.model.MatchPhase
import com.loyltworks.cricketgame.util.withAlpha
import com.loyltworks.cricketgame.util.color
import com.loyltworks.cricketgame.util.limit

/** Draws the ball, and the gold ring where it will bounce. */
class BallPainter {

    // ---- Ball ----

    fun drawBall(
        canvas: GameCanvas,
        projection: Projection,
        engine: CricketGameEngine,
        effects: Effects,
    ) {
        val ball = engine.ball
        if (!engine.isBallVisible) {
            return
        }

        // FielderPainter draws a caught ball in the hands of the fielder.
        val isCaught = engine.outcome?.isCaught == true
        if (isCaught) {
            return
        }

        val x = projection.screenX(ball.x, ball.z)
        val y = projection.screenY(ball.y, ball.z)
        val radius = limit(0.095f * projection.scaleAt(ball.z), 3.6f, 13f)

        val wasHit = engine.hitTime >= 0f
        val runs = engine.outcome?.runs ?: 0
        val isBoundary = wasHit && runs >= 4
        val trailColor = if (wasHit) Effects.hitColor(runs) else GameColors.WHITE

        drawBallShadow(canvas, projection, engine, radius)
        drawTrail(canvas, projection, effects, radius, trailColor, wasHit, isBoundary)
        if (isBoundary) {
            canvas.glow(x, y, radius * 3.4f, withAlpha(0.7f, trailColor))
        }

        drawWhiteBall(canvas, x, y, radius, engine.clock)
    }

    /** A white ball with a blue-grey edge and a red seam. */
    private fun drawWhiteBall(
        canvas: GameCanvas,
        x: Float,
        y: Float,
        radius: Float,
        clock: Float,
    ) {
        canvas.oval(x, y, radius + 0.7f, radius + 0.7f, BALL_OUTLINE)
        canvas.oval(x, y, radius, radius, GameColors.BALL)

        // The light comes from the top left.
        val lightX = x - radius * 0.18f
        val lightY = y - radius * 0.18f
        canvas.glow(lightX, lightY, radius * 0.8f, GameColors.WHITE)
        canvas.oval(lightX, lightY, radius * 0.45f, radius * 0.45f, GameColors.WHITE)

        // The seam is five short red lines. It spins.
        val spin = 200f + clock * 500f
        val seamWidth = maxOf(radius * 0.18f, 0.8f)
        for (stitch in 0..4) {
            val angle = spin + stitch * 30f
            canvas.arc(x, y, radius * 0.6f, angle, 14f, seamWidth, SEAM_RED)
        }
    }

    /** The shadow is bigger and lighter when the ball is high. */
    private fun drawBallShadow(
        canvas: GameCanvas,
        projection: Projection,
        engine: CricketGameEngine,
        radius: Float,
    ) {
        val ball = engine.ball
        val height = limit(ball.y / 12f, 0f, 1f)
        canvas.oval(
            centerX = projection.screenX(ball.x + ball.y * 0.12f, ball.z),
            centerY = projection.groundY(ball.z),
            radiusX = radius * (1.1f + height),
            radiusY = radius * 0.42f,
            color = withAlpha(0.34f * (1f - height * 0.6f), 0x000000),
        )
    }

    /** Lines between the last ball positions. Older lines are thinner and lighter. */
    private fun drawTrail(
        canvas: GameCanvas,
        projection: Projection,
        effects: Effects,
        ballRadius: Float,
        color: Int,
        wasHit: Boolean,
        isBoundary: Boolean,
    ) {
        val widthScale = if (isBoundary) 1.25f else 0.85f
        val strongestAlpha = if (wasHit) 0.65f else 0.32f

        for (age in effects.trailLength - 1 downTo 1) {
            val older = effects.trailPoint(age)
            val newer = effects.trailPoint(age - 1)
            val freshness = 1f - age / effects.trailLength.toFloat()
            val width = ballRadius * 1.7f * freshness * widthScale
            canvas.line(
                x1 = projection.screenX(older.x, older.z),
                y1 = projection.screenY(older.y, older.z),
                x2 = projection.screenX(newer.x, newer.z),
                y2 = projection.screenY(newer.y, newer.z),
                width = maxOf(width, 0.8f),
                color = withAlpha(freshness * strongestAlpha, color),
            )
        }
    }

    // ---- Gold ring where the ball will bounce ----

    /**
     * Easy: clearly visible from the release until the bounce.
     * Medium: half visible, and it gets weaker while the ball is flying.
     * Hard: never visible.
     */
    fun drawBounceRing(canvas: GameCanvas, projection: Projection, engine: CricketGameEngine) {
        if (engine.phase != MatchPhase.FLIGHT) {
            return
        }

        val delivery = engine.delivery
        val bounceTime = GamePhysics.bounceTime(delivery)

        // 0 at the release and 1 at the bounce.
        val flightProgress = engine.phaseTime / bounceTime
        val alpha = when (Tiers.difficulty(engine.config.tier).bounceMark) {
            BounceMark.FULL -> 1f - maxOf(flightProgress - 1f, 0f) * 4f
            BounceMark.FADES -> mediumRingAlpha(flightProgress)
            BounceMark.HIDDEN -> 0f
        }
        if (alpha <= 0f) {
            return
        }
        val shrink = minOf(flightProgress, 1f)

        val x = projection.screenX(delivery.bounceX, delivery.bounceZ)
        val y = projection.groundY(delivery.bounceZ)
        val fullRadius = 0.52f * projection.scaleAt(delivery.bounceZ)
        val radius = maxOf(fullRadius * (1f - 0.62f * shrink), 7f)

        // It lies on the ground, so it is half as high as it is wide.
        val radiusY = radius * 0.5f
        canvas.glow(x, y, radius * 1.7f, withAlpha(0.4f * alpha, GameColors.GOLD))
        canvas.oval(x, y, radius, radiusY, withAlpha(0.3f * alpha, GameColors.GOLD))
        canvas.ring(x, y, radius, radiusY, 2.6f, withAlpha(alpha, GameColors.GOLD))
        canvas.ring(x, y, radius * 0.62f, radiusY * 0.62f, 1.8f, withAlpha(alpha, GameColors.WHITE))
        canvas.oval(x, y, 2.6f, 1.6f, withAlpha(alpha, GameColors.WHITE))
    }

    /** Goes from 0.56 at the release to 0.32 at the bounce, and then disappears. */
    private fun mediumRingAlpha(flightProgress: Float): Float {
        if (flightProgress > 1f) {
            return 0f
        }
        return 0.56f - 0.24f * flightProgress
    }

    private companion object {
        val BALL_OUTLINE = color(0xFF64748B)
        val SEAM_RED = color(0xFFDC2626)
    }
}
