package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Difficulty
import com.loyltworks.cricketgame.domain.model.FieldPosition
import com.loyltworks.cricketgame.domain.model.MatchConfig
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.util.limit

enum class StadiumEnvironment(val label: String) {
    LOCAL_GROUND("Local Ground"),
    AFTERNOON("Afternoon Stadium"),
    SUNSET("Golden Sunset"),
    FLOODLIT("Floodlit Night Stadium"),
    CHAMPIONSHIP("Championship Arena"),
}

object Tiers {
    const val COUNT = 10
    const val BALLS = 12
    const val WICKETS = 3
    const val PRACTICE_BALLS = 6
    const val PRACTICE_TARGET = 14

    private val easyField = listOf(
        FieldPosition.MID_OFF,
        FieldPosition.MID_ON,
        FieldPosition.SQUARE_LEG,
        FieldPosition.COVER,
    )

    private val mediumField = listOf(
        FieldPosition.COVER,
        FieldPosition.POINT,
        FieldPosition.MID_OFF,
        FieldPosition.MID_ON,
        FieldPosition.MID_WICKET,
        FieldPosition.SQUARE_LEG,
    )

    private val hardField = listOf(
        FieldPosition.POINT,
        FieldPosition.COVER,
        FieldPosition.MID_OFF,
        FieldPosition.MID_ON,
        FieldPosition.MID_WICKET,
        FieldPosition.LONG_OFF,
        FieldPosition.LONG_ON,
        FieldPosition.DEEP_MID_WICKET,
        FieldPosition.DEEP_SQUARE_LEG,
    )

    /** Runs needed to win. */
    fun target(tier: Int): Int {
        return when (tier) {
            1 -> 12
            2 -> 16
            3 -> 18
            4 -> 22
            5 -> 24
            6 -> 28
            7 -> 30
            8 -> 33
            9 -> 38
            else -> 42
        }
    }

    /** 1 is the normal speed. A bigger number is faster. */
    fun ballSpeed(tier: Int): Float {
        return when (tier) {
            1 -> 0.88f
            2 -> 0.92f
            3 -> 0.97f
            4 -> 1.04f
            5 -> 1.09f
            6 -> 1.14f
            7 -> 1.19f
            8 -> 1.24f
            9 -> 1.29f
            else -> 1.34f
        }
    }

    fun difficulty(tier: Int): Difficulty {
        return when {
            tier <= 3 -> Difficulty.EASY
            tier <= 7 -> Difficulty.MEDIUM
            else -> Difficulty.HARD
        }
    }

    /** The fielders of a tier: 4 on Easy, 6 or 7 on Medium and 9 on Hard. */
    fun fielders(tier: Int): List<FieldPosition> {
        return when (difficulty(tier)) {
            Difficulty.EASY -> easyField
            Difficulty.MEDIUM -> when (tier) {
                6 -> mediumField + FieldPosition.LONG_ON
                7 -> mediumField + FieldPosition.DEEP_MID_WICKET
                else -> mediumField
            }
            Difficulty.HARD -> hardField
        }
    }

    /** Every two tiers have their own stadium. */
    fun environment(tier: Int): StadiumEnvironment {
        return when (tier) {
            1, 2 -> StadiumEnvironment.LOCAL_GROUND
            3, 4 -> StadiumEnvironment.AFTERNOON
            5, 6 -> StadiumEnvironment.SUNSET
            7, 8 -> StadiumEnvironment.FLOODLIT
            else -> StadiumEnvironment.CHAMPIONSHIP
        }
    }

    fun bowling(tier: Int): String {
        return when (environment(tier)) {
            StadiumEnvironment.LOCAL_GROUND -> "Medium pace, good and full length"
            StadiumEnvironment.AFTERNOON -> "Medium pace with slower balls"
            StadiumEnvironment.SUNSET -> "Fast, spin and short balls"
            StadiumEnvironment.FLOODLIT -> "Fast, bouncers and yorkers"
            StadiumEnvironment.CHAMPIONSHIP -> "Full arsenal, tightest timing"
        }
    }

    fun match(tier: Int, seed: Long): MatchConfig {
        val safeTier = limit(tier, 1, COUNT)
        return MatchConfig(
            mode = MatchMode.TIER,
            tier = safeTier,
            target = target(safeTier),
            balls = BALLS,
            wickets = WICKETS,
            seed = seed,
        )
    }

    /** A short over that does not change saved progress. */
    fun practice(tier: Int, seed: Long, focus: ShotDirection? = null): MatchConfig {
        return MatchConfig(
            mode = MatchMode.PRACTICE,
            tier = limit(tier, 1, COUNT),
            target = PRACTICE_TARGET,
            balls = PRACTICE_BALLS,
            wickets = WICKETS,
            seed = seed,
            focus = focus,
        )
    }
}
