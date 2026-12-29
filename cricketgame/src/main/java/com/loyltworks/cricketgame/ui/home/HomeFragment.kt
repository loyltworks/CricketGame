package com.loyltworks.cricketgame.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.databinding.CricketFragmentHomeBinding
import com.loyltworks.cricketgame.ui.GameViewModel
import com.loyltworks.cricketgame.ui.addSystemBarPadding
import com.loyltworks.cricketgame.ui.navigateTo

/** The first screen. It has only the Start Game button. Layout: cricket_fragment_home.xml. */
class HomeFragment : Fragment() {
    private val viewModel: GameViewModel by activityViewModels()

    /** The views of the layout. */
    private lateinit var binding: CricketFragmentHomeBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = CricketFragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.root.addSystemBarPadding(addTop = true, addBottom = true)

        // The button works as soon as the saved progress is loaded.
        viewModel.progress.observe(viewLifecycleOwner) { progress ->
            binding.buttonStartGame.isEnabled = true
            binding.buttonStartGame.setOnClickListener {
                openTier(progress.unlockedTier)
            }
        }
    }

    /** Opens the match screen. The Cricket Chase popup opens there by itself. */
    private fun openTier(tier: Int) {
        viewModel.startTier(tier)
        navigateTo(R.id.action_home_to_game)
    }
}
