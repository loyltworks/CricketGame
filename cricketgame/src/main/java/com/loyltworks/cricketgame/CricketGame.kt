package com.loyltworks.cricketgame

import android.content.Context
import android.content.Intent

/**
 * The start point of this library.
 *
 * Example, in the click listener of a button:
 *
 *     CricketGame.start(requireContext())
 */
object CricketGame {

    /**
     * Opens the game page, and the match begins at once with the highest unlocked tier.
     * When the player leaves the game, your screen is shown again.
     */
    fun start(context: Context) {
        val intent = Intent(context, CricketGameActivity::class.java)
        context.startActivity(intent)
    }
}
