package com.loyltworks.cricketgame.domain.engine

/**
 * How we look at the field. The camera is behind and above the batter.
 *
 * All numbers are shares of the screen: 0 is the left or top edge and 1 is the right or bottom
 * edge. The game rules and the drawing both use this file, so they always fit together.
 */
object FieldView {
    /** Everything is drawn 390 units wide. */
    const val WIDTH = 390f

    /** Distance from the camera to the batter. */
    const val CAMERA_DISTANCE = 7.47f

    /** Far away, the ground comes close to this height of the screen. */
    const val HORIZON = 0.09f

    /** A bigger number makes the field longer on the screen. */
    const val GROUND_SCALE = 4.45f

    /** A bigger number makes the field wider on the screen. */
    const val SIDE_SCALE = 620f

    // The boundary rope is an ellipse on the screen.
    const val ROPE_CENTER_X = 0.5f
    const val ROPE_CENTER_Y = 0.55f
    const val ROPE_RADIUS_X = 0.647f
    const val ROPE_RADIUS_Y = 0.41f

    /** Never zero, so we can always divide by it. */
    fun distanceFromCamera(z: Float): Float {
        return maxOf(z + CAMERA_DISTANCE, 1.1f)
    }

    /** Height of the ground on the screen at distance [z]. */
    fun groundShare(z: Float): Float {
        return HORIZON + GROUND_SCALE / distanceFromCamera(z)
    }

    /** The opposite of [groundShare]: the distance for a height on the screen. */
    fun distanceAt(groundShare: Float): Float {
        return GROUND_SCALE / (groundShare - HORIZON) - CAMERA_DISTANCE
    }
}
