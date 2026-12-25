package be.profy.emom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import be.profy.emom.ui.EmomApp
import be.profy.emom.ui.theme.EmomTimerTheme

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
