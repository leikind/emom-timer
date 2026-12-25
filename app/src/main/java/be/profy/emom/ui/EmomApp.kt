package be.profy.emom.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import be.profy.emom.viewmodel.EmomViewModel
import be.profy.emom.viewmodel.Phase

@Composable
fun EmomApp(viewModel: EmomViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when (uiState.phase) {
            Phase.SETUP -> SetupScreen(
                minutesInput = uiState.minutesInput,
                onMinutesInputChange = viewModel::onMinutesInputChange,
                roundSecondsInput = uiState.roundSecondsInput,
                onRoundSecondsInputChange = viewModel::onRoundSecondsInputChange,
                specialEnabled = uiState.specialEnabled,
                onSpecialEnabledChange = viewModel::onSpecialEnabledChange,
                specialName = uiState.specialName,
                onSpecialNameChange = viewModel::onSpecialNameChange,
                specialEvery = uiState.specialEvery,
                onSpecialEveryChange = viewModel::onSpecialEveryChange,
                onStart = viewModel::start,
            )

            Phase.PREP, Phase.RUNNING -> WorkoutScreen(
                uiState = uiState,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onStop = viewModel::stop,
                onToggleSound = viewModel::toggleSound,
            )

            Phase.FINISHED -> FinishedScreen(
                completedMinutes = uiState.completedMinutes,
                totalWorkouts = uiState.totalWorkouts,
                totalWorkoutMinutes = uiState.totalWorkoutMinutes,
                onDone = viewModel::acknowledgeFinished,
            )
        }
    }
}
