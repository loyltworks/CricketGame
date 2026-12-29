package com.loyltworks.cricketgame

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.loyltworks.cricketgame.databinding.CricketActivityGameBinding
import com.loyltworks.cricketgame.feedback.GameFeedback
import com.loyltworks.cricketgame.ui.GameViewModel

/** The only activity of the game. Other apps open it with [CricketGame.start]. */
class CricketGameActivity : AppCompatActivity() {
    private lateinit var binding: CricketActivityGameBinding
    private lateinit var viewModel: GameViewModel
    private lateinit var feedback: GameFeedback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        drawBehindSystemBars()

        binding = CricketActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[GameViewModel::class.java]
        feedback = GameFeedback(this, lifecycleScope, binding.root)
        observeSettings()
    }

    override fun onStart() {
        super.onStart()
        viewModel.eventListener = { event ->
            feedback.onEvent(event)
        }
    }

    override fun onStop() {
        viewModel.eventListener = null
        super.onStop()
    }

    override fun onDestroy() {
        feedback.release()
        super.onDestroy()
    }

    private fun drawBehindSystemBars() {
        val transparentBar = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(
            statusBarStyle = transparentBar,
            navigationBarStyle = transparentBar,
        )
    }

    private fun observeSettings() {
        viewModel.settings.observe(this) { settings ->
            feedback.isSoundEnabled = settings.isSoundEnabled
            feedback.isHapticsEnabled = settings.isHapticsEnabled
        }
    }
}
