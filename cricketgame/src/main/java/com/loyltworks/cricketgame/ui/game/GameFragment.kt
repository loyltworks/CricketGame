package com.loyltworks.cricketgame.ui.game

import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketFragmentGameBinding
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.ui.GameViewModel
import com.loyltworks.cricketgame.ui.UiState
import com.loyltworks.cricketgame.ui.addSystemBarPadding
import com.loyltworks.cricketgame.ui.navigateTo

/**
 * The match screen. Layout: cricket_fragment_game.xml.
 *
 * [GameView] draws the field and [GameScoreboard] fills the scoreboard.
 */
class GameFragment : Fragment(), GameView.Listener {
    private val viewModel: GameViewModel by activityViewModels()

    /** The views of the layout. */
    private lateinit var binding: CricketFragmentGameBinding

    private lateinit var scoreboard: GameScoreboard

    /** The last scoreboard version that was drawn. */
    private var shownScoreboardVersion = -1

    /** True when the user has already pressed Back. */
    private var isExiting = false

    // ---- Lifecycle ----

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketFragmentGameBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.header.addSystemBarPadding(addTop = true, addBottom = false)
        binding.buttonArea.addSystemBarPadding(addTop = false, addBottom = true)

        scoreboard = GameScoreboard(binding)
        shownScoreboardVersion = -1
        binding.gameView.listener = this
        setUpButtons()
        setUpBackButton()

        viewModel.state.observe(viewLifecycleOwner) { state ->
            showState(state)
        }
        viewModel.settings.observe(viewLifecycleOwner) {
            updateReduceMotion()
        }
    }

    override fun onResume() {
        super.onResume()
        // The user may have changed the Android animation setting while the app was hidden.
        updateReduceMotion()
    }

    override fun onPause() {
        // The user may leave the app, so pause the match and stop the frame loop.
        viewModel.onHidden()
        binding.gameView.setRunning(false)
        super.onPause()
    }

    override fun onDestroyView() {
        binding.gameView.listener = null
        super.onDestroyView()
    }

    // ---- Buttons ----

    private fun setUpButtons() {
        binding.buttonBack.setOnClickListener {
            exitMatch()
        }
        binding.buttonPause.setOnClickListener {
            openPauseDialog()
        }
        binding.resumeOverlay.setOnClickListener {
            viewModel.resume()
        }
    }

    /** The Back button and the Back gesture of the phone also leave the match. */
    private fun setUpBackButton() {
        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                exitMatch()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backCallback)
    }

    /** Stops everything and goes back to the home screen. */
    private fun exitMatch() {
        // The user may press Back two times very fast.
        if (isExiting) {
            return
        }
        isExiting = true
        binding.gameView.setRunning(false)
        findNavController().popBackStack(R.id.homeFragment, false)
        viewModel.leaveMatch()
    }

    private fun openPauseDialog() {
        viewModel.pause()
        navigateTo(R.id.action_game_to_pause)
    }

    // ---- State ----

    private fun showState(state: UiState) {
        if (isExiting) {
            return
        }

        // Android can restart the app here without a match, for example after a long time in the
        // background. Then we go back to the home screen.
        if (!state.isInMatch) {
            findNavController().popBackStack(R.id.homeFragment, false)
            return
        }

        val hasScoreboardChanged = shownScoreboardVersion != state.scoreboardVersion
        if (hasScoreboardChanged) {
            shownScoreboardVersion = state.scoreboardVersion
            binding.gameView.bind(viewModel.engine, viewModel.renderer)
            scoreboard.render(viewModel.engine)
        }

        binding.resumeOverlay.isVisible = state.isWaitingForTap
        binding.gameView.setRunning(state.isRunning)
        binding.gameView.keepScreenOn = state.isRunning

        // A new tier begins with the Cricket Chase popup.
        if (state.isWaitingForStart) {
            navigateTo(R.id.action_game_to_start)
        }

        // WIN STEP 7: the match is over, so open the result dialog.
        if (state.isResultReady) {
            navigateTo(R.id.action_game_to_result)
        }
    }

    /** Uses less movement when the app or Android asks for it. */
    private fun updateReduceMotion() {
        val animationScale = Settings.Global.getFloat(
            requireContext().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        val isOffInAndroid = animationScale == 0f
        val isOffInApp = viewModel.currentSettings.isReduceMotionEnabled
        viewModel.renderer.isReduceMotionEnabled = isOffInAndroid || isOffInApp
    }

    // ---- Calls from GameView ----

    override fun onFrame(seconds: Float) {
        viewModel.onFrame(seconds)
    }

    /** SIX STEP 2: send the swipe to the ViewModel. */
    override fun onPlayShot(direction: ShotDirection, secondsSinceFrame: Float) {
        viewModel.playShot(direction, secondsSinceFrame)
    }
}
