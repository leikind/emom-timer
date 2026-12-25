package be.profy.emom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import be.profy.emom.R
import be.profy.emom.core.SPECIAL_WARNING_FRACTION
import be.profy.emom.core.isSpecialRound
import be.profy.emom.viewmodel.Phase
import be.profy.emom.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    uiState: UiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var showStats by rememberSaveable { mutableStateOf(false) }
    var showStopConfirm by rememberSaveable { mutableStateOf(false) }
    BackHandler { showStopConfirm = true }

    // Bumped on every sound toggle so the speaker icon flashes again on repeated taps.
    var soundTapCount by remember { mutableIntStateOf(0) }
    val soundIconAlpha = remember { Animatable(0f) }
    LaunchedEffect(soundTapCount) {
        if (soundTapCount == 0) return@LaunchedEffect
        soundIconAlpha.snapTo(1f)
        delay(700)
        soundIconAlpha.animateTo(0f, tween(durationMillis = 400))
    }

    val isPrep = uiState.phase == Phase.PREP
    val progress =
        if (isPrep) {
            1f - (uiState.prepSecondsLeft.toFloat() / 10f)
        } else {
            uiState.minuteProgress
        }

    // A special set recurs every Nth round; the heads-up appears a quarter of a round before it.
    val currentIsSpecial =
        !isPrep &&
            isSpecialRound(uiState.currentMinute, uiState.specialEnabled, uiState.specialEvery)
    // The special highlight spans exactly one round length: it turns on three quarters into
    // the round before and turns off at the same point inside the special round itself.
    val specialHighlight = currentIsSpecial && uiState.minuteProgress < SPECIAL_WARNING_FRACTION
    val nextRoundIsSpecial =
        !isPrep &&
            uiState.currentMinute < uiState.totalMinutes &&
            isSpecialRound(uiState.currentMinute + 1, uiState.specialEnabled, uiState.specialEvery)
    val specialWarning = nextRoundIsSpecial && uiState.minuteProgress >= SPECIAL_WARNING_FRACTION

    val breathTransition = rememberInfiniteTransition(label = "specialBreath")
    val breath by breathTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "breath",
    )

    val overallProgress =
        if (uiState.totalMinutes > 0) {
            ((uiState.currentMinute - 1 + uiState.minuteProgress) / uiState.totalMinutes).coerceIn(0f, 1f)
        } else {
            0f
        }

    // The readout steps at the middle of a round rather than at its start, so the number
    // shown is always the nearest round boundary to where the workout actually is.
    val overallPercent =
        if (uiState.totalMinutes > 0) {
            val roundsDone = uiState.currentMinute - 1 + if (uiState.minuteProgress >= 0.5f) 1 else 0
            Math.round(roundsDone * 100f / uiState.totalMinutes).coerceIn(0, 100)
        } else {
            0
        }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().padding(24.dp),
    ) {
        val isShort = maxHeight < SHORT_WINDOW_HEIGHT
        val ringSize = if (isShort) 256.dp else 320.dp

        Column(
            modifier = Modifier.align(androidx.compose.ui.BiasAlignment(0f, -0.35f)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (isPrep) {
                Text(
                    text = stringResource(R.string.get_ready),
                    style = MaterialTheme.typography.headlineSmall,
                )

                Spacer(modifier = Modifier.height(32.dp))
            }

            Box(
                modifier =
                    Modifier
                        .size(ringSize)
                        .clickable {
                            onToggleSound()
                            soundTapCount++
                        },
                contentAlignment = Alignment.Center,
            ) {
                ProgressRing(
                    ringSize = ringSize,
                    progress = progress.coerceIn(0f, 1f),
                    color =
                        if (specialWarning || specialHighlight) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                )

                // No 3-2-1 countdown in the final round: there is no next round to count into.
                val isLastRound = uiState.currentMinute >= uiState.totalMinutes
                val isCountdown =
                    isPrep ||
                        (!isLastRound && uiState.minuteSecondsLeft in 1..COUNTDOWN_SECONDS)
                val bigNumber =
                    when {
                        isPrep -> uiState.prepSecondsLeft
                        isCountdown -> uiState.minuteSecondsLeft
                        else -> uiState.minuteSecondsElapsed
                    }

                val isPulsing =
                    if (isPrep) {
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
                    modifier =
                        Modifier.graphicsLayer {
                            scaleX = pulse.value
                            scaleY = pulse.value
                        },
                    color =
                        if (isCountdown && !isPrep) {
                            MaterialTheme.colorScheme.error
                        } else {
                            androidx.compose.ui.graphics.Color.Unspecified
                        },
                )

                // The name of the special set hovers over the circle: breathing while it is
                // being announced, steady once that round is actually running.
                val specialName =
                    uiState.specialName
                        .ifEmpty { stringResource(R.string.special_set_default_name) }
                        .uppercase()
                val bannerText =
                    when {
                        specialWarning -> stringResource(R.string.special_set_next, specialName)
                        specialHighlight -> specialName
                        else -> null
                    }
                if (bannerText != null) {
                    val bannerScale = if (specialWarning) 1f + 0.08f * breath else 1f
                    val bannerAlpha = if (specialWarning) 0.88f + 0.12f * breath else 1f
                    var bannerWraps by remember { mutableStateOf(false) }
                    Text(
                        text = bannerText,
                        onTextLayout = { bannerWraps = it.lineCount > 1 },
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier =
                            Modifier
                                .align(androidx.compose.ui.BiasAlignment(0f, if (bannerWraps) -0.95f else -0.62f))
                                .graphicsLayer {
                                    scaleX = bannerScale
                                    scaleY = bannerScale
                                    alpha = bannerAlpha
                                }
                                // The pill keeps the name legible where it crosses the ring.
                                .background(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                ).padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                if (soundIconAlpha.value > 0f) {
                    Icon(
                        imageVector =
                            if (uiState.soundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                        contentDescription =
                            stringResource(
                                if (uiState.soundEnabled) R.string.sound_on else R.string.sound_off,
                            ),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 56.dp)
                                .size(64.dp)
                                .graphicsLayer { alpha = soundIconAlpha.value },
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isShort) 16.dp else 88.dp))

            Box(
                modifier =
                    Modifier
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
                        text =
                            stringResource(
                                R.string.round_progress,
                                uiState.currentMinute,
                                uiState.totalMinutes,
                            ),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )

                    Text(
                        text = stringResource(R.string.percent, overallPercent),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
            }
        }

        if (uiState.isPaused) {
            var pausedFontSize by remember { mutableStateOf(64.sp) }
            Text(
                text = stringResource(R.string.paused),
                fontSize = pausedFontSize,
                softWrap = false,
                onTextLayout = { if (it.hasVisualOverflow) pausedFontSize *= 0.9f },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
                modifier =
                    Modifier
                        .align(androidx.compose.ui.BiasAlignment(0f, -0.35f))
                        .background(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(16.dp),
                        ).padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }

        if (showStats) {
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 104.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                        ).clickable { showStats = false }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.all_time_stats),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text =
                        pluralStringResource(
                            R.plurals.workouts_count,
                            uiState.totalWorkouts,
                            uiState.totalWorkouts,
                        ),
                    style = MaterialTheme.typography.bodyLarge,
                )

                Text(
                    text =
                        pluralStringResource(
                            R.plurals.minutes_count,
                            uiState.totalWorkoutMinutes,
                            uiState.totalWorkoutMinutes,
                        ),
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
                    Text(stringResource(R.string.resume))
                }
            } else {
                Button(
                    onClick = onPause,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Text(stringResource(R.string.pause))
                }
            }

            OutlinedButton(
                onClick = { showStopConfirm = true },
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Text(stringResource(R.string.stop))
            }
        }

        if (showStopConfirm) {
            AlertDialog(
                onDismissRequest = { showStopConfirm = false },
                title = { Text(stringResource(R.string.stop_dialog_title)) },
                text = { Text(stringResource(R.string.stop_dialog_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        showStopConfirm = false
                        onStop()
                    }) {
                        Text(stringResource(R.string.stop))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showStopConfirm = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun ProgressRing(
    ringSize: Dp,
    progress: Float,
    color: Color,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = color

    Canvas(modifier = Modifier.size(ringSize)) {
        val strokeWidth = 36.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft =
            androidx.compose.ui.geometry.Offset(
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
private fun ProgressStripe(
    progress: Float,
    modifier: Modifier = Modifier,
) {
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
private val SHORT_WINDOW_HEIGHT = 640.dp
