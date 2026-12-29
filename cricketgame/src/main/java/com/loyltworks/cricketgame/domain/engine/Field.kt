package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.util.limit
import kotlin.math.sqrt

/*
 * World coordinates used by the whole game (roughly in metres):
 *
 *   x = sideways. Negative is the leg side, positive is the off side.
 *   y = height above the ground.
 *   z = distance from the batter towards the bowler.
 */

/** A point in the world. It is mutable so the game does not create new objects every frame. */
class BallPosition(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(x: Float, y: Float, z: Float) {
        this.x = x
        this.y = y
        this.z = z
    }
}

/** One of the painted 1, 2 and 3 circles on the outfield. */
class ScoringCircle(
    val runs: Int,
    val x: Float,
    val z: Float,
    /** Slightly bigger than the painted ring, to be forgiving. */
    val hitRadius: Float,
)

/** Fixed positions on the cricket field. */
object Field {
    // Where the ball leaves the bowler's hand.
    const val RELEASE_X = 0.5f
    const val RELEASE_Y = 4f
    const val RELEASE_Z = 18.6f

    // Where the bat meets the ball.
    const val CONTACT_Z = -0.5f

    // The batter's stumps, and the point where a missed ball stops.
    const val STUMPS_Z = -1.2f
    const val PASSED_Z = -1.9f

    /** Every number has two circles: one on the leg side and one on the off side. */
    val circles = listOf(
        ScoringCircle(runs = 1, x = -1.85f, z = 0.48f, hitRadius = 0.3f),
        ScoringCircle(runs = 1, x = 1.85f, z = 0.48f, hitRadius = 0.3f),
        ScoringCircle(runs = 2, x = -3.03f, z = 4.56f, hitRadius = 0.45f),
        ScoringCircle(runs = 2, x = 3.03f, z = 4.56f, hitRadius = 0.45f),
        ScoringCircle(runs = 3, x = -3.93f, z = 11.47f, hitRadius = 0.7f),
        ScoringCircle(runs = 3, x = 3.93f, z = 11.47f, hitRadius = 0.7f),
    )

    fun circleFor(runs: Int, direction: ShotDirection): ScoringCircle {
        return circles.first { circle ->
            val side = if (circle.x > 0f) ShotDirection.OFF else ShotDirection.LEG
            circle.runs == runs && side == direction
        }
    }

    /**
     * Distance to the rope in one direction. This is the ellipse formula.
     *
     * [direction] is 0 for straight ahead. A bigger number is more to the side.
     * See [directionOf].
     */
    fun ropeZ(direction: Float): Float {
        val sideShare = direction * FieldView.SIDE_SCALE / FieldView.WIDTH
        val sideways = limit(sideShare / FieldView.ROPE_RADIUS_X, -0.98f, 0.98f)
        val height = FieldView.ROPE_RADIUS_Y * sqrt(1f - sideways * sideways)
        return FieldView.distanceAt(FieldView.ROPE_CENTER_Y - height)
    }

    /** The direction of a point, as seen from the camera. */
    fun directionOf(x: Float, z: Float): Float {
        return x / FieldView.distanceFromCamera(z)
    }

    /** The opposite of [directionOf]: the sideways position for a direction and a distance. */
    fun sidewaysAt(direction: Float, z: Float): Float {
        return direction * FieldView.distanceFromCamera(z)
    }
}
