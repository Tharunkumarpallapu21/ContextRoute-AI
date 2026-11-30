package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.diagnostics.StartupDiagnostics
import com.example.data.model.AppearanceMode
import com.example.ui.navigation.ContextRouteApp
import com.example.ui.profile.ProfileViewModel
import com.example.ui.theme.ContextRouteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StartupDiagnostics.recordStage(this, "main_activity_on_create")
        enableEdgeToEdge()
        setContent {
            StartupDiagnostics.recordStage(this@MainActivity, "compose_content_start")
            val profileViewModel: ProfileViewModel = viewModel()
            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (profileState.settings.appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
            }

            ContextRouteTheme(darkTheme = isDark) {
                ContextRouteApp(profileViewModel = profileViewModel)
            }
        }
    }
}
