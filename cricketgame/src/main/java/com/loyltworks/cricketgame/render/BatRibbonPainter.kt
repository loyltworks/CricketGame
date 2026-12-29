package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.util.limit
import com.loyltworks.cricketgame.util.mixColors
import com.loyltworks.cricketgame.util.withAlpha
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws a cyan and gold ribbon behind the bat while it swings.
 *
 * We remember the last positions of the bat. Then we fill the space between them. The ribbon is
 * wide at the bat and thin at its end.
 */
class BatRibbonPainter {

    /** One old position of the bat: the hand and the tip, in body units. */
    private class BatPosition(
        val handX: Float,
        val handY: Float,
        val tipX: Float,
        val tipY: Float,
    )

    private val positions = ArrayList<BatPosition>()

    // The bat in the last frame.
    private var lastSwingSeconds = -1f
    private var lastHandX = 0f
    private var lastHandY = 0f
    private var lastAngle = 0f
    private var lastLength = 0f

    /** Call this before a new swing. */
    fun clear() {
        positions.clear()
        lastSwingSeconds = -1f
    }

    /** Remembers where the bat is now. */
    fun addBat(swingSeconds: Float, handX: Float, handY: Float, angle: Float, length: Float) {
        // While the game is paused the bat does not move.
        if (swingSeconds == lastSwingSeconds) {
            return
        }

        // The swing is very fast. So we add points between two frames to get a smooth curve.
        val isFirstFrame = lastSwingSeconds < 0f
        if (!isFirstFrame) {
            for (step in 1..STEPS_PER_FRAME) {
                val part = step / STEPS_PER_FRAME.toFloat()
                addPosition(
                    handX = lastHandX + (handX - lastHandX) * part,
                    handY = lastHandY + (handY - lastHandY) * part,
                    angle = lastAngle + (angle - lastAngle) * part,
                    length = lastLength + (length - lastLength) * part,
                )
            }
        }

        lastSwingSeconds = swingSeconds
        lastHandX = handX
        lastHandY = handY
        lastAngle = angle
        lastLength = length
    }

    private fun addPosition(handX: Float, handY: Float, angle: Float, length: Float) {
        val radians = angle * PI.toFloat() / 180f
        val tipX = handX + cos(radians) * length
        val tipY = handY + sin(radians) * length
        positions.add(BatPosition(handX, handY, tipX, tipY))
        if (positions.size > MOST_POSITIONS) {
            positions.removeAt(0)
        }
    }

    fun draw(body: BodyCanvas, swingSeconds: Float) {
        // The whole ribbon disappears at the end of the swing.
        val fade = limit((RIBBON_SECONDS - swingSeconds) / 0.12f, 0f, 1f)
        if (fade <= 0f) {
            return
        }

        for (index in 1 until positions.size) {
            // 0 is the old end of the ribbon and 1 is the bat.
            val startPart = (index - 1) / (positions.size - 1f)
            val endPart = index / (positions.size - 1f)
            val color = mixColors(GameColors.CYAN_BRIGHT, GameColors.GOLD, endPart)
            drawPart(
                body = body,
                start = positions[index - 1],
                end = positions[index],
                startWidth = startPart * RIBBON_WIDTH,
                endWidth = endPart * RIBBON_WIDTH,
                color = withAlpha(0.7f * endPart * fade, color),
            )
        }
    }

    /** One piece between two bat positions. A width of 1 is as long as the bat. */
    private fun drawPart(
        body: BodyCanvas,
        start: BatPosition,
        end: BatPosition,
        startWidth: Float,
        endWidth: Float,
        color: Int,
    ) {
        val startInnerX = start.tipX + (start.handX - start.tipX) * startWidth
        val startInnerY = start.tipY + (start.handY - start.tipY) * startWidth
        val endInnerX = end.tipX + (end.handX - end.tipX) * endWidth
        val endInnerY = end.tipY + (end.handY - end.tipY) * endWidth

        body.beginShape(start.tipX, start.tipY)
        body.lineTo(end.tipX, end.tipY)
        body.lineTo(endInnerX, endInnerY)
        body.lineTo(startInnerX, startInnerY)
        body.fillShape(color)
    }

    private companion object {
        const val STEPS_PER_FRAME = 5
        const val MOST_POSITIONS = 50

        /** The ribbon is gone after this time. */
        const val RIBBON_SECONDS = 0.4f

        /** The widest part covers half of the bat. */
        const val RIBBON_WIDTH = 0.5f
    }
}
