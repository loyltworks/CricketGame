package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.Field
import com.loyltworks.cricketgame.domain.engine.ScoringCircle
import com.loyltworks.cricketgame.util.withAlpha
import com.loyltworks.cricketgame.util.limit
import kotlin.math.cos
import kotlin.math.sin

/** Draws the scoring circles, flashes, particles, fireworks and messages. */
class EffectsPainter {

    // ---- Scoring circles ----

    fun drawScoringCircles(canvas: GameCanvas, projection: Projection, effects: Effects) {
        for (circle in Field.circles) {
            val isPulsing = effects.circlePulse.isRunning && effects.pulsingCircle === circle
            if (isPulsing) {
                drawPulsingCircle(canvas, projection, circle, effects.circlePulse.seconds)
            } else {
                drawNormalCircle(canvas, projection, circle)
            }
        }
    }

    private fun drawNormalCircle(
        canvas: GameCanvas,
        projection: Projection,
        circle: ScoringCircle,
    ) {
        drawCircle(
            canvas = canvas,
            projection = projection,
            circle = circle,
            radius = CIRCLE_RADIUS,
            fillColor = withAlpha(0.42f, DARK_GRASS),
            textColor = GameColors.WHITE,
        )
    }

    /** The circle gets bigger for a moment and two rings move outwards. */
    private fun drawPulsingCircle(
        canvas: GameCanvas,
        projection: Projection,
        circle: ScoringCircle,
        seconds: Float,
    ) {
        val x = projection.screenX(circle.x, circle.z)
        val y = projection.groundY(circle.z)
        val color = Effects.circleColor(circle.runs)
        val growProgress = minOf(seconds * 3f, 1f)
        val radius = CIRCLE_RADIUS * (1f + 0.22f * sin(growProgress * 3.14f))

        for (ring in 0..1) {
            val ringSeconds = seconds - ring * 0.18f
            if (ringSeconds > 0f) {
                val ringScale = 1f + ringSeconds * 2.2f
                canvas.ring(
                    centerX = x,
                    centerY = y,
                    radiusX = radius * ringScale,
                    radiusY = radius * CIRCLE_FLATNESS * ringScale,
                    lineWidth = 2.4f,
                    color = withAlpha(0.9f - ringSeconds, color),
                )
            }
        }

        drawCircle(
            canvas = canvas,
            projection = projection,
            circle = circle,
            radius = radius,
            fillColor = withAlpha(0.75f, color),
            textColor = GameColors.BG_NAVY,
        )
    }

    private fun drawCircle(
        canvas: GameCanvas,
        projection: Projection,
        circle: ScoringCircle,
        radius: Float,
        fillColor: Int,
        textColor: Int,
    ) {
        val x = projection.screenX(circle.x, circle.z)
        val y = projection.groundY(circle.z)
        val color = Effects.circleColor(circle.runs)
        canvas.oval(x, y, radius, radius * CIRCLE_FLATNESS, fillColor)
        canvas.ring(x, y, radius, radius * CIRCLE_FLATNESS, 2.1f, color)
        canvas.text(circle.runs.toString(), x, y + radius * 0.36f, radius * 1.06f, textColor)
    }

    // ---- Flash when the bat hits the ball ----

    fun drawFlash(canvas: GameCanvas, projection: Projection, effects: Effects) {
        val position = effects.flashPosition
        if (!effects.flash.isRunning) {
            return
        }

        val x = projection.screenX(position.x, position.z)
        val y = projection.screenY(position.y, position.z)
        val progress = effects.flash.progress
        val remaining = 1f - progress
        val size = effects.flashSize
        val glowStrength = if (effects.isReduceMotionEnabled) 0.35f else 1f

        canvas.glow(
            centerX = x,
            centerY = y,
            radius = (30f + 46f * progress) * size,
            color = withAlpha(remaining * 0.85f * glowStrength, effects.flashColor),
        )
        if (effects.isReduceMotionEnabled) {
            return
        }

        // White ring that grows.
        val ringRadius = (10f + 48f * progress) * size
        val ringWidth = 3f * remaining + 0.5f
        canvas.ring(x, y, ringRadius, ringRadius, ringWidth, withAlpha(remaining, GameColors.WHITE))

        // Ten rays.
        val rayStart = (8f + 34f * progress) * size
        val rayEnd = (20f + 46f * progress) * size
        val rayWidth = 3.4f * remaining * size + 0.4f
        for (ray in 0..9) {
            val angle = ray * 0.628f + 0.2f
            val directionX = cos(angle)
            val directionY = sin(angle)
            canvas.line(
                x1 = x + directionX * rayStart,
                y1 = y + directionY * rayStart,
                x2 = x + directionX * rayEnd,
                y2 = y + directionY * rayEnd,
                width = rayWidth,
                color = withAlpha(remaining, effects.flashColor),
            )
        }
    }

