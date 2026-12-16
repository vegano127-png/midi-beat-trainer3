package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.audio.AudioTrackDrumEngine
import com.example.midi.AndroidMidiInputController
import com.example.rhythm.SafChartRepository
import com.example.rhythm.SharedPreferencesChartLibraryStorage
import com.example.ui.TrainerScreen
import com.example.ui.TrainerViewModel
import com.example.ui.theme.FingerDrumTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TrainerViewModel by viewModels {
        TrainerViewModel.Factory(
            midiInput = AndroidMidiInputController(applicationContext),
            soundEngine = AudioTrackDrumEngine(applicationContext),
            chartRepository = SafChartRepository(applicationContext),
            chartLibraryStorage = SharedPreferencesChartLibraryStorage(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            FingerDrumTheme {
                TrainerScreen(viewModel = viewModel)
            }
        }
    }
}
