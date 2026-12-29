package com.loyltworks.cricketgame.render

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Helps to draw a person in body units instead of screen units.
 *
 * A person is about 100 body units tall. The point (0, 0) is on the ground between the feet,
 * X goes right and Y goes up. Call [start] first, then draw.
 */
class BodyCanvas {
    lateinit var canvas: GameCanvas
        private set

    private var originX = 0f
    private var originY = 0f

    /** Screen units for one body unit. */
    private var unit = 1f

    /** Result of [findJoint]. */
    var jointX = 0f
        private set
    var jointY = 0f
        private set

    fun start(canvas: GameCanvas, screenX: Float, screenY: Float, unit: Float) {
        this.canvas = canvas
        this.originX = screenX
        this.originY = screenY
        this.unit = unit
    }

    private fun toScreenX(x: Float): Float {
        return originX + x * unit
    }

    /** Y goes up in body units, but down on the screen. */
    private fun toScreenY(y: Float): Float {
        return originY - y * unit
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Int) {
        canvas.line(toScreenX(x1), toScreenY(y1), toScreenX(x2), toScreenY(y2), width * unit, color)
    }

    fun oval(centerX: Float, centerY: Float, radiusX: Float, radiusY: Float, color: Int) {
        canvas.oval(toScreenX(centerX), toScreenY(centerY), radiusX * unit, radiusY * unit, color)
    }

    // ---- Shapes made of points ----

    fun beginShape(x: Float, y: Float) {
        canvas.begin()
        canvas.moveTo(toScreenX(x), toScreenY(y))
    }

    fun lineTo(x: Float, y: Float) {
        canvas.lineTo(toScreenX(x), toScreenY(y))
    }

    fun fillShape(color: Int) {
        canvas.close()
        canvas.fill(color)
    }

    // ---- Pictures ----

    /**
     * Draws a picture between two points. The start joint of the picture is placed on
     * (startX, startY) and its end joint on (endX, endY). The picture is turned, and made a
     * little longer or shorter, until it fits.
     *
     * A mirrored picture shows a left arm as a right arm.
     */
    fun image(
        image: PlayerImage,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        isMirrored: Boolean = false,
    ) {
        val mirror = if (isMirrored) -1f else 1f

        // From joint to joint, on the screen and inside the picture. Y goes down in both.
        val screenDistanceX = (endX - startX) * unit * mirror
        val screenDistanceY = (startY - endY) * unit
        val imageDistanceX = image.endX - image.startX
        val imageDistanceY = image.endY - image.startY

        val screenLength = hypot(screenDistanceX, screenDistanceY)
        val imageLength = hypot(imageDistanceX, imageDistanceY)

        // Canvas uses the steps from bottom to top: first move the joint to (0, 0), then turn
        // the picture flat, resize it, turn it to the new direction and put it on the body.
        canvas.save()
        canvas.translate(toScreenX(startX), toScreenY(startY))
        canvas.scale(mirror, 1f)
        canvas.rotate(angleOf(screenDistanceX, screenDistanceY))
        canvas.scale(screenLength / imageLength, unit / PlayerImage.PIXELS_PER_UNIT)
        canvas.rotate(-angleOf(imageDistanceX, imageDistanceY))
        canvas.translate(-image.startX, -image.startY)
        canvas.image(image)
        canvas.restore()
    }

    private fun angleOf(distanceX: Float, distanceY: Float): Float {
        return Math.toDegrees(atan2(distanceY, distanceX).toDouble()).toFloat()
    }

    // ---- Arms and legs ----

    /**
     * Finds the elbow between a shoulder and a hand, or the knee between a hip and a foot.
     * The answer is stored in [jointX] and [jointY].
     *
     * [boneLength] is the length of each half of the limb. [bend] chooses the side and how
     * strongly the joint bends.
     */
    fun findJoint(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        boneLength: Float,
        bend: Float,
    ) {
        val distanceX = endX - startX
        val distanceY = endY - startY
        val distance = maxOf(hypot(distanceX, distanceY), 0.01f)

        // Pythagoras: how far the joint sticks out from the middle of the straight line.
        val offsetSquared = boneLength * boneLength - distance * distance / 4f
        val offset = sqrt(maxOf(offsetSquared, 0f)) * bend

        val middleX = (startX + endX) / 2f
        val middleY = (startY + endY) / 2f
        jointX = middleX - distanceY / distance * offset
        jointY = middleY + distanceX / distance * offset
    }
}
