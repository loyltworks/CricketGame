package com.loyltworks.cricketgame.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.HapticFeedbackConstants
import android.view.View
import com.loyltworks.cricketgame.domain.engine.GameEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

/** Plays the sounds and the vibration of the game. */
class GameFeedback(
    context: Context,
    scope: CoroutineScope,
    private val view: View,
) {
    // The two switches in the settings.
    var isSoundEnabled = true
    var isHapticsEnabled = true

    private val soundPool = createSoundPool()

    /** The SoundPool id of every sound. Zero means that the sound is not loaded yet. */
    @Volatile
    private var soundIds = IntArray(Sound.entries.size)

    @Volatile
    private var isReleased = false

    init {
        val folder = File(context.cacheDir, "sounds")
        scope.launch(Dispatchers.IO) {
            loadSounds(folder)
        }
    }

    // ---- Load ----

    private fun createSoundPool(): SoundPool {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        return SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(attributes)
            .build()
    }

    /** Creates every sound, saves it as a file and loads the file. */
    private fun loadSounds(folder: File) {
        try {
            folder.mkdirs()
            val newIds = IntArray(Sound.entries.size)
            for (sound in Sound.entries) {
                if (isReleased) {
                    return
                }
                newIds[sound.ordinal] = loadSound(sound, folder)
            }
            soundIds = newIds
        } catch (_: IOException) {
            // There is no free space on the phone. The game still works, but without sound.
        }
    }

    private fun loadSound(sound: Sound, folder: File): Int {
        val fileName = sound.name.lowercase() + ".wav"
        val file = File(folder, fileName)
        val samples = SoundSynth.create(sound)
        WavWriter.write(samples, SoundSynth.SAMPLE_RATE, file)
        return soundPool.load(file.path, 1)
    }

    /** Call this when the Activity is destroyed. */
    fun release() {
        isReleased = true
        soundPool.release()
    }

    // ---- React to the game ----

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Bounced -> play(Sound.BOUNCE, 0.6f)
            is GameEvent.Contact -> onContact(event.outcome.runs)
            is GameEvent.CircleHit -> play(Sound.CIRCLE, 0.8f)
            is GameEvent.Four -> play(Sound.CHEER, 0.9f)
            is GameEvent.Six -> play(Sound.ROAR, 1f)
            is GameEvent.Bowled -> onWicket(Sound.STUMPS)
            is GameEvent.Caught -> onWicket(Sound.CATCH)
            is GameEvent.MatchWon -> play(Sound.WIN, 1f)
            is GameEvent.MatchLost -> play(Sound.GROAN, 0.9f)
            else -> Unit
        }
    }

    private fun onContact(runs: Int) {
        val isBoundary = runs >= 4
        if (isBoundary) {
            play(Sound.BIG_HIT, 1f)
            strongVibration()
        } else {
            play(Sound.BAT, 1f)
            lightVibration()
        }
    }

    private fun onWicket(wicketSound: Sound) {
        play(wicketSound, 1f)
        play(Sound.GROAN, 0.8f)
        strongVibration()
    }

    // ---- Play ----

    private fun play(sound: Sound, volume: Float) {
        val id = soundIds[sound.ordinal]
        val isLoaded = id != 0
        if (isSoundEnabled && isLoaded) {
            // Left volume, right volume, priority, loop (0 = no) and speed (1 = normal).
            soundPool.play(id, volume, volume, 1, 0, 1f)
        }
    }

    private fun strongVibration() {
        if (isHapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    private fun lightVibration() {
        if (isHapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }
}
