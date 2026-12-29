package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.model.ShotType

/**
 * One position of the batter's body.
 *
 * Sizes are in body units: a standing batter is about 100 units tall. The point (0, 0) is on
 * the ground between the feet. X goes right (off side) and Y goes up.
 */
class BatterPose(
    /** Moves the whole body sideways. */
    val bodyShift: Float,
    /** Lowers the hips. */
    val crouch: Float,
    /** Tilts the body, in degrees. Positive leans to the off side. */
    val lean: Float,
    val handX: Float,
    val handY: Float,
    /** Direction of the bat in degrees: 0 = off side, 90 = up, 180 = leg side, -90 = down. */
    val batAngle: Float,
    val frontFootX: Float,
    val frontFootY: Float,
    val backFootX: Float,
)

/** The three positions of a shot. The painter moves smoothly from one to the next. */
class ShotPoses(
    val backlift: BatterPose,
    val contact: BatterPose,
    val followThrough: BatterPose,
)

/** All batter positions. Change the numbers here to change how a shot looks. */
object BatterPoses {
    /** Waiting for the ball, with the bat in front of him. */
    val stance = BatterPose(
        bodyShift = 0f,
        crouch = 0f,
        lean = 12f,
        handX = 10.6f,
        handY = 52.4f,
        batAngle = 17f,
        frontFootX = 9f,
        frontFootY = 0f,
        backFootX = -7f,
    )

    /** The bat is lifted because the ball is coming. */
    val ready = BatterPose(
        bodyShift = -1f,
        crouch = 5f,
        lean = 9f,
        handX = 13f,
        handY = 60f,
        batAngle = 70f,
        frontFootX = 10f,
        frontFootY = 2f,
        backFootX = -7f,
    )

    fun forShot(shot: ShotType): ShotPoses {
        return when (shot) {
            ShotType.DIG_OUT -> digOut
            ShotType.DEFENSIVE_DRIVE -> defensiveDrive
            ShotType.FLICK -> flick
            ShotType.COVER_DRIVE -> coverDrive
            ShotType.GLANCE -> glance
            ShotType.BACK_FOOT_PUNCH -> backFootPunch
            ShotType.PULL -> pull
            ShotType.SQUARE_CUT -> squareCut
            ShotType.HOOK -> hook
            ShotType.UPPER_CUT -> upperCut
        }
    }

