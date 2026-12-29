package com.loyltworks.cricketgame.render

import com.loyltworks.cricketgame.domain.engine.BallPosition
import com.loyltworks.cricketgame.domain.engine.GameEvent
import com.loyltworks.cricketgame.domain.engine.ScoringCircle
import com.loyltworks.cricketgame.domain.model.ShotOutcome
import com.loyltworks.cricketgame.domain.model.Timing
import com.loyltworks.cricketgame.util.color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A small dot of dust or a spark in the world. */
class Particle {
    val position = BallPosition()
    val speed = BallPosition()
    var secondsLeft = 0f
    var totalSeconds = 1f
    var color = 0
    var size = 0f
}

/** One dot of a firework, in screen units. */
class FireworkSpark {
    var x = 0f
    var y = 0f
    var speedX = 0f
    var speedY = 0f
    var secondsLeft = 0f
    var color = 0
}

/** Counts up while an effect is playing. */
class EffectTimer(private val length: Float) {
    var seconds = 0f
        private set

    var isRunning = false
        private set

    /** 0 at the start of the effect and 1 at the end. */
    val progress: Float
        get() = seconds / length

    fun start() {
        seconds = 0f
        isRunning = true
    }

    fun stop() {
        isRunning = false
    }

    fun update(elapsedSeconds: Float) {
        if (!isRunning) {
            return
        }
        seconds += elapsedSeconds
        if (seconds >= length) {
            isRunning = false
        }
    }
}

/**
 * Keeps track of all short visual effects. It does not draw them; EffectsPainter does.
 *
 * All particles are created once and used again, so the game does not create garbage while playing.
 */
class Effects {
    private val random = Random(11)

    var isReduceMotionEnabled = false

    /** Seconds of play so far. Used for twinkling and waving. */
    var time = 0f
        private set

    // ---- Particles and ball trail ----

    val particles = Array(160) { Particle() }
    private var nextParticle = 0

    private val trailPoints = Array(16) { BallPosition() }
    private var newestTrailPoint = 0
    var trailLength = 0
        private set

    // ---- Fireworks ----

    val fireworkSparks = Array(240) { FireworkSpark() }
    private var nextSpark = 0
    private var fireworkSecondsLeft = 0f
    private var secondsToNextFirework = 0f

    // ---- Flash where the bat hits the ball ----

    val flash = EffectTimer(length = 0.45f)
    val flashPosition = BallPosition()
    var flashColor = 0
        private set
    var flashSize = 1f
        private set

    // ---- Wave in the boundary rope after a four ----

    val ropeWave = EffectTimer(length = 1.3f)
    var ropeWaveX = 0f
        private set
    var ropeWaveZ = 0f
        private set

    // ---- Pulse of a scoring circle ----

    val circlePulse = EffectTimer(length = 1f)

    /** The circle that pulses now, or null. */
    var pulsingCircle: ScoringCircle? = null
        private set

    // ---- Flying bails. They keep falling until the next ball. ----

    val bails = EffectTimer(length = Float.MAX_VALUE)

    // ---- Big and small messages such as SIX! and EARLY ----

    private val bigMessageTimer = EffectTimer(length = 1.3f)
    private val smallMessageTimer = EffectTimer(length = 0.9f)
    var message = ""
        private set

    /** Second line under the message. It is empty most of the time. */
    var smallMessage = ""
        private set
    var messageColor = GameColors.WHITE
        private set
    var isBigMessage = false
        private set
    val messageTimer: EffectTimer
        get() = if (isBigMessage) bigMessageTimer else smallMessageTimer

    // ---- Start and stop ----

    fun reset() {
        for (particle in particles) {
            particle.secondsLeft = 0f
        }
        for (spark in fireworkSparks) {
            spark.secondsLeft = 0f
        }
        clearBallEffects()
        fireworkSecondsLeft = 0f
        flash.stop()
        ropeWave.stop()
        circlePulse.stop()
        bigMessageTimer.stop()
        smallMessageTimer.stop()
    }

    private fun clearBallEffects() {
        trailLength = 0
        bails.stop()
    }

