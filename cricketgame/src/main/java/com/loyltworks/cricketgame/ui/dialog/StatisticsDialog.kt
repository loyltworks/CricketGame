package com.loyltworks.cricketgame.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketDialogStatisticsBinding
import com.loyltworks.cricketgame.databinding.CricketItemAchievementBinding
import com.loyltworks.cricketgame.databinding.CricketItemTierButtonBinding
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.Difficulty
import com.loyltworks.cricketgame.domain.model.GameProgress
import com.loyltworks.cricketgame.ui.navigateTo

/**
 * Statistics, the 10 tiers and the 8 achievements. It is opened from the pause menu.
 *
 * Layout: cricket_dialog_statistics.xml.
 * One tier: cricket_item_tier_button.xml. One achievement: cricket_item_achievement.xml.
 */
class StatisticsDialog : BaseGameDialog() {
    /** The list is long, so it scrolls inside the popup. */
    override val heightShare = 0.62f

    /** The views of the layout. */
    private lateinit var binding: CricketDialogStatisticsBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketDialogStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.progress.observe(viewLifecycleOwner) { progress ->
            showNumbers(progress)
            showTiers(progress.unlockedTier)
            showAchievements(progress)
        }
        binding.buttonBack.setOnClickListener {
            goBackToPauseMenu()
        }
        binding.buttonClose.setOnClickListener {
            continueMatch()
        }
    }

    override fun onBackPressed() {
        goBackToPauseMenu()
    }

    private fun goBackToPauseMenu() {
        navigateTo(R.id.action_statistics_to_pause)
    }

    // ---- Numbers of all matches ----

    private fun showNumbers(progress: GameProgress) {
        binding.textCareerRuns.text = getString(
            R.string.cricket_two_numbers,
            progress.totalFours,
            progress.totalSixes,
        )
        binding.textCareerCaught.text = progress.totalCaught.toString()
        binding.textCareerBowled.text = progress.totalBowled.toString()
        binding.textCareerStreak.text = progress.winStreak.toString()

        val difficulty = Tiers.difficulty(progress.unlockedTier).label.uppercase()
        binding.textHighestTier.text = getString(
            R.string.cricket_highest_tier_value,
            progress.unlockedTier,
            Tiers.COUNT,
            difficulty,
        )
    }

    // ---- Tiers ----

    /** Tiers 1 to 5 are in the top row and tiers 6 to 10 are in the bottom row. */
    private fun showTiers(unlockedTier: Int) {
        binding.tierRowTop.removeAllViews()
        binding.tierRowBottom.removeAllViews()

        for (tier in 1..Tiers.COUNT) {
            val row = if (tier <= 5) binding.tierRowTop else binding.tierRowBottom
            val item = CricketItemTierButtonBinding.inflate(layoutInflater, row, true)
            if (tier <= unlockedTier) {
                showUnlockedTier(item, tier)
            } else {
                showLockedTier(item, tier)
            }
        }
    }

    /** The player can play every tier that is unlocked. */
    private fun showUnlockedTier(item: CricketItemTierButtonBinding, tier: Int) {
        item.textTierNumber.text = tier.toString()
        item.iconTierLock.isVisible = false
        item.root.setBackgroundResource(tierBackground(tier))
        item.textTierNumber.setTextColor(tierTextColor(tier))
        item.root.contentDescription = getString(R.string.cricket_play_tier, tier)
        item.root.setOnClickListener {
            openTier(tier)
        }
    }

    /** A locked tier shows a lock and cannot be played. */
    private fun showLockedTier(item: CricketItemTierButtonBinding, tier: Int) {
        item.textTierNumber.isVisible = false
        item.root.setBackgroundResource(R.drawable.cricket_tier_locked)
        item.root.contentDescription = getString(R.string.cricket_tier_locked, tier)
    }

    /** The current tier is green. Easy is blue, Medium is grey and Hard is purple. */
    private fun tierBackground(tier: Int): Int {
        val currentTier = viewModel.engine.config.tier
        if (tier == currentTier) {
            return R.drawable.cricket_tier_current
        }
        return when (Tiers.difficulty(tier)) {
            Difficulty.EASY -> R.drawable.cricket_tier_easy
            Difficulty.MEDIUM -> R.drawable.cricket_tier_medium
            Difficulty.HARD -> R.drawable.cricket_tier_hard
        }
    }

    /** The current tier has a bright background, so its number is dark. */
    private fun tierTextColor(tier: Int): Int {
        val isCurrentTier = tier == viewModel.engine.config.tier
        val color = if (isCurrentTier) R.color.cricket_bg_navy else R.color.cricket_text_primary
        return ContextCompat.getColor(requireContext(), color)
    }

    /** Closes this popup. Then the Cricket Chase popup opens for the new tier. */
    private fun openTier(tier: Int) {
        findNavController().popBackStack(R.id.gameFragment, false)
        viewModel.startTier(tier)
    }

    // ---- Achievements ----

    private fun showAchievements(progress: GameProgress) {
        binding.textAchievementCount.text = getString(
            R.string.cricket_achievements_count,
            progress.achievements.size,
            Achievement.entries.size,
        )

        binding.achievementList.removeAllViews()
        for (achievement in Achievement.entries) {
            val row = CricketItemAchievementBinding.inflate(layoutInflater, binding.achievementList, true)
            row.textTitle.text = achievement.title

            val isUnlocked = achievement.id in progress.achievements
            if (isUnlocked) {
                showUnlockedAchievement(row, achievement)
            } else {
                showLockedAchievement(row, achievement, progress)
            }
        }
    }

    private fun showUnlockedAchievement(row: CricketItemAchievementBinding, achievement: Achievement) {
        row.textIcon.text = achievementIcon(achievement)
        row.textDescription.text = achievement.description

        // Text for screen readers.
        row.root.contentDescription = getString(
            R.string.cricket_achievement_unlocked_description,
            achievement.title,
            achievement.description,
        )
    }

    private fun showLockedAchievement(
        row: CricketItemAchievementBinding,
        achievement: Achievement,
        progress: GameProgress,
    ) {
        val description = lockedDescription(achievement, progress)
        row.root.alpha = 0.6f
        row.textIcon.text = "🔒"
        row.textDescription.text = description
        row.textDone.isVisible = false

        // Text for screen readers.
        row.root.contentDescription = getString(
            R.string.cricket_achievement_locked_description,
            achievement.title,
            description,
        )
    }

    private fun achievementIcon(achievement: Achievement): String {
        return when (achievement) {
            Achievement.FIRST_BLOOD -> "🏆"
            Achievement.BOUNDARY_KING -> "🔥"
            Achievement.SIX_MACHINE -> "🚀"
            Achievement.MR_CONSISTENT -> "🎯"
            Achievement.FINISHER -> "⏰"
            Achievement.UNTOUCHABLE -> "🛡️"
            Achievement.COMEBACK_KING -> "👑"
            Achievement.WORLD_CHAMPION -> "🌍"
        }
    }

    /** Some achievements also show how far the player is, for example "(7/25)". */
    private fun lockedDescription(achievement: Achievement, progress: GameProgress): String {
        return when (achievement) {
            Achievement.BOUNDARY_KING -> {
                descriptionWithCount(achievement, count = progress.totalFours, goal = 25)
            }
            Achievement.SIX_MACHINE -> {
                descriptionWithCount(achievement, count = progress.totalSixes, goal = 20)
            }
            Achievement.MR_CONSISTENT -> {
                descriptionWithCount(achievement, count = progress.winStreak, goal = 5)
            }
            else -> achievement.description
        }
    }

    private fun descriptionWithCount(achievement: Achievement, count: Int, goal: Int): String {
        return getString(
            R.string.cricket_achievement_progress,
            achievement.description,
            count,
            goal,
        )
    }
}
