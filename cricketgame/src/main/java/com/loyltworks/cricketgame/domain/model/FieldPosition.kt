package com.loyltworks.cricketgame.domain.model

/**
 * The places where fielders stand.
 *
 * X is sideways (negative is the leg side) and Z is the distance from the batter.
 * They stand away from the 1, 2 and 3 circles, so they never cover them.
 */
enum class FieldPosition(
    val label: String,
    val x: Float,
    val z: Float,

    /** True for the fielders near the boundary. */
    val isDeep: Boolean = false,
) {
    // Close to the batter.
    POINT("Point", 1.51f, 1.43f),
    SQUARE_LEG("Square Leg", -1.51f, 1.43f),

    // Inner ring.
    COVER("Cover", 1.89f, 4.56f),
    MID_WICKET("Mid-Wicket", -1.79f, 3.94f),
    MID_OFF("Mid-Off", 1.52f, 7.61f),
    MID_ON("Mid-On", -1.47f, 7.12f),

    // Near the boundary.
    LONG_OFF("Long-Off", 5.4f, 24.32f, isDeep = true),
    LONG_ON("Long-On", -5.07f, 20.34f, isDeep = true),
    DEEP_MID_WICKET("Deep Mid-Wicket", -5.12f, 11.47f, isDeep = true),
    DEEP_SQUARE_LEG("Deep Square Leg", -2.58f, 1.26f),
}
