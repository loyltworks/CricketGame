package com.loyltworks.cricketgame.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.loyltworks.cricketgame.util.alphaOf
import com.loyltworks.cricketgame.util.withAlpha

/**
 * Draws on a real Android Canvas.
 *
 * The Paint, Path and Shader objects are created once and used again in every frame.
 */
class AndroidGameCanvas(
    private val playerBitmaps: PlayerBitmaps,
    private val stadiumBitmap: Bitmap,
) : GameCanvas {
    lateinit var canvas: Canvas

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    /** Makes turned and resized pictures smooth. */
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val path = Path()
    private val bounds = RectF()

    /** One gradient for every pair of colours. */
    private val gradientShaders = HashMap<Pair<Int, Int>, Shader>()

    /** One glow for every colour. */
    private val glowShaders = HashMap<Int, Shader>()

    init {
        fillPaint.style = Paint.Style.FILL

        linePaint.style = Paint.Style.STROKE
        linePaint.strokeCap = Paint.Cap.ROUND
        linePaint.strokeJoin = Paint.Join.ROUND

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        textPaint.strokeJoin = Paint.Join.ROUND
    }

    // ---- Move, turn and scale ----

    override fun save() {
        canvas.save()
    }

    override fun restore() {
        canvas.restore()
    }

    override fun translate(x: Float, y: Float) {
        canvas.translate(x, y)
    }

    override fun rotate(degrees: Float) {
        canvas.rotate(degrees)
    }

    override fun scale(x: Float, y: Float) {
        canvas.scale(x, y)
    }

    // ---- Shapes ----

    override fun rect(x: Float, y: Float, width: Float, height: Float, color: Int) {
        fillPaint.color = color
        canvas.drawRect(x, y, x + width, y + height, fillPaint)
    }

    override fun roundRect(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
        color: Int,
    ) {
        fillPaint.color = color
        bounds.set(x, y, x + width, y + height)
        canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, fillPaint)
    }

    override fun gradient(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        topColor: Int,
        bottomColor: Int,
    ) {
        gradientPaint.shader = gradientShader(topColor, bottomColor)

        // The gradient is 1 unit tall. We scale it to the real size.
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(width, height)
        canvas.drawRect(0f, 0f, 1f, 1f, gradientPaint)
        canvas.restore()
    }

    /** Uses the gradient again when these colours were already used before. */
    private fun gradientShader(topColor: Int, bottomColor: Int): Shader {
        val colors = Pair(topColor, bottomColor)
        val oldShader = gradientShaders[colors]
        if (oldShader != null) {
            return oldShader
        }

        val newShader = LinearGradient(
            0f, 0f, 0f, 1f, topColor, bottomColor, Shader.TileMode.CLAMP,
        )
        gradientShaders[colors] = newShader
        return newShader
    }

    override fun glow(centerX: Float, centerY: Float, radius: Float, color: Int) {
        if (radius <= 0f) {
            return
        }
        glowPaint.shader = glowShader(color)
        glowPaint.alpha = alphaOf(color)

        // The glow has a radius of 1 unit. We scale it to the real size.
        canvas.save()
        canvas.translate(centerX, centerY)
        canvas.scale(radius, radius)
        canvas.drawCircle(0f, 0f, 1f, glowPaint)
        canvas.restore()
    }

    /** Uses the glow again when this colour was already used before. */
    private fun glowShader(color: Int): Shader {
        val solidColor = withAlpha(1f, color)
        val invisibleColor = withAlpha(0f, color)

        val oldShader = glowShaders[solidColor]
        if (oldShader != null) {
            return oldShader
        }

        val newShader = RadialGradient(
            0f, 0f, 1f, solidColor, invisibleColor, Shader.TileMode.CLAMP,
        )
        glowShaders[solidColor] = newShader
        return newShader
    }

    override fun oval(
        centerX: Float,
        centerY: Float,
        radiusX: Float,
        radiusY: Float,
        color: Int,
    ) {
        fillPaint.color = color
        setBounds(centerX, centerY, radiusX, radiusY)
        canvas.drawOval(bounds, fillPaint)
    }

    override fun ring(
        centerX: Float,
        centerY: Float,
        radiusX: Float,
        radiusY: Float,
        lineWidth: Float,
        color: Int,
    ) {
        linePaint.color = color
        linePaint.strokeWidth = lineWidth
        setBounds(centerX, centerY, radiusX, radiusY)
        canvas.drawOval(bounds, linePaint)
    }

    override fun arc(
        centerX: Float,
        centerY: Float,
        radius: Float,
        startAngle: Float,
        sweepAngle: Float,
        lineWidth: Float,
        color: Int,
    ) {
        linePaint.color = color
        linePaint.strokeWidth = lineWidth
        setBounds(centerX, centerY, radius, radius)
        canvas.drawArc(bounds, startAngle, sweepAngle, false, linePaint)
    }

    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Int) {
        linePaint.color = color
        linePaint.strokeWidth = width
        canvas.drawLine(x1, y1, x2, y2, linePaint)
    }

    /** Android needs the rectangle around an oval, not its center. */
    private fun setBounds(centerX: Float, centerY: Float, radiusX: Float, radiusY: Float) {
        bounds.set(
            centerX - radiusX,
            centerY - radiusY,
            centerX + radiusX,
            centerY + radiusY,
        )
    }

    // ---- Free shapes, made of points ----

    override fun begin() {
        path.rewind()
    }

    override fun moveTo(x: Float, y: Float) {
        path.moveTo(x, y)
    }

    override fun lineTo(x: Float, y: Float) {
        path.lineTo(x, y)
    }

    override fun quadTo(controlX: Float, controlY: Float, x: Float, y: Float) {
        path.quadTo(controlX, controlY, x, y)
    }

    override fun close() {
        path.close()
    }

    override fun fill(color: Int) {
        fillPaint.color = color
        canvas.drawPath(path, fillPaint)
    }

    // ---- Text ----

    override fun text(value: String, centerX: Float, bottomY: Float, size: Float, color: Int) {
        textPaint.style = Paint.Style.FILL
        textPaint.textSize = size
        textPaint.color = color
        canvas.drawText(value, centerX, bottomY, textPaint)
    }

    override fun textOutline(
        value: String,
        centerX: Float,
        bottomY: Float,
        size: Float,
        lineWidth: Float,
        color: Int,
    ) {
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = lineWidth
        textPaint.textSize = size
        textPaint.color = color
        canvas.drawText(value, centerX, bottomY, textPaint)
    }

    // ---- Pictures ----

    override fun image(image: PlayerImage) {
        canvas.drawBitmap(playerBitmaps.get(image), 0f, 0f, imagePaint)
    }

    override fun stadiumImage(width: Float, height: Float) {
        bounds.set(0f, 0f, width, height)
        canvas.drawBitmap(stadiumBitmap, null, bounds, imagePaint)
    }
}
