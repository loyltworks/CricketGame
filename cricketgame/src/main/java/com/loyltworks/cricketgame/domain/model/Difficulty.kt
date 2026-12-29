package com.loyltworks.cricketgame.domain.model

/** How the gold ring on the pitch helps the player. */
enum class BounceMark {
    /** Visible from the release until the ball bounces. */
    FULL,

    /** Half visible at the release, and gets weaker while the ball is flying. */
    FADES,

    /** Never shown. */
    HIDDEN,
}

/**
 * The three difficulty bands. Change the numbers here to make fielders better or worse.
 *
 * Distances are in screen units. The screen is 390 units wide, and a fielder is 46 units tall.
 */
enum class Difficulty(
    val label: String,
    val bounceMark: BounceMark,

    /** A fielder only runs when the ball comes closer than this. */
    val reactionRadius: Float,

    /** How far a fielder can reach for a catch. */
    val catchRadius: Float,

    /** Running speed, in screen units per second. */
    val runSpeed: Float,

    /** A higher ball flies over the fielder. */
    val maxCatchHeight: Float,

    /** Chance (0 to 1) that a mistimed shot goes up in the air. */
    val badShotHighBallChance: Float,

    /** Chance (0 to 1) that a good shot goes up in the air. */
    val goodShotHighBallChance: Float,
) {
    EASY(
        label = "Easy",
        bounceMark = BounceMark.FULL,
        reactionRadius = 112f,
        catchRadius = 20f,
        runSpeed = 64f,
        maxCatchHeight = 54f,
        badShotHighBallChance = 0.35f,
        goodShotHighBallChance = 0f,
    ),
    MEDIUM(
        label = "Medium",
        bounceMark = BounceMark.FADES,
        reactionRadius = 138f,
        catchRadius = 26f,
        runSpeed = 94f,
        maxCatchHeight = 60f,
        badShotHighBallChance = 0.45f,
        goodShotHighBallChance = 0f,
    ),
    HARD(
        label = "Hard",
        bounceMark = BounceMark.HIDDEN,
        reactionRadius = 162f,
        catchRadius = 32f,
        runSpeed = 122f,
        maxCatchHeight = 68f,
        badShotHighBallChance = 0.55f,
        goodShotHighBallChance = 0.25f,
    ),
}
