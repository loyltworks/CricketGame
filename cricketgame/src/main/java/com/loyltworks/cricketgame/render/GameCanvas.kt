package com.loyltworks.cricketgame.render

/**
 * The list of things that we can draw. AndroidGameCanvas does the real drawing.
 *
 * Colours are written as 0xAARRGGBB: alpha, red, green and blue.
 */
interface GameCanvas {

    // ---- Move, turn and scale ----

    /** Remembers the current position, rotation and scale. */
    fun save()

    /** Goes back to the last [save]. */
    fun restore()

    fun translate(x: Float, y: Float)
    fun rotate(degrees: Float)
    fun scale(x: Float, y: Float)

    // ---- Shapes ----

    fun rect(x: Float, y: Float, width: Float, height: Float, color: Int)

    /** A rectangle with round corners. */
    fun roundRect(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
        color: Int,
    )

    /** A rectangle that changes from one colour at the top to another colour at the bottom. */
    fun gradient(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        topColor: Int,
        bottomColor: Int,
    )

    /** A soft light that becomes invisible at the edge. */
    fun glow(centerX: Float, centerY: Float, radius: Float, color: Int)

    /** A filled oval. It is a circle when both radius values are the same. */
    fun oval(centerX: Float, centerY: Float, radiusX: Float, radiusY: Float, color: Int)

    /** Only the outline of an oval. */
    fun ring(
        centerX: Float,
        centerY: Float,
        radiusX: Float,
        radiusY: Float,
        lineWidth: Float,
        color: Int,
    )

    /** A part of a circle. Angle 0 is on the right side, and angles go clockwise. */
    fun arc(
        centerX: Float,
        centerY: Float,
        radius: Float,
        startAngle: Float,
        sweepAngle: Float,
        lineWidth: Float,
        color: Int,
    )

    /** A line with round ends. */
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Int)

    // ---- Free shapes, made of points ----

    /** Starts a new shape. Then call moveTo(), lineTo() or quadTo(), then close() and fill(). */
    fun begin()
    fun moveTo(x: Float, y: Float)
    fun lineTo(x: Float, y: Float)

    /** A curve to (x, y). The control point pulls the curve to its side. */
    fun quadTo(controlX: Float, controlY: Float, x: Float, y: Float)
    fun close()
    fun fill(color: Int)

    // ---- Text ----

    /** [centerX] is the middle of the text and [bottomY] is the line on which the text stands. */
    fun text(value: String, centerX: Float, bottomY: Float, size: Float, color: Int)

    /** Only the outline of the text. */
    fun textOutline(
        value: String,
        centerX: Float,
        bottomY: Float,
        size: Float,
        lineWidth: Float,
        color: Int,
    )

    // ---- Pictures ----

    /** Draws a picture of a player. Its top left corner is at (0, 0). */
    fun image(image: PlayerImage)

    /** Draws the stadium, the grass and the pitch from (0, 0) to the given size. */
    fun stadiumImage(width: Float, height: Float)
}
