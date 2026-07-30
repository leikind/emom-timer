package com.leikind.emom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.leikind.emom.ui.EmomApp
import com.leikind.emom.ui.theme.EmomTimerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EmomTimerTheme {
                EmomApp()
            }
        }
    }
}
