package com.loyltworks.cricketgame.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketDialogPauseBinding
import com.loyltworks.cricketgame.ui.navigateTo

/** The pause menu. Layout: cricket_dialog_pause.xml. */
class PauseDialog : BaseGameDialog() {
    /** The views of the layout. */
    private lateinit var binding: CricketDialogPauseBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketDialogPauseBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.buttonResume.setOnClickListener {
            continueMatch()
        }
        binding.buttonClose.setOnClickListener {
            continueMatch()
        }
        binding.buttonPauseStatistics.setOnClickListener {
            navigateTo(R.id.action_pause_to_statistics)
        }
        binding.buttonPauseSettings.setOnClickListener {
            navigateTo(R.id.action_pause_to_settings)
        }
        binding.buttonRestart.setOnClickListener {
            closeDialog()
            viewModel.restart()
        }
        binding.buttonExit.setOnClickListener {
            leaveGame()
        }
    }

    /** The match must not continue by accident, so it waits for a tap on the field. */
    override fun onBackPressed() {
        closeDialog()
        viewModel.waitForTap()
    }

    private fun closeDialog() {
        findNavController().popBackStack(R.id.pauseDialog, true)
    }
}
