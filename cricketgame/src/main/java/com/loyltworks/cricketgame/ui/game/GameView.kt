package com.loyltworks.cricketgame.ui.game

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.render.AndroidGameCanvas
import com.loyltworks.cricketgame.render.GameRenderer
import com.loyltworks.cricketgame.render.PlayerBitmaps

/**
 * The playing field. Owns the Choreographer frame loop, which only runs while [setRunning] is
 * true and the view is attached to a window.
 */
class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs), Choreographer.FrameCallback {

    /** GameFragment listens to these two calls. */
    interface Listener {
        /** Called in every frame. [seconds] is the time since the last frame. */
        fun onFrame(seconds: Float)

        /**
         * Called when the player swipes.
         * [secondsSinceFrame] is the time between the last frame and the swipe.
         */
        fun onPlayShot(direction: ShotDirection, secondsSinceFrame: Float)
    }

    var listener: Listener? = null

    private val gameCanvas = AndroidGameCanvas(
        playerBitmaps = PlayerBitmaps(resources),
        stadiumBitmap = BitmapFactory.decodeResource(resources, R.drawable.cricket_stadium_bg),
    )
    private var engine: CricketGameEngine? = null
    private var renderer: GameRenderer? = null

    /** True when the match is not paused. */
    private var shouldRun = false

    /** True while Android calls [doFrame] in every frame. */
    private var isLoopRunning = false

    // The current swipe.
    private var swipeStartX = 0f
    private var isShotPlayed = false

    /** The finger must move this far to the left or right, in pixels. */
    private val swipeDistance = SWIPE_DISTANCE_DP * resources.displayMetrics.density

    /** The time of the last frame. Zero means that there was no frame yet. */
    private var lastFrameNanos = 0L

    /** Call this for every new match. */
    fun bind(engine: CricketGameEngine, renderer: GameRenderer) {
        this.engine = engine
        this.renderer = renderer
        invalidate()
    }

    // ---- Frame loop ----

    /** Starts or stops the game loop. The loop never runs while the game is paused. */
    fun setRunning(run: Boolean) {
        shouldRun = run
        if (shouldRun && isAttachedToWindow) {
            startLoop()
        } else {
            stopLoop()
        }
    }

    private fun startLoop() {
        if (isLoopRunning) {
            return
        }
        isLoopRunning = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun stopLoop() {
        if (!isLoopRunning) {
            return
        }
        isLoopRunning = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    /** Android calls this about 60 to 120 times per second. */
    override fun doFrame(frameTimeNanos: Long) {
        if (!isLoopRunning) {
            return
        }

        val seconds = secondsSinceLastFrame(frameTimeNanos)
        lastFrameNanos = frameTimeNanos
        listener?.onFrame(seconds)

        // Draw the new picture.
        invalidate()

        // Ask for the next frame, unless the game was paused in this frame.
        if (isLoopRunning) {
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun secondsSinceLastFrame(frameTimeNanos: Long): Float {
        val isFirstFrame = lastFrameNanos == 0L
        if (isFirstFrame) {
            return 0f
        }
        val elapsedNanos = frameTimeNanos - lastFrameNanos
        return elapsedNanos / 1_000_000_000f
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (shouldRun) {
            startLoop()
        }
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        super.onDetachedFromWindow()
    }

    // ---- Touch ----

    /** SIX STEP 1: the player swipes. Left is LEG and right is OFF. */
    @SuppressLint("ClickableViewAccessibility") // The LEG and OFF buttons work with TalkBack.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                swipeStartX = event.x
                isShotPlayed = false
            }
            MotionEvent.ACTION_MOVE -> checkSwipe(event)
        }
        return true
    }

    /** Plays the shot while the finger is still moving. We do not wait until it is lifted. */
    private fun checkSwipe(event: MotionEvent) {
        // One swipe plays only one shot.
        if (isShotPlayed) {
            return
        }

        val movedX = event.x - swipeStartX
        if (movedX <= -swipeDistance) {
            isShotPlayed = true
            playShot(ShotDirection.LEG, event.eventTime)
        } else if (movedX >= swipeDistance) {
            isShotPlayed = true
            playShot(ShotDirection.OFF, event.eventTime)
        }
    }

    /** The LEG and OFF buttons also call this function. */
    fun playShot(direction: ShotDirection, touchTimeMillis: Long) {
        val hasFrame = lastFrameNanos != 0L
        if (!isLoopRunning || !hasFrame) {
            return
        }
        val lastFrameMillis = lastFrameNanos / 1_000_000L
        val secondsSinceFrame = (touchTimeMillis - lastFrameMillis) / 1000f
        listener?.onPlayShot(direction, secondsSinceFrame)
    }

    // ---- Drawing ----

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val currentEngine = engine
        val currentRenderer = renderer
        if (currentEngine == null || currentRenderer == null) {
            return
        }
        if (width == 0 || height == 0) {
            return
        }

        // The game is drawn 390 units wide on every phone. Here we scale the units to real pixels.
        val widthScale = width / REFERENCE_WIDTH
        val heightScale = height / REFERENCE_HEIGHT
        val scale = minOf(widthScale, heightScale)

        gameCanvas.canvas = canvas
        canvas.save()
        canvas.scale(scale, scale)
        currentRenderer.draw(
            canvas = gameCanvas,
            engine = currentEngine,
            width = width / scale,
            height = height / scale,
        )
        canvas.restore()
    }

    private companion object {
        const val REFERENCE_WIDTH = 390f
        const val REFERENCE_HEIGHT = 520f
        const val SWIPE_DISTANCE_DP = 22f
    }
}
