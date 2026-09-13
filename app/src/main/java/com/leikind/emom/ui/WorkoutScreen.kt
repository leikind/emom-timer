package com.leikind.emom.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.leikind.emom.viewmodel.Phase
import com.leikind.emom.viewmodel.UiState

@Composable
fun WorkoutScreen(
    uiState: UiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onToggleSound: () -> Unit,
) {
    val view = LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var showStats by remember { mutableStateOf(false) }
    var showStopConfirm by remember { mutableStateOf(false) }

    // Bumped on every sound toggle so the speaker icon flashes again on repeated taps.
    var soundTapCount by remember { mutableStateOf(0) }
    val soundIconAlpha = remember { Animatable(0f) }
    LaunchedEffect(soundTapCount) {
        if (soundTapCount == 0) return@LaunchedEffect
        soundIconAlpha.snapTo(1f)
        delay(700)
        soundIconAlpha.animateTo(0f, tween(durationMillis = 400))
    }

    val isPrep = uiState.phase == Phase.PREP
    val progress = if (isPrep) {
        1f - (uiState.prepSecondsLeft.toFloat() / 10f)
    } else {
        uiState.minuteProgress
    }

    val overallProgress = if (uiState.totalMinutes > 0) {
        ((uiState.currentMinute - 1 + uiState.minuteProgress) / uiState.totalMinutes).coerceIn(0f, 1f)
    } else {
        0f
    }

    // The readout steps at the middle of a round rather than at its start, so the number
    // shown is always the nearest round boundary to where the workout actually is.
    val overallPercent = if (uiState.totalMinutes > 0) {
        val roundsDone = uiState.currentMinute - 1 + if (uiState.minuteProgress >= 0.5f) 1 else 0
        Math.round(roundsDone * 100f / uiState.totalMinutes).coerceIn(0, 100)
    } else {
        0
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
    ) {
        Column(
            modifier = Modifier.align(androidx.compose.ui.BiasAlignment(0f, -0.35f)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (isPrep) {
                Text(
                    text = "Get Ready",
                    style = MaterialTheme.typography.headlineSmall,
                )

                Spacer(modifier = Modifier.height(32.dp))
            }

            Box(
                modifier = Modifier
                    .size(320.dp)
                    .clickable {
                        onToggleSound()
                        soundTapCount++
                    },
                contentAlignment = Alignment.Center,
            ) {
                ProgressRing(progress = progress.coerceIn(0f, 1f))

                // No 3-2-1 countdown in the final round: there is no next round to count into.
                val isLastRound = uiState.currentMinute >= uiState.totalMinutes
                val isCountdown = isPrep ||
                    (!isLastRound && uiState.minuteSecondsLeft in 1..COUNTDOWN_SECONDS)
                val bigNumber = when {
                    isPrep -> uiState.prepSecondsLeft
                    isCountdown -> uiState.minuteSecondsLeft
                    else -> uiState.minuteSecondsElapsed
                }

                val isPulsing = if (isPrep) {
                    uiState.prepSecondsLeft in 1..COUNTDOWN_SECONDS
                } else {
                    !isLastRound && uiState.minuteSecondsLeft in 1..COUNTDOWN_SECONDS
                }
                val pulse = remember { Animatable(1f) }
                LaunchedEffect(bigNumber, isPulsing) {
                    if (isPulsing) {
                        pulse.snapTo(1.7f)
                        pulse.animateTo(1f, tween(durationMillis = 450, easing = FastOutSlowInEasing))
                    } else {
                        pulse.snapTo(1f)
                    }
                }

                Text(
                    text = bigNumber.toString(),
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer {
                        scaleX = pulse.value
                        scaleY = pulse.value
                    },
                    color = if (isCountdown && !isPrep) {
                        MaterialTheme.colorScheme.error
                    } else {
                        androidx.compose.ui.graphics.Color.Unspecified
                    },
                )

                if (soundIconAlpha.value > 0f) {
                    Icon(
                        imageVector = if (uiState.soundEnabled) {
                            Icons.Filled.VolumeUp
                        } else {
                            Icons.Filled.VolumeOff
                        },
                        contentDescription = if (uiState.soundEnabled) "Sound on" else "Sound off",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 56.dp)
                            .size(64.dp)
                            .graphicsLayer { alpha = soundIconAlpha.value },
                    )
                }
            }

            Spacer(modifier = Modifier.height(88.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clickable { showStats = !showStats },
                contentAlignment = Alignment.Center,
            ) {
                ProgressStripe(
                    progress = overallProgress,
                    modifier = Modifier.fillMaxWidth().height(72.dp),
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${uiState.currentMinute} / ${uiState.totalMinutes}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )

                    Text(
                        text = "$overallPercent%",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
        }

        if (uiState.isPaused) {
            Text(
                text = "PAUSED",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .align(androidx.compose.ui.BiasAlignment(0f, -0.35f))
                    .background(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }

        if (showStats) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 104.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { showStats = false }
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "All-time stats",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${uiState.totalWorkouts} workouts",
                    style = MaterialTheme.typography.bodyLarge,
                )

                Text(
                    text = "${uiState.totalWorkoutMinutes} minutes",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (uiState.isPaused) {
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Text("Resume")
                }
            } else {
                Button(
                    onClick = onPause,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Text("Pause")
                }
            }

            OutlinedButton(
                onClick = { showStopConfirm = true },
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Text("Stop")
            }
        }

        if (showStopConfirm) {
            AlertDialog(
                onDismissRequest = { showStopConfirm = false },
                title = { Text("Stop the workout?") },
                text = { Text("Are you sure? Progress of this workout will be lost.") },
                confirmButton = {
                    TextButton(onClick = {
                        showStopConfirm = false
                        onStop()
                    }) {
                        Text("Stop")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showStopConfirm = false }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@Composable
private fun ProgressRing(progress: Float) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = Modifier.size(320.dp)) {
        val strokeWidth = 36.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = androidx.compose.ui.geometry.Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f,
        )
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        drawArc(
            color = progressColor,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun ProgressStripe(progress: Float, modifier: Modifier = Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        drawRect(color = trackColor, size = size)

        if (progress > 0f) {
            drawRect(
                color = progressColor,
                size = Size(width = size.width * progress, height = size.height),
            )
        }
    }
}

private const val COUNTDOWN_SECONDS = 3
