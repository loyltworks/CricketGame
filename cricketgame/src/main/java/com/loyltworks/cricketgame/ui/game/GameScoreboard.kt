package com.loyltworks.cricketgame.ui.game

import android.annotation.SuppressLint
import android.os.SystemClock
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketFragmentGameBinding
import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.engine.DeliveryCue
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.MatchPhase
import com.loyltworks.cricketgame.domain.model.ShotDirection

/**
 * Fills the views of cricket_fragment_game.xml: the scoreboard, the last six balls, the text about the
 * ball, and the LEG and OFF buttons.
 */
class GameScoreboard(private val binding: CricketFragmentGameBinding) {
    private val context = binding.root.context

    private val badges = listOf(
        binding.ball1,
        binding.ball2,
        binding.ball3,
        binding.ball4,
        binding.ball5,
        binding.ball6,
    )

    init {
        setUpShotButton(binding.buttonLeg, ShotDirection.LEG)
        setUpShotButton(binding.buttonOff, ShotDirection.OFF)
    }

    /** Shows the current numbers. */
    fun render(engine: CricketGameEngine) {
        showTitle(engine)
        showScore(engine)
        showLastSixBalls(engine)
        showDeliveryText(engine)
    }

    // ---- Scoreboard ----

    private fun showTitle(engine: CricketGameEngine) {
        val isPractice = engine.config.mode == MatchMode.PRACTICE
        if (isPractice) {
            binding.textEyebrow.setText(R.string.cricket_practice_label)
        } else {
            binding.textEyebrow.text = tierText(engine.config.tier)
        }
    }

    private fun showScore(engine: CricketGameEngine) {
        binding.textNeed.text = needText(engine)
        binding.textScore.text = context.getString(
            R.string.cricket_score,
            engine.score,
            engine.wicketsLost,
        )
        binding.textWickets.text = context.resources.getQuantityString(
            R.plurals.cricket_wickets_left,
            engine.wicketsLeft,
            engine.wicketsLeft,
        )
    }

    private fun showLastSixBalls(engine: CricketGameEngine) {
        val lastBalls = engine.balls.takeLast(badges.size)
        val symbols = lastBalls.map { ball -> ball.outcome.symbol }

        for (index in badges.indices) {
            // The symbol is null when this ball has not been bowled yet.
            val symbol = symbols.getOrNull(index)
            showBadge(badges[index], symbol)
        }

        // Text for screen readers.
        if (symbols.isEmpty()) {
            binding.ballStrip.contentDescription = context.getString(R.string.cricket_no_balls_yet)
        } else {
            val allSymbols = symbols.joinToString(", ")
            binding.ballStrip.contentDescription = context.getString(
                R.string.cricket_previous_balls,
                allSymbols,
            )
        }
    }

    // ---- Text above the buttons ----

    /** For example "Full ball outside off". There is no text on Hard. */
    private fun showDeliveryText(engine: CricketGameEngine) {
        val text = DeliveryCue.textFor(engine.delivery, engine.config.tier)
        binding.textDelivery.text = text
        binding.textDelivery.isVisible = text != null && !isMatchOver(engine)
    }

    private fun isMatchOver(engine: CricketGameEngine): Boolean {
        return engine.phase == MatchPhase.CELEBRATION || engine.phase == MatchPhase.FINISHED
    }

    // ---- Helpers ----

    /** "TIER 1 · EASY" */
    private fun tierText(tier: Int): String {
        val difficulty = Tiers.difficulty(tier).label.uppercase()
        return context.getString(R.string.cricket_tier_eyebrow, tier, difficulty)
    }

    /** "Need 24 off 12" */
    private fun needText(engine: CricketGameEngine): CharSequence {
        val text = SpannableStringBuilder()
        text.append(context.getString(R.string.cricket_need_first))
        appendGoldNumber(text, engine.runsNeeded)
        text.append(context.getString(R.string.cricket_need_middle))
        appendGoldNumber(text, engine.ballsLeft)
        return text
    }

    private fun appendGoldNumber(text: SpannableStringBuilder, number: Int) {
        val gold = ContextCompat.getColor(context, R.color.cricket_accent_gold)
        val start = text.length
        text.append(number.toString())
        text.setSpan(
            ForegroundColorSpan(gold),
            start,
            text.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
    }

    /** [symbol] is null when the ball has not been bowled yet. */
    private fun showBadge(view: TextView, symbol: String?) {
        val background = when (symbol) {
            null -> R.drawable.cricket_badge_empty
            "W" -> R.drawable.cricket_badge_wicket
            "4" -> R.drawable.cricket_badge_four
            "6" -> R.drawable.cricket_badge_six
            else -> R.drawable.cricket_badge_runs
        }

        // Fours and sixes have a bright badge, so they need dark text.
        val isBrightBadge = symbol == "4" || symbol == "6"
        val textColor = if (isBrightBadge) R.color.cricket_bg_navy else R.color.cricket_text_primary

        view.text = symbol ?: "-"
        view.setBackgroundResource(background)
        view.setTextColor(ContextCompat.getColor(context, textColor))
    }

    /**
     * The shot is played when the finger goes down, not when it goes up, for exact timing.
     * The click listener is only used by accessibility tools such as TalkBack.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setUpShotButton(button: View, direction: ShotDirection) {
        button.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    view.isPressed = true
                    binding.gameView.playShot(direction, event.eventTime)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.isPressed = false
            }
            true
        }
        button.setOnClickListener {
            binding.gameView.playShot(direction, SystemClock.uptimeMillis())
        }
    }
}
