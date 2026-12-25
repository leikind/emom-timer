package be.profy.emom.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import be.profy.emom.viewmodel.EmomViewModel
import be.profy.emom.viewmodel.Phase

@Composable
fun EmomApp(
    modifier: Modifier = Modifier,
    viewModel: EmomViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var aboutOpen by rememberSaveable { mutableStateOf(false) }

    fun start() {
        val needsAsk =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (needsAsk) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        viewModel.start()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when (uiState.phase) {
            Phase.SETUP -> {
                if (aboutOpen) {
                    AboutScreen(onClose = { aboutOpen = false })
                } else {
                    SetupScreen(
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
                        onStart = ::start,
                        onOpenAbout = { aboutOpen = true },
                    )
                }
            }

            Phase.PREP, Phase.RUNNING -> {
                WorkoutScreen(
                    uiState = uiState,
                    onPause = viewModel::pause,
                    onResume = viewModel::resume,
                    onStop = viewModel::stop,
                    onToggleSound = viewModel::toggleSound,
                )
            }

            Phase.FINISHED -> {
                FinishedScreen(
                    completedMinutes = uiState.completedMinutes,
                    totalWorkouts = uiState.totalWorkouts,
                    totalWorkoutMinutes = uiState.totalWorkoutMinutes,
                    onDone = viewModel::acknowledgeFinished,
                )
            }
        }
    }
}