    // ---- Reactions to the game ----

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Released -> clearBallEffects()
            is GameEvent.Bounced -> onBounce(event)
            is GameEvent.Contact -> onContact(event)
            is GameEvent.CircleHit -> onCircleHit(event)
            is GameEvent.Four -> onFour(event)
            is GameEvent.Six -> onSix(event)
            is GameEvent.Bowled -> onBowled()
            is GameEvent.Caught -> onCaught(event)
            is GameEvent.Beaten -> showDotMessage("MISSED")
            is GameEvent.MatchWon -> onMatchWon(event)
            else -> Unit
        }
    }

    private fun onBounce(event: GameEvent.Bounced) {
        addParticles(
            x = event.x,
            y = 0.05f,
            z = event.z,
            count = if (isReduceMotionEnabled) 4 else 14,
            color = DUST_COLOR,
            speed = 1.4f,
            seconds = 0.45f,
            size = 0.05f,
        )
    }

    private fun onContact(event: GameEvent.Contact) {
        val runs = event.outcome.runs
        trailLength = 0

        flashPosition.set(event.x, event.y, event.z)
        flashColor = hitColor(runs)
        flashSize = when (runs) {
            6 -> 1.5f
            4 -> 1.2f
            0 -> 0.5f
            else -> 0.8f
        }
        flash.start()

        val sparkCount = when (runs) {
            6 -> 34
            4 -> 24
            0 -> 4
            else -> 12
        }
        addParticles(
            x = event.x,
            y = event.y,
            z = event.z,
            count = if (isReduceMotionEnabled) sparkCount / 5 else sparkCount,
            color = flashColor,
            speed = 3.2f,
            seconds = 0.4f,
            size = 0.035f,
        )
        showTimingMessage(event.outcome)
    }

    private fun showTimingMessage(outcome: ShotOutcome) {
        if (outcome.timing == Timing.PERFECT) {
            showMessage("PERFECT", GameColors.MINT, isBig = false)
            return
        }
        if (outcome.timing == Timing.GOOD) {
            return
        }

        // Too early, too late, or the wrong side.
        val reason = if (outcome.isCorrectSide) outcome.timing.name else "WRONG SIDE"
        val isDotBall = outcome.runs == 0 && !outcome.isHighBall
        if (isDotBall) {
            showDotMessage(reason)
        } else {
            showMessage(reason, MISTIMED_COLOR, isBig = false)
        }
    }

    /** A ball without runs: "DOT" and the reason below it. */
    private fun showDotMessage(reason: String) {
        showMessage("DOT", GameColors.WHITE, isBig = true, secondLine = reason)
    }

    private fun onCircleHit(event: GameEvent.CircleHit) {
        val circle = event.circle
        pulsingCircle = circle
        circlePulse.start()
        addParticles(
            x = circle.x,
            y = 0.2f,
            z = circle.z,
            count = if (isReduceMotionEnabled) 4 else 16,
            color = circleColor(circle.runs),
            speed = 2.6f,
            seconds = 0.6f,
            size = 0.07f,
        )
    }

    private fun onFour(event: GameEvent.Four) {
        showMessage("FOUR!", GameColors.GOLD, isBig = true)
        ropeWaveX = event.x
        ropeWaveZ = event.z
        ropeWave.start()
        addParticles(
            x = event.x,
            y = 0.3f,
            z = event.z,
            count = if (isReduceMotionEnabled) 6 else 24,
            color = GameColors.GOLD,
            speed = 6f,
            seconds = 0.8f,
            size = 0.16f,
        )
    }

    private fun onSix(event: GameEvent.Six) {
        // SIX STEP 9: show the big "SIX!" message.
        showMessage("SIX!", GameColors.GOLD_DEEP, isBig = true)
        addParticles(
            x = event.x,
            y = event.y,
            z = event.z,
            count = if (isReduceMotionEnabled) 8 else 36,
            color = GameColors.GOLD,
            speed = 9f,
            seconds = 1f,
            size = 0.2f,
        )
    }

    private fun onBowled() {
        bails.start()
        showMessage("BOWLED!", GameColors.CORAL, isBig = true)
    }

    private fun onCaught(event: GameEvent.Caught) {
        val position = event.position.label.uppercase()
        showMessage("CAUGHT!", GameColors.CORAL, isBig = true, secondLine = "AT $position")

        flashPosition.set(event.x, event.y, event.z)
        flashColor = GameColors.CORAL
        flashSize = 0.7f
        flash.start()
        addParticles(
            x = event.x,
            y = event.y,
            z = event.z,
            count = if (isReduceMotionEnabled) 3 else 14,
            color = GameColors.WHITE,
            speed = 2.4f,
            seconds = 0.5f,
            size = 0.07f,
        )
    }

    private fun onMatchWon(event: GameEvent.MatchWon) {
        val text = if (event.isChampion) "CHAMPIONS!" else "CHASED!"
        showMessage(text, GameColors.GOLD, isBig = true)

        if (event.isChampion && !isReduceMotionEnabled) {
            fireworkSecondsLeft = 4.4f
            secondsToNextFirework = 0f
        }
    }

    private fun showMessage(text: String, color: Int, isBig: Boolean, secondLine: String = "") {
        message = text
        smallMessage = secondLine
        messageColor = color
        isBigMessage = isBig
        messageTimer.start()
    }

    // ---- Ball trail ----

    /** Remembers where the ball is now. */
    fun addTrailPoint(ball: BallPosition) {
        newestTrailPoint = nextIndex(newestTrailPoint, trailPoints.size)
        trailPoints[newestTrailPoint].set(ball.x, ball.y, ball.z)
        if (trailLength < trailPoints.size) {
            trailLength++
        }
    }

    /** [age] 0 is the newest point, 1 is the one before it, and so on. */
    fun trailPoint(age: Int): BallPosition {
        var index = newestTrailPoint - age
        if (index < 0) {
            index = index + trailPoints.size
        }
        return trailPoints[index]
    }

    // ---- Update every frame ----

    fun update(seconds: Float, screenWidth: Float, horizon: Float) {
        time += seconds

        flash.update(seconds)
        ropeWave.update(seconds)
        circlePulse.update(seconds)
        bails.update(seconds)
        messageTimer.update(seconds)

        updateParticles(seconds)
        launchFireworks(seconds, screenWidth, horizon)
        updateFireworkSparks(seconds)
    }

    private fun updateParticles(seconds: Float) {
        for (particle in particles) {
            if (particle.secondsLeft <= 0f) {
                continue
            }

            val position = particle.position
            val speed = particle.speed
            particle.secondsLeft -= seconds
            speed.y -= PARTICLE_GRAVITY * seconds
            position.x += speed.x * seconds
            position.y = maxOf(position.y + speed.y * seconds, 0.02f)
            position.z += speed.z * seconds
        }
    }

    /** Sends [count] particles in random directions. */
    private fun addParticles(
        x: Float,
        y: Float,
        z: Float,
        count: Int,
        color: Int,
        speed: Float,
        seconds: Float,
        size: Float,
    ) {
        repeat(count) {
            val particle = particles[nextParticle]
            nextParticle = nextIndex(nextParticle, particles.size)

            val direction = random.nextFloat() * FULL_CIRCLE
            val particleSpeed = speed * (0.35f + 0.65f * random.nextFloat())
            val upwardSpeed = particleSpeed * (0.4f + 0.8f * random.nextFloat())

            particle.position.set(x, y, z)
            particle.speed.set(
                x = cos(direction) * particleSpeed,
                y = upwardSpeed,
                z = sin(direction) * particleSpeed * 0.5f,
            )
            particle.totalSeconds = seconds * (0.6f + 0.4f * random.nextFloat())
            particle.secondsLeft = particle.totalSeconds
            particle.color = color
            particle.size = size
        }
    }

    private fun launchFireworks(seconds: Float, screenWidth: Float, horizon: Float) {
        if (fireworkSecondsLeft <= 0f) {
            return
        }

        fireworkSecondsLeft -= seconds
        secondsToNextFirework -= seconds

        if (secondsToNextFirework <= 0f) {
            secondsToNextFirework = 0.32f
            addFirework(
                centerX = screenWidth * (0.12f + 0.76f * random.nextFloat()),
                centerY = horizon * (0.18f + 0.5f * random.nextFloat()),
                color = FIREWORK_COLORS[random.nextInt(FIREWORK_COLORS.size)],
            )
        }
    }

    /** A ring of sparks. Every second spark is slower, which makes an inner ring. */
    private fun addFirework(centerX: Float, centerY: Float, color: Int) {
        val sparkCount = 34
        for (index in 0 until sparkCount) {
            val spark = fireworkSparks[nextSpark]
            nextSpark = nextIndex(nextSpark, fireworkSparks.size)

            val direction = FULL_CIRCLE * index / sparkCount
            val speed = if (index % 2 == 0) 78f else 46f
            spark.x = centerX
            spark.y = centerY
            spark.speedX = cos(direction) * speed
            spark.speedY = sin(direction) * speed
            spark.secondsLeft = FIREWORK_SECONDS
            spark.color = color
        }
    }

    private fun updateFireworkSparks(seconds: Float) {
        val slowDown = 1f - 1.4f * seconds
        for (spark in fireworkSparks) {
            if (spark.secondsLeft <= 0f) {
                continue
            }

            spark.secondsLeft -= seconds
            spark.speedX *= slowDown
            spark.speedY = spark.speedY * slowDown + 34f * seconds
            spark.x += spark.speedX * seconds
            spark.y += spark.speedY * seconds
        }
    }

    companion object {
        const val FIREWORK_SECONDS = 1.1f

        private const val FULL_CIRCLE = 2f * PI.toFloat()
        private const val PARTICLE_GRAVITY = 6f

        private val DUST_COLOR = color(0xFFE2C08D)
        private val MISTIMED_COLOR = color(0xFFFCA5A5)
        private val FIREWORK_COLORS = intArrayOf(
            GameColors.GOLD,
            GameColors.CYAN_BRIGHT,
            GameColors.MINT,
            color(0xFFF472B6),
            GameColors.WHITE,
        )

        /** Colour of the painted 1, 2 and 3 circles. */
        fun circleColor(runs: Int): Int {
            return when (runs) {
                1 -> GameColors.WHITE
                2 -> GameColors.CYAN_BRIGHT
                else -> GameColors.GOLD
            }
        }

        /** Colour of the flash and the ball trail after a hit. */
        fun hitColor(runs: Int): Int {
            return when (runs) {
                6 -> GameColors.GOLD_DEEP
                4 -> GameColors.GOLD
                else -> GameColors.CYAN_BRIGHT
            }
        }
    }
}

/** Goes to the next place in a list. After the last place it starts again from 0. */
private fun nextIndex(index: Int, size: Int): Int {
    val next = index + 1
    if (next >= size) {
        return 0
    }
    return next
}
