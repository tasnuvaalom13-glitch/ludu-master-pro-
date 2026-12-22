package com.ludomaster.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ludomaster.pro.domain.GameMode
import com.ludomaster.pro.domain.TurnPhase
import com.ludomaster.pro.ui.screens.AboutDialog
import com.ludomaster.pro.ui.screens.DuoModeScreen
import com.ludomaster.pro.ui.screens.GameBoardScreen
import com.ludomaster.pro.ui.screens.HomeScreen
import com.ludomaster.pro.ui.screens.HowToPlayDialog
import com.ludomaster.pro.ui.screens.Lucky7Screen
import com.ludomaster.pro.ui.screens.ModeSelectionScreen
import com.ludomaster.pro.ui.screens.PlayerSelectionScreen
import com.ludomaster.pro.ui.screens.ProfileScreen
import com.ludomaster.pro.ui.screens.SettingsDialog
import com.ludomaster.pro.ui.screens.SplashScreen
import com.ludomaster.pro.ui.screens.TeamModeScreen
import com.ludomaster.pro.ui.screens.TournamentScreen
import com.ludomaster.pro.ui.screens.WinnerScreen
import com.ludomaster.pro.ui.theme.LudoMasterProTheme
import com.ludomaster.pro.viewmodel.LudoViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LudoMasterProTheme {
                LudoMasterApp()
            }
        }
    }
}

