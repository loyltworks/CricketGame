package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.FieldPosition
import com.loyltworks.cricketgame.domain.model.ShotDirection
import kotlin.math.hypot

enum class FielderState {
    /** Waiting for the next ball. */
    READY,

    /** Running to the ball, or back to the own position. */
    RUNNING,

    /** Diving for a catch. */
    CATCHING,
}

/** One fielder. The painter reads these values in every frame. */
class Fielder(val position: FieldPosition) {
    var x = position.x
        private set

    var z = position.z
        private set

    var state = FielderState.READY
        private set

    /** Seconds since the current state started. Used for the animations. */
    var stateSeconds = 0f
        private set

    /** The side the fielder is moving to. */
    var facing = ShotDirection.OFF
        private set

    fun distanceTo(targetX: Float, targetZ: Float): Float {
        return hypot(targetX - x, targetZ - z)
    }

    fun runTo(targetX: Float, targetZ: Float, speed: Float, seconds: Float) {
        val distance = distanceTo(targetX, targetZ)
        val step = speed * seconds
        if (distance <= step) {
            x = targetX
            z = targetZ
            changeState(FielderState.READY)
        } else {
            x += (targetX - x) / distance * step
            z += (targetZ - z) / distance * step
            facing = if (targetX >= x) ShotDirection.OFF else ShotDirection.LEG
            changeState(FielderState.RUNNING)
        }
        stateSeconds += seconds
    }

    /** Turns to the ball without moving. */
    fun lookAt(ballX: Float) {
        facing = if (ballX >= x) ShotDirection.OFF else ShotDirection.LEG
    }

    fun stand(seconds: Float) {
        changeState(FielderState.READY)
        stateSeconds += seconds
    }

    fun startCatch(ballX: Float) {
        lookAt(ballX)
        changeState(FielderState.CATCHING)
    }

    fun continueCatch(seconds: Float) {
        stateSeconds += seconds
    }

    fun goToOwnPosition() {
        x = position.x
        z = position.z
        changeState(FielderState.READY)
    }

    private fun changeState(newState: FielderState) {
        if (state != newState) {
            state = newState
            stateSeconds = 0f
        }
    }
}
