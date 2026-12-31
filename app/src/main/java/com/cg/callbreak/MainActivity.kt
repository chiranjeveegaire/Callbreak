package com.cg.callbreak

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cg.callbreak.domain.model.DisplayMode
import com.cg.callbreak.domain.model.TableThemeStyle
import com.cg.callbreak.ui.navigation.CallbreakNavHost
import com.cg.callbreak.ui.theme.CallbreakTheme
import com.cg.callbreak.ui.viewmodel.AppViewModel
import com.cg.callbreak.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView.remove()
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val container = (application as CallbreakApplication).container

        setContent {
            val appViewModel: AppViewModel = viewModel(
                factory = AppViewModel.Factory(
                    repository = container.repository,
                    soundEngine = container.soundEngine
                )
            )
            val gameViewModel: GameViewModel = viewModel(
                factory = GameViewModel.Factory(
                    repository = container.repository,
                    soundEngine = container.soundEngine
                )
            )
            val settings by appViewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.displayMode) {
                val style = if (settings.displayMode == DisplayMode.LIGHT) {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            CallbreakTheme(
                tableThemeStyle = TableThemeStyle.GREEN_FELT,
                displayMode = settings.displayMode
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CallbreakNavHost(
                        appViewModel = appViewModel,
                        gameViewModel = gameViewModel
                    )
                    // Lightweight non-blocking warm amber blue-light filter overlay when Eye Filter is enabled
                    if (settings.eyeFilterEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFFA526).copy(alpha = 0.14f))
                        )
                    }
                }
            }
        }
    }
}
