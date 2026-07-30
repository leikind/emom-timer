package com.leikind.emom.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leikind.emom.viewmodel.Phase
import com.leikind.emom.viewmodel.UiState

@Composable
fun WorkoutScreen(
    uiState: UiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    val view = LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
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
                modifier = Modifier.size(320.dp),
                contentAlignment = Alignment.Center,
            ) {
                ProgressRing(progress = progress.coerceIn(0f, 1f))

                Text(
                    text = if (isPrep) uiState.prepSecondsLeft.toString() else uiState.minuteSecondsElapsed.toString(),
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.isPaused) {
                Text(text = "Paused", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(80.dp))

            Box(
                modifier = Modifier.fillMaxWidth().height(72.dp),
                contentAlignment = Alignment.Center,
            ) {
                ProgressStripe(
                    progress = overallProgress,
                    modifier = Modifier.fillMaxWidth().height(72.dp),
                )

                Text(
                    text = "${uiState.currentMinute} / ${uiState.totalMinutes}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = androidx.compose.ui.graphics.Color.White,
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
                onClick = onStop,
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Text("Stop")
            }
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
