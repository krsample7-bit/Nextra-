package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nexora.ai.configureAppCheck
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.navigation.NexoraNavGraph
import com.example.ui.theme.NexoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and render Nexora AI UI
        enableEdgeToEdge()
        setContent {
            NexoraTheme {
                val nexoraViewModel: NexoraViewModel = viewModel()
                NexoraNavGraph(viewModel = nexoraViewModel)
            }
        }
    }
}
