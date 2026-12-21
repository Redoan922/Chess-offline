package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.ActiveGameScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OnlineEntryPoint
import com.example.ui.screens.PlayHubScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ChessTheme

class MainActivity : ComponentActivity() {
  private val viewModel: ChessViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      val haptics = LocalHapticFeedback.current
      var showSplash by rememberSaveable { mutableStateOf(true) }

      LaunchedEffect(Unit) {
        viewModel.haptics.collect { cue ->
          val type = when (cue) {
            HapticCue.MOVE -> HapticFeedbackType.TextHandleMove
            HapticCue.CAPTURE, HapticCue.CHECK, HapticCue.GAME_OVER -> HapticFeedbackType.LongPress
          }
          haptics.performHapticFeedback(type)
        }
      }

      ChessTheme(themeMode = settings.appTheme) {
        AnimatedContent(
          targetState = showSplash,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "root_splash_transition",
        ) { showing ->
          if (showing) {
            SplashScreen(onFinished = { showSplash = false })
          } else {
            ChessApp(viewModel = viewModel)
          }
        }
      }
    }
  }

  override fun onPause() {
    super.onPause()
    viewModel.onAppPaused()
  }

  override fun onResume() {
    super.onResume()
    viewModel.onAppResumed()
  }
}

@Composable
private fun ChessApp(viewModel: ChessViewModel) {
  val screen by viewModel.screen.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val setupConfig by viewModel.setupConfig.collectAsStateWithLifecycle()
  val activeSaved by viewModel.activeSavedGame.collectAsStateWithLifecycle()
  val completedGames by viewModel.completedGames.collectAsStateWithLifecycle()
  val gameState by viewModel.gameState.collectAsStateWithLifecycle()
  val reviewState by viewModel.reviewState.collectAsStateWithLifecycle()

  var inOnlineMatch by remember { mutableStateOf(false) }

  val isTopLevel = screen == AppScreen.PlayHub ||
    screen == AppScreen.Online ||
    screen == AppScreen.History ||
    screen == AppScreen.Settings

  if (!isTopLevel) {
    AnimatedContent(
      targetState = screen,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "fullscreen_transition",
    ) { target ->
      when (target) {
        AppScreen.ActiveGame -> ActiveGameScreen(
          gameState = gameState,
          settings = settings,
          onBack = { viewModel.navigateBack() },
          onSquareTap = { viewModel.onSquareTapped(it) },
          onPieceDrag = { from, to -> viewModel.onPieceDragged(from, to) },
          onUndo = { viewModel.undoMove() },
          onHint = { viewModel.requestHint() },
          onFlip = { viewModel.flipBoard() },
          onResign = { viewModel.resignGame() },
          onAgreeDraw = { viewModel.agreeDraw() },
          onConfirmPromotion = { viewModel.confirmPromotion(it) },
          onCancelPromotion = { viewModel.cancelPromotion() },
          onRematch = { viewModel.rematch() },
          onReview = { viewModel.reviewCurrentGame() },
          onDismissGameOver = { viewModel.dismissGameOverDialog() },
          onShowGameOver = { viewModel.showGameOverDialog() },
        )
        is AppScreen.Review -> ReviewScreen(
          reviewState = reviewState,
          settings = settings,
          onBack = { viewModel.navigateBack() },
          onSetPly = { viewModel.setReviewPly(it) },
          onFlip = { viewModel.flipReviewBoard() },
        )
        else -> Unit
      }
    }
    return
  }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val useRail = maxWidth >= 680.dp

          if (useRail) {
            Scaffold(containerColor = com.example.ui.theme.EmeraldEdge) { innerPadding ->
              Row(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(innerPadding),
              ) {
                NavigationRail(
                  containerColor = androidx.compose.ui.graphics.Color(0xFF031B22),
                  modifier = Modifier.fillMaxHeight(),
                ) {
                  NavigationRailItem(
                    selected = screen == AppScreen.PlayHub,
                    onClick = { viewModel.navigateTo(AppScreen.PlayHub) },
                    icon = {
                      Icon(
                        imageVector = if (screen == AppScreen.PlayHub) Icons.Filled.PlayArrow else Icons.Outlined.PlayArrow,
                        contentDescription = stringResource(R.string.nav_play),
                      )
                    },
                    label = { Text(stringResource(R.string.nav_play)) },
                    modifier = Modifier.testTag("nav_play"),
                  )
                  NavigationRailItem(
                    selected = screen == AppScreen.Online,
                    onClick = { viewModel.navigateTo(AppScreen.Online) },
                    icon = {
                      Icon(
                        imageVector = if (screen == AppScreen.Online) Icons.Filled.Public else Icons.Outlined.Public,
                        contentDescription = stringResource(R.string.nav_online),
                      )
                    },
                    label = { Text(stringResource(R.string.nav_online)) },
                    modifier = Modifier.testTag("nav_online"),
                  )
                  NavigationRailItem(
                    selected = screen == AppScreen.History,
                    onClick = { viewModel.navigateTo(AppScreen.History) },
                    icon = {
                      Icon(
                        imageVector = if (screen == AppScreen.History) Icons.Filled.History else Icons.Outlined.History,
                        contentDescription = stringResource(R.string.nav_history),
                      )
                    },
                    label = { Text(stringResource(R.string.nav_history)) },
                    modifier = Modifier.testTag("nav_history"),
                  )
                  NavigationRailItem(
                    selected = screen == AppScreen.Settings,
                    onClick = { viewModel.navigateTo(AppScreen.Settings) },
                    icon = {
                      Icon(
                        imageVector = if (screen == AppScreen.Settings) Icons.Filled.Settings else Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                      )
                    },
                    label = { Text(stringResource(R.string.nav_settings)) },
                    modifier = Modifier.testTag("nav_settings"),
                  )
                }
                Box(modifier = Modifier.weight(1f)) {
                  TopLevelContent(
                    screen = screen,
                    setupConfig = setupConfig,
                    activeSaved = activeSaved,
                    completedGames = completedGames,
                    settings = settings,
                    viewModel = viewModel,
                    onInOnlineMatchChanged = { inOnlineMatch = it },
                  )
                }
              }
            }
          } else {
            Scaffold(
              containerColor = com.example.ui.theme.EmeraldEdge,
              bottomBar = {
                if (!inOnlineMatch || screen != AppScreen.Online) {
                  NavigationBar(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF031B22),
                    tonalElevation = 0.dp,
                  ) {
                    NavigationBarItem(
                      selected = screen == AppScreen.PlayHub,
                      onClick = { viewModel.navigateTo(AppScreen.PlayHub) },
                      icon = {
                        Icon(
                          imageVector = if (screen == AppScreen.PlayHub) Icons.Filled.PlayArrow else Icons.Outlined.PlayArrow,
                          contentDescription = stringResource(R.string.nav_play),
                        )
                      },
                      label = { Text(stringResource(R.string.nav_play)) },
                      colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                        selectedIconColor = com.example.ui.theme.GoldBright,
                        selectedTextColor = com.example.ui.theme.GoldBright,
                        indicatorColor = androidx.compose.ui.graphics.Color(0xFF3E2C0E),
                        unselectedIconColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                        unselectedTextColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                      ),
                      modifier = Modifier.testTag("nav_play"),
                    )
                    NavigationBarItem(
                      selected = screen == AppScreen.Online,
                      onClick = { viewModel.navigateTo(AppScreen.Online) },
                      icon = {
                        Icon(
                          imageVector = if (screen == AppScreen.Online) Icons.Filled.Public else Icons.Outlined.Public,
                          contentDescription = stringResource(R.string.nav_online),
                        )
                      },
                      label = { Text(stringResource(R.string.nav_online)) },
                      colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                        selectedIconColor = com.example.ui.theme.GoldBright,
                        selectedTextColor = com.example.ui.theme.GoldBright,
                        indicatorColor = androidx.compose.ui.graphics.Color(0xFF3E2C0E),
                        unselectedIconColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                        unselectedTextColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                      ),
                      modifier = Modifier.testTag("nav_online"),
                    )
                  NavigationBarItem(
                    selected = screen == AppScreen.History,
                    onClick = { viewModel.navigateTo(AppScreen.History) },
                    icon = {
                      Icon(
                        imageVector = if (screen == AppScreen.History) Icons.Filled.History else Icons.Outlined.History,
                        contentDescription = stringResource(R.string.nav_history),
                      )
                    },
                    label = { Text(stringResource(R.string.nav_history)) },
                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                      selectedIconColor = com.example.ui.theme.GoldBright,
                      selectedTextColor = com.example.ui.theme.GoldBright,
                      indicatorColor = androidx.compose.ui.graphics.Color(0xFF3E2C0E),
                      unselectedIconColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                      unselectedTextColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                    ),
                    modifier = Modifier.testTag("nav_history"),
                  )
                  NavigationBarItem(
                    selected = screen == AppScreen.Settings,
                    onClick = { viewModel.navigateTo(AppScreen.Settings) },
                    icon = {
                      Icon(
                        imageVector = if (screen == AppScreen.Settings) Icons.Filled.Settings else Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                      )
                    },
                    label = { Text(stringResource(R.string.nav_settings)) },
                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                      selectedIconColor = com.example.ui.theme.GoldBright,
                      selectedTextColor = com.example.ui.theme.GoldBright,
                      indicatorColor = androidx.compose.ui.graphics.Color(0xFF3E2C0E),
                      unselectedIconColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                      unselectedTextColor = androidx.compose.ui.graphics.Color(0xFF7CA5A2),
                    ),
                    modifier = Modifier.testTag("nav_settings"),
                  )
                }
                }
              },
            ) { innerPadding ->
              TopLevelContent(
                screen = screen,
                setupConfig = setupConfig,
                activeSaved = activeSaved,
                completedGames = completedGames,
                settings = settings,
                viewModel = viewModel,
                onInOnlineMatchChanged = { inOnlineMatch = it },
                modifier = if (inOnlineMatch && screen == AppScreen.Online) Modifier else Modifier.padding(innerPadding),
              )
            }
          }
        }
      }

      @Composable
      private fun TopLevelContent(
        screen: AppScreen,
        setupConfig: SetupConfig,
        activeSaved: com.example.data.SavedGameEntity?,
        completedGames: List<com.example.data.SavedGameEntity>,
        settings: com.example.data.ChessSettings,
        viewModel: ChessViewModel,
        onInOnlineMatchChanged: (Boolean) -> Unit,
        modifier: Modifier = Modifier,
      ) {
        val playerStats = androidx.compose.runtime.remember(completedGames) {
          com.example.chess.PlayerRankCalculator.compute(completedGames)
        }
        AnimatedContent(
          targetState = screen,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "top_level_transition",
          modifier = modifier.fillMaxSize(),
        ) { target ->
          when (target) {
            AppScreen.PlayHub -> PlayHubScreen(
              setupConfig = setupConfig,
              activeSavedGame = activeSaved,
              playerStats = playerStats,
              boardPalette = settings.boardTheme.palette,
              onUpdateSetup = { viewModel.updateSetup(it) },
              onStartGame = { viewModel.startNewGame() },
              onResumeGame = { viewModel.resumeActiveGame() },
            )
            AppScreen.Online -> OnlineEntryPoint(
              settings = settings,
              onPlayOffline = { viewModel.navigateTo(AppScreen.PlayHub) },
              onInActiveMatchChanged = onInOnlineMatchChanged,
            )
            AppScreen.History -> HistoryScreen(
              games = completedGames,
              boardPalette = settings.boardTheme.palette,
              onOpenReview = { viewModel.openGameReview(it) },
              onDeleteGame = { viewModel.deleteHistoryGame(it) },
            )
            AppScreen.Settings -> SettingsScreen(
              settings = settings,
              onUpdateSettings = { viewModel.updateSettings(it) },
            )
            else -> Unit
          }
        }
      }
