package com.loyltworks.cricketgame.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketDialogStartBinding
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.ui.addSystemBarPadding

/** The Cricket Chase popup before the next tier. Layout: cricket_dialog_start.xml. */
class StartDialog : BaseGameDialog() {
    /** The Back button is in the corner of the screen, so this dialog needs the full screen. */
    override val isFullScreen = true

    /** The views of the layout. */
    private lateinit var binding: CricketDialogStartBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketDialogStartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.addSystemBarPadding(addTop = true, addBottom = true)
        showMatch()

        binding.buttonStart.setOnClickListener {
            findNavController().popBackStack(R.id.startDialog, true)
            viewModel.beginMatch()
        }
        binding.buttonPlayZone.setOnClickListener {
            leaveGame()
        }
        binding.buttonBack.setOnClickListener {
            leaveGame()
        }
    }

    override fun onBackPressed() {
        leaveGame()
    }

    /** Shows the tier, the target and the number of fielders. */
    private fun showMatch() {
        val match = viewModel.engine.config
        val difficulty = Tiers.difficulty(match.tier).label.uppercase()
        val stadium = Tiers.environment(match.tier).label.uppercase()

        binding.textStartTier.text = getString(
            R.string.cricket_start_tier,
            match.tier,
            difficulty,
            stadium,
        )
        binding.textStartDescription.text = getString(
            R.string.cricket_start_text,
            match.target,
            match.balls,
            match.wickets,
            Tiers.fielders(match.tier).size,
        )
    }
}
