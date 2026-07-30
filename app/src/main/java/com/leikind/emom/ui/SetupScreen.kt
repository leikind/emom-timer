package com.leikind.emom.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(
    minutesInput: String,
    onMinutesInputChange: (String) -> Unit,
    roundSecondsInput: String,
    onRoundSecondsInputChange: (String) -> Unit,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(horizontal = 32.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "EMOM Timer",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = "Workout duration (minutes)",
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
            text = "Round duration (seconds)",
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

        Spacer(modifier = Modifier.height(32.dp))

        val minutes = minutesInput.toIntOrNull()
        val roundSeconds = roundSecondsInput.toIntOrNull()
        Button(
            onClick = onStart,
            enabled = minutes != null && minutes > 0 && roundSeconds != null && roundSeconds > 0,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text("Start", fontSize = 18.sp)
        }
    }
}
