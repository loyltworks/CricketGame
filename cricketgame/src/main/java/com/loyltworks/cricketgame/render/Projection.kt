package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.FieldView
import com.loyltworks.cricketgame.util.limit

/**
 * Turns world positions into screen positions, so far things look smaller.
 * The camera itself is described in [FieldView].
 *
 * A phone screen is always 390 units wide here. GameView scales these units to real pixels.
 */
class Projection {
    var width = FieldView.WIDTH
        private set

    var height = 600f
        private set

    /** People and stumps are a little bigger on a tall screen and smaller on a short screen. */
    var peopleScale = 1f
        private set

    /** Where the stadium ends and the grass begins, in the middle of the screen. */
    val horizon: Float
        get() = height * 0.115f

    fun resize(newWidth: Float, newHeight: Float) {
        width = newWidth
        height = newHeight
        peopleScale = limit(newHeight / 600f, 0.8f, 1.15f)
    }

    /** Screen units for one world unit at distance [z]. */
    fun scaleAt(z: Float): Float {
        return FieldView.SIDE_SCALE / FieldView.distanceFromCamera(z)
    }

    fun screenX(x: Float, z: Float): Float {
        return width / 2f + x * scaleAt(z)
    }

    /** Screen height of the ground at distance [z]. */
    fun groundY(z: Float): Float {
        return height * FieldView.groundShare(z)
    }

    /** Screen height of a point that is [y] above the ground. */
    fun screenY(y: Float, z: Float): Float {
        return groundY(z) - y * scaleAt(z) * peopleScale
    }
}
