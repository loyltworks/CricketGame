package com.loyltworks.cricketgame.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.loyltworks.cricketgame.domain.engine.ProgressRules
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.GameProgress
import com.loyltworks.cricketgame.domain.model.GameSettings
import com.loyltworks.cricketgame.domain.model.MatchResult
import com.loyltworks.cricketgame.util.limit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/** The only place that reads or writes stored progress and settings. Everything stays on device. */
class GameProgressRepository(context: Context) {
    private val store = context.applicationContext.gameDataStore

    private val preferences: Flow<Preferences> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val progress: Flow<GameProgress> = preferences
        .map { prefs -> readProgress(prefs) }
        .distinctUntilChanged()

    val settings: Flow<GameSettings> = preferences.map { prefs ->
        GameSettings(
            isSoundEnabled = prefs[GameKeys.SOUND] ?: true,
            isHapticsEnabled = prefs[GameKeys.HAPTICS] ?: true,
            isReduceMotionEnabled = prefs[GameKeys.REDUCE_MOTION] ?: false,
        )
    }.distinctUntilChanged()

    /** WIN STEP 4: save the match on the phone. Returns the new achievements. */
    suspend fun saveMatch(result: MatchResult): List<Achievement> {
        var newAchievements = emptyList<Achievement>()
        store.edit { prefs ->
            val update = ProgressRules.apply(readProgress(prefs), result)
            newAchievements = update.newAchievements
            prefs[GameKeys.UNLOCKED_TIER] = update.progress.unlockedTier
            prefs[GameKeys.TOTAL_FOURS] = update.progress.totalFours
            prefs[GameKeys.TOTAL_SIXES] = update.progress.totalSixes
            prefs[GameKeys.TOTAL_CAUGHT] = update.progress.totalCaught
            prefs[GameKeys.TOTAL_BOWLED] = update.progress.totalBowled
            prefs[GameKeys.WIN_STREAK] = update.progress.winStreak
            prefs[GameKeys.ACHIEVEMENTS] = update.progress.achievements
        }
        return newAchievements
    }

    suspend fun setSound(enabled: Boolean) {
        store.edit { prefs ->
            prefs[GameKeys.SOUND] = enabled
        }
    }

    suspend fun setHaptics(enabled: Boolean) {
        store.edit { prefs ->
            prefs[GameKeys.HAPTICS] = enabled
        }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        store.edit { prefs ->
            prefs[GameKeys.REDUCE_MOTION] = enabled
        }
    }

    /** The value after ?: is used when nothing was saved yet. */
    private fun readProgress(prefs: Preferences): GameProgress {
        val savedTier = prefs[GameKeys.UNLOCKED_TIER] ?: 1
        return GameProgress(
            unlockedTier = limit(savedTier, 1, Tiers.COUNT),
            totalFours = prefs[GameKeys.TOTAL_FOURS] ?: 0,
            totalSixes = prefs[GameKeys.TOTAL_SIXES] ?: 0,
            totalCaught = prefs[GameKeys.TOTAL_CAUGHT] ?: 0,
            totalBowled = prefs[GameKeys.TOTAL_BOWLED] ?: 0,
            winStreak = prefs[GameKeys.WIN_STREAK] ?: 0,
            achievements = prefs[GameKeys.ACHIEVEMENTS] ?: emptySet(),
        )
    }
}
