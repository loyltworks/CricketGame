package com.loyltworks.cricketgame.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.loyltworks.cricketgame.data.GameProgressRepository
import com.loyltworks.cricketgame.domain.engine.CricketGameEngine
import com.loyltworks.cricketgame.domain.engine.GameEvent
import com.loyltworks.cricketgame.domain.engine.GameTiming
import com.loyltworks.cricketgame.domain.engine.Tiers
import com.loyltworks.cricketgame.domain.model.Achievement
import com.loyltworks.cricketgame.domain.model.GameProgress
import com.loyltworks.cricketgame.domain.model.GameSettings
import com.loyltworks.cricketgame.domain.model.MatchConfig
import com.loyltworks.cricketgame.domain.model.MatchMode
import com.loyltworks.cricketgame.domain.model.MatchPhase
import com.loyltworks.cricketgame.domain.model.ShotDirection
import com.loyltworks.cricketgame.render.GameRenderer
import com.loyltworks.cricketgame.util.limit
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameProgressRepository(application)

    // ---- LiveData for the screens ----

    /** Saved progress. It updates by itself when a match is saved. */
    val progress: LiveData<GameProgress> = repository.progress.asLiveData()

    /** Saved settings. It updates by itself when a switch is changed. */
    val settings: LiveData<GameSettings> = repository.settings.asLiveData()

    /** Only this class can change the state. The screens can only observe it. */
    private val _state = MutableLiveData(UiState())
    val state: LiveData<UiState> = _state

    // LiveData values can be null before the first load, so these return a default instead.

    val currentState: UiState
        get() = _state.value ?: UiState()

    val currentProgress: GameProgress
        get() = progress.value ?: GameProgress()

    val currentSettings: GameSettings
        get() = settings.value ?: GameSettings()

    // ---- The current match --------------------------------------------------------------------

    /** Draws the match. */
    val renderer = GameRenderer()

    /** Plays the match. Every new match gets a new engine. */
    var engine = CricketGameEngine(Tiers.match(1, 1L))
        private set

    /** Plays sounds and vibration. CricketGameActivity sets it while the app is visible. */
    var eventListener: ((GameEvent) -> Unit)? = null

    /** Achievements that the player got in this match. */
    private var newAchievements = emptyList<Achievement>()

    /** The game waits this long after "Resume", so the player can get ready. */
    private var resumeDelay = 0f

    /** The last scoreboard version that was sent to the screen. */
    private var lastScoreboardVersion = 0

    // ---- Start a match ------------------------------------------------------------------------

    /** Prepares a tier. The match begins when the player presses START CHASE in the popup. */
    fun startTier(tier: Int) {
        if (isTierUnlocked(tier)) {
            val match = Tiers.match(tier, newSeed())
            startMatch(match, showStartPopup = true)
        }
    }

    /** The player pressed START CHASE. */
    fun beginMatch() {
        _state.value = currentState.copy(isPaused = false, isWaitingForStart = false)
    }

    /** WIN STEP 9: the player pressed Next Tier. */
    fun nextTier() {
        val nextTier = engine.config.tier + 1
        startTier(minOf(nextTier, Tiers.COUNT))
    }

    /** A practice over in which every ball goes to one side. */
    fun startPractice(side: ShotDirection) {
        val match = Tiers.practice(engine.config.tier, newSeed(), side)
        startMatch(match, showStartPopup = false)
    }

    /** Plays the same tier again, with different balls. */
    fun restart() {
        val match = engine.config.copy(seed = newSeed())
        startMatch(match, showStartPopup = false)
    }

    private fun startMatch(match: MatchConfig, showStartPopup: Boolean) {
        engine = CricketGameEngine(match)
        renderer.reset()
        newAchievements = emptyList()
        resumeDelay = 0f
        lastScoreboardVersion = engine.scoreboardVersion

        _state.value = UiState(
            isInMatch = true,
            isPaused = showStartPopup,
            isWaitingForStart = showStartPopup,
            scoreboardVersion = currentState.scoreboardVersion + 1,
        )
    }

    /** A different number every time, so every match has different balls. */
    private fun newSeed(): Long {
        return System.nanoTime()
    }

    private fun isTierUnlocked(tier: Int): Boolean {
        return tier <= currentProgress.unlockedTier || isTierJustWon(tier)
    }

    /** The saved progress can come a moment later, so we also look at the match just won. */
    private fun isTierJustWon(tier: Int): Boolean {
        val result = currentState.result
        if (result == null) {
            return false
        }
        val hasWonTierMatch = result.isWon && result.config.mode == MatchMode.TIER
        val isNextTier = tier == result.config.tier + 1
        return hasWonTierMatch && isNextTier
    }

    // ---- Play ---------------------------------------------------------------------------------

    /** GameView calls this in every frame. */
    fun onFrame(seconds: Float) {
        if (!currentState.isRunning) {
            return
        }
        if (resumeDelay > 0f) {
            resumeDelay = resumeDelay - seconds
            return
        }

        val frameSeconds = limit(seconds, 0f, GameTiming.MAX_FRAME)
        engine.advance(frameSeconds)
        handleEvents()
        renderer.update(engine, frameSeconds)
        updateScoreboard()
    }

    /** SIX STEP 3: send the swipe to the engine, but not while the game is paused. */
    fun playShot(direction: ShotDirection, secondsSinceFrame: Float) {
        val isWaiting = resumeDelay > 0f
        if (currentState.isRunning && !isWaiting) {
            engine.playShot(direction, secondsSinceFrame)
        }
    }

    /** Tells the screen to show the new score, but only when something has changed. */
    private fun updateScoreboard() {
        if (engine.scoreboardVersion != lastScoreboardVersion) {
            lastScoreboardVersion = engine.scoreboardVersion
            _state.value = currentState.copy(scoreboardVersion = currentState.scoreboardVersion + 1)
        }
    }

    private fun handleEvents() {
        var event = engine.pollEvent()
        while (event != null) {
            handleEvent(event)
            event = engine.pollEvent()
        }
    }

    /** The engine tells us that something has happened, for example Six or MatchWon. */
    private fun handleEvent(event: GameEvent) {
        // SIX STEP 8: show the effect on the field and play the sound.
        renderer.onEvent(event)
        eventListener?.invoke(event)

        when (event) {
            // Save immediately, so nothing is lost when the player leaves during the celebration.
            is GameEvent.MatchWon -> saveMatch()
            is GameEvent.MatchLost -> saveMatch()
            is GameEvent.Finished -> showResult()
            else -> Unit
        }
    }

    // ---- End of the match ---------------------------------------------------------------------

    /** WIN STEP 3: save the match. The next tier is opened here too. */
    private fun saveMatch() {
        val result = engine.result()
        viewModelScope.launch {
            // NonCancellable: finish saving even when the app is closing.
            withContext(NonCancellable) {
                newAchievements = repository.saveMatch(result)
            }
        }
    }

    /** WIN STEP 6: put the result in the LiveData. GameFragment observes it. */
    private fun showResult() {
        _state.value = currentState.copy(
            isPaused = true,
            isWaitingForTap = false,
            result = engine.result(),
            newAchievements = newAchievements,
        )
    }

    // ---- Pause and leave ----------------------------------------------------------------------

    fun pause() {
        _state.value = currentState.copy(isPaused = true, isWaitingForTap = false)
    }

    /** Pauses without a dialog. The match continues when the player taps the field. */
    fun waitForTap() {
        _state.value = currentState.copy(isPaused = true, isWaitingForTap = true)
    }

    fun resume() {
        // A finished match cannot continue. It stays paused, and the result dialog opens.
        val isFinished = currentState.isResultReady

        // Give the player a moment to get ready when the ball was already in the air.
        if (engine.phase == MatchPhase.FLIGHT) {
            resumeDelay = 0.7f
        }
        _state.value = currentState.copy(isPaused = isFinished, isWaitingForTap = false)
    }

    /** Call this when the player goes back to the home screen. */
    fun leaveMatch() {
        _state.value = UiState(
            isInMatch = false,
            scoreboardVersion = currentState.scoreboardVersion + 1,
        )
    }

    /** Call this when the app is not visible any more. */
    fun onHidden() {
        if (currentState.isRunning) {
            waitForTap()
        }
    }

    // ---- Settings -----------------------------------------------------------------------------

    fun setSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSound(enabled)
        }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHaptics(enabled)
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            repository.setReduceMotion(enabled)
        }
    }
}
