package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.engine.GameEvent
import com.loyltworks.cricketgame.domain.model.MatchPhase

/**
 * Draws one frame of the game.
 *
 * It only reads the engine. It never changes the score, the wickets or the ball.
 */
class GameRenderer {
    private val projection = Projection()
    private val camera = FollowCamera()
    private val effects = Effects()

    private val fieldPainter = FieldPainter()
    private val characterPainter = CharacterPainter()
    private val ballPainter = BallPainter()
    private val effectsPainter = EffectsPainter()

    var isReduceMotionEnabled: Boolean
        get() = effects.isReduceMotionEnabled
        set(value) {
            effects.isReduceMotionEnabled = value
        }

    /** Call this before a new match. */
    fun reset() {
        camera.reset()
        effects.reset()
    }

    fun onEvent(event: GameEvent) {
        effects.onEvent(event)
    }

    /** Moves the camera and the effects. It is not called while the game is paused. */
    fun update(engine: CricketGameEngine, seconds: Float) {
        updateCamera(engine, seconds)
        if (engine.isBallVisible) {
            effects.addTrailPoint(engine.ball)
        }
        effects.update(seconds, projection.width, projection.horizon)
    }

    /** The camera only moves after a hit. With Reduce Motion it never moves. */
    private fun updateCamera(engine: CricketGameEngine, seconds: Float) {
        val wasBallHit = engine.hitTime >= 0f
        val isFollowingBall = wasBallHit && engine.phase == MatchPhase.BALL_RESULT
        if (!isFollowingBall || isReduceMotionEnabled) {
            camera.reset()
            return
        }

        val ball = engine.ball
        camera.followBall(
            seconds = seconds,
            ballX = projection.screenX(ball.x, ball.z),
            ballY = projection.screenY(ball.y, ball.z),
            runs = engine.outcome?.runs ?: 0,
            resultProgress = engine.resultProgress,
            screenWidth = projection.width,
            screenHeight = projection.height,
        )
    }

    fun draw(canvas: GameCanvas, engine: CricketGameEngine, width: Float, height: Float) {
        projection.resize(width, height)

        canvas.save()
        camera.applyTo(canvas)
        drawWorld(canvas, engine)
        effectsPainter.drawRunsMessage(canvas, projection, effects)
        canvas.restore()

        // The big text does not move with the camera.
        effectsPainter.drawMessage(canvas, projection, effects)
    }

    /** Draws from back to front, so near things cover far things. */
    private fun drawWorld(canvas: GameCanvas, engine: CricketGameEngine) {
        // 1. Stadium and ground.
        fieldPainter.draw(canvas, projection, effects)
        effectsPainter.drawFireworks(canvas, effects)

        // 2. Circles and the ring where the ball will bounce.
        effectsPainter.drawScoringCircles(canvas, projection, effects)
        ballPainter.drawBounceRing(canvas, projection, engine)

        // 3 and 4. The bowler is behind the far stumps.
        characterPainter.drawBowler(canvas, projection, engine)
        characterPainter.drawBowlerStumps(canvas, projection)

        // 5. Fielders.
        characterPainter.drawFielders(canvas, projection, engine, isReduceMotionEnabled)

        // 6. Ball.
        ballPainter.drawBall(canvas, projection, engine, effects)
        effectsPainter.drawParticles(canvas, projection, effects)

        // 7. Batter and bat.
        characterPainter.drawBatter(canvas, projection, engine)
        effectsPainter.drawFlash(canvas, projection, effects)

        // 8. The near stumps are closest to us.
        characterPainter.drawBatterStumps(canvas, projection, effects)
    }
}
