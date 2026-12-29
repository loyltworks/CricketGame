package com.loyltworks.cricketgame.render

/** The five pictures of one player who looks at us. */
class PlayerImages(
    val body: PlayerImage,
    val upperArm: PlayerImage,
    val lowerArm: PlayerImage,
    val upperLeg: PlayerImage,
    val lowerLeg: PlayerImage,
)

/**
 * Puts the pictures of a player together. The bowler and the fielders both use it.
 *
 * [side] is always -1 for the left side of the screen and 1 for the right side. The pictures
 * show the left side, so they are mirrored for the right side.
 */
class PlayerPainter(private val images: PlayerImages) {

    fun drawBody(body: BodyCanvas, hipX: Float, hipY: Float, neckX: Float, neckY: Float) {
        body.image(images.body, hipX, hipY, neckX, neckY)
    }

    fun drawArm(
        body: BodyCanvas,
        side: Float,
        shoulderX: Float,
        shoulderY: Float,
        elbowX: Float,
        elbowY: Float,
        handX: Float,
        handY: Float,
    ) {
        val isMirrored = side > 0f
        body.image(images.lowerArm, elbowX, elbowY, handX, handY, isMirrored)
        body.image(images.upperArm, shoulderX, shoulderY, elbowX, elbowY, isMirrored)
    }

    fun drawLeg(
        body: BodyCanvas,
        side: Float,
        hipX: Float,
        hipY: Float,
        kneeX: Float,
        kneeY: Float,
        ankleX: Float,
        ankleY: Float,
    ) {
        val isMirrored = side > 0f
        body.image(images.lowerLeg, kneeX, kneeY, ankleX, ankleY, isMirrored)
        body.image(images.upperLeg, hipX, hipY, kneeX, kneeY, isMirrored)
    }
}
