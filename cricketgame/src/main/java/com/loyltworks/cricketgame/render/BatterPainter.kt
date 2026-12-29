package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.model.ShotType
import com.loyltworks.cricketgame.util.withAlpha
import com.loyltworks.cricketgame.util.limit
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Everything the painter needs to know about the batter in this frame. */
class BatterState {
    /** The shot being played, or null while waiting. */
    var shot: ShotType? = null

    /** Seconds since the swing started. */
    var swingSeconds = 0f

    /** 0 while waiting and 1 when the bat is fully lifted. */
    var batLift = 0f

    /** Seconds since the match started. */
    var clock = 0f

    /** Where the ball meets the bat, in body units. */
    var ballX = 0f
    var ballY = 0f
}

/** Draws the batter from behind. He is made of the BATSMAN pictures. */
class BatterPainter {
    private val body = BodyCanvas()

    private val stance = BatterPoses.stance

    // Current animation: we are between two poses.
    private var fromPose = BatterPoses.stance
    private var toPose = BatterPoses.stance
    private var poseProgress = 0f

    /** 1 when the bat must touch the ball exactly, 0 when only the pose decides. */
    private var ballContact = 0f

    // Current bat.
    private var batAngle = 0f
    private var batLength = NORMAL_BAT_LENGTH

    /** Draws the coloured ribbon behind the moving bat. */
    private val batRibbon = BatRibbonPainter()

    fun draw(canvas: GameCanvas, screenX: Float, screenY: Float, unit: Float, state: BatterState) {
        body.start(canvas, screenX, screenY, unit)
        choosePoses(state)

        // Small movements while waiting: breathing and tapping the bat.
        val isWaiting = state.shot == null
        val breathing = if (isWaiting) sin(state.clock * 2.6f) else 0f
        val isTapping = isWaiting && state.batLift <= 0f
        val batTap = if (isTapping) maxOf(0f, sin(state.clock * 4.4f)) * 9f else 0f

        // Positions of the body parts. He stands sideways and bends forward to the right.
        val poseShift = between(fromPose.bodyShift, toPose.bodyShift)
        val shift = poseShift + stepToBall(state) * ballContact
        val crouch = between(fromPose.crouch, toPose.crouch) * 0.6f - breathing * 0.4f
        val lean = between(fromPose.lean, toPose.lean) + NORMAL_LEAN
        val leanSin = sin(lean * DEGREES_TO_RADIANS)
        val leanCos = cos(lean * DEGREES_TO_RADIANS)

        val hipX = shift + HIP_X
        val hipY = HIP_HEIGHT - crouch
        val neckX = hipX + leanSin * BACK_LENGTH
        val neckY = hipY + leanCos * BACK_LENGTH

        // The shoulder is a little below the neck and in front of it.
        val shoulderX = neckX + leanCos * SHOULDER_FORWARD - leanSin * SHOULDER_DOWN
        val shoulderY = neckY - leanSin * SHOULDER_FORWARD - leanCos * SHOULDER_DOWN
        val handX = shift + between(fromPose.handX, toPose.handX)
        val handY = between(fromPose.handY, toPose.handY) - crouch * 0.5f + breathing * 0.5f

        batAngle = between(fromPose.batAngle, toPose.batAngle) + batTap
        batLength = NORMAL_BAT_LENGTH * batShortening(state)
        moveBatToBall(handX, handY, state)

        if (isWaiting) {
            batRibbon.clear()
        } else {
            batRibbon.addBat(state.swingSeconds, handX, handY, batAngle, batLength)
        }

        // Draw from far to near.
        body.oval(shift * 0.6f, 1f, 30f, 6f, withAlpha(0.3f, SHADOW))
        drawLegs(hipX, hipY)
        batRibbon.draw(body, state.swingSeconds)

        // The far arm is behind the body.
        drawArm(shoulderX - 7f, shoulderY - 2f, handX - 5f, handY - 2.4f)

        // A bat held high on the leg side is hidden by the head and back.
        val isBatBehindBody = handY > neckY - 4f && handX < neckX + 10f
        if (isBatBehindBody) {
            drawBat(handX, handY)
        }
        body.image(PlayerImage.BATSMAN_BODY, hipX, hipY, neckX, neckY)
        drawArm(shoulderX, shoulderY, handX, handY)
        if (!isBatBehindBody) {
            drawBat(handX, handY)
        }
    }

    // ---- Animation ----

    private fun choosePoses(state: BatterState) {
        val shot = state.shot
        if (shot == null) {
            setAnimation(BatterPoses.stance, BatterPoses.ready, smooth(state.batLift))
            ballContact = 0f
            return
        }

        val poses = BatterPoses.forShot(shot)
        val holdEnd = CONTACT_SECONDS + HOLD_SECONDS
        if (state.swingSeconds < CONTACT_SECONDS) {
            // Step 1: swing down to the ball.
            setAnimation(
                poses.backlift,
                poses.contact,
                smooth(state.swingSeconds / CONTACT_SECONDS),
            )
            ballContact = poseProgress
        } else if (state.swingSeconds < holdEnd) {
            // Step 2: stay on the ball for a moment.
            setAnimation(poses.contact, poses.contact, 1f)
            ballContact = 1f
        } else {
            // Step 3: follow through.
            val progress = (state.swingSeconds - CONTACT_SECONDS - HOLD_SECONDS) / FOLLOW_SECONDS
            setAnimation(poses.contact, poses.followThrough, smooth(progress))
            ballContact = maxOf(1f - poseProgress * 3f, 0f)
        }
    }

