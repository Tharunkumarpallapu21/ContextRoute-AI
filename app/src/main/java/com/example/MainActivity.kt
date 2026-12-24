package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.SideEffect
import android.graphics.Color
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppearanceMode
import com.example.ui.navigation.ContextRouteApp
import com.example.ui.profile.ProfileViewModel
import com.example.ui.splash.ContextRouteSplashScreen
import com.example.ui.theme.ContextRouteTheme

fun shouldEnterPipOnUserLeave(isNavigating: Boolean): Boolean = isNavigating

class MainActivity : ComponentActivity() {
    private var isNavigating by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val profileViewModel: ProfileViewModel = viewModel()
            val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (profileState.settings.appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.LIGHT -> false
                AppearanceMode.DARK -> true
            }

            SideEffect {
                val bars = if (isDark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            ContextRouteTheme(darkTheme = isDark) {
                MainRootContent(
                    profileViewModel = profileViewModel,
                    onNavigatingChanged = { navigating ->
                        updatePipParams(navigating)
                    }
                )
            }
        }
    }

    private fun updatePipParams(navigating: Boolean) {
        isNavigating = navigating
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            buildNavigationPipParams()?.let { params ->
                setPictureInPictureParams(params)
            }
        }
    }

    private fun buildNavigationPipParams(): PictureInPictureParams? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(isNavigating)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (shouldEnterPipOnUserLeave(isNavigating) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            buildNavigationPipParams()?.let { params ->
                enterPictureInPictureMode(params)
            }
        }
    }
}

@Composable
private fun MainRootContent(
    profileViewModel: ProfileViewModel,
    onNavigatingChanged: (Boolean) -> Unit
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = {
            fadeIn(animationSpec = tween(400)) togetherWith fadeOut(animationSpec = tween(400))
        },
        label = "splash_transition"
    ) { isSplash ->
        if (isSplash) {
            ContextRouteSplashScreen(
                onSplashFinished = { showSplash = false }
            )
        } else {
            ContextRouteApp(
                profileViewModel = profileViewModel,
                onNavigatingChanged = onNavigatingChanged
            )
        }
    }
}
