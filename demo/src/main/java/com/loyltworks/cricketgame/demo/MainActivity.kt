package com.loyltworks.cricketgame.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.loyltworks.cricketgame.CricketGame
import com.loyltworks.cricketgame.demo.databinding.ActivityMainBinding

/** Only for checking the library: one button that opens the game. */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonPlayCricket.setOnClickListener {
            CricketGame.start(this)
        }
    }
}
