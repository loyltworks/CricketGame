package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.GameProgress
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.MatchResult

/** The new progress after a match, and the achievements that the player has just unlocked. */
data class ProgressUpdate(
    val progress: GameProgress,
    val newAchievements: List<Achievement>,
)

/** Decides how one finished match changes the saved progress. */
object ProgressRules {
    private const val FOURS_FOR_ACHIEVEMENT = 25
    private const val SIXES_FOR_ACHIEVEMENT = 20
    private const val WINS_IN_A_ROW = 5
    private const val RUNS_FROM_LAST_TWO_BALLS = 12

    fun apply(old: GameProgress, result: MatchResult): ProgressUpdate {
        // Practice does not change anything.
        if (result.config.mode == MatchMode.PRACTICE) {
            return ProgressUpdate(old, emptyList())
        }

        // Step 1: add the numbers of this match.
        val updated = old.copy(
            unlockedTier = unlockedTier(old, result),
            totalFours = old.totalFours + result.fours,
            totalSixes = old.totalSixes + result.sixes,
            totalCaught = old.totalCaught + result.caughtCount,
            totalBowled = old.totalBowled + result.bowledCount,
            winStreak = if (result.isWon) old.winStreak + 1 else 0,
        )

        // Step 2: find the achievements that the player did not have before.
        val newAchievements = Achievement.entries.filter { achievement ->
            val isNew = achievement.id !in old.achievements
            isNew && isEarned(achievement, updated, result)
        }

        // Step 3: add them to the saved achievements.
        val newIds = newAchievements.map { achievement -> achievement.id }
        val finalProgress = updated.copy(achievements = old.achievements + newIds)
        return ProgressUpdate(finalProgress, newAchievements)
    }

    /** WIN STEP 5: a win opens the next tier. Returns the highest tier that is open. */
    private fun unlockedTier(old: GameProgress, result: MatchResult): Int {
        if (!result.isWon) {
            return old.unlockedTier
        }

        val nextTier = result.config.tier + 1

        // There is no tier after the last tier.
        if (nextTier > Tiers.COUNT) {
            return Tiers.COUNT
        }

        // The player won an old tier again. The next tier is already open.
        if (nextTier <= old.unlockedTier) {
            return old.unlockedTier
        }
        return nextTier
    }

    private fun isEarned(
        achievement: Achievement,
        progress: GameProgress,
        result: MatchResult,
    ): Boolean {
        val usedAllBalls = result.ballsUsed == result.config.balls
        return when (achievement) {
            Achievement.FIRST_BLOOD -> result.isWon
            Achievement.BOUNDARY_KING -> progress.totalFours >= FOURS_FOR_ACHIEVEMENT
            Achievement.SIX_MACHINE -> progress.totalSixes >= SIXES_FOR_ACHIEVEMENT
            Achievement.MR_CONSISTENT -> progress.winStreak >= WINS_IN_A_ROW
            Achievement.FINISHER -> result.isWon && usedAllBalls
            Achievement.UNTOUCHABLE -> result.isWon && result.wicketsLost == 0
            Achievement.COMEBACK_KING -> {
                usedAllBalls && result.lastTwoBallsRuns >= RUNS_FROM_LAST_TWO_BALLS
            }
            // Tiers open one by one, so a win in the last tier means that all are complete.
            Achievement.WORLD_CHAMPION -> result.isWon && result.config.tier == Tiers.COUNT
        }
    }
}
