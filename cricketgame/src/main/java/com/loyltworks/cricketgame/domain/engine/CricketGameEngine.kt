package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.BallRecord
import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.MatchConfig
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.MatchPhase
import com.loyltworks.cricketgame.domain.model.MatchResult
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.domain.model.ShotOutcome
import com.loyltworks.cricketgame.domain.model.ShotType
import com.loyltworks.cricketgame.domain.model.Timing
import com.loyltworks.cricketgame.util.limit
import kotlin.math.hypot
import kotlin.random.Random

/**
 * The brain of the game. It plays one match, ball by ball.
 *
 * This class does not draw anything and does not create any layout.
 *
 * HOW TO USE IT
 *  1. Call advance() in every frame. It moves the match forward.
 *  2. Call playShot() when the player swipes to LEG or OFF.
 *  3. Call pollEvent() to find out what has happened, for sounds and effects.
 *
 * EVERY BALL HAS 4 PHASES
 *  1. READY        The bowler stands and waits.
 *  2. RUN_UP       The bowler runs.
 *  3. FLIGHT       The ball flies to the batter. The player can swipe now.
 *  4. BALL_RESULT  We see what happened. Then the next ball starts with phase 1.
 *
 * AFTER THE LAST BALL
 *  5. CELEBRATION  A short moment for "CHASED!" or the fireworks.
 *  6. FINISHED     The match is over.
 *
 * OTHER FILES
 *  GameTiming    All the timing numbers.
 *  ScoreKeeper   Runs, wickets and balls.
 *  CurrentBall   Everything about the ball that is played now.
 *  ShotRules  Decides how many runs a swipe gives.
 *  GamePhysics   How the ball moves.
 *  FieldingTeam  How the fielders run and catch.
 */
class CricketGameEngine(val config: MatchConfig) {

    // ---- Helpers ------------------------------------------------------------------------------

    private val deliveryGenerator = DeliveryGenerator(config)
    private val scoreKeeper = ScoreKeeper(config)
    private val fieldingTeam = FieldingTeam(
        positions = Tiers.fielders(config.tier),
        difficulty = Tiers.difficulty(config.tier),
    )

    /** Decides which shots go up in the air, and where they come down. */
    private val shotRandom = Random(config.seed + 1)

    /** Things that have happened, but were not collected with pollEvent() yet. */
    private val events = ArrayDeque<GameEvent>()

    // ---- State of the match -------------------------------------------------------------------

    private var currentBall = CurrentBall(deliveryGenerator.next())

    var phase = MatchPhase.READY
        private set

    /** Seconds since the current phase started. */
    var phaseTime = 0f
        private set

    /** Seconds since the match started. */
    var clock = 0f
        private set

    /** Goes up by one when the scoreboard must be drawn again. */
    var scoreboardVersion = 0
        private set

    /** Time that has passed, but was not calculated yet. */
    private var unusedTime = 0f

    // ---- Values for the screen ----------------------------------------------------------------

    val score: Int
        get() = scoreKeeper.score

    val wicketsLost: Int
        get() = scoreKeeper.wicketsLost

    val wicketsLeft: Int
        get() = scoreKeeper.wicketsLeft()

    val runsNeeded: Int
        get() = scoreKeeper.runsNeeded()

    val balls: List<BallRecord>
        get() = scoreKeeper.finishedBalls

    val ballsUsed: Int
        get() = scoreKeeper.finishedBalls.size

    val ballsLeft: Int
        get() = scoreKeeper.ballsLeft()

    val isWon: Boolean
        get() = scoreKeeper.isTargetReached()

    val isFinished: Boolean
        get() = phase == MatchPhase.FINISHED

    val fielders: List<Fielder>
        get() = fieldingTeam.fielders

    val delivery: Delivery
        get() = currentBall.delivery

    val ball: BallPosition
        get() = currentBall.position

    val isBallVisible: Boolean
        get() = currentBall.isVisible

    val shot: ShotType?
        get() = currentBall.shot

    val outcome: ShotOutcome?
        get() = currentBall.outcome

    val swingTime: Float
        get() = currentBall.swingTime

    val hitTime: Float
        get() = currentBall.hitTime

    /** 0 when the result of the ball starts and 1 when it ends. The camera uses it. */
    val resultProgress: Float
        get() {
            if (phase != MatchPhase.BALL_RESULT) {
                return 0f
            }
            return phaseTime / currentBall.resultSeconds
        }

    /** The summary of the match, for the result screen and the statistics. */
    fun result(): MatchResult {
        return MatchResult.from(config, scoreKeeper.finishedBalls)
    }

    /** Returns the next thing that has happened, or null when there is nothing new. */
    fun pollEvent(): GameEvent? {
        return events.removeFirstOrNull()
    }