@Composable
fun LudoMasterApp(vm: LudoViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val settings by vm.settings.collectAsState()
    val profile by vm.profile.collectAsState()
    val seatProfiles by vm.seatProfiles.collectAsState()
    val savedMatch by vm.savedMatch.collectAsState()
    val tournamentBracket by vm.tournamentBracket.collectAsState()
    val selectedMode by vm.selectedMode.collectAsState()
    val selectedDifficulty by vm.selectedDifficulty.collectAsState()
    val selectedDiceMode by vm.selectedDiceMode.collectAsState()
    val playerCount by vm.playerCount.collectAsState()
    val setupPlayers by vm.setupPlayers.collectAsState()
    val gameState by vm.gameState.collectAsState()
    val isRolling by vm.isRolling.collectAsState()
    val animatingTokenId by vm.animatingTokenId.collectAsState()
    val hopProgressOverride by vm.hopProgressOverride.collectAsState()
    val capturingTokenId by vm.capturingTokenId.collectAsState()
    val arrivalTokenId by vm.arrivalTokenId.collectAsState()
    val landingTokenId by vm.landingTokenId.collectAsState()
    val finishCelebration by vm.finishCelebration.collectAsState()
    val humanCompletionBanner by vm.humanCompletionBanner.collectAsState()
    val showVictoryScreen by vm.showVictoryScreen.collectAsState()
    val lastRewards by vm.lastRewards.collectAsState()

    var showSettings by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> vm.onAppPaused()
                Lifecycle.Event.ON_RESUME -> vm.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(currentRoute, gameState?.turnPhase) {
        when (currentRoute) {
            "home", "mode_select", "duo_mode", "player_select", "team_mode", "tournament", "lucky_7", "profile" -> vm.playMenuMusic()
            "game_board" -> {
                if (gameState?.turnPhase == TurnPhase.GAME_OVER) {
                    vm.playMenuMusic()
                } else {
                    vm.playGameplayMusic()
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = "splash",
        enterTransition = {
            fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { it / 12 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220)) + slideInHorizontally(animationSpec = tween(220)) { -it / 12 }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { it / 12 }
        }
    ) {
        composable("splash") {
            SplashScreen(
                onFinished = {
                    navController.navigate("home") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("home") {
            HomeScreen(
                profile = profile,
                savedMatch = savedMatch,
                onVsComputerClick = {
                    vm.selectMode(GameMode.VS_COMPUTER)
                    navController.navigate("mode_select")
                },
                onDuoModeClick = {
                    vm.playButtonClick()
                    navController.navigate("duo_mode")
                },
                onLocalMultiplayerClick = {
                    vm.selectMode(GameMode.LOCAL_MULTIPLAYER)
                    navController.navigate("player_select")
                },
                onTeamModeClick = {
                    vm.playButtonClick()
                    navController.navigate("team_mode")
                },
                onTournamentClick = {
                    vm.playButtonClick()
                    navController.navigate("tournament")
                },
                onLucky7Click = {
                    vm.playButtonClick()
                    navController.navigate("lucky_7")
                },
                onSettingsClick = {
                    vm.playButtonClick()
                    showSettings = true
                },
                onProfileClick = {
                    vm.playButtonClick()
                    navController.navigate("profile")
                },
                onResumeClick = {
                    vm.resumeSavedMatch()
                    navController.navigate("game_board")
                },
                onDiscardSaved = { vm.discardSavedMatch() },
                onHowToPlayClick = {
                    vm.playButtonClick()
                    showRules = true
                },
                onAboutClick = {
                    vm.playButtonClick()
                    showAbout = true
                }
            )
        }

        composable("mode_select") {
            ModeSelectionScreen(
                selectedMode = selectedMode,
                selectedDifficulty = selectedDifficulty,
                selectedDiceMode = selectedDiceMode,
                onSelectMode = { vm.selectMode(it) },
                onSelectDifficulty = { vm.selectDifficulty(it) },
                onSelectDiceMode = { vm.selectDiceMode(it) },
                onContinue = {
                    vm.playButtonClick()
                    navController.navigate("player_select")
                },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("duo_mode") {
            DuoModeScreen(
                userProfile = profile,
                seatProfiles = seatProfiles,
                difficulty = selectedDifficulty,
                selectedDiceMode = selectedDiceMode,
                onSelectDifficulty = { vm.selectDifficulty(it) },
                onSelectDiceMode = { vm.selectDiceMode(it) },
                onSaveSeatProfile = { color, name, avatarId, customPath ->
                    vm.updateSeatProfile(color, name, avatarId, customPath)
                },
                onRestoreDefaultSeat = { color -> vm.restoreDefaultSeatProfile(color) },
                onImportGalleryUri = { slotKey, uri -> vm.importGalleryAvatar(slotKey, uri) },
                onDeleteTempFile = { path -> vm.deleteTempAvatarFile(path) },
                onStartDuo = { subMode, p1, p2, diff ->
                    vm.startDuoMatch(subMode, p1, p2, diff)
                    navController.navigate("game_board") {
                        popUpTo("home")
                    }
                },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("player_select") {
            PlayerSelectionScreen(
                mode = selectedMode,
                playerCount = playerCount,
                players = setupPlayers,
                selectedDiceMode = selectedDiceMode,
                onSelectPlayerCount = { vm.selectPlayerCount(it) },
                onUpdatePlayer = { idx, name, isBot -> vm.updatePlayer(idx, name, isBot) },
                onSaveSeatProfile = { color, name, avatarId, customPath ->
                    vm.updateSeatProfile(color, name, avatarId, customPath)
                },
                onRestoreDefaultSeat = { color -> vm.restoreDefaultSeatProfile(color) },
                onImportGalleryUri = { slotKey, uri -> vm.importGalleryAvatar(slotKey, uri) },
                onDeleteTempFile = { path -> vm.deleteTempAvatarFile(path) },
                onSelectDiceMode = { vm.selectDiceMode(it) },
                onStartMatch = {
                    vm.startNewMatch()
                    navController.navigate("game_board") {
                        popUpTo("home")
                    }
                },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("team_mode") {
            TeamModeScreen(
                userProfile = profile,
                seatProfiles = seatProfiles,
                difficulty = selectedDifficulty,
                selectedDiceMode = selectedDiceMode,
                onSelectDifficulty = { vm.selectDifficulty(it) },
                onSelectDiceMode = { vm.selectDiceMode(it) },
                onSaveSeatProfile = { color, name, avatarId, customPath ->
                    vm.updateSeatProfile(color, name, avatarId, customPath)
                },
                onRestoreDefaultSeat = { color -> vm.restoreDefaultSeatProfile(color) },
                onImportGalleryUri = { slotKey, uri -> vm.importGalleryAvatar(slotKey, uri) },
                onDeleteTempFile = { path -> vm.deleteTempAvatarFile(path) },
                onStartTeamMatch = { teamControlMode, teamPlayers, diff ->
                    vm.startTeamMatch(teamControlMode, teamPlayers, diff)
                    navController.navigate("game_board") {
                        popUpTo("home")
                    }
                },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("tournament") {
            TournamentScreen(
                bracket = tournamentBracket,
                selectedDiceMode = selectedDiceMode,
                onChangeDifficulty = { vm.updateTournamentDifficulty(it) },
                onSelectDiceMode = { vm.selectDiceMode(it) },
                onPlayMatch = { stage ->
                    vm.startTournamentMatch(stage)
                    navController.navigate("game_board") {
                        popUpTo("home")
                    }
                },
                onSimulateSemi2 = { vm.simulateTournamentSemi2() },
                onResetBracket = { vm.resetTournamentBracket() },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("lucky_7") {
            Lucky7Screen(
                difficulty = selectedDifficulty,
                selectedDiceMode = selectedDiceMode,
                onSelectDifficulty = { vm.selectDifficulty(it) },
                onSelectDiceMode = { vm.selectDiceMode(it) },
                onStartLucky7 = { count, diff ->
                    vm.startLucky7Match(count, diff)
                    navController.navigate("game_board") {
                        popUpTo("home")
                    }
                },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("profile") {
            ProfileScreen(
                profile = profile,
                seatProfiles = seatProfiles,
                onSaveSeatProfile = { color, name, avatarId, customPath ->
                    vm.playButtonClick()
                    vm.updateSeatProfile(color, name, avatarId, customPath)
                },
                onRestoreDefaultSeat = { color -> vm.restoreDefaultSeatProfile(color) },
                onImportGalleryUri = { slotKey, uri -> vm.importGalleryAvatar(slotKey, uri) },
                onDeleteTempFile = { path -> vm.deleteTempAvatarFile(path) },
                onBack = {
                    vm.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable("game_board") {
            val state = gameState
            if (state != null) {
                if (state.turnPhase == TurnPhase.GAME_OVER && showVictoryScreen) {
                    WinnerScreen(
                        finalState = state,
                        rewards = lastRewards,
                        animationsEnabled = settings.animationsEnabled,
                        onPlayAgain = { vm.playAgain() },
                        onViewTournament = if (state.mode == GameMode.TOURNAMENT) {
                            {
                                vm.playButtonClick()
                                navController.navigate("tournament") {
                                    popUpTo("home")
                                }
                            }
                        } else null,
                        onBackHome = {
                            vm.playButtonClick()
                            navController.navigate("home") {
                                popUpTo("home") { inclusive = true }
                            }
                        }
                    )
                } else {
                    GameBoardScreen(
                        gameState = state,
                        settings = settings,
                        isRolling = isRolling,
                        animatingTokenId = animatingTokenId,
                        hopProgressOverride = hopProgressOverride,
                        capturingTokenId = capturingTokenId,
                        arrivalTokenId = arrivalTokenId,
                        landingTokenId = landingTokenId,
                        finishCelebration = finishCelebration,
                        humanCompletionBanner = humanCompletionBanner,
                        onRollDice = { vm.rollDice() },
                        onMoveToken = { vm.moveToken(it) },
                        onOpenSettings = {
                            vm.playButtonClick()
                            showSettings = true
                        },
                        onOpenRules = {
                            vm.playButtonClick()
                            showRules = true
                        },
                        onExitToHome = {
                            vm.playButtonClick()
                            navController.navigate("home") {
                                popUpTo("home") { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onUpdate = { vm.updateSettings(it) },
            onSelectPreset = { cat, preset -> vm.selectBuiltInSoundPreset(cat, preset) },
            onUpdateCategoryAudio = { cat, vol, muted -> vm.updateCategoryAudio(cat, vol, muted) },
            onImportCustomSound = { cat, uri -> vm.importCustomSound(cat, uri) },
            onResetCategorySound = { cat -> vm.resetCategorySound(cat) },
            onResetAllStudio = { vm.resetAllSoundStudio() },
            onResetAllSettings = { vm.resetAllSettings() },
            onPreviewCategory = { cat -> vm.previewSoundCategory(cat) },
            isCustomFileValid = { cfg -> vm.isCustomSoundFileValid(cfg) },
            onDismiss = {
                vm.stopSoundPreview()
                vm.playButtonClick()
                showSettings = false
            }
        )
    }
    if (showRules) {
        HowToPlayDialog(onDismiss = {
            vm.playButtonClick()
            showRules = false
        })
    }
    if (showAbout) {
        AboutDialog(onDismiss = {
            vm.playButtonClick()
            showAbout = false
        })
    }
}
