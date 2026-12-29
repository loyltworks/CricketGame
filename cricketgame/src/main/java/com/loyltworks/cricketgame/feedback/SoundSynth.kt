package com.loyltworks.cricketgame.feedback

import com.loyltworks.cricketgame.util.limit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class Sound {
    BAT,
    BIG_HIT,
    BOUNCE,
    STUMPS,
    CATCH,
    CIRCLE,
    CHEER,
    ROAR,
    GROAN,
    WIN,
}

/**
 * Creates every sound effect with maths, so the app needs no audio files.
 *
 * A sound is a list of samples between -1 and 1. We use two building blocks:
 *  - tone: a smooth wave, which sounds like a note
 *  - noise: random values, which sound like a click or a crowd
 */
object SoundSynth {
    /** Samples per second. */
    const val SAMPLE_RATE = 22_050

    /** Notes of the winning tune, in hertz. */
    private val WIN_NOTES = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)

    fun create(sound: Sound): ShortArray {
        return when (sound) {
            Sound.BAT -> batSound()
            Sound.BIG_HIT -> bigHitSound()
            Sound.BOUNCE -> bounceSound()
            Sound.STUMPS -> stumpsSound()
            Sound.CATCH -> catchSound()
            Sound.CIRCLE -> circleSound()
            Sound.CHEER -> crowdSound(seconds = 1.5f, volume = 0.42f, brightness = 1f)
            Sound.ROAR -> crowdSound(seconds = 2.3f, volume = 0.62f, brightness = 1.15f)
            Sound.GROAN -> crowdSound(seconds = 1.1f, volume = 0.3f, brightness = 0.5f)
            Sound.WIN -> winSound()
        }
    }

    // ---- The sounds ----

    private fun batSound(): ShortArray {
        return createSamples(seconds = 0.16f) { time, noise ->
            val click = noise * fade(time, speed = 90f) * 0.7f
            val wood = tone(time, hertz = 640f) * fade(time, speed = 48f) * 0.6f
            click + wood
        }
    }

    private fun bigHitSound(): ShortArray {
        return createSamples(seconds = 0.28f) { time, noise ->
            val click = noise * fade(time, speed = 70f) * 0.8f
            val wood = tone(time, hertz = 520f) * fade(time, speed = 34f) * 0.6f
            val thump = tone(time, hertz = 170f) * fade(time, speed = 20f) * 0.5f
            click + wood + thump
        }
    }

    private fun bounceSound(): ShortArray {
        return createSamples(seconds = 0.12f) { time, noise ->
            val fallingPitch = 130f - time * 300f
            val thud = tone(time, fallingPitch) * fade(time, speed = 38f) * 0.6f
            val dust = noise * fade(time, speed = 110f) * 0.2f
            thud + dust
        }
    }

    /** Three quick wooden knocks, each one lower than the last. */
    private fun stumpsSound(): ShortArray {
        return createSamples(seconds = 0.5f) { time, noise ->
            var sample = 0f
            for (knock in 0..2) {
                val knockTime = time - knock * 0.07f
                if (knockTime >= 0f) {
                    val wood = tone(knockTime, hertz = 880f - knock * 170f) * 0.45f
                    val click = noise * 0.35f
                    sample += (wood + click) * fade(knockTime, speed = 42f)
                }
            }
            sample
        }
    }

    /** The soft slap of a ball in two hands. */
    private fun catchSound(): ShortArray {
        return createSamples(seconds = 0.18f) { time, noise ->
            val slap = noise * fade(time, speed = 55f) * 0.7f
            val thud = tone(time, hertz = 210f) * fade(time, speed = 30f) * 0.5f
            slap + thud
        }
    }

    /** Two rising notes. */
    private fun circleSound(): ShortArray {
        return createSamples(seconds = 0.32f) { time, _ ->
            var sample = tone(time, hertz = 880f)
            if (time > 0.08f) {
                sample += tone(time, hertz = 1320f)
            }
            sample * fade(time, speed = 11f) * 0.28f
        }
    }

    private fun winSound(): ShortArray {
        return createSamples(seconds = 1.3f) { time, _ ->
            var sample = 0f
            for (index in WIN_NOTES.indices) {
                val noteTime = time - index * 0.14f
                if (noteTime >= 0f) {
                    val note = tone(noteTime, WIN_NOTES[index])
                    val higherNote = tone(noteTime, WIN_NOTES[index] * 2f) * 0.4f
                    sample += (note + higherNote) * fade(noteTime, speed = 4.2f) * 0.22f
                }
            }
            sample
        }
    }

    /** Softened noise that gets louder and then fades away sounds like a crowd. */
    private fun crowdSound(seconds: Float, volume: Float, brightness: Float): ShortArray {
        var softNoise = 0f
        var verySoftNoise = 0f
        return createSamples(seconds) { time, noise ->
            softNoise += (noise - softNoise) * 0.22f * brightness
            verySoftNoise += (softNoise - verySoftNoise) * 0.05f
            val voices = (softNoise - verySoftNoise) * 2.6f

            val fadeIn = minOf(time / 0.18f, 1f)
            val fadeOut = limit((seconds - time) / (seconds * 0.6f), 0f, 1f)
            val wobble = 0.85f + 0.15f * tone(time, hertz = 7f)
            voices * volume * fadeIn * fadeOut * wobble
        }
    }

    // ---- Building blocks ----

    private fun tone(time: Float, hertz: Float): Float {
        return sin(2f * PI.toFloat() * hertz * time)
    }

    /** Starts at 1 and falls towards 0. A higher [speed] makes a shorter sound. */
    private fun fade(time: Float, speed: Float): Float {
        return exp(-time * speed)
    }

    /** Calls [wave] once for every sample, with the time and a random noise value. */
    private fun createSamples(
        seconds: Float,
        wave: (time: Float, noise: Float) -> Float,
    ): ShortArray {
        val random = Random(5)
        val sampleCount = (seconds * SAMPLE_RATE).toInt()
        return ShortArray(sampleCount) { index ->
            val time = index / SAMPLE_RATE.toFloat()
            val noise = random.nextFloat() * 2f - 1f
            val sample = limit(wave(time, noise), -1f, 1f)
            (sample * 30_000f).toInt().toShort()
        }
    }
}
