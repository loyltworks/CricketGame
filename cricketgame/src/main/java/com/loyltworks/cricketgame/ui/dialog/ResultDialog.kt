package com.loyltworks.cricketgame.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketDialogResultBinding
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.MatchResult
import com.loyltworks.cricketgame.domain.model.ShotDirection

/** Shown after a win or a loss. Layout: cricket_dialog_result.xml. */
class ResultDialog : BaseGameDialog() {
    /** This popup is a little narrower than the others. */
    override val sideMargin = R.dimen.cricket_dialog_side_margin_narrow

    /** The views of the layout. */
    private lateinit var binding: CricketDialogResultBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketDialogResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.buttonHome.setOnClickListener {
            leaveGame()
        }
        binding.buttonBack.setOnClickListener {
            leaveGame()
        }

        val match = viewModel.currentState.result
        if (match == null) {
            return
        }
        showNumbers(match)
        showNewAchievements(viewModel.currentState.newAchievements)
        if (match.isWon) {
            showWin(match)
        } else {
            showLoss(match)
        }
    }

    override fun onBackPressed() {
        leaveGame()
    }

    private fun closeDialog() {
        findNavController().popBackStack(R.id.resultDialog, true)
    }

    // ---- Same for win and loss ----

    private fun showNumbers(match: MatchResult) {
        binding.textFinalScore.text = getString(
            R.string.cricket_final_score_value,
            match.score,
            match.wicketsLost,
            match.config.target,
        )
        binding.textPerfectShots.text = match.perfectShots.toString()
        binding.textFoursSixes.text = getString(R.string.cricket_two_numbers, match.fours, match.sixes)
        binding.textAccuracy.text = getString(R.string.cricket_percent, match.accuracyPercent)
    }

    private fun showNewAchievements(achievements: List<Achievement>) {
        val names = achievements.joinToString(", ") { achievement -> achievement.title }
        binding.textNewAchievement.isVisible = achievements.isNotEmpty()
        binding.textNewAchievement.text = getString(R.string.cricket_achievement_unlocked, names)
    }

    private fun playAgain() {
        closeDialog()
        viewModel.restart()
    }

    // ---- Win ----

    /** WIN STEP 8: show the win text and the Next Tier button. */
    private fun showWin(match: MatchResult) {
        binding.iconResult.setBackgroundResource(R.drawable.cricket_popup_circle_win)
        binding.iconResult.setImageResource(R.drawable.cricket_ic_trophy)
        binding.textResultLabel.setBackgroundResource(R.drawable.cricket_label_win)
        binding.textResultLabel.text = winLabel(match)
        binding.textResultTitle.setText(R.string.cricket_chase_completed)
        binding.textResultSummary.text = winSummary(match)
        binding.rowFinalScore.isVisible = false
        binding.rowPerfectShots.isVisible = true

        // There is no next tier after practice or after the last tier.
        val isTierMatch = match.config.mode == MatchMode.TIER
        val isLastTier = match.config.tier == Tiers.COUNT
        if (isTierMatch && !isLastTier) {
            showNextTierButtons()
        } else {
            showOnlyPlayAgain()
        }
    }

    /** "TIER 1 CLEARED" */
    private fun winLabel(match: MatchResult): String {
        if (match.config.mode == MatchMode.PRACTICE) {
            return getString(R.string.cricket_practice_cleared)
        }
        return getString(R.string.cricket_tier_cleared, match.config.tier)
    }

    /** "12/1 in 8 balls • Target achieved with 4 balls remaining" */
    private fun winSummary(match: MatchResult): String {
        val score = getString(
            R.string.cricket_score_in_balls,
            match.score,
            match.wicketsLost,
            match.ballsUsed,
        )
        val ballsRemaining = match.config.balls - match.ballsUsed
        val target = if (ballsRemaining == 0) {
            getString(R.string.cricket_target_on_last_ball)
        } else {
            resources.getQuantityString(R.plurals.cricket_balls_remaining, ballsRemaining, ballsRemaining)
        }
        return getString(R.string.cricket_win_summary, score, target)
    }

    private fun showNextTierButtons() {
        binding.buttonMain.setText(R.string.cricket_next_tier)
        binding.buttonMain.setOnClickListener {
            closeDialog()
            viewModel.nextTier()
        }
        binding.buttonSecond.setText(R.string.cricket_play_again)
        binding.buttonSecond.setOnClickListener {
            playAgain()
        }
    }

    private fun showOnlyPlayAgain() {
        binding.buttonMain.setText(R.string.cricket_play_again)
        binding.buttonMain.setOnClickListener {
            playAgain()
        }
        binding.buttonSecond.isVisible = false
    }

    // ---- Loss ----

    private fun showLoss(match: MatchResult) {
        binding.textResultLabel.text = lossLabel(match)
        binding.rowFinalScore.isVisible = true
        binding.rowPerfectShots.isVisible = false
        binding.textResultTitle.setText(R.string.cricket_so_close)

        // For example "You needed 31 more runs." and a tip in the next line.
        val runsNeeded = resources.getQuantityString(
            R.plurals.cricket_runs_needed,
            match.runsShort,
            match.runsShort,
        )
        binding.textResultSummary.text = runsNeeded + "\n" + match.coachingTip

        showTryAgainButton()
        showPractiseButton(match.weakSide)
    }

    /** "TIER 8 • ALL OUT" */
    private fun lossLabel(match: MatchResult): String {
        val isPractice = match.config.mode == MatchMode.PRACTICE
        val matchName = if (isPractice) {
            getString(R.string.cricket_practice_label)
        } else {
            getString(R.string.cricket_tier_label, match.config.tier)
        }

        val hasNoWicketsLeft = match.wicketsLost >= match.config.wickets
        val reason = if (hasNoWicketsLeft) {
            getString(R.string.cricket_all_out)
        } else {
            getString(R.string.cricket_out_of_balls)
        }
        return getString(R.string.cricket_result_label, matchName, reason)
    }

    /** The main button is orange after a loss. */
    private fun showTryAgainButton() {
        val orange = ContextCompat.getColorStateList(requireContext(), R.color.cricket_accent_orange)
        val white = ContextCompat.getColor(requireContext(), R.color.cricket_text_primary)
        binding.buttonMain.backgroundTintList = orange
        binding.buttonMain.setTextColor(white)
        binding.buttonMain.setText(R.string.cricket_try_again)
        binding.buttonMain.setOnClickListener {
            playAgain()
        }
    }

    /** Offers practice on the side where the player missed more balls. */
    private fun showPractiseButton(side: ShotDirection) {
        if (side == ShotDirection.OFF) {
            binding.buttonSecond.setText(R.string.cricket_practise_off)
        } else {
            binding.buttonSecond.setText(R.string.cricket_practise_leg)
        }
        binding.buttonSecond.setOnClickListener {
            closeDialog()
            viewModel.startPractice(side)
        }
    }
}