    // ---- The player swipes --------------------------------------------------------------------

    /**
     * SIX STEP 4: check how good the swipe was. Returns true when the shot was accepted.
     *
     * [secondsSinceFrame] is the time between the last frame and the touch. It makes the timing
     * exact.
     */
    fun playShot(direction: ShotDirection, secondsSinceFrame: Float = 0f): Boolean {
        if (!canPlayShot()) {
            return false
        }

        // How far was the ball when the player swiped? 0 is the bowler and 1 is the bat.
        val swipeTime = phaseTime + limit(secondsSinceFrame, -0.05f, 0.05f)
        val ballProgress = swipeTime / delivery.flightSeconds

        // Example: perfect moment 0.92, your swipe 0.94, so swipeError is 0.02 (a little late).
        val swipeError = ballProgress - ShotRules.PERFECT_MOMENT

        val outcome = ShotRules.decideResult(
            delivery = delivery,
            direction = direction,
            swipeError = swipeError,
            tier = config.tier,
            luck = shotRandom.nextFloat(),
        )

        // Remember the result. The runs are added later, when the ball crosses the rope.
        currentBall.shot = outcome.shot
        currentBall.outcome = outcome
        currentBall.swingTime = 0f
        events.add(GameEvent.Swung(direction))
        return true
    }

    private fun canPlayShot(): Boolean {
        // The ball must be flying.
        if (phase != MatchPhase.FLIGHT) {
            return false
        }

        // Only one shot for every ball.
        if (currentBall.shot != null) {
            return false
        }

        // A swipe right after the release is probably an accident, so we ignore it.
        val earliestSwipe = delivery.flightSeconds * GameTiming.IGNORED_PART_OF_FLIGHT
        return phaseTime >= earliestSwipe
    }

    // ---- Time ---------------------------------------------------------------------------------

    /**
     * Moves the match forward. Call it in every frame with the time since the last frame.
     *
     * The time is cut into small equal steps. So the game is the same on slow and fast phones.
     */
    fun advance(elapsedSeconds: Float) {
        unusedTime = unusedTime + limit(elapsedSeconds, 0f, GameTiming.MAX_FRAME)

        while (unusedTime >= GameTiming.STEP && !isFinished) {
            unusedTime = unusedTime - GameTiming.STEP
            updateTimers()
            updatePhase()
        }
    }

    private fun updateTimers() {
        clock = clock + GameTiming.STEP
        phaseTime = phaseTime + GameTiming.STEP

        val isSwinging = currentBall.swingTime >= 0f
        if (isSwinging) {
            currentBall.swingTime = currentBall.swingTime + GameTiming.STEP
        }
    }

    private fun updatePhase() {
        when (phase) {
            MatchPhase.READY -> updateReady()
            MatchPhase.RUN_UP -> updateRunUp()
            MatchPhase.FLIGHT -> updateFlight()
            MatchPhase.BALL_RESULT -> updateBallResult()
            MatchPhase.CELEBRATION -> updateCelebration()
            MatchPhase.FINISHED -> Unit
        }
    }

    private fun startPhase(newPhase: MatchPhase) {
        phase = newPhase
        phaseTime = 0f
    }

    // ---- Phase 1: the bowler waits ------------------------------------------------------------

    private fun updateReady() {
        fieldingTeam.returnToPositions(GameTiming.STEP)

        if (phaseTime >= GameTiming.WAIT_SECONDS) {
            startPhase(MatchPhase.RUN_UP)
        }
    }

    // ---- Phase 2: the bowler runs -------------------------------------------------------------

    private fun updateRunUp() {
        fieldingTeam.returnToPositions(GameTiming.STEP)

        if (phaseTime >= GameTiming.RUN_UP_SECONDS) {
            releaseBall()
        }
    }

    private fun releaseBall() {
        currentBall.isVisible = true
        fieldingTeam.takePositions()
        startPhase(MatchPhase.FLIGHT)
        events.add(GameEvent.Released)
    }

    // ---- Phase 3: the ball flies to the batter ------------------------------------------------

    private fun updateFlight() {
        moveBowledBall()
        checkBounce()

        if (willBatHitBall()) {
            if (isBallAtBat()) {
                hitBall()
            }
        } else {
            if (isBallAtStumps()) {
                missBall()
            }
        }
    }

    private fun moveBowledBall() {
        var flightTime = phaseTime
        if (willBatHitBall()) {
            // After a late swipe, the ball waits at the bat. So the bat really touches it.
            flightTime = minOf(phaseTime, delivery.flightSeconds)
        }
        GamePhysics.deliveryPosition(delivery, flightTime, ball)
    }

