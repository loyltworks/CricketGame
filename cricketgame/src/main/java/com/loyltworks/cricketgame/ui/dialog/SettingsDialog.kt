package com.loyltworks.cricketgame.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketDialogSettingsBinding
import com.loyltworks.cricketgame.ui.navigateTo

/**
 * Sound, vibration and Reduce Motion. It is opened from the pause menu.
 * Layout: cricket_dialog_settings.xml.
 */
class SettingsDialog : BaseGameDialog() {
    /** The views of the layout. */
    private lateinit var binding: CricketDialogSettingsBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketDialogSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showSavedSettings()
        setUpSwitches()

        binding.buttonBack.setOnClickListener {
            goBackToPauseMenu()
        }
        binding.buttonClose.setOnClickListener {
            continueMatch()
        }
    }

    private fun showSavedSettings() {
        val settings = viewModel.currentSettings
        binding.switchSound.isChecked = settings.isSoundEnabled
        binding.switchHaptics.isChecked = settings.isHapticsEnabled
        binding.switchReduceMotion.isChecked = settings.isReduceMotionEnabled
    }

    /** Every change is saved immediately. */
    private fun setUpSwitches() {
        binding.switchSound.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setSound(isChecked)
        }
        binding.switchHaptics.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setHaptics(isChecked)
        }
        binding.switchReduceMotion.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setReduceMotion(isChecked)
        }
    }

    override fun onBackPressed() {
        goBackToPauseMenu()
    }

    private fun goBackToPauseMenu() {
        navigateTo(R.id.action_settings_to_pause)
    }
}
