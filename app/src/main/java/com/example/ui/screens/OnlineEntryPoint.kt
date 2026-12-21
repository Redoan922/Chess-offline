package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.HapticCue
import com.example.R
import com.example.data.ChessSettings
import com.example.online.OnlineChessRepository
import com.example.online.OnlineViewModel
import com.example.online.authStateFlow
import com.example.online.sanitizeDisplayName
import com.example.online.signOutOnline
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun OnlineEntryPoint(
  settings: ChessSettings,
  onPlayOffline: () -> Unit,
  onInActiveMatchChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val auth = remember { Firebase.auth }
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    LaunchedEffect(Unit) { onInActiveMatchChanged(false) }
    OnlineAuthScreen(
      onAuthSuccess = {},
      onPlayOffline = onPlayOffline,
      modifier = modifier,
    )
  } else {
    val uid = user.uid
    val displayName = remember(user.displayName, user.uid) {
      sanitizeDisplayName(user.displayName)
    }
    key(uid) {
      val onlineVm: OnlineViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            OnlineViewModel(
              repository = OnlineChessRepository(db),
              currentUserId = uid,
              currentUserName = displayName,
            )
          }
        },
      )

      val context = LocalContext.current
      val scope = rememberCoroutineScope()
      val credentialManager = remember(context) { CredentialManager.create(context) }
      val haptics = LocalHapticFeedback.current

      val activeRoomCode by onlineVm.activeRoomCode.collectAsStateWithLifecycle()
      val createConfig by onlineVm.createConfig.collectAsStateWithLifecycle()
      val myMatchesState by onlineVm.myMatches.collectAsStateWithLifecycle()
      val publicLobbyState by onlineVm.publicLobby.collectAsStateWithLifecycle()
      val isBusy by onlineVm.lobbyBusy.collectAsStateWithLifecycle()
      val lobbyError by onlineVm.lobbyError.collectAsStateWithLifecycle()
      val lobbyNotice by onlineVm.lobbyNotice.collectAsStateWithLifecycle()
      val cancellingRoomCode by onlineVm.cancellingRoomCode.collectAsStateWithLifecycle()
      val gameState by onlineVm.gameState.collectAsStateWithLifecycle()

      LaunchedEffect(activeRoomCode) {
        onInActiveMatchChanged(activeRoomCode != null)
      }

      LaunchedEffect(onlineVm) {
        onlineVm.haptics.collect { cue ->
          val type = when (cue) {
            HapticCue.MOVE -> HapticFeedbackType.TextHandleMove
            HapticCue.CAPTURE, HapticCue.CHECK, HapticCue.GAME_OVER -> HapticFeedbackType.LongPress
          }
          haptics.performHapticFeedback(type)
        }
      }

      AnimatedContent(
        targetState = activeRoomCode,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "online_room_transition",
        modifier = modifier,
      ) { roomCode ->
        if (roomCode == null) {
          OnlineLobbyScreen(
            userId = uid,
            userName = displayName,
            createConfig = createConfig,
            myMatchesState = myMatchesState,
            publicLobbyState = publicLobbyState,
            isBusy = isBusy,
            errorMessage = lobbyError,
            noticeMessage = lobbyNotice,
            cancellingRoomCode = cancellingRoomCode,
            onUpdateCreateConfig = { onlineVm.updateCreateConfig(it) },
            onCreateRoom = { onlineVm.createRoom() },
            onJoinRoom = { onlineVm.joinRoom(it) },
            onOpenMatch = { onlineVm.openMatch(it) },
            onCancelRoom = { onlineVm.cancelWaitingRoom(it) },
            onSignOut = {
              onlineVm.leaveMatchView()
              signOutOnline(credentialManager, scope)
            },
            onDismissError = { onlineVm.clearLobbyError() },
            onDismissNotice = { onlineVm.clearLobbyNotice() },
          )
        } else {
          OnlineGameScreen(
            userId = uid,
            state = gameState,
            settings = settings,
            onBack = { onlineVm.leaveMatchView() },
            onSquareTap = { onlineVm.onSquareTapped(it) },
            onPieceDrag = { from, to -> onlineVm.onPieceDragged(from, to) },
            onConfirmPromotion = { onlineVm.confirmPromotion(it) },
            onCancelPromotion = { onlineVm.cancelPromotion() },
            onFlip = { onlineVm.flipBoard() },
            onOfferDraw = { onlineVm.offerDraw() },
            onAcceptDraw = { onlineVm.acceptDraw() },
            onDeclineDraw = { onlineVm.declineDraw() },
            onResign = { onlineVm.resignMatch() },
            onCancelWaiting = { onlineVm.cancelWaitingRoom() },
            onDismissError = { onlineVm.clearGameError() },
            onDismissGameOver = { onlineVm.dismissGameOverDialog() },
            onShowGameOver = { onlineVm.showGameOverDialog() },
          )
        }
      }
    }
  }
}