    private fun checkBounce() {
        if (currentBall.hasBounced) {
            return
        }
        if (phaseTime >= GamePhysics.bounceTime(delivery)) {
            currentBall.hasBounced = true
            events.add(GameEvent.Bounced(delivery.bounceX, delivery.bounceZ))
        }
    }

    /** False when the player has not swiped yet, or swiped much too early or too late. */
    private fun willBatHitBall(): Boolean {
        val outcome = currentBall.outcome
        if (outcome == null) {
            return false
        }
        return outcome.timing != Timing.MISS
    }

    /** Both the ball and the bat must be there. */
    private fun isBallAtBat(): Boolean {
        val hasBallArrived = phaseTime >= delivery.flightSeconds
        val hasBatArrived = currentBall.swingTime >= GameTiming.SWING_TO_CONTACT
        return hasBallArrived && hasBatArrived
    }

    private fun isBallAtStumps(): Boolean {
        val arrivalTime = GamePhysics.stumpsTime(delivery)
        return phaseTime >= arrivalTime
    }

    /** SIX STEP 6: the bat hits the ball, and the ball starts to fly over the field. */
    private fun hitBall() {
        val outcome = currentBall.outcome
        if (outcome == null) {
            return
        }
        val path = GamePhysics.createHitPath(outcome, ball, shotRandom)

        currentBall.hitPath = path
        currentBall.hitTime = 0f
        currentBall.resultSeconds = resultSecondsAfterHit(outcome)
        fieldingTeam.chooseRunner(path)

        events.add(GameEvent.Contact(outcome, ball.x, ball.y, ball.z))
        startPhase(MatchPhase.BALL_RESULT)


        if (isMistimed(outcome) && !outcome.isHighBall) {
            countBall(outcome)
        }
    }

    private fun resultSecondsAfterHit(outcome: ShotOutcome): Float {
        if (outcome.runs == 6) {
            return GameTiming.SIX_SECONDS
        }
        if (outcome.runs == 4) {
            return GameTiming.FOUR_SECONDS
        }
        if (outcome.isHighBall) {
            return GameTiming.HIGH_BALL_SECONDS
        }
        if (outcome.runs == 0) {
            return GameTiming.NO_RUN_SECONDS
        }
        return GameTiming.RUNS_SECONDS
    }

    private fun missBall() {
        var outcome = currentBall.outcome
        if (outcome == null) {
            // The player did not swipe at all.
            outcome = ShotRules.miss(delivery, shot = null)
            currentBall.outcome = outcome
        }

        currentBall.flightTimeWhenMissed = phaseTime
        countBall(outcome)

        if (outcome.isBowled) {
            currentBall.isVisible = false
            currentBall.resultSeconds = GameTiming.WICKET_SECONDS
            events.add(GameEvent.Bowled)
        } else {
            currentBall.resultSeconds = GameTiming.NO_RUN_SECONDS
            events.add(GameEvent.Beaten)
        }
        startPhase(MatchPhase.BALL_RESULT)
    }

    private fun isMistimed(outcome: ShotOutcome): Boolean {
        return outcome.timing == Timing.EARLY || outcome.timing == Timing.LATE
    }

    // ---- Phase 4: the result of the ball ------------------------------------------------------

    private fun updateBallResult() {
        moveBallAfterResult()

        if (phaseTime >= currentBall.resultSeconds) {
            finishBall()
        }
    }

    private fun moveBallAfterResult() {
        val outcome = currentBall.outcome
        if (outcome == null) {
            return
        }
        val path = currentBall.hitPath

        if (outcome.isCaught) {
            moveCaughtBall()
        } else if (path != null) {
            moveHitBall(path)
        } else if (currentBall.isVisible) {
            moveMissedBall()
        }
    }

    /** The ball stays in the hands of the fielder. */
    private fun moveCaughtBall() {
        fieldingTeam.celebrateCatch(GameTiming.STEP)

        val catcher = fieldingTeam.catcher
        if (catcher != null) {
            ball.set(catcher.x, HANDS_HEIGHT, catcher.z)
        }
    }

    /** The ball flies past the stumps until we cannot see it any more. */
    private fun moveMissedBall() {
        val flightTime = currentBall.flightTimeWhenMissed + phaseTime
        GamePhysics.deliveryPosition(delivery, flightTime, ball)

        if (ball.z <= Field.PASSED_Z) {
            currentBall.isVisible = false
        }
    }

    /** The ball moves over the field, and the fielders run after it. */
    private fun moveHitBall(path: HitPath) {
        currentBall.hitTime = currentBall.hitTime + GameTiming.STEP
        path.positionAt(hitTime, ball)
        fieldingTeam.chaseBall(ball, hitTime, GameTiming.STEP)

        if (currentBall.isCounted) {
            return
        }

        val catcher = fieldingTeam.findCatch(path, hitTime, ball)
        if (catcher != null) {
            catchBall(catcher)
        } else {
            checkRuns(path)
        }
    }

