package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.audio.AudioTrackDrumEngine
import com.example.learning.SharedPreferencesKnobMappingStorage
import com.example.midi.AndroidMidiInputController
import com.example.rhythm.SafChartRepository
import com.example.rhythm.SharedPreferencesChartLibraryStorage
import com.example.ui.TrainerScreen
import com.example.ui.TrainerViewModel
import com.example.ui.theme.FingerDrumTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: TrainerViewModel by viewModels {
        TrainerViewModel.Factory(
            midiInput = AndroidMidiInputController(applicationContext),
            soundEngine = AudioTrackDrumEngine(applicationContext),
            chartRepository = SafChartRepository(applicationContext),
            chartLibraryStorage = SharedPreferencesChartLibraryStorage(applicationContext),
            knobMappingStorage = SharedPreferencesKnobMappingStorage(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState
                    .map { state -> state.midiStatus.devices.any { it.isConnected } }
                    .distinctUntilChanged()
                    .collect { isMidiConnected ->
                        if (isMidiConnected) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
            }
        }

        setContent {
            FingerDrumTheme {
                TrainerScreen(viewModel = viewModel)
            }
        }
    }
}
