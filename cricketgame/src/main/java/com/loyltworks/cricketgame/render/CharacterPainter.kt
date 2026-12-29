package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.engine.Field
import com.loyltworks.cricketgame.domain.engine.Fielder
import com.loyltworks.cricketgame.domain.engine.GameTiming
import com.loyltworks.cricketgame.domain.model.MatchPhase

/** Puts the bowler, the batter and the stumps in the right place, at the right size. */
class CharacterPainter {
    private val batterPainter = BatterPainter()
    private val bowlerPainter = BowlerPainter()
    private val stumpsPainter = StumpsPainter()
    private val fielderPainter = FielderPainter()

    /** Fielders in drawing order. The list is used again in every frame. */
    private val sortedFielders = ArrayList<Fielder>()
    private val batterState = BatterState()

    // ---- Fielders ----

    /** Far fielders are drawn first, so near fielders cover them. */
    fun drawFielders(
        canvas: GameCanvas,
        projection: Projection,
        engine: CricketGameEngine,
        isReduceMotionEnabled: Boolean,
    ) {
        sortedFielders.clear()
        sortedFielders.addAll(engine.fielders)
        sortedFielders.sortByDescending { fielder -> fielder.z }

        for (fielder in sortedFielders) {
            // All fielders have a fixed size. Only the deep fielders are a little smaller.
            val scale = if (fielder.position.isDeep) DEEP_FIELDER_SCALE else 1f
            fielderPainter.draw(
                canvas = canvas,
                screenX = projection.screenX(fielder.x, fielder.z),
                screenY = projection.groundY(fielder.z),
                unit = FIELDER_HEIGHT * scale * projection.peopleScale / BODY_UNITS,
                fielder = fielder,
                clock = engine.clock,
                isReduceMotionEnabled = isReduceMotionEnabled,
            )
        }
    }

    // ---- Bowler, batter and stumps ----

    fun drawBowler(canvas: GameCanvas, projection: Projection, engine: CricketGameEngine) {
        val runUp = when (engine.phase) {
            MatchPhase.READY -> 0f
            MatchPhase.RUN_UP -> engine.phaseTime / GameTiming.RUN_UP_SECONDS
            else -> 1f
        }
        val secondsAfterRelease = when (engine.phase) {
            MatchPhase.READY, MatchPhase.RUN_UP -> -1f
            MatchPhase.FLIGHT -> engine.phaseTime
            else -> 1f
        }

        // He starts far behind the stumps and stops just behind them.
        val z = 34f - 13.6f * minOf(runUp / 0.96f, 1f)
        val x = 1.1f - 0.1f * runUp

        // He gets a little bigger while he comes closer.
        val height = BOWLER_HEIGHT * (0.85f + 0.15f * runUp) * projection.peopleScale
        bowlerPainter.draw(
            canvas = canvas,
            screenX = projection.screenX(x, z),
            screenY = projection.groundY(z),
            unit = height / BODY_UNITS,
            runUp = runUp,
            secondsAfterRelease = secondsAfterRelease,
            clock = engine.clock,
        )
    }

    fun drawBatter(canvas: GameCanvas, projection: Projection, engine: CricketGameEngine) {
        val screenX = projection.screenX(BATTER_X, BATTER_Z)
        val screenY = projection.groundY(BATTER_Z)
        val unit = BATTER_HEIGHT * projection.peopleScale / BODY_UNITS

        // Where the bat meets the ball, measured from the batter's feet.
        val delivery = engine.delivery
        val contactScreenX = projection.screenX(delivery.contactX, Field.CONTACT_Z)
        val contactScreenY = projection.screenY(delivery.contactY, Field.CONTACT_Z)

        batterState.shot = engine.shot
        batterState.swingSeconds = engine.swingTime
        batterState.batLift = batLift(engine)
        batterState.clock = engine.clock
        batterState.ballX = (contactScreenX - screenX) / unit
        batterState.ballY = (screenY - contactScreenY) / unit
        batterPainter.draw(canvas, screenX, screenY, unit, batterState)
    }

    /** The bat goes up during the first half of the ball's flight. */
    private fun batLift(engine: CricketGameEngine): Float {
        if (engine.phase != MatchPhase.FLIGHT) {
            return 0f
        }
        val liftSeconds = engine.delivery.flightSeconds * 0.55f
        return minOf(engine.phaseTime / liftSeconds, 1f)
    }

    fun drawBowlerStumps(canvas: GameCanvas, projection: Projection) {
        val z = 20f
        stumpsPainter.drawStanding(
            canvas = canvas,
            x = projection.screenX(0f, z),
            y = projection.groundY(z),
            scale = STUMPS_SCALE * FAR_STUMPS_SCALE * projection.peopleScale,
        )
    }

    fun drawBatterStumps(canvas: GameCanvas, projection: Projection, effects: Effects) {
        val z = Field.STUMPS_Z
        val x = projection.screenX(0f, z)
        val y = projection.groundY(z)
        val scale = STUMPS_SCALE * projection.peopleScale
        if (effects.bails.isRunning) {
            stumpsPainter.drawBroken(
                canvas,
                x,
                y,
                scale,
                effects.bails.seconds,
                effects.isReduceMotionEnabled,
            )
        } else {
            stumpsPainter.drawStanding(canvas, x, y, scale)
        }
    }

    private companion object {
        /** The painters use 100 units for the height of a person. */
        const val BODY_UNITS = 100f

        /** In screen units. */
        const val FIELDER_HEIGHT = 46f
        const val DEEP_FIELDER_SCALE = 0.86f

        const val BOWLER_HEIGHT = 77f
        const val BATTER_HEIGHT = 128f

        /** One metre of the near stumps, in screen units. The far stumps are smaller. */
        const val STUMPS_SCALE = 96f
        const val FAR_STUMPS_SCALE = 0.42f

        // Where the batter stands.
        const val BATTER_X = -0.72f
        const val BATTER_Z = -0.9f
    }
}