    /** The batter is out, and the shot gives no runs. */
    private fun catchBall(catcher: Fielder) {
        val outcomeBeforeCatch = currentBall.outcome
        if (outcomeBeforeCatch == null) {
            return
        }

        val caughtOutcome = outcomeBeforeCatch.copy(
            runs = 0,
            caughtBy = catcher.position,
        )

        currentBall.outcome = caughtOutcome
        currentBall.resultSeconds = phaseTime + GameTiming.WICKET_SECONDS
        countBall(caughtOutcome)
        events.add(GameEvent.Caught(catcher.position, ball.x, ball.y, ball.z))
    }

    // ---- Runs ---------------------------------------------------------------------------------

    private fun checkRuns(path: HitPath) {
        val outcome = currentBall.outcome
        if (outcome == null) {
            return
        }

        // 4 or 6: wait until the ball crosses the rope.
        if (outcome.runs == 4 || outcome.runs == 6) {
            if (hasReachedRope(path)) {
                addFourOrSix(outcome)
            }
            return
        }

        // All other shots: wait until the ball is on the ground.
        if (path.isInAir(hitTime)) {
            return
        }

        if (isMistimed(outcome)) {
            countBall(outcome)
        } else {
            checkCircle(outcome)
        }
    }

    private fun hasReachedRope(path: HitPath): Boolean {
        val hasCrossedRope = ball.z >= Field.ropeZ(Field.directionOf(ball.x, ball.z))
        val isAtEndOfPath = hitTime >= path.duration
        return hasCrossedRope || isAtEndOfPath
    }

    /** SIX STEP 7: add the runs, and tell the screen to show "SIX!" or "FOUR!". */
    private fun addFourOrSix(outcome: ShotOutcome) {
        countBall(outcome)

        if (outcome.runs == 6) {
            events.add(GameEvent.Six(ball.x, ball.y, ball.z))
        } else {
            events.add(GameEvent.Four(ball.x, ball.z))
        }
    }

    /** 1, 2 or 3: the runs are added when the ball touches the circle. */
    private fun checkCircle(outcome: ShotOutcome) {
        val shot = outcome.shot
        if (shot == null) {
            return
        }
        val circle = Field.circleFor(outcome.runs, shot.direction)

        // hypot() gives the distance between the ball and the middle of the circle.
        val distance = hypot(ball.x - circle.x, ball.z - circle.z)
        if (distance <= circle.hitRadius) {
            countBall(outcome)
            events.add(GameEvent.CircleHit(circle))
        }
    }

    /** Adds the ball to the score. Every ball is counted only once. */
    private fun countBall(outcome: ShotOutcome) {
        if (currentBall.isCounted) {
            return
        }
        currentBall.isCounted = true
        scoreKeeper.addBall(delivery, outcome)
        updateScoreboard()
    }

    private fun updateScoreboard() {
        scoreboardVersion = scoreboardVersion + 1
    }

    // ---- Next ball or end of the match --------------------------------------------------------

    /** WIN STEP 1: after every ball, check if the match is over. */
    private fun finishBall() {
        // Normally the ball is already counted. This is only for safety.
        val outcome = currentBall.outcome
        if (outcome != null) {
            countBall(outcome)
        }

        if (scoreKeeper.isMatchOver()) {
            finishMatch()
        } else {
            startNextBall()
        }
    }

    private fun startNextBall() {
        currentBall = CurrentBall(deliveryGenerator.next())
        updateScoreboard()
        startPhase(MatchPhase.READY)
    }

    /** WIN STEP 2: the match is over. Tell the app if the player won or lost. */
    private fun finishMatch() {
        currentBall.isVisible = false
        updateScoreboard()
        startPhase(MatchPhase.CELEBRATION)

        if (isWon) {
            events.add(GameEvent.MatchWon(isChampion()))
        } else {
            events.add(GameEvent.MatchLost)
        }
    }

    // ---- Phase 5: celebration -----------------------------------------------------------------

    private fun updateCelebration() {
        val celebrationSeconds = if (isChampion()) {
            GameTiming.CHAMPION_SECONDS
        } else {
            GameTiming.MATCH_END_SECONDS
        }

        if (phaseTime >= celebrationSeconds) {
            startPhase(MatchPhase.FINISHED)
            events.add(GameEvent.Finished)
        }
    }

    /** True when the player has won the last tier. */
    private fun isChampion(): Boolean {
        val isTierMatch = config.mode == MatchMode.TIER
        val isLastTier = config.tier == Tiers.COUNT
        return isWon && isTierMatch && isLastTier
    }

    private companion object {
        /** Height of a caught ball above the ground, in metres. */
        const val HANDS_HEIGHT = 1.6f
    }
}
