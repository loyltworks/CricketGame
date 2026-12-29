package com.loyltworks.cricketgame.render

/**
 * All pictures of the players. The PNG files are in res/drawable-nodpi.
 *
 * Every picture shows one part of the body, for example the upper arm. It has two joints: a
 * start and an end. The upper arm starts at the shoulder and ends at the elbow.
 *
 * The numbers are the positions of the joints inside the PNG, in pixels from the top left.
 * If you change a PNG, please check these numbers too.
 */
enum class PlayerImage(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
) {
    /** Shirt and head. Joints: hip and neck. */
    BATSMAN_BODY(44.1f, 221.3f, 116.9f, 83.5f),

    /** Joints: shoulder and elbow. */
    BATSMAN_UPPER_ARM(44.5f, 25.2f, 19.3f, 92.9f),

    /** Joints: elbow and hand. */
    BATSMAN_LOWER_ARM(19.3f, 23.6f, 56.3f, 68.1f),

    /** Both gloves and the bat. Joints: hand and end of the bat. */
    BATSMAN_BAT(47.2f, 66.1f, 216.5f, 13f),

    /** The leg on the off side. Joints: hip and ankle. */
    BATSMAN_FRONT_LEG(38.6f, 26f, 140.9f, 268.1f),

    /** Joints: hip and ankle. */
    BATSMAN_BACK_LEG(52.8f, 27.6f, 25.2f, 269.7f),

    /** Shirt and head. Joints: hip and neck. */
    BOWLER_BODY(87.8f, 220.8f, 87.8f, 96.4f),

    /** Joints: shoulder and elbow. */
    BOWLER_UPPER_ARM(36.5f, 28.9f, 17.8f, 132.5f),

    /** Joints: elbow and wrist. */
    BOWLER_LOWER_ARM(17.8f, 18.3f, 21.3f, 86.3f),

    /** Joints: hip and knee. */
    BOWLER_UPPER_LEG(46.7f, 19.3f, 25.4f, 118.3f),

    /** Joints: knee and ankle. */
    BOWLER_LOWER_LEG(37.6f, 26.9f, 25.4f, 153.8f),

    /** Shirt and head. Joints: hip and neck. */
    FIELDER_BODY(87.8f, 219.8f, 87.8f, 95.4f),

    /** Joints: shoulder and elbow. */
    FIELDER_UPPER_ARM(36.5f, 28.9f, 17.8f, 132.5f),

    /** Joints: elbow and wrist. */
    FIELDER_LOWER_ARM(17.8f, 18.3f, 21.3f, 86.3f),

    /** Joints: hip and knee. */
    FIELDER_UPPER_LEG(46.7f, 19.3f, 25.4f, 118.3f),

    /** Joints: knee and ankle. */
    FIELDER_LOWER_LEG(37.6f, 26.9f, 25.4f, 153.8f),

    /** The whole fielder. Joints: feet and top of the head. */
    FIELDER_IDLE(155.9f, 477f, 155.9f, 23f);

    companion object {
        /** All pictures use the same scale: a player of 100 body units is 500 pixels tall. */
        const val PIXELS_PER_UNIT = 5f
    }
}
