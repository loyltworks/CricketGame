package com.loyltworks.cricketgame.domain.model

/** The two sides that the player can choose. */
enum class ShotDirection {
    LEG,
    OFF,
}

/** Where the ball bounces. [bounceZ] is the distance from the batter. */
enum class DeliveryLength(
    val label: String,
    val shortLabel: String,
    val bounceZ: Float,
    val contactY: Float,
) {
    YORKER("Yorker", "Yorker", bounceZ = 1.5f, contactY = 0.16f),
    FULL("Full ball", "Full", bounceZ = 3.6f, contactY = 0.36f),
    GOOD("Good length ball", "Good length", bounceZ = 6.4f, contactY = 0.66f),
    SHORT("Short ball", "Short", bounceZ = 9.4f, contactY = 1.0f),
    BOUNCER("Bouncer", "Bouncer", bounceZ = 11.4f, contactY = 1.5f),
}

/** [side] is the direction the player must choose. Null means that both sides are fine. */
enum class DeliveryLine(val label: String, val shortLabel: String, val side: ShotDirection?) {
    OUTSIDE_OFF("outside off", "Off", ShotDirection.OFF),
    STUMPS("at the stumps", "Stumps", null),
    LEG("on leg", "Leg", ShotDirection.LEG),
}

/**
 * [flightSeconds] is the time from the bowler's hand to the bat, before the speed of the tier.
 * Yorkers and bouncers have their own time. See DeliveryGenerator.
 */
enum class Pace(val label: String, val flightSeconds: Float) {
    MEDIUM("Medium", 0.94f),
    FAST("Fast", 0.70f),
    SLOWER("Slower", 1.24f),
    SPIN("Spin", 1.15f),
}

/** One ball from the bowler. */
data class Delivery(
    val length: DeliveryLength,
    val line: DeliveryLine,
    val pace: Pace,
    val flightSeconds: Float,

    /** Sideways position where the ball bounces. */
    val bounceX: Float,

    /** Sideways position where the ball meets the bat. */
    val contactX: Float,
) {
    val bounceZ: Float
        get() = length.bounceZ

    val contactY: Float
        get() = length.contactY

    /** True when the batter is bowled if he misses. Short balls go over the stumps. */
    val hitsStumps: Boolean
        get() {
            val isLow = length != DeliveryLength.SHORT && length != DeliveryLength.BOUNCER
            return line == DeliveryLine.STUMPS && isLow
        }

    fun isCorrectSide(direction: ShotDirection): Boolean {
        return line.side == null || line.side == direction
    }
}
