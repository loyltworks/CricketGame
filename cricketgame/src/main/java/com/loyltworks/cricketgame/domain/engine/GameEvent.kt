package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.FieldPosition
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.domain.model.ShotOutcome

/**
 * Something that just happened in the match.
 *
 * The engine creates these events. The renderer uses them for effects, and the
 * feedback class uses them for sound and vibration.
 */
sealed interface GameEvent {
    /** The bowler has let go of the ball. */
    data object Released : GameEvent

    /** The ball has hit the pitch. */
    data class Bounced(val x: Float, val z: Float) : GameEvent

    /** The player has swiped to LEG or OFF. */
    data class Swung(val direction: ShotDirection) : GameEvent

    /** The bat has hit the ball. */
    data class Contact(
        val outcome: ShotOutcome,
        val x: Float,
        val y: Float,
        val z: Float,
    ) : GameEvent

    /** The ball has rolled through the 1, 2 or 3 circle. */
    data class CircleHit(val circle: ScoringCircle) : GameEvent

    /** The ball has crossed the rope along the ground. */
    data class Four(val x: Float, val z: Float) : GameEvent

    /** The ball has crossed the rope in the air. */
    data class Six(val x: Float, val y: Float, val z: Float) : GameEvent

    /** The ball has hit the stumps. */
    data object Bowled : GameEvent

    /** A fielder has caught the ball. */
    data class Caught(
        val position: FieldPosition,
        val x: Float,
        val y: Float,
        val z: Float,
    ) : GameEvent

    /** The ball was missed but did not hit the stumps. */
    data object Beaten : GameEvent

    /** [champion] is true when the last tier has been won. */
    data class MatchWon(val isChampion: Boolean) : GameEvent

    data object MatchLost : GameEvent

    /** The celebration is over, so the result screen can open. */
    data object Finished : GameEvent
}
