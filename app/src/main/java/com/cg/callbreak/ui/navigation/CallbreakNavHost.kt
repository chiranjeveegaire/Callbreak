package com.cg.callbreak.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cg.callbreak.ui.screens.GameScreen
import com.cg.callbreak.ui.screens.HomeScreen
import com.cg.callbreak.ui.screens.MinimalSettingsDialog
import com.cg.callbreak.ui.screens.ProfileStatsScreen
import com.cg.callbreak.ui.screens.ResultsScreen
import com.cg.callbreak.ui.viewmodel.AppViewModel
import com.cg.callbreak.ui.viewmodel.GameViewModel

@Composable
fun CallbreakNavHost(
    appViewModel: AppViewModel,
    gameViewModel: GameViewModel,
    navController: NavHostController = rememberNavController()
) {
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val profile by appViewModel.profile.collectAsStateWithLifecycle()
    val stats by appViewModel.stats.collectAsStateWithLifecycle()
    val savedMeta by appViewModel.savedGameMeta.collectAsStateWithLifecycle()
    val tableUi by gameViewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    var checkedAutoResume by rememberSaveable { mutableStateOf(false) }

    // Automatically resume an unfinished match when reopening the app
    LaunchedEffect(savedMeta) {
        if (!checkedAutoResume && savedMeta != null) {
            checkedAutoResume = true
            gameViewModel.resumeSavedMatch(
                onLoaded = {
                    navController.navigate(CallbreakRoutes.GAME) {
                        popUpTo(CallbreakRoutes.HOME)
                        launchSingleTop = true
                    }
                }
            )
        }
    }

    NavHost(
        navController = navController,
        startDestination = CallbreakRoutes.HOME,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        // 1. Home
        composable(CallbreakRoutes.HOME) {
            HomeScreen(
                profile = profile,
                onPlay = {
                    checkedAutoResume = true
                    gameViewModel.startNewMatch()
                    navController.navigate(CallbreakRoutes.GAME) {
                        launchSingleTop = true
                    }
                },
                onOpenProfile = {
                    navController.navigate(CallbreakRoutes.PROFILE) {
                        launchSingleTop = true
                    }
                },
                onOpenSettings = { showSettings = true }
            )
        }

        // 2. Game
        composable(CallbreakRoutes.GAME) {
            GameScreen(
                uiState = tableUi,
                settings = settings,
                userProfile = profile,
                onCardTap = gameViewModel::onCardTapped,
                onCardDragPlay = gameViewModel::playHumanCard,
                onSubmitBid = gameViewModel::submitHumanBid,
                onContinueNextRound = gameViewModel::continueNextRound,
                onToggleSound = { appViewModel.setSoundEnabled(!settings.soundEnabled) },
                onOpenSettings = { showSettings = true },
                onRestartGame = { gameViewModel.startNewMatch() },
                onReturnHome = {
                    checkedAutoResume = true
                    navController.navigate(CallbreakRoutes.HOME) {
                        popUpTo(CallbreakRoutes.HOME) { inclusive = true }
                    }
                },
                onMatchComplete = {
                    navController.navigate(CallbreakRoutes.RESULTS) {
                        popUpTo(CallbreakRoutes.HOME)
                        launchSingleTop = true
                    }
                }
            )
        }

        // 3. Results
        composable(CallbreakRoutes.RESULTS) {
            val summary = tableUi.lastCompletedSummary
            if (summary != null) {
                ResultsScreen(
                    summary = summary,
                    onPlayAgain = {
                        checkedAutoResume = true
                        gameViewModel.startNewMatch()
                        navController.navigate(CallbreakRoutes.GAME) {
                            popUpTo(CallbreakRoutes.HOME)
                            launchSingleTop = true
                        }
                    },
                    onHome = {
                        checkedAutoResume = true
                        navController.navigate(CallbreakRoutes.HOME) {
                            popUpTo(CallbreakRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.navigate(CallbreakRoutes.HOME) {
                        popUpTo(CallbreakRoutes.HOME) { inclusive = true }
                    }
                }
            }
        }

        // 4. Profile & Permanent Stats
        composable(CallbreakRoutes.PROFILE) {
            ProfileStatsScreen(
                profile = profile,
                stats = stats,
                onSaveName = appViewModel::updateUserName,
                onBack = { navController.popBackStack() }
            )
        }
    }

    if (showSettings) {
        MinimalSettingsDialog(
            settings = settings,
            onToggleSound = appViewModel::setSoundEnabled,
            onToggleVibration = appViewModel::setVibrationEnabled,
            onToggleAnimation = appViewModel::setAnimationsEnabled,
            onSelectCardSize = appViewModel::setCardSize,
            onSelectDisplayMode = appViewModel::setDisplayMode,
            onToggleEyeFilter = appViewModel::setEyeFilterEnabled,
            onDismiss = { showSettings = false }
        )
    }
}
