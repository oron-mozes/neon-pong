package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LeaderboardEntry
import com.example.ui.theme.*
import com.example.viewmodel.PongViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PongMainScreen(
    viewModel: PongViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkSlateBg)
    ) {
        CyberMatrixBg()

        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(220))
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                PongViewModel.Screen.DASHBOARD -> DashboardView(viewModel)
                PongViewModel.Screen.GAME -> GameArenaView(viewModel)
                PongViewModel.Screen.LEADERBOARD -> LeaderboardView(viewModel)
                PongViewModel.Screen.SETTINGS -> SettingsView(viewModel)
            }
        }
    }
}

// ---------------------------------------------------------------------
// 1. Dashboard View
// ---------------------------------------------------------------------
@Composable
fun DashboardView(viewModel: PongViewModel) {
    val leaderboard by viewModel.leaderboardEntries.collectAsStateWithLifecycle()
    val personalBest = leaderboard.firstOrNull()?.score ?: 0
    val maxRally = leaderboard.firstOrNull()?.maxRally ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Title block
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "NEON PONG",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 46.sp,
                    color = NeonPink.copy(alpha = 0.2f),
                    modifier = Modifier.offset(y = 2.dp)
                )
                Text(
                    text = "NEON PONG",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 44.sp,
                    color = NeonCyan,
                    letterSpacing = 4.sp
                )
            }
            Text(
                text = "CYBERPUNK ACCELEROMETER ACCENTS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = ElectricViolet,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Leaderboard PB display
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .background(DarkSurfaceCard.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .border(1.dp, Slate800, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Trophy PB",
                tint = NeonCyan,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "PERSONAL BEST",
                fontFamily = FontFamily.Monospace,
                color = GrayTextMuted,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = String.format("%,d XP", personalBest),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
                color = LightTextPrimary
            )
            if (maxRally > 0) {
                Text(
                    text = "MAX COLLISION RALLY: $maxRally",
                    fontFamily = FontFamily.Monospace,
                    color = NeonPink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (leaderboard.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Slate800, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "ELITE PILOTS PREVIEW",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = GrayTextMuted,
                    letterSpacing = 1.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(6.dp))
                leaderboard.take(3).forEachIndexed { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${index + 1}.",
                                fontFamily = FontFamily.Monospace,
                                color = if (index == 0) NeonCyan else GrayTextMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "PILOT_${entry.id}",
                                fontFamily = FontFamily.Monospace,
                                color = LightTextPrimary.copy(alpha = 0.9f),
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "${entry.score} XP",
                            fontFamily = FontFamily.Monospace,
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Control Panel
        Column(
            modifier = Modifier
                .widthIn(max = 350.dp)
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = {
                    viewModel.navigateTo(PongViewModel.Screen.GAME)
                    viewModel.startNewGame()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_game_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NeonCyan, NeonPink)
                            ),
                            RoundedCornerShape(16.dp)
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "START ARCADES MATCH",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.navigateTo(PongViewModel.Screen.LEADERBOARD) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("leaderboards_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Slate800),
                    border = BorderStroke(1.dp, Slate700.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Star, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("LEADERS", fontFamily = FontFamily.Monospace, color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = { viewModel.navigateTo(PongViewModel.Screen.SETTINGS) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("settings_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Slate800),
                    border = BorderStroke(1.dp, Slate700.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Settings, null, tint = NeonPink, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SETTINGS", fontFamily = FontFamily.Monospace, color = NeonPink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 2. Game Match View
// ---------------------------------------------------------------------
@Composable
fun GameArenaView(viewModel: PongViewModel) {
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val playerScore by viewModel.playerScore.collectAsStateWithLifecycle()
    val machineScore by viewModel.machineScore.collectAsStateWithLifecycle()
    val rallyCount by viewModel.rallyCount.collectAsStateWithLifecycle()
    val maxRallyInMatch by viewModel.maxRallyInMatch.collectAsStateWithLifecycle()

    val ballX by viewModel.ballX.collectAsStateWithLifecycle()
    val ballY by viewModel.ballY.collectAsStateWithLifecycle()
    val ballRadius by viewModel.ballRadius.collectAsStateWithLifecycle()

    val playerX by viewModel.playerPaddleX.collectAsStateWithLifecycle()
    val machineX by viewModel.machinePaddleX.collectAsStateWithLifecycle()

    val particles by viewModel.particles.collectAsStateWithLifecycle()
    val wallFlashLeft by viewModel.wallFlashLeft.collectAsStateWithLifecycle()
    val wallFlashRight by viewModel.wallFlashRight.collectAsStateWithLifecycle()

    val tutorialMode by viewModel.tutorialMode.collectAsStateWithLifecycle()
    val showStartTutorialOverlay by viewModel.showInstructions.collectAsStateWithLifecycle()
    val countdownVal by viewModel.countdownVal.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.exitGameToDashboard() },
                    modifier = Modifier
                        .size(36.dp)
                        .background(Slate800.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .border(1.dp, Slate700.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .testTag("exit_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Menu Back",
                        tint = LightTextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = "ACTIVE SESSION",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = GrayTextMuted,
                    letterSpacing = 1.sp
                )

                // Interactive Modern State Pause button
                Button(
                    onClick = {
                        if (state == PongViewModel.MatchState.PLAYING) viewModel.pauseGame()
                        else if (state == PongViewModel.MatchState.PAUSED) viewModel.resumeGame()
                    },
                    modifier = Modifier.height(32.dp).testTag("pause_resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Slate800.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (state == PongViewModel.MatchState.PAUSED) NeonCyan else Slate700.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (state == PongViewModel.MatchState.PAUSED) "RESUME" else "PAUSE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (state == PongViewModel.MatchState.PAUSED) NeonCyan else LightTextPrimary
                    )
                }
            }

            // Elegant Scoreboard panel of Elegant Dark Theme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .background(DarkSurfaceCard.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .border(1.dp, Slate800, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left column: Machine Level
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "LEVEL ${1 + (rallyCount / 3).coerceAtMost(9)}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NeonPink,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "MACHINE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = GrayTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Scoreboard Display
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = String.format("%02d", machineScore),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 38.sp,
                            color = LightTextPrimary,
                            letterSpacing = (-2).sp
                        )
                        Text(
                            text = ":",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Light,
                            fontSize = 24.sp,
                            color = Slate700,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = String.format("%02d", playerScore),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 38.sp,
                            color = NeonCyan,
                            letterSpacing = (-2).sp
                        )
                    }

                    // Right column: Player Speed multiplier
                    Column(horizontalAlignment = Alignment.End) {
                        val speedMult = viewModel.getCalculatedSpeed() / 6.5f
                        Text(
                            text = String.format("%.1fx Speed", speedMult),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "YOU",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = GrayTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Small stats row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(6.dp).background(NeonPink, RoundedCornerShape(3.dp)))
                    Text("ACTIVE RALLY: $rallyCount", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = NeonPink, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(6.dp).background(NeonCyan, RoundedCornerShape(3.dp)))
                    Text("PEAK RALLY: $maxRallyInMatch", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp, horizontal = 12.dp)
                    .background(Color.Black)
                    .border(2.dp, ElectricViolet.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val factionX = change.position.x / size.width
                            viewModel.onManualTouchDrag(factionX)
                        }
                    }
                    .testTag("court_canvas_box")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCourtGlowEffects(
                        ballX = ballX,
                        ballY = ballY,
                        ballRadius = ballRadius,
                        playerX = playerX,
                        machineX = machineX,
                        viewModel = viewModel,
                        particles = particles,
                        wallFlashLeft = wallFlashLeft,
                        wallFlashRight = wallFlashRight
                    )
                }

                if (tutorialMode && state == PongViewModel.MatchState.PLAYING) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = "◀ TILT DEVICE TO DRIFT PADDLE OR TOUCH DRAG TO STEER ▶",
                            color = LightTextPrimary.copy(alpha = 0.4f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }
                }

                countdownVal?.let { seconds ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (seconds == 0) "GO!" else seconds.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = if (seconds == 0) 72.sp else 64.sp,
                                color = if (seconds == 0) NeonCyan else NeonPink,
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                                    .border(2.dp, if (seconds == 0) NeonCyan else NeonPink.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 40.dp, vertical = 20.dp),
                                textAlign = TextAlign.Center
                            )
                            if (seconds > 0) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "READY",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = GrayTextMuted,
                                    fontSize = 13.sp,
                                    letterSpacing = 2.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Overlay modals
        if (state == PongViewModel.MatchState.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "GAME PAUSED",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        color = NeonCyan,
                        letterSpacing = 4.sp
                    )
                    Button(
                        onClick = { viewModel.resumeGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("RESUME", fontFamily = FontFamily.Monospace, color = DarkSlateBg, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.exitGameToDashboard() },
                        border = BorderStroke(1.dp, NeonPink),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("LEAVE MATCH", fontFamily = FontFamily.Monospace, color = NeonPink)
                    }
                }
            }
        }

        if (state == PongViewModel.MatchState.GAME_OVER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                val matchWon = playerScore >= 7
                val calculatedScore = playerScore * 1000 + maxRallyInMatch * 50

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (matchWon) "VICTORY" else "DEFEATED",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 40.sp,
                        color = if (matchWon) NeonCyan else NeonPink,
                        letterSpacing = 4.sp
                    )

                    Box(
                        modifier = Modifier
                            .background(DarkSurfaceCard, RoundedCornerShape(12.dp))
                            .border(1.dp, ElectricViolet, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("XP EARNED", fontFamily = FontFamily.Monospace, color = GrayTextMuted, fontSize = 12.sp)
                            Text(
                                text = String.format("%,d XP", calculatedScore),
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                                fontFamily = FontFamily.Monospace,
                                color = LightTextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("CPU FINAL POINTS: $machineScore", fontFamily = FontFamily.Monospace, color = NeonPink, fontSize = 12.sp)
                            Text("YOUR FINAL POINTS: $playerScore", fontFamily = FontFamily.Monospace, color = NeonCyan, fontSize = 12.sp)
                            Text("PEAK RALLY: $maxRallyInMatch bounces", fontFamily = FontFamily.Monospace, color = ElectricViolet, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(
                            onClick = { viewModel.startNewGame() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                        ) {
                            Text("PLAY AGAIN", fontFamily = FontFamily.Monospace, color = DarkSlateBg, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exitGameToDashboard() },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, NeonPink)
                        ) {
                            Text("ARCADE PANEL", fontFamily = FontFamily.Monospace, color = NeonPink)
                        }
                    }
                }
            }
        }

        if (showStartTutorialOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceCard),
                    border = BorderStroke(2.dp, NeonCyan),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Default.Info, null, tint = NeonCyan, modifier = Modifier.size(48.dp))
                        Text(
                            text = "HOW TO PLAY",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = LightTextPrimary
                        )
                        HorizontalDivider(color = ElectricViolet.copy(alpha = 0.4f))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TutorialStep(
                                icon = Icons.Default.Refresh,
                                accent = NeonCyan,
                                boldText = "Accelerometer Device Tilt: ",
                                subText = "Tilt your device left or right to glide your bottom cyan paddle. Fluid, responsive layout physics."
                            )
                            TutorialStep(
                                icon = Icons.Default.Add,
                                accent = NeonPink,
                                boldText = "Drag Gesture Fallback: ",
                                subText = "Don't have accelerometer sensors? Simply drag your finger left/right anywhere inside the court."
                            )
                            TutorialStep(
                                icon = Icons.Default.PlayArrow,
                                accent = ElectricViolet,
                                boldText = "Progressive Tempo: ",
                                subText = "Consecutive paddle bounce rallies increase the ball velocity exponentially. Speed calibrations require intense focus!"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { viewModel.dismissInstructions() },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("RUN SYSTEM INITIALIZE", fontFamily = FontFamily.Monospace, color = DarkSlateBg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TutorialStep(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    boldText: String,
    subText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp).padding(top = 2.dp))
        Column {
            Text(
                text = boldText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = accent
            )
            Text(
                text = subText,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = GrayTextMuted,
                lineHeight = 15.sp
            )
        }
    }
}

// ---------------------------------------------------------------------
// Primary Vector Glow Drawer
// ---------------------------------------------------------------------
private fun DrawScope.drawCourtGlowEffects(
    ballX: Float,
    ballY: Float,
    ballRadius: Float,
    playerX: Float,
    machineX: Float,
    viewModel: PongViewModel,
    particles: List<PongViewModel.TrailParticle>,
    wallFlashLeft: Float,
    wallFlashRight: Float
) {
    val scaleX = size.width / viewModel.logicWidth
    val scaleY = size.height / viewModel.logicHeight

    // 1. Central dashboard net
    val netY = 500f * scaleY
    drawLine(
        color = ElectricViolet.copy(alpha = 0.4f),
        start = Offset(0f, netY),
        end = Offset(size.width, netY),
        strokeWidth = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
    )

    // 2. Lateral walls
    val leftFlashAlpha = 0.1f + (wallFlashLeft * 0.9f)
    val leftWallColor = lerpColor(ElectricViolet.copy(alpha = 0.2f), NeonCyan, wallFlashLeft)
    drawLine(
        color = leftWallColor.copy(alpha = leftFlashAlpha),
        start = Offset(0f, 0f),
        end = Offset(0f, size.height),
        strokeWidth = (3.dp.toPx() + wallFlashLeft * 6.dp.toPx())
    )

    val rightFlashAlpha = 0.1f + (wallFlashRight * 0.9f)
    val rightWallColor = lerpColor(ElectricViolet.copy(alpha = 0.2f), NeonPink, wallFlashRight)
    drawLine(
        color = rightWallColor.copy(alpha = rightFlashAlpha),
        start = Offset(size.width, 0f),
        end = Offset(size.width, size.height),
        strokeWidth = (3.dp.toPx() + wallFlashRight * 6.dp.toPx())
    )

    // 3. Particles burst
    particles.forEach { particle ->
        drawCircle(
            color = particle.color.copy(alpha = particle.alpha),
            radius = particle.size,
            center = Offset(particle.x * scaleX, particle.y * scaleY)
        )
    }

    // 4. Machine Paddle top
    val cpuPaddleY = 50f * scaleY
    val cpuPaddleHalfW = (viewModel.paddleWidth / 2f) * scaleX
    val cpuPaddleH = viewModel.paddleHeight * scaleY
    val cpuLeft = (machineX * scaleX) - cpuPaddleHalfW
    val cpuTop = cpuPaddleY - (cpuPaddleH / 2f)

    drawRoundRect(
        color = NeonPink.copy(alpha = 0.25f),
        topLeft = Offset(cpuLeft - 6.dp.toPx(), cpuTop - 4.dp.toPx()),
        size = Size((cpuPaddleHalfW * 2) + 12.dp.toPx(), cpuPaddleH + 8.dp.toPx()),
        cornerRadius = CornerRadius(6.dp.toPx()),
        style = Stroke(width = 4.dp.toPx())
    )
    drawRoundRect(
        color = NeonPink,
        topLeft = Offset(cpuLeft, cpuTop),
        size = Size(cpuPaddleHalfW * 2, cpuPaddleH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.8f),
        topLeft = Offset(cpuLeft + 2.dp.toPx(), cpuTop + 2.dp.toPx()),
        size = Size((cpuPaddleHalfW * 2) - 4.dp.toPx(), cpuPaddleH - 4.dp.toPx())
    )

    // 5. Player Paddle bottom
    val playerPaddleY = 950f * scaleY
    val playerPaddleHalfW = (viewModel.paddleWidth / 2f) * scaleX
    val playerPaddleH = viewModel.paddleHeight * scaleY
    val playerLeft = (playerX * scaleX) - playerPaddleHalfW
    val playerTop = playerPaddleY - (playerPaddleH / 2f)

    drawRoundRect(
        color = NeonCyan.copy(alpha = 0.35f),
        topLeft = Offset(playerLeft - 8.dp.toPx(), playerTop - 4.dp.toPx()),
        size = Size((playerPaddleHalfW * 2) + 16.dp.toPx(), playerPaddleH + 8.dp.toPx()),
        cornerRadius = CornerRadius(6.dp.toPx()),
        style = Stroke(width = 4.dp.toPx())
    )
    drawRoundRect(
        color = NeonCyan,
        topLeft = Offset(playerLeft, playerTop),
        size = Size(playerPaddleHalfW * 2, playerPaddleH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.8f),
        topLeft = Offset(playerLeft + 2.dp.toPx(), playerTop + 2.dp.toPx()),
        size = Size((playerPaddleHalfW * 2) - 4.dp.toPx(), playerPaddleH - 4.dp.toPx())
    )

    // 6. Projectile Ball sphere
    val ballPt = Offset(ballX * scaleX, ballY * scaleY)
    val realRadius = ballRadius * scaleX

    drawCircle(
        color = NeonCyan.copy(alpha = 0.15f),
        radius = realRadius + 14.dp.toPx(),
        center = ballPt
    )
    drawCircle(
        color = NeonCyan.copy(alpha = 0.3f),
        radius = realRadius + 6.dp.toPx(),
        center = ballPt
    )
    drawCircle(
        color = Color.White,
        radius = realRadius,
        center = ballPt
    )
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val r = start.red + fraction * (end.red - start.red)
    val g = start.green + fraction * (end.green - start.green)
    val b = start.blue + fraction * (end.blue - start.blue)
    val a = start.alpha + fraction * (end.alpha - start.alpha)
    return Color(r, g, b, a)
}

// ---------------------------------------------------------------------
// 3. Leaderboard list records view screen
// ---------------------------------------------------------------------
@Composable
fun LeaderboardView(viewModel: PongViewModel) {
    val leaderboard by viewModel.leaderboardEntries.collectAsStateWithLifecycle()
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    var showClearConfirmationDialogue by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { viewModel.navigateTo(PongViewModel.Screen.DASHBOARD) },
                modifier = Modifier.testTag("back_to_menu_leaders")
            ) {
                Icon(Icons.Default.ArrowBack, null, tint = LightTextPrimary)
            }
            Text("LEADERBOARDS", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = NeonCyan)
            IconButton(
                onClick = { if (leaderboard.isNotEmpty()) showClearConfirmationDialogue = true },
                enabled = leaderboard.isNotEmpty()
            ) {
                Icon(Icons.Default.Delete, null, tint = if (leaderboard.isNotEmpty()) NeonPink else GrayTextMuted)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (leaderboard.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Star, null, tint = GrayTextMuted.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
                    Text("NO RECORDS HIGH-SCORES SAVED", fontFamily = FontFamily.Monospace, color = GrayTextMuted, fontSize = 14.sp)
                    Text("Defeat computer in arcade matches!", fontFamily = FontFamily.Monospace, color = ElectricViolet, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(leaderboard) { index, entry ->
                    LeaderRow(index + 1, entry, formatter)
                }
            }
        }

        if (showClearConfirmationDialogue) {
            AlertDialog(
                onDismissRequest = { showClearConfirmationDialogue = false },
                title = { Text("WIPE RECORD DATA", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                text = { Text("Are you absolutely sure you want to delete all saved scores permanently?", fontFamily = FontFamily.Monospace) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.clearAllLeaderboards()
                            showClearConfirmationDialogue = false
                        }
                    ) {
                        Text("CLEAR DATA", color = NeonPink, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirmationDialogue = false }) {
                        Text("CANCEL", color = NeonCyan, fontFamily = FontFamily.Monospace)
                    }
                },
                containerColor = DarkSurfaceCard,
                textContentColor = LightTextPrimary,
                titleContentColor = NeonPink
            )
        }
    }
}

@Composable
fun LeaderRow(rank: Int, entry: LeaderboardEntry, formatter: SimpleDateFormat) {
    val dateStr = try {
        formatter.format(Date(entry.timestamp))
    } catch (e: Exception) {
        ""
    }

    val rankColor = when (rank) {
        1 -> Color(0xFFFFD700)
        2 -> Color(0xFFC0C0C0)
        3 -> Color(0xFFCD7F32)
        else -> GrayTextMuted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurfaceCard, RoundedCornerShape(12.dp))
            .border(BorderStroke(1.dp, if (rank <= 3) rankColor.copy(alpha = 0.5f) else Slate800), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(rankColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                .border(BorderStroke(1.dp, rankColor), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rank.toString(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = rankColor
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "NEON_PILOT_${entry.id}",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = LightTextPrimary
            )
            Text(
                text = dateStr,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = GrayTextMuted
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = String.format("%,d XP", entry.score),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = NeonCyan,
                fontSize = 16.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Refresh, null, tint = NeonPink, modifier = Modifier.size(11.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${entry.maxRally} rallies",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = NeonPink,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// 4. Settings View
// ---------------------------------------------------------------------
@Composable
fun SettingsView(viewModel: PongViewModel) {
    val sensitivity by viewModel.paddleSensitivity.collectAsStateWithLifecycle()
    val volume by viewModel.soundVolume.collectAsStateWithLifecycle()
    val haptics by viewModel.hapticEnabled.collectAsStateWithLifecycle()
    val tutorials by viewModel.tutorialMode.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.navigateTo(PongViewModel.Screen.DASHBOARD) },
                modifier = Modifier.testTag("back_to_menu_settings")
            ) {
                Icon(Icons.Default.ArrowBack, null, tint = LightTextPrimary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text("ARCADE HARDWARE PREFS", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NeonPink)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .widthIn(max = 450.dp)
                .fillMaxWidth()
                .background(DarkSurfaceCard, RoundedCornerShape(16.dp))
                .border(BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.3f)), RoundedCornerShape(16.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Sensitivity Slider
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Build, null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Text("TILT CALIBRATION", fontFamily = FontFamily.Monospace, color = LightTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = String.format("%.1fx", sensitivity),
                        fontFamily = FontFamily.Monospace,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Slider(
                    value = sensitivity,
                    onValueChange = { viewModel.updateSensitivity(it) },
                    valueRange = 0.3f..3.0f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = ElectricViolet.copy(alpha = 0.3f),
                        thumbColor = NeonCyan
                    ),
                    modifier = Modifier.testTag("sensitivity_slider")
                )
                Text(
                    text = "Controls how quickly the bottom paddle slides left or right in response to the accelerometer sensor.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = GrayTextMuted,
                    lineHeight = 14.sp
                )
            }

            HorizontalDivider(color = ElectricViolet.copy(alpha = 0.2f))

            // Procedural sound synth audio level
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = NeonPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("SYNTH AUDIO LEVEL", fontFamily = FontFamily.Monospace, color = LightTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "${(volume * 100).toInt()}%",
                        fontFamily = FontFamily.Monospace,
                        color = NeonPink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Slider(
                    value = volume,
                    onValueChange = { viewModel.updateVolume(it) },
                    valueRange = 0.0f..1.0f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = NeonPink,
                        inactiveTrackColor = ElectricViolet.copy(alpha = 0.3f),
                        thumbColor = NeonPink
                    ),
                    modifier = Modifier.testTag("audio_volume_slider")
                )
                Text(
                    text = "Alters sound levels for short, retro game pop beeps synthesized completely programmatically.",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = GrayTextMuted,
                    lineHeight = 14.sp
                )
            }

            HorizontalDivider(color = ElectricViolet.copy(alpha = 0.2f))

            // Physics vibrator switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Settings, null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                    Column {
                        Text("PHYSICAL HAPTICS", fontFamily = FontFamily.Monospace, color = LightTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Crisp vibrations on collision events", fontFamily = FontFamily.Monospace, color = GrayTextMuted, fontSize = 9.sp)
                    }
                }
                Switch(
                    checked = haptics,
                    onCheckedChange = { viewModel.updateHaptics(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonCyan,
                        checkedTrackColor = NeonCyan.copy(alpha = 0.4f),
                        uncheckedThumbColor = GrayTextMuted,
                        uncheckedTrackColor = DarkSlateBg
                    ),
                    modifier = Modifier.testTag("haptics_rumble_switch")
                )
            }

            HorizontalDivider(color = ElectricViolet.copy(alpha = 0.2f))

            // Tut tracker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Info, null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text("PERSISTENT TUTORIALS", fontFamily = FontFamily.Monospace, color = LightTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Show walkthrough tips & helpful borders overlays", fontFamily = FontFamily.Monospace, color = GrayTextMuted, fontSize = 9.sp)
                    }
                }
                Switch(
                    checked = tutorials,
                    onCheckedChange = { viewModel.updateTutorialMode(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeonCyan,
                        checkedTrackColor = NeonCyan.copy(alpha = 0.4f),
                        uncheckedThumbColor = GrayTextMuted,
                        uncheckedTrackColor = DarkSlateBg
                    ),
                    modifier = Modifier.testTag("tutorials_onboard_switch")
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// Animated Cyber Matrix Deco Layout
// ---------------------------------------------------------------------
@Composable
fun CyberMatrixBg() {
    val infiniteTransition = rememberInfiniteTransition(label = "cyber")
    val animOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val spacing = 44.dp.toPx()
        val lineCountX = (size.width / spacing).toInt() + 1
        val lineCountY = (size.height / spacing).toInt() + 1

        for (i in 0..lineCountY) {
            val y = (i * spacing + animOffset) % size.height
            drawLine(
                color = ElectricViolet.copy(alpha = 0.04f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        for (i in 0..lineCountX) {
            val x = (i * spacing) % size.width
            drawLine(
                color = ElectricViolet.copy(alpha = 0.04f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

@Composable
fun DynamicCyanStroke() = Brush.linearGradient(colors = listOf(NeonCyan.copy(alpha = 0.7f), ElectricViolet.copy(alpha = 0.3f)))

@Composable
fun DynamicPinkStroke() = Brush.linearGradient(colors = listOf(NeonPink.copy(alpha = 0.7f), ElectricViolet.copy(alpha = 0.3f)))
