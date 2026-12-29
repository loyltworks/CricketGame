package com.loyltworks.cricketgame.domain.model

/** The ten length x direction shots. */
enum class ShotType(val label: String, val length: DeliveryLength, val direction: ShotDirection) {
    DIG_OUT("Dig out", DeliveryLength.YORKER, ShotDirection.LEG),
    DEFENSIVE_DRIVE("Defensive drive", DeliveryLength.YORKER, ShotDirection.OFF),
    FLICK("Flick", DeliveryLength.FULL, ShotDirection.LEG),
    COVER_DRIVE("Cover drive", DeliveryLength.FULL, ShotDirection.OFF),
    GLANCE("Glance", DeliveryLength.GOOD, ShotDirection.LEG),
    BACK_FOOT_PUNCH("Back-foot punch", DeliveryLength.GOOD, ShotDirection.OFF),
    PULL("Pull", DeliveryLength.SHORT, ShotDirection.LEG),
    SQUARE_CUT("Square cut", DeliveryLength.SHORT, ShotDirection.OFF),
    HOOK("Hook", DeliveryLength.BOUNCER, ShotDirection.LEG),
    UPPER_CUT("Upper cut", DeliveryLength.BOUNCER, ShotDirection.OFF);

    companion object {
        /** Finds the shot for this ball length and this side. */
        fun of(length: DeliveryLength, direction: ShotDirection): ShotType {
            return entries.first { shot ->
                shot.length == length && shot.direction == direction
            }
        }
    }
}

enum class Timing {
    PERFECT,
    GOOD,
    EARLY,
    LATE,
    MISS,
}

/** The result of one ball. */
data class ShotOutcome(
    val timing: Timing,
    val runs: Int,
    val isBowled: Boolean,

    /** The shot that was played, or null when the player did not swipe. */
    val shot: ShotType?,
    val isCorrectSide: Boolean,

    /** True when the ball goes up in the air, so it can be caught. */
    val isHighBall: Boolean = false,

    /** The position of the fielder who caught the ball, or null. */
    val caughtBy: FieldPosition? = null,
) {
    val isCaught: Boolean
        get() = caughtBy != null

    val isWicket: Boolean
        get() = isBowled || isCaught

    /** The letter or number for the "last six balls" row. */
    val symbol: String
        get() = if (isWicket) "W" else runs.toString()
}