    // ---- Particles and fireworks ----

    fun drawParticles(canvas: GameCanvas, projection: Projection, effects: Effects) {
        for (particle in effects.particles) {
            val position = particle.position
            val isAlive = particle.secondsLeft > 0f
            if (!isAlive) {
                continue
            }

            val radius = limit(particle.size * projection.scaleAt(position.z), 1.1f, 5f)
            val alpha = particle.secondsLeft / particle.totalSeconds
            canvas.oval(
                centerX = projection.screenX(position.x, position.z),
                centerY = projection.screenY(position.y, position.z),
                radiusX = radius,
                radiusY = radius,
                color = withAlpha(alpha, particle.color),
            )
        }
    }

    fun drawFireworks(canvas: GameCanvas, effects: Effects) {
        for (spark in effects.fireworkSparks) {
            if (spark.secondsLeft <= 0f) {
                continue
            }

            val alpha = spark.secondsLeft / Effects.FIREWORK_SECONDS
            val radius = 2f * alpha + 0.7f
            canvas.oval(spark.x, spark.y, radius, radius, withAlpha(alpha, spark.color))
        }
    }

    // ---- Messages ----

    /** +1, +2 or +3 floating up from a scoring circle. */
    fun drawRunsMessage(canvas: GameCanvas, projection: Projection, effects: Effects) {
        val circle = effects.pulsingCircle
        if (circle == null || !effects.circlePulse.isRunning) {
            return
        }

        val seconds = effects.circlePulse.seconds
        val x = limit(projection.screenX(circle.x, circle.z), 34f, projection.width - 34f)
        val y = projection.groundY(circle.z) - 26f - seconds * 44f
        val alpha = limit((1f - seconds) * 2.4f, 0f, 1f)
        val text = when (circle.runs) {
            1 -> "+1"
            2 -> "+2"
            else -> "+3"
        }
        canvas.textOutline(text, x, y, 30f, 6f, withAlpha(alpha, GameColors.BG_NAVY))
        canvas.text(text, x, y, 30f, withAlpha(alpha, Effects.circleColor(circle.runs)))
    }

    /** SIX!, BOWLED!, PERFECT and so on. The text starts big and quickly shrinks. */
    fun drawMessage(canvas: GameCanvas, projection: Projection, effects: Effects) {
        val timer = effects.messageTimer
        if (!timer.isRunning) {
            return
        }

        val normalSize = if (effects.isBigMessage) 46f else 26f
        val visibleSeconds = if (effects.isBigMessage) 1.3f else 0.9f
        // Near the boards, so it does not cover the pitch.
        val hasSecondLine = effects.smallMessage.isNotEmpty()
        val y = projection.height * 0.19f

        val popProgress = minOf(timer.seconds / 0.16f, 1f)
        val pop = if (effects.isReduceMotionEnabled) 1f else 1f + 0.45f * (1f - popProgress)
        val size = normalSize * pop
        val alpha = limit((visibleSeconds - timer.seconds) / 0.28f, 0f, 1f)

        val x = projection.width / 2f
        drawTextWithOutline(canvas, effects.message, x, y, size, effects.messageColor, alpha)

        // Second line, for example the position of the catcher.
        if (hasSecondLine) {
            val secondY = y + 24f
            drawTextWithOutline(
                canvas,
                effects.smallMessage,
                x,
                secondY,
                18f,
                GameColors.WHITE,
                alpha,
            )
        }
    }

    /** The dark outline makes the text easy to read on every background. */
    private fun drawTextWithOutline(
        canvas: GameCanvas,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        textColor: Int,
        alpha: Float,
    ) {
        val outlineWidth = size * 0.2f
        val outlineColor = withAlpha(alpha * 0.95f, GameColors.BG_NAVY)
        canvas.textOutline(text, x, y, size, outlineWidth, outlineColor)
        canvas.text(text, x, y, size, withAlpha(alpha, textColor))
    }

    private companion object {
        /** 1 is a round circle. A smaller number makes it flat. */
        const val CIRCLE_FLATNESS = 1f

        const val CIRCLE_RADIUS = 16f
        const val DARK_GRASS = 0x0B2A1A
    }
}
