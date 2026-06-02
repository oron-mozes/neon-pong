package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.util.SoundSynth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class PongViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LeaderboardRepository
    val leaderboardEntries: StateFlow<List<LeaderboardEntry>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = LeaderboardRepository(database.leaderboardDao())
        leaderboardEntries = repository.topScores.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // SharedPreferences to save Settings persistently
    private val prefs = application.getSharedPreferences("neon_pong_settings", Context.MODE_PRIVATE)

    // Game Audio Synthesizer
    val soundSynth = SoundSynth()

    // -------------------------------------------------------------
    // Game State variables
    // -------------------------------------------------------------
    enum class MatchState { IDLE, PLAYING, PAUSED, GAME_OVER }

    private val _gameState = MutableStateFlow(MatchState.IDLE)
    val gameState: StateFlow<MatchState> = _gameState.asStateFlow()

    // Screen selection (Dashboard, Game, Leaderboard, Settings)
    enum class Screen { DASHBOARD, GAME, LEADERBOARD, SETTINGS }
    private val _currentScreen = MutableStateFlow(Screen.DASHBOARD)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Coordinates logic system size: 1000f x 1000f
    val logicWidth = 1000f
    val logicHeight = 1000f

    // Paddle specs
    val paddleWidth = 180f
    val paddleHeight = 24f

    // State Variables for positions
    private val _playerPaddleX = MutableStateFlow(500f) // Center coordinate
    val playerPaddleX: StateFlow<Float> = _playerPaddleX.asStateFlow()

    private val _machinePaddleX = MutableStateFlow(500f) // Center coordinate
    val machinePaddleX: StateFlow<Float> = _machinePaddleX.asStateFlow()

    private val _ballX = MutableStateFlow(500f)
    val ballX: StateFlow<Float> = _ballX.asStateFlow()

    private val _ballY = MutableStateFlow(500f)
    val ballY: StateFlow<Float> = _ballY.asStateFlow()

    private val _ballRadius = MutableStateFlow(14f)
    val ballRadius: StateFlow<Float> = _ballRadius.asStateFlow()

    // Statistics
    private val _playerScore = MutableStateFlow(0)
    val playerScore: StateFlow<Int> = _playerScore.asStateFlow()

    private val _machineScore = MutableStateFlow(0)
    val machineScore: StateFlow<Int> = _machineScore.asStateFlow()

    private val _rallyCount = MutableStateFlow(0)
    val rallyCount: StateFlow<Int> = _rallyCount.asStateFlow()

    private val _maxRallyInMatch = MutableStateFlow(0)
    val maxRallyInMatch: StateFlow<Int> = _maxRallyInMatch.asStateFlow()

    // Tilt value received from Activity Sensor (for diagnostics/fallback)
    private val _tiltX = MutableStateFlow(0f)
    val tiltX: StateFlow<Float> = _tiltX.asStateFlow()

    // Particle Visual Feedback Effects list
    data class TrailParticle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        val color: Color,
        var alpha: Float,
        val size: Float,
        val maxLife: Int,
        var age: Int = 0
    )
    private val _particles = MutableStateFlow<List<TrailParticle>>(emptyList())
    val particles: StateFlow<List<TrailParticle>> = _particles.asStateFlow()

    // Last bounce edge tracker to trigger unique flashes on vertical walls
    private val _wallFlashLeft = MutableStateFlow(0f)
    val wallFlashLeft: StateFlow<Float> = _wallFlashLeft.asStateFlow()
    private val _wallFlashRight = MutableStateFlow(0f)
    val wallFlashRight: StateFlow<Float> = _wallFlashRight.asStateFlow()

    // -------------------------------------------------------------
    // Persistent Settings Properties
    // -------------------------------------------------------------
    private val _paddleSensitivity = MutableStateFlow(prefs.getFloat("sensitivity", 1.0f))
    val paddleSensitivity: StateFlow<Float> = _paddleSensitivity.asStateFlow()

    private val _soundVolume = MutableStateFlow(prefs.getFloat("volume", 0.5f))
    val soundVolume: StateFlow<Float> = _soundVolume.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(prefs.getBoolean("haptics", true))
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _tutorialMode = MutableStateFlow(prefs.getBoolean("tutorial", true))
    val tutorialMode: StateFlow<Boolean> = _tutorialMode.asStateFlow()

    private val _showInstructions = MutableStateFlow(false)
    val showInstructions: StateFlow<Boolean> = _showInstructions.asStateFlow()

    private val _countdownVal = MutableStateFlow<Int?>(null)
    val countdownVal: StateFlow<Int?> = _countdownVal.asStateFlow()

    private var activeServerIsMachine = false
    private var serveToPlayerPending = false
    private var countdownJob: Job? = null

    init {
        // Apply persisted volume to Sound Engine
        soundSynth.volume = _soundVolume.value
    }

    // -------------------------------------------------------------
    // Physics & Game Loop Execution
    // -------------------------------------------------------------
    private var gameLoopJob: Job? = null
    private var ballVx = 0f
    private var ballVy = 0f

    fun getCalculatedSpeed(): Float {
        val turnCount = _rallyCount.value
        // base speed starts slow (6.5f) and increases for each turn count (every hit from either player).
        return (6.5f + turnCount * 1.2f).coerceAtMost(25f)
    }

    fun startNewGame() {
        _playerScore.value = 0
        _machineScore.value = 0
        _rallyCount.value = 0
        _maxRallyInMatch.value = 0
        _playerPaddleX.value = 500f
        _machinePaddleX.value = 500f
        val showInst = _tutorialMode.value
        _showInstructions.value = showInst
        _gameState.value = MatchState.PLAYING
        _particles.value = emptyList()
        val firstServeToPlayer = Random.nextBoolean()
        if (showInst) {
            prepareBallForServe(serveToPlayer = firstServeToPlayer)
        } else {
            resetBall(serveToPlayer = firstServeToPlayer)
        }
        startGameLoop()
    }

    fun dismissInstructions() {
        _showInstructions.value = false
        startCountdown()
    }

    private fun prepareBallForServe(serveToPlayer: Boolean) {
        countdownJob?.cancel()
        _countdownVal.value = null
        _rallyCount.value = 0
        serveToPlayerPending = serveToPlayer
        activeServerIsMachine = serveToPlayer // true: ball on machine paddle (top), false: ball on player paddle (bottom)
        
        // Lock ball to serving paddle
        if (activeServerIsMachine) {
            _ballX.value = _machinePaddleX.value
            _ballY.value = 50f + (paddleHeight / 2f) + _ballRadius.value
        } else {
            _ballX.value = _playerPaddleX.value
            _ballY.value = 950f - (paddleHeight / 2f) - _ballRadius.value
        }
        ballVx = 0f
        ballVy = 0f
    }

    private fun resetBall(serveToPlayer: Boolean) {
        prepareBallForServe(serveToPlayer)
        startCountdown()
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _countdownVal.value = 3
            soundSynth.playTone(400.0, 120)
            delay(800)
            _countdownVal.value = 2
            soundSynth.playTone(400.0, 120)
            delay(800)
            _countdownVal.value = 1
            soundSynth.playTone(400.0, 120)
            delay(800)
            _countdownVal.value = 0
            soundSynth.playTone(800.0, 200)
            
            // Release ball
            val speed = getCalculatedSpeed()
            val angleDeg = if (serveToPlayerPending) {
                Random.nextFloat() * 60f + 60f // Downward
            } else {
                Random.nextFloat() * 60f + 240f // Upward
            }
            val angleRad = Math.toRadians(angleDeg.toDouble())
            ballVx = (speed * cos(angleRad)).toFloat()
            ballVy = (speed * sin(angleRad)).toFloat()
            
            delay(500)
            _countdownVal.value = null
        }
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (_gameState.value == MatchState.PLAYING) {
                updatePhysics()
                delay(16) // Approx 60 frames per second
            }
        }
    }

    fun pauseGame() {
        if (_gameState.value == MatchState.PLAYING) {
            _gameState.value = MatchState.PAUSED
            gameLoopJob?.cancel()
        }
    }

    fun resumeGame() {
        if (_gameState.value == MatchState.PAUSED) {
            _gameState.value = MatchState.PLAYING
            startGameLoop()
        }
    }

    fun exitGameToDashboard() {
        _gameState.value = MatchState.IDLE
        gameLoopJob?.cancel()
        countdownJob?.cancel()
        _countdownVal.value = null
        navigateTo(Screen.DASHBOARD)
    }

    // Called continuously by the loop to evaluate coordinates and AI
    private fun updatePhysics() {
        // 1. Horizontal Boundary Flashes decay
        if (_wallFlashLeft.value > 0f) _wallFlashLeft.value = (_wallFlashLeft.value - 0.08f).coerceAtLeast(0f)
        if (_wallFlashRight.value > 0f) _wallFlashRight.value = (_wallFlashRight.value - 0.08f).coerceAtLeast(0f)

        // 2. Refresh Particle life ages and remove dead sparks
        _particles.value = _particles.value.mapNotNull { particle ->
            particle.age++
            particle.x += particle.vx
            particle.y += particle.vy
            particle.vx *= 0.95f // drag friction
            particle.vy *= 0.95f
            particle.alpha = (1.0f - (particle.age.toFloat() / particle.maxLife.toFloat())).coerceIn(0f, 1f)
            if (particle.age < particle.maxLife) particle else null
        }

        // 3. Move Player Paddle according to tilt sensor parameter
        val sensitivityCoeff = _paddleSensitivity.value * 2.8f
        val currentX = _playerPaddleX.value
        // Steer paddle continuously using the current tilt degree
        val updatedPlayerX = (currentX + (_tiltX.value * sensitivityCoeff)).coerceIn(
            paddleWidth / 2f,
            logicWidth - (paddleWidth / 2f)
        )
        _playerPaddleX.value = updatedPlayerX

        // 4. Progressive difficulty AI: Move Machine Paddle to track Ball
        // Difficulty scaling parameters based on current rally length
        val currentRally = _rallyCount.value
        val baseAiSpeed = 6.0f
        val aiSpeedIncrement = 0.5f
        val maxAiSpeed = 24.0f
        val currentAiSpeed = (baseAiSpeed + (currentRally * aiSpeedIncrement)).coerceAtMost(maxAiSpeed)

        val hasCountdown = _countdownVal.value != null && _countdownVal.value != 0
        val instructionsActive = _showInstructions.value

        if (instructionsActive || hasCountdown) {
            if (activeServerIsMachine) {
                _ballX.value = _machinePaddleX.value
                _ballY.value = 50f + (paddleHeight / 2f) + _ballRadius.value
            } else {
                _ballX.value = _playerPaddleX.value
                _ballY.value = 950f - (paddleHeight / 2f) - _ballRadius.value
            }
            ballVx = 0f
            ballVy = 0f

            // Still let machine drift toward ball center if needed during countdown
            val targetMachineX = _ballX.value
            val diffX = targetMachineX - _machinePaddleX.value
            val step = currentAiSpeed.coerceAtMost(Math.abs(diffX)) * (if (diffX >= 0f) 1f else -1f)
            _machinePaddleX.value = (_machinePaddleX.value + step).coerceIn(
                paddleWidth / 2f,
                logicWidth - (paddleWidth / 2f)
            )
            return
        }

        val targetMachineX = _ballX.value
        val diffX = targetMachineX - _machinePaddleX.value
        val step = currentAiSpeed.coerceAtMost(Math.abs(diffX)) * (if (diffX >= 0f) 1f else -1f)
        _machinePaddleX.value = (_machinePaddleX.value + step).coerceIn(
            paddleWidth / 2f,
            logicWidth - (paddleWidth / 2f)
        )

        // 5. Progress Ball Position
        var nextBallX = _ballX.value + ballVx
        var nextBallY = _ballY.value + ballVy

        val radius = _ballRadius.value

        // 6. Horizontal wall collision
        if (nextBallX - radius <= 0f) {
            nextBallX = radius
            ballVx = -ballVx
            _wallFlashLeft.value = 1.0f
            triggerWallBounceEffect()
        } else if (nextBallX + radius >= logicWidth) {
            nextBallX = logicWidth - radius
            ballVx = -ballVx
            _wallFlashRight.value = 1.0f
            triggerWallBounceEffect()
        }

        // 7. Paddle Collision Mechanics
        // User Paddle at bottom (Y logic position 950)
        val playerPaddleTop = 950f - (paddleHeight / 2f)
        val playerPaddleBottom = 950f + (paddleHeight / 2f)
        val playerPaddleLeft = _playerPaddleX.value - (paddleWidth / 2f)
        val playerPaddleRight = _playerPaddleX.value + (paddleWidth / 2f)

        // Ball heading downwards colliding with player paddle top boundary
        if (ballVy > 0f && nextBallY + radius >= playerPaddleTop && nextBallY - radius <= playerPaddleBottom) {
            if (nextBallX >= playerPaddleLeft && nextBallX <= playerPaddleRight) {
                // Smooth bounce back
                _ballY.value = playerPaddleTop - radius
                
                // Determine how far off center the ball hit is to steer angle return
                val hitFactor = (nextBallX - _playerPaddleX.value) / (paddleWidth / 2f) // Range -1f to 1f
                bounceOffPaddle(hitFactor, headingUpward = true)
                return
            }
        }

        // Machine Paddle at top (Y logic position 50)
        val machinePaddleTop = 50f - (paddleHeight / 2f)
        val machinePaddleBottom = 50f + (paddleHeight / 2f)
        val machinePaddleLeft = _machinePaddleX.value - (paddleWidth / 2f)
        val machinePaddleRight = _machinePaddleX.value + (paddleWidth / 2f)

        // Ball heading upwards colliding with machine paddle bottom boundary
        if (ballVy < 0f && nextBallY - radius <= machinePaddleBottom && nextBallY + radius >= machinePaddleTop) {
            if (nextBallX >= machinePaddleLeft && nextBallX <= machinePaddleRight) {
                // Smooth bounce back
                _ballY.value = machinePaddleBottom + radius
                
                // Track hit offset for response steering
                val hitFactor = (nextBallX - _machinePaddleX.value) / (paddleWidth / 2f)
                bounceOffPaddle(hitFactor, headingUpward = false)
                return
            }
        }

        // 8. Handle Scoring Boundary Goals
        if (nextBallY - radius > logicHeight) {
            // Player missed: Machine scores one point!
            _machineScore.value += 1
            triggerMachineScoredEffect()
            if (_machineScore.value >= 7) {
                endMatch(userWon = false)
            } else {
                resetBall(serveToPlayer = true)
            }
            return
        } else if (nextBallY + radius < 0f) {
            // Machine missed: Player scores one point!
            _playerScore.value += 1
            triggerPlayerScoredEffect()
            if (_playerScore.value >= 7) {
                endMatch(userWon = true)
            } else {
                resetBall(serveToPlayer = false)
            }
            return
        }

        // Commit ball coordinates
        _ballX.value = nextBallX
        _ballY.value = nextBallY
    }

    private fun bounceOffPaddle(hitFactor: Float, headingUpward: Boolean) {
        _rallyCount.value += 1
        if (_rallyCount.value > _maxRallyInMatch.value) {
            _maxRallyInMatch.value = _rallyCount.value
        }

        // Progressive Difficulty: Speed up the ball velocity based on turn count level!
        val speedFactor = getCalculatedSpeed()

        // Calculate bounce-back angle based on where the ball landed on the paddle
        // Left paddle edge steers steeper left, right edge steers steeper right.
        val maxSpreadDegrees = 60f
        val angleOffsetDeg = hitFactor * maxSpreadDegrees
        
        val targetAngleDeg = if (headingUpward) {
            270f + angleOffsetDeg // Aim upwards
        } else {
            90f - angleOffsetDeg // Aim downwards
        }
        
        val angleRad = Math.toRadians(targetAngleDeg.toDouble())
        ballVx = (speedFactor * cos(angleRad)).toFloat()
        ballVy = (speedFactor * sin(angleRad)).toFloat()

        // Produce audio sound effect & physical haptics
        triggerPaddleHitEffects(if (headingUpward) _playerPaddleX.value else _machinePaddleX.value, headingUpward)
    }

    private fun Math.signval(v: Float): Float = if (v >= 0) 1.0f else -1.0f

    // -------------------------------------------------------------
    // Audio Synth, Vibrations, and Particles Controllers
    // -------------------------------------------------------------
    private fun triggerPaddleHitEffects(paddleX: Float, playerPaddle: Boolean) {
        // Neon Particles bursts
        val impactY = if (playerPaddle) 938f else 62f
        val burstColor = if (playerPaddle) Color(0xFF00FFCC) else Color(0xFFFF007F) // Neon Mint or Pink sparks
        
        val sparks = List(14) {
            val speed = Random.nextFloat() * 8f + 3f
            val angle = Random.nextFloat() * 2.0 * Math.PI
            val vx = (speed * cos(angle)).toFloat()
            // Pull vector directions slightly towards court center
            val vy = (speed * sin(angle)).toFloat() + (if (playerPaddle) -3f else 3f)
            TrailParticle(
                x = _ballX.value,
                y = impactY,
                vx = vx,
                vy = vy,
                color = burstColor,
                alpha = 1.0f,
                size = Random.nextFloat() * 6f * dpToPx() + 3f * dpToPx(),
                maxLife = Random.nextInt(20, 35)
            )
        }
        _particles.value = _particles.value + sparks

        // Programmatic synth sound effect
        viewModelScope.launch {
            soundSynth.playPaddleHit()
        }

        // Haptic rumble
        if (_hapticEnabled.value) {
            vibrateAppDevice(80, 220) // Medium crisp pulse
        }
    }

    private fun triggerWallBounceEffect() {
        viewModelScope.launch {
            soundSynth.playWallBounce()
        }
        if (_hapticEnabled.value) {
            vibrateAppDevice(40, 100) // Soft haptic pulse
        }
    }

    private fun triggerPlayerScoredEffect() {
        // Celebrate score with particles explosion
        val scoreColor = Color(0xFF00FFCC)
        val scoreSparks = List(25) {
            val speed = Random.nextFloat() * 12f + 4f
            val angle = Random.nextFloat() * 2.0 * Math.PI
            TrailParticle(
                x = _ballX.value,
                y = 50f,
                vx = (speed * cos(angle)).toFloat(),
                vy = (speed * sin(angle)).toFloat(),
                color = scoreColor,
                alpha = 1.0F,
                size = Random.nextFloat() * 10f + 5f,
                maxLife = Random.nextInt(35, 55)
            )
        }
        _particles.value = _particles.value + scoreSparks

        viewModelScope.launch {
            soundSynth.playScorePoint()
        }
        if (_hapticEnabled.value) {
            vibrateAppDevice(150, 255)
        }
    }

    private fun triggerMachineScoredEffect() {
        val pinkColor = Color(0xFFFF007F)
        val scoreSparks = List(25) {
            val speed = Random.nextFloat() * 12f + 4f
            val angle = Random.nextFloat() * 2.0 * Math.PI
            TrailParticle(
                x = _ballX.value,
                y = 950f,
                vx = (speed * cos(angle)).toFloat(),
                vy = (speed * sin(angle)).toFloat(),
                color = pinkColor,
                alpha = 1.0F,
                size = Random.nextFloat() * 10f + 5f,
                maxLife = Random.nextInt(35, 55)
            )
        }
        _particles.value = _particles.value + scoreSparks

        viewModelScope.launch {
            soundSynth.playMachScorePoint()
        }
        if (_hapticEnabled.value) {
            vibrateAppDevice(300, 180)
        }
    }

    private fun endMatch(userWon: Boolean) {
        _gameState.value = MatchState.GAME_OVER
        gameLoopJob?.cancel()
        countdownJob?.cancel()
        _countdownVal.value = null

        viewModelScope.launch {
            // Save top scores into Dao Leaderboard
            repository.addEntry(
                LeaderboardEntry(
                    playerName = "PLAYER",
                    score = _playerScore.value * 1000 + _maxRallyInMatch.value * 50,
                    maxRally = _maxRallyInMatch.value
                )
            )

            if (userWon) {
                soundSynth.playGameOverWin()
            } else {
                soundSynth.playGameOverLose()
            }
        }
    }

    private fun dpToPx(): Float = 2.0f // fallback multiplier

    // -------------------------------------------------------------
    // Device Haptic Vibration Trigger Handler
    // -------------------------------------------------------------
    private fun vibrateAppDevice(durationMs: Long, amplitude: Int) {
        try {
            val context = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val clampedAmplitude = amplitude.coerceIn(1, 255)
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, clampedAmplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // -------------------------------------------------------------
    // Screen Navigator & Fallback Input Touch Controls
    // -------------------------------------------------------------
    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun onTiltValueUpdated(rawX: Float) {
        // Accelerometer sensor provides continuous values.
        // Tilting phone right generates negative Accelerometer X.
        // We invert rawX so tilting right moves the paddle right, and tilting left moves paddle left.
        _tiltX.value = -rawX
    }

    // Manual Touch coordinate handler, ensuring playability on computer simulations/emulator
    fun onManualTouchDrag(percentX: Float) {
        val targetX = percentX * logicWidth
        _playerPaddleX.value = targetX.coerceIn(paddleWidth / 2f, logicWidth - (paddleWidth / 2f))
    }

    // -------------------------------------------------------------
    // Custom Preferences Config Changes
    // -------------------------------------------------------------
    fun updateSensitivity(value: Float) {
        _paddleSensitivity.value = value
        prefs.edit().putFloat("sensitivity", value).apply()
    }

    fun updateVolume(value: Float) {
        _soundVolume.value = value
        soundSynth.volume = value
        prefs.edit().putFloat("volume", value).apply()
    }

    fun updateHaptics(enabled: Boolean) {
        _hapticEnabled.value = enabled
        prefs.edit().putBoolean("haptics", enabled).apply()
    }

    fun updateTutorialMode(enabled: Boolean) {
        _tutorialMode.value = enabled
        prefs.edit().putBoolean("tutorial", enabled).apply()
    }

    fun clearAllLeaderboards() {
        viewModelScope.launch {
            repository.clearLeaderboard()
        }
    }
}