    private fun setAnimation(from: BatterPose, to: BatterPose, progress: Float) {
        fromPose = from
        toPose = to
        poseProgress = progress
    }

    /** A value between the two current poses. */
    private fun between(from: Float, to: Float): Float {
        return from + (to - from) * poseProgress
    }

    /** Slow at the start and end, fast in the middle. */
    private fun smooth(progress: Float): Float {
        val safeProgress = limit(progress, 0f, 1f)
        return safeProgress * safeProgress * (3f - 2f * safeProgress)
    }

    /** He steps to the off side when the ball is too wide for his bat. */
    private fun stepToBall(state: BatterState): Float {
        val handX = toPose.bodyShift + toPose.handX
        val distance = hypot(state.ballX - handX, state.ballY - toPose.handY)
        return limit(distance - COMFORTABLE_DISTANCE, 0f, 12f)
    }

    /** Turns and stretches the bat so that it really touches the ball. */
    private fun moveBatToBall(handX: Float, handY: Float, state: BatterState) {
        if (ballContact <= 0f) {
            return
        }

        val distanceX = state.ballX - handX
        val distanceY = state.ballY - handY

        // Take the shortest way round.
        var angleToBall = atan2(distanceY, distanceX) / DEGREES_TO_RADIANS
        while (angleToBall - batAngle > 180f) angleToBall -= 360f
        while (angleToBall - batAngle < -180f) angleToBall += 360f

        val lengthToBall = limit(hypot(distanceX, distanceY) * 1.25f, 32f, 50f)
        batAngle += (angleToBall - batAngle) * ballContact
        batLength += (lengthToBall - batLength) * ballContact
    }

    /**
     * While the bat goes up, it points towards the camera for a moment.
     * It looks shorter then, so we draw it shorter.
     */
    private fun batShortening(state: BatterState): Float {
        val isLiftingBat = state.shot == null
        if (!isLiftingBat) {
            return 1f
        }
        return 1f - 0.25f * sin(poseProgress * PI.toFloat())
    }

    // ---- Body parts ----

    private fun drawLegs(hipX: Float, hipY: Float) {
        // The feet only move a little, so the pictures of the legs still fit together.
        val frontStepX = between(fromPose.frontFootX, toPose.frontFootX) - stance.frontFootX
        val frontStepY = between(fromPose.frontFootY, toPose.frontFootY)
        val backStepX = between(fromPose.backFootX, toPose.backFootX) - stance.backFootX

        body.image(
            image = PlayerImage.BATSMAN_BACK_LEG,
            startX = hipX - 2f,
            startY = hipY - 3.1f,
            endX = BACK_ANKLE_X + backStepX * 0.7f,
            endY = ANKLE_HEIGHT,
        )
        body.image(
            image = PlayerImage.BATSMAN_FRONT_LEG,
            startX = hipX + 3.5f,
            startY = hipY - 3.1f,
            endX = FRONT_ANKLE_X + frontStepX * 0.7f,
            endY = ANKLE_HEIGHT + frontStepY * 0.4f,
        )
    }

    private fun drawArm(shoulderX: Float, shoulderY: Float, handX: Float, handY: Float) {
        body.findJoint(shoulderX, shoulderY, handX, handY, boneLength = 13.6f, bend = -0.85f)
        val elbowX = body.jointX
        val elbowY = body.jointY
        body.image(PlayerImage.BATSMAN_LOWER_ARM, elbowX, elbowY, handX, handY)
        body.image(PlayerImage.BATSMAN_UPPER_ARM, shoulderX, shoulderY, elbowX, elbowY)
    }

    private fun drawBat(handX: Float, handY: Float) {
        body.image(
            image = PlayerImage.BATSMAN_BAT,
            startX = handX,
            startY = handY,
            endX = handX + cos(batAngle * DEGREES_TO_RADIANS) * batLength,
            endY = handY + sin(batAngle * DEGREES_TO_RADIANS) * batLength,
        )
    }

    private companion object {
        const val DEGREES_TO_RADIANS = (PI / 180.0).toFloat()
        const val NORMAL_BAT_LENGTH = 38f

        /** From the hands to the ball. The ball then hits the middle of the bat. */
        const val COMFORTABLE_DISTANCE = 33f

        // Body sizes. A standing batter is about 100 units tall.
        const val HIP_X = -9.4f
        const val HIP_HEIGHT = 55.9f
        const val BACK_LENGTH = 31.2f
        const val SHOULDER_FORWARD = 6.9f
        const val SHOULDER_DOWN = 6.3f
        const val FRONT_ANKLE_X = 14.6f
        const val BACK_ANKLE_X = -16.9f
        const val ANKLE_HEIGHT = 4.3f

        /** He always bends forward, in degrees. */
        const val NORMAL_LEAN = 15.7f

        // Length of each part of a swing.
        const val CONTACT_SECONDS = 0.06f
        const val HOLD_SECONDS = 0.05f
        const val FOLLOW_SECONDS = 0.26f

        const val SHADOW = 0x000000
    }
}