    /** Crouched, bat jammed down, almost no follow-through. */
    private val digOut = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 9f,
            lean = 6f,
            handX = 17f,
            handY = 52f,
            batAngle = 40f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = 3f,
            crouch = 15f,
            lean = 17f,
            handX = 21f,
            handY = 40f,
            batAngle = -80f,
            frontFootX = 16f,
            frontFootY = 5f,
            backFootX = -12f,
        ),
        followThrough = BatterPose(
            bodyShift = 3f,
            crouch = 16f,
            lean = 18f,
            handX = 17f,
            handY = 38f,
            batAngle = -112f,
            frontFootX = 17f,
            frontFootY = 5f,
            backFootX = -12f,
        ),
    )

    /** Long stride, bat stays low and straight. */
    private val defensiveDrive = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 8f,
            lean = 6f,
            handX = 18f,
            handY = 54f,
            batAngle = 45f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = 9f,
            crouch = 13f,
            lean = 20f,
            handX = 27f,
            handY = 41f,
            batAngle = -52f,
            frontFootX = 27f,
            frontFootY = 6f,
            backFootX = -13f,
        ),
        followThrough = BatterPose(
            bodyShift = 11f,
            crouch = 13f,
            lean = 22f,
            handX = 33f,
            handY = 44f,
            batAngle = -34f,
            frontFootX = 29f,
            frontFootY = 6f,
            backFootX = -14f,
        ),
    )

    /** Wrists roll across the pads, bat finishes over the leg shoulder. */
    private val flick = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 6f,
            lean = 6f,
            handX = 15f,
            handY = 62f,
            batAngle = 75f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = 3f,
            crouch = 8f,
            lean = 13f,
            handX = 17f,
            handY = 45f,
            batAngle = -60f,
            frontFootX = 18f,
            frontFootY = 6f,
            backFootX = -11f,
        ),
        followThrough = BatterPose(
            bodyShift = 1f,
            crouch = 5f,
            lean = -4f,
            handX = -9f,
            handY = 79f,
            batAngle = 148f,
            frontFootX = 17f,
            frontFootY = 6f,
            backFootX = -11f,
        ),
    )

    /** Big front-foot lunge and a high finish through the off side. */
    private val coverDrive = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 6f,
            lean = 6f,
            handX = 13f,
            handY = 66f,
            batAngle = 85f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = 12f,
            crouch = 11f,
            lean = 21f,
            handX = 29f,
            handY = 47f,
            batAngle = -45f,
            frontFootX = 31f,
            frontFootY = 7f,
            backFootX = -15f,
        ),
        followThrough = BatterPose(
            bodyShift = 13f,
            crouch = 8f,
            lean = 15f,
            handX = 24f,
            handY = 89f,
            batAngle = 72f,
            frontFootX = 32f,
            frontFootY = 7f,
            backFootX = -16f,
        ),
    )

    /** Late deflection with the face turned to leg. */
    private val glance = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 6f,
            lean = 6f,
            handX = 16f,
            handY = 58f,
            batAngle = 50f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = -1f,
            crouch = 5f,
            lean = 7f,
            handX = 15f,
            handY = 53f,
            batAngle = -58f,
            frontFootX = 9f,
            frontFootY = 5f,
            backFootX = -12f,
        ),
        followThrough = BatterPose(
            bodyShift = -2f,
            crouch = 5f,
            lean = 2f,
            handX = 5f,
            handY = 50f,
            batAngle = -146f,
            frontFootX = 8f,
            frontFootY = 5f,
            backFootX = -13f,
        ),
    )

    /** Tall and compact, weight on the back foot. */
    private val backFootPunch = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 3f,
            lean = 2f,
            handX = 15f,
            handY = 66f,
            batAngle = 78f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = 0f,
            crouch = 1f,
            lean = 5f,
            handX = 25f,
            handY = 60f,
            batAngle = -38f,
            frontFootX = 8f,
            frontFootY = 8f,
            backFootX = -14f,
        ),
        followThrough = BatterPose(
            bodyShift = 1f,
            crouch = 0f,
            lean = 5f,
            handX = 35f,
            handY = 68f,
            batAngle = 14f,
            frontFootX = 7f,
            frontFootY = 9f,
            backFootX = -15f,
        ),
    )

    /** Flat bat swung hard through to leg, chest opened. */
    private val pull = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 4f,
            lean = 2f,
            handX = 17f,
            handY = 72f,
            batAngle = 60f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = -3f,
            crouch = 3f,
            lean = -5f,
            handX = 21f,
            handY = 63f,
            batAngle = -14f,
            frontFootX = 13f,
            frontFootY = 7f,
            backFootX = -15f,
        ),
        followThrough = BatterPose(
            bodyShift = -6f,
            crouch = 5f,
            lean = -15f,
            handX = -23f,
            handY = 73f,
            batAngle = 186f,
            frontFootX = 15f,
            frontFootY = 8f,
            backFootX = -16f,
        ),
    )

    /** Hands thrown away from the body, horizontal finish. */
    private val squareCut = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 4f,
            lean = 2f,
            handX = 10f,
            handY = 76f,
            batAngle = 100f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = 6f,
            crouch = 6f,
            lean = 15f,
            handX = 29f,
            handY = 60f,
            batAngle = -4f,
            frontFootX = 4f,
            frontFootY = 7f,
            backFootX = -17f,
        ),
        followThrough = BatterPose(
            bodyShift = 9f,
            crouch = 8f,
            lean = 23f,
            handX = 39f,
            handY = 55f,
            batAngle = -28f,
            frontFootX = 2f,
            frontFootY = 7f,
            backFootX = -20f,
        ),
    )

    /** Rocked right back, bat swept round over head height. */
    private val hook = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 5f,
            lean = -4f,
            handX = 16f,
            handY = 74f,
            batAngle = 50f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = -7f,
            crouch = 4f,
            lean = -13f,
            handX = 17f,
            handY = 81f,
            batAngle = 12f,
            frontFootX = 12f,
            frontFootY = 9f,
            backFootX = -13f,
        ),
        followThrough = BatterPose(
            bodyShift = -10f,
            crouch = 8f,
            lean = -23f,
            handX = -21f,
            handY = 95f,
            batAngle = 158f,
            frontFootX = 13f,
            frontFootY = 11f,
            backFootX = -13f,
        ),
    )

    /** Arched back, bat ramped skyward. */
    private val upperCut = ShotPoses(
        backlift = BatterPose(
            bodyShift = -1f,
            crouch = 3f,
            lean = -4f,
            handX = 15f,
            handY = 68f,
            batAngle = 40f,
            frontFootX = 11f,
            frontFootY = 5f,
            backFootX = -10f,
        ),
        contact = BatterPose(
            bodyShift = -2f,
            crouch = 2f,
            lean = -9f,
            handX = 31f,
            handY = 79f,
            batAngle = 12f,
            frontFootX = 9f,
            frontFootY = 8f,
            backFootX = -15f,
        ),
        followThrough = BatterPose(
            bodyShift = -5f,
            crouch = 1f,
            lean = -17f,
            handX = 27f,
            handY = 101f,
            batAngle = 78f,
            frontFootX = 9f,
            frontFootY = 11f,
            backFootX = -16f,
        ),
    )
}
