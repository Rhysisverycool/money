package com.snapledger.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.snapledger.ai.ui.SnapLedgerRoot
import com.snapledger.ai.ui.state.MainViewModel
import com.snapledger.ai.ui.state.MainViewModelFactory
import com.snapledger.ai.ui.theme.SnapLedgerTheme

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SnapLedgerApp
        val factory = MainViewModelFactory(app)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)

            SnapLedgerTheme(darkTheme = uiState.prefs.darkMode) {
                SnapLedgerRoot(
                    viewModel = viewModel,
                    uiState = uiState,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    activity = this
                )
            }
        }
    }
}
