package be.profy.emom.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import be.profy.emom.R
import be.profy.emom.data.PrefsRepository

@Composable
fun SetupScreen(
    minutesInput: String,
    onMinutesInputChange: (String) -> Unit,
    roundSecondsInput: String,
    onRoundSecondsInputChange: (String) -> Unit,
    specialEnabled: Boolean,
    onSpecialEnabledChange: (Boolean) -> Unit,
    specialName: String,
    onSpecialNameChange: (String) -> Unit,
    specialEvery: Int,
    onSpecialEveryChange: (Int) -> Unit,
    onStart: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(PaddingValues(horizontal = 32.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            // Top-aligned on purpose: turning the special set on must not shift
            // the fields above it, so the form keeps its place and the extra
            // controls simply fill the room left below.
            verticalArrangement = Arrangement.Top,
        ) {
            Spacer(modifier = Modifier.height(72.dp))

            Text(
                text = stringResource(R.string.app_name),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = stringResource(R.string.number_of_rounds_label),
                style = MaterialTheme.typography.bodyLarge,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = minutesInput,
                onValueChange = onMinutesInputChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.round_duration_label),
                style = MaterialTheme.typography.bodyLarge,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = roundSecondsInput,
                onValueChange = onRoundSecondsInputChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.special_set),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )

                Switch(
                    checked = specialEnabled,
                    onCheckedChange = onSpecialEnabledChange,
                )
            }

            if (specialEnabled) {
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = specialName,
                    onValueChange = onSpecialNameChange,
                    singleLine = true,
                    label = { Text(stringResource(R.string.special_set_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.special_set_every_label),
                    style = MaterialTheme.typography.bodyLarge,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (every in PrefsRepository.MIN_SPECIAL_EVERY..PrefsRepository.MAX_SPECIAL_EVERY) {
                        FilterChip(
                            selected = specialEvery == every,
                            onClick = { onSpecialEveryChange(every) },
                            label = { Text(every.toString()) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            val minutes = minutesInput.toIntOrNull()
            val roundSeconds = roundSecondsInput.toIntOrNull()
            Button(
                onClick = onStart,
                enabled = minutes != null && minutes > 0 && roundSeconds != null && roundSeconds > 0,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.start), fontSize = 18.sp)
            }

            Text(
                text = stringResource(R.string.about),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .padding(top = 16.dp)
                        .clickable(onClick = onOpenAbout)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
