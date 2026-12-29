package com.loyltworks.cricketgame

import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.engine.DeliveryCue
import com.loyltworks.cricketgame.domain.engine.DeliveryGenerator
import com.loyltworks.cricketgame.domain.engine.Field
import com.loyltworks.cricketgame.domain.engine.FieldView
import com.loyltworks.cricketgame.domain.engine.GameEvent
import com.loyltworks.cricketgame.domain.engine.GameTiming
import com.loyltworks.cricketgame.domain.engine.ProgressRules
import com.loyltworks.cricketgame.domain.engine.ShotRules
import com.loyltworks.cricketgame.domain.engine.StadiumEnvironment
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.DeliveryLength
import com.loyltworks.cricketgame.domain.model.DeliveryLine
import com.loyltworks.cricketgame.domain.model.FieldPosition
import com.loyltworks.cricketgame.domain.model.GameProgress
import com.loyltworks.cricketgame.domain.model.MatchPhase
import com.loyltworks.cricketgame.domain.model.MatchResult
import com.loyltworks.cricketgame.domain.model.Pace
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.domain.model.ShotOutcome
import com.loyltworks.cricketgame.domain.model.ShotType
import com.loyltworks.cricketgame.domain.model.Timing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class CricketRulesTest {
    private fun delivery(line: DeliveryLine, length: DeliveryLength = DeliveryLength.FULL) =
        Delivery(length, line, Pace.MEDIUM, 1.2f, 0f, 0f)

    /** Plays a match; [error] gives the swipe error for every ball, or null for no swipe. */
    private fun play(
        engine: CricketGameEngine,
        events: MutableList<GameEvent> = mutableListOf(),
        wrongSide: Boolean = false,
        error: (Int) -> Float?,
    ): MatchResult {
        var guard = 0
        while (!engine.isFinished) {
            check(guard++ < 200_000) { "match never finished" }
            if (engine.phase == MatchPhase.FLIGHT && engine.shot == null) {
                val e = error(engine.ballsUsed)
                val ballProgress = engine.phaseTime / engine.delivery.flightSeconds
                if (e != null && ballProgress - ShotRules.PERFECT_MOMENT >= e) {
                    val right = engine.delivery.line.side ?: ShotDirection.OFF
                    val other = if (right == ShotDirection.OFF) ShotDirection.LEG else ShotDirection.OFF
                    engine.playShot(if (wrongSide) other else right)
                }
            }
            engine.advance(GameTiming.STEP)
            while (true) events += engine.pollEvent() ?: break
        }
        return engine.result()
    }

    @Test fun everyLengthAndDirectionHasItsOwnShot() {
        val shots = DeliveryLength.entries.flatMap { l -> ShotDirection.entries.map { ShotType.of(l, it) } }
        assertEquals(10, shots.toSet().size)
    }

    @Test fun outcomeMappingFollowsTiming() {
        val off = delivery(DeliveryLine.OUTSIDE_OFF)
        val leg = delivery(DeliveryLine.LEG)
        assertEquals(6, ShotRules.decideResult(off, ShotDirection.OFF, 0f, 1).runs)
        assertEquals(4, ShotRules.decideResult(off, ShotDirection.OFF, 0.05f, 1).runs)
        for ((ball, side) in listOf(off to ShotDirection.OFF, leg to ShotDirection.LEG)) {
            assertEquals(3, ShotRules.decideResult(ball, side, 0.09f, 1).runs)
            assertEquals(2, ShotRules.decideResult(ball, side, 0.14f, 1).runs)
            assertEquals(1, ShotRules.decideResult(ball, side, -0.19f, 1).runs)
        }
        assertEquals(Timing.EARLY, ShotRules.decideResult(off, ShotDirection.OFF, -0.23f, 1).timing)
        assertEquals(Timing.LATE, ShotRules.decideResult(off, ShotDirection.OFF, 0.23f, 1).timing)
        assertEquals(Timing.MISS, ShotRules.decideResult(off, ShotDirection.OFF, 0.27f, 1).timing)
    }

    @Test fun wrongSideNeverScoresMoreThanOne() {
        for (tier in 1..10) for (error in -220..220 step 5) for (length in DeliveryLength.entries) {
            val o = ShotRules.decideResult(delivery(DeliveryLine.LEG, length), ShotDirection.OFF, error / 1000f, tier)
            assertTrue(o.runs <= 1)
            assertTrue(o.timing == Timing.EARLY || o.timing == Timing.LATE)
        }
    }

    @Test fun timingWindowsMatchTheSpecification() {
        assertEquals(0.074f, ShotRules.perfectWindow(1), 0.0001f)
        assertEquals(0.206f, ShotRules.goodWindow(1), 0.0001f)
        assertEquals(0.268f, ShotRules.hitWindow(1), 0.0001f)
        assertEquals(0.042f, ShotRules.perfectWindow(10), 0.0001f)
        assertEquals(0.158f, ShotRules.goodWindow(10), 0.0001f)
        assertEquals(0.226f, ShotRules.hitWindow(10), 0.0001f)
    }

    @Test fun ballSpeedMatchesTheSpecification() {
        for (tier in 1..10) {
            val generator = DeliveryGenerator(Tiers.match(tier, 5L))
            repeat(200) {
                val ball = generator.next()
                val normalSeconds = when (ball.length) {
                    DeliveryLength.YORKER -> 0.74f
                    DeliveryLength.BOUNCER -> 0.76f
                    else -> ball.pace.flightSeconds
                }
                assertEquals(normalSeconds / Tiers.ballSpeed(tier), ball.flightSeconds, 0.0001f)
                assertTrue(ball.flightSeconds >= 0.46f)
            }
        }
    }

    @Test fun onlyMissedBallsOnTheStumpsBowlTheBatter() {
        assertTrue(ShotRules.miss(delivery(DeliveryLine.STUMPS), null).isBowled)
        assertFalse(ShotRules.miss(delivery(DeliveryLine.LEG), null).isBowled)
        assertFalse(ShotRules.miss(delivery(DeliveryLine.STUMPS, DeliveryLength.BOUNCER), null).isBowled)
    }

    @Test fun tiersMatchTheSpecification() {
        val ranges = listOf(12..16, 18..22, 24..28, 30..35, 38..42)
        for (t in 1..10) {
            assertTrue(Tiers.target(t) in ranges[(t - 1) / 2])
            if (t > 1) assertTrue(Tiers.target(t) > Tiers.target(t - 1))
            assertEquals(StadiumEnvironment.entries[(t - 1) / 2], Tiers.environment(t))
        }
    }

    @Test fun deliveriesPitchOnTheAnnouncedSide() {
        for (tier in 1..10) {
            val generator = DeliveryGenerator(Tiers.match(tier, 99L + tier))
            repeat(500) {
                val d = generator.next()
                when (d.line.side) {
                    ShotDirection.OFF -> assertTrue(d.bounceX > 0.3f)
                    ShotDirection.LEG -> assertTrue(d.bounceX < -0.3f)
                    null -> assertTrue(d.bounceX in -0.15f..0.15f)
                }
            }
        }
    }

    @Test fun perfectTimingWinsEveryTier() {
        for (tier in 1..10) {
            val result = play(CricketGameEngine(Tiers.match(tier, 7L))) { 0f }
            assertTrue(result.isWon)
            assertEquals(0, result.wicketsLost)
            assertEquals(100, result.accuracyPercent)
        }
    }

    @Test fun goodShotsReallyPassThroughTheScoringCircles() {
        for (seed in 1L..40L) {
            val events = mutableListOf<GameEvent>()
            val engine = CricketGameEngine(Tiers.match(10, seed))
            play(engine, events) { listOf(0.05f, 0.1f, -0.13f)[it % 3] }
            val circles = events.filterIsInstance<GameEvent.CircleHit>().size
            val safeGoodShots = engine.balls.count { it.outcome.timing == Timing.GOOD && !it.outcome.isCaught }
            assertEquals(safeGoodShots, circles)
        }
    }

    @Test fun neverSwingingLosesAndEndsOnWicketsOrBalls() {
        for (seed in 1L..40L) {
            val result = play(CricketGameEngine(Tiers.match(2, seed))) { null }
            assertFalse(result.isWon)
            assertTrue(result.wicketsLost == 3 || result.ballsUsed == 12)
            assertTrue(result.wicketsLost <= 3)
        }
    }

    @Test fun wrongSideHittingCannotWinTierTen() {
        val result = play(CricketGameEngine(Tiers.match(10, 3L)), wrongSide = true) { 0f }
        val sided = result.config
        assertTrue(result.score < sided.target)
    }

    @Test fun longFrameHitchIsBounded() {
        val engine = CricketGameEngine(Tiers.match(1, 1L))
        engine.advance(30f)
        assertTrue(engine.clock <= GameTiming.MAX_FRAME + 0.001f)
    }

    private fun result(tier: Int = 1, isWon: Boolean = true, balls: Int = 9, wickets: Int = 1,
                       fours: Int = 0, sixes: Int = 0, lastTwo: Int = 0) = MatchResult(
        Tiers.match(tier, 1L), isWon, if (isWon) Tiers.target(tier) else 5, wickets, balls, fours, sixes,
        0, 50, lastTwo, 3, 1, 0, 0, 0, 0,
    )

    @Test fun achievementsUnlockOnceEach() {
        var p = GameProgress()
        var u = ProgressRules.apply(p, result())
        assertEquals(listOf(Achievement.FIRST_BLOOD), u.newAchievements)
        assertEquals(2, u.progress.unlockedTier)
        assertTrue(ProgressRules.apply(u.progress, result()).newAchievements.isEmpty())

        p = GameProgress(totalFours = 24, totalSixes = 19, winStreak = 4, achievements = setOf("first_blood"))
        u = ProgressRules.apply(p, result(tier = 10, balls = 12, wickets = 0, fours = 1, sixes = 1, lastTwo = 12))
        assertEquals(7, u.newAchievements.size)
        assertEquals(8, u.progress.achievements.size)
        assertEquals(10, u.progress.unlockedTier)
    }

    @Test fun losingResetsStreakAndPracticeChangesNothing() {
        val p = GameProgress(unlockedTier = 4, winStreak = 3)
        val lost = ProgressRules.apply(p, result(tier = 4, isWon = false, balls = 12)).progress
        assertEquals(0, lost.winStreak)
        assertEquals(4, lost.unlockedTier)
        val practice = result(sixes = 5).copy(config = Tiers.practice(4, 1L))
        assertEquals(p, ProgressRules.apply(p, practice).progress)
    }

    @Test fun coachingTipNamesTheWeakSide() {
        val r = result(isWon = false)
        assertEquals("You missed 3 off-side deliveries.", r.coachingTip)
        assertEquals(ShotDirection.OFF, r.weakSide)
    }

    // ---- Version 2: difficulty, fielders and catches ----

    @Test fun difficultyBandsAndFielderCounts() {
        val difficulties = (1..10).map { Tiers.difficulty(it).label }
        assertEquals(List(3) { "Easy" } + List(4) { "Medium" } + List(3) { "Hard" }, difficulties)
        assertEquals(listOf(4, 4, 4, 6, 6, 7, 7, 9, 9, 9), (1..10).map { Tiers.fielders(it).size })
    }

    @Test fun cueGivesLessHelpInHigherTiers() {
        val ball = delivery(DeliveryLine.OUTSIDE_OFF)
        assertEquals("Full ball outside off", DeliveryCue.textFor(ball, 1))
        assertEquals("Full · Off", DeliveryCue.textFor(ball, 4))
        assertEquals("Full", DeliveryCue.textFor(ball, 6))
        assertEquals(null, DeliveryCue.textFor(ball, 8))
    }

    @Test fun fieldersNeverStandOnAScoringCircle() {
        for (position in FieldPosition.entries) for (circle in Field.circles) {
            // Distance on the screen. A circle has a radius of 16 and a fielder is 46 tall.
            val fielderX = Field.directionOf(position.x, position.z) * FieldView.SIDE_SCALE
            val circleX = Field.directionOf(circle.x, circle.z) * FieldView.SIDE_SCALE
            val fielderY = FieldView.groundShare(position.z) * 600f
            val circleY = FieldView.groundShare(circle.z) * 600f
            val isFree = hypot(fielderX - circleX, (fielderY - 23f - circleY) / 1.6f) > 26f
            assertTrue("$position is on ${circle.runs}", isFree)
        }
    }

    /** Mistimes every ball, and returns all balls of many matches. */
    private fun mistimedBalls(tier: Int): List<ShotOutcome> = (1L..150L).flatMap { seed ->
        val engine = CricketGameEngine(Tiers.match(tier, seed))
        play(engine) { -0.222f }
        engine.balls.map { it.outcome }
    }

    @Test fun onlyBallsInTheAirAreCaughtAndDifferentFieldersCatch() {
        for (tier in listOf(1, 5, 9)) {
            val caught = mistimedBalls(tier).filter { it.isCaught }
            assertTrue(caught.isNotEmpty())
            assertTrue(caught.all { it.isHighBall && it.runs == 0 && it.symbol == "W" })
            assertTrue(caught.map { it.caughtBy }.toSet().size >= 3)
        }
    }

    @Test fun catchesAreMoreLikelyOnHard() {
        fun rate(tier: Int): Float {
            val balls = mistimedBalls(tier)
            return balls.count { it.isCaught } / balls.size.toFloat()
        }
        assertTrue(rate(1) < rate(5))
        assertTrue(rate(5) < rate(9))
    }

    @Test fun sixesAndFoursAreNeverCaught() {
        for (tier in 1..10) for (seed in 1L..30L) {
            val engine = CricketGameEngine(Tiers.match(tier, seed))
            play(engine) { if (it % 2 == 0) 0f else 0.03f }
            assertTrue(engine.balls.none { it.outcome.isWicket })
        }
    }

    @Test fun caughtAndBowledAreCountedAndSaved() {
        val match = result(isWon = false, wickets = 3).copy(caughtCount = 2, bowledCount = 1)
        assertTrue(match.coachingTip.startsWith("You were caught out twice"))
        val progress = ProgressRules.apply(GameProgress(totalCaught = 4), match).progress
        assertEquals(6, progress.totalCaught)
        assertEquals(1, progress.totalBowled)
    }

    // ---- Version 3: one runner, screen positions and result times ----

    @Test fun onlyOneFielderRunsAfterAHit() {
        for (tier in 1..10) for (seed in 1L..20L) {
            val engine = CricketGameEngine(Tiers.match(tier, seed))
            val moved = mutableSetOf<Any>()
            while (!engine.isFinished) {
                if (engine.phase == MatchPhase.FLIGHT && engine.shot == null) {
                    val progress = engine.phaseTime / engine.delivery.flightSeconds
                    if (progress >= 0.71f) engine.playShot(engine.delivery.line.side ?: ShotDirection.OFF)
                }
                if (engine.phase == MatchPhase.FLIGHT) moved.clear()
                engine.advance(GameTiming.STEP)
                if (engine.phase == MatchPhase.BALL_RESULT) {
                    moved.addAll(engine.fielders.filter { it.x != it.position.x || it.z != it.position.z })
                    assertTrue(moved.size <= 1)
                }
            }
        }
    }

    /** The ball must stay on the screen, because the camera only moves a little. */
    @Test fun ballNeverLeavesTheScreenSideways() {
        for (tier in 1..10) for (seed in 1L..30L) for (error in listOf(0f, 0.03f, -0.1f, -0.222f)) {
            val engine = CricketGameEngine(Tiers.match(tier, seed))
            while (!engine.isFinished) {
                val progress = engine.phaseTime / engine.delivery.flightSeconds
                if (engine.phase == MatchPhase.FLIGHT && engine.shot == null && progress - 0.92f >= error) {
                    engine.playShot(engine.delivery.line.side ?: ShotDirection.LEG)
                }
                engine.advance(GameTiming.STEP)
                val screenX = 195f + 620f * Field.directionOf(engine.ball.x, engine.ball.z)
                assertTrue(screenX in 0f..390f)
            }
        }
    }

    @Test fun everyScoringBallIsCountedBeforeItsResultEnds() {
        for (error in listOf(0f, 0.03f, 0.06f, -0.1f, -0.15f)) for (seed in 1L..20L) {
            val events = mutableListOf<GameEvent>()
            val engine = CricketGameEngine(Tiers.match(1, seed))
            play(engine, events) { error }
            val runs = events.sumOf { event ->
                when (event) {
                    is GameEvent.Six -> 6
                    is GameEvent.Four -> 4
                    is GameEvent.CircleHit -> event.circle.runs
                    else -> 0
                }
            }
            assertEquals(engine.score, runs)
        }
    }
}
