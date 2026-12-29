package com.loyltworks.cricketgame.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "cricket_progress")

object GameKeys {
    val UNLOCKED_TIER = intPreferencesKey("cricket_unlocked_tier")
    val TOTAL_FOURS = intPreferencesKey("cricket_total_fours")
    val TOTAL_SIXES = intPreferencesKey("cricket_total_sixes")
    val TOTAL_CAUGHT = intPreferencesKey("cricket_total_caught")
    val TOTAL_BOWLED = intPreferencesKey("cricket_total_bowled")
    val WIN_STREAK = intPreferencesKey("cricket_win_streak")
    val ACHIEVEMENTS = stringSetPreferencesKey("cricket_achievements")
    val SOUND = booleanPreferencesKey("cricket_sound_enabled")
    val HAPTICS = booleanPreferencesKey("cricket_haptics_enabled")
    val REDUCE_MOTION = booleanPreferencesKey("cricket_reduce_motion")
}
