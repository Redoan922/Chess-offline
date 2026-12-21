package com.example.online

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ChessViewModel
import com.example.HapticCue
import com.example.PendingPromotion
import com.example.chess.ChessBoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.GameEndReason
import com.example.chess.GameStatus
import com.example.chess.MoveRecord
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.chess.TimeControl
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnlineGameUiState(
  val match: OnlineMatch? = null,
  val boardState: ChessBoardState = ChessBoardState.initial(),
  val moves: List<MoveRecord> = emptyList(),
  val selectedSquare: Square = Square.INVALID,
  val legalTargets: Set<Square> = emptySet(),
  val lastMove: Pair<Square, Square>? = null,
  val inCheckSquare: Square = Square.INVALID,
  val pendingPromotion: PendingPromotion? = null,
  val isFlipped: Boolean = false,
  val whiteClockMillis: Long = TimeControl.RAPID_10_0.initialMillis,
  val blackClockMillis: Long = TimeControl.RAPID_10_0.initialMillis,
  val isSubmittingMove: Boolean = false,
  val errorMessage: String? = null,
  val showGameOverDialog: Boolean = false,
) {
  fun myColor(uid: String): PieceColor = match?.myColor(uid) ?: PieceColor.WHITE

  fun isMyTurn(uid: String): Boolean {
    val m = match ?: return false
    return m.matchStatus == OnlineMatchStatus.ACTIVE &&
      m.parsedTurn == m.myColor(uid) &&
      !isSubmittingMove
  }
}

class OnlineViewModel(
  private val repository: OnlineChessRepository,
  val currentUserId: String,
  val currentUserName: String,
) : ViewModel() {

  val myMatches: StateFlow<UiState<List<OnlineMatch>>> = repository.observeMyMatches(currentUserId)
    .map<List<OnlineMatch>, UiState<List<OnlineMatch>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val root = firestoreError ?: error
      Log.w(TAG, "Error observing my matches", root)
      emit(UiState.Error(friendlyFirestoreMessage(root)))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val publicLobby: StateFlow<UiState<List<OnlineMatch>>> = repository.observePublicLobby(currentUserId)
    .map<List<OnlineMatch>, UiState<List<OnlineMatch>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val root = firestoreError ?: error
      Log.w(TAG, "Error observing public lobby", root)
      emit(UiState.Error(friendlyFirestoreMessage(root)))
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private val _activeRoomCode = MutableStateFlow<String?>(null)
  val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

  private val _createConfig = MutableStateFlow(OnlineRoomCreateConfig())
  val createConfig: StateFlow<OnlineRoomCreateConfig> = _createConfig.asStateFlow()

  private val _lobbyBusy = MutableStateFlow(false)
  val lobbyBusy: StateFlow<Boolean> = _lobbyBusy.asStateFlow()

  private val _lobbyError = MutableStateFlow<String?>(null)
  val lobbyError: StateFlow<String?> = _lobbyError.asStateFlow()

  private val _lobbyNotice = MutableStateFlow<String?>(null)
  val lobbyNotice: StateFlow<String?> = _lobbyNotice.asStateFlow()

  private val _cancellingRoomCode = MutableStateFlow<String?>(null)
  val cancellingRoomCode: StateFlow<String?> = _cancellingRoomCode.asStateFlow()

  private val _gameState = MutableStateFlow(OnlineGameUiState())
  val gameState: StateFlow<OnlineGameUiState> = _gameState.asStateFlow()

  private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 4)
  val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

  private var matchListenerJob: Job? = null
  private var clockJob: Job? = null
  private var lastSeenMoveCount: Long = -1L
  private var lastSeenStatus: OnlineMatchStatus? = null
  private var clockAnchorMillis: Long = 0L
  private var clockBaseWhite: Long = 0L
  private var clockBaseBlack: Long = 0L
  private var timeoutClaimedForRoom: String? = null

  fun updateCreateConfig(transform: (OnlineRoomCreateConfig) -> OnlineRoomCreateConfig) {
    _createConfig.update(transform)
  }

  fun clearLobbyError() {
    _lobbyError.value = null
  }

  fun clearLobbyNotice() {
    _lobbyNotice.value = null
  }

  fun clearGameError() {
    _gameState.update { it.copy(errorMessage = null) }
  }

  fun createRoom() {
    if (_lobbyBusy.value) return
    _lobbyBusy.value = true
    _lobbyError.value = null
    _lobbyNotice.value = null
    viewModelScope.launch {
      val result = repository.createRoom(currentUserName, _createConfig.value)
      _lobbyBusy.value = false
      result.fold(
        onSuccess = { code ->
          _lobbyNotice.value = "Room $code created. Share the code or wait for a player to join, then tap PLAY."
        },
        onFailure = { e -> _lobbyError.value = friendlyFirestoreMessage(e) },
      )
    }
  }

  fun joinRoom(roomCode: String) {
    if (_lobbyBusy.value) return
    _lobbyBusy.value = true
    _lobbyError.value = null
    viewModelScope.launch {
      val result = repository.joinRoom(roomCode, currentUserName)
      _lobbyBusy.value = false
      result.fold(
        onSuccess = { code -> openMatch(code) },
        onFailure = { e -> _lobbyError.value = friendlyFirestoreMessage(e) },
      )
    }
  }

  fun openMatch(roomCode: String) {
    matchListenerJob?.cancel()
    clockJob?.cancel()
    lastSeenMoveCount = -1L
    lastSeenStatus = null
    timeoutClaimedForRoom = null
    _activeRoomCode.value = roomCode
    _gameState.value = OnlineGameUiState()

    matchListenerJob = viewModelScope.launch {
      repository.observeMatch(roomCode)
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val root = firestoreError ?: error
          Log.w(TAG, "Match listener error", root)
          _gameState.update { it.copy(errorMessage = friendlyFirestoreMessage(root)) }
        }
        .collect { match ->
          if (match == null) {
            _gameState.update {
              it.copy(errorMessage = "This room was closed or cancelled.")
            }
            closeClock()
            return@collect
          }
          applyRemoteMatch(match)
        }
    }
  }

  fun leaveMatchView() {
    matchListenerJob?.cancel()
    matchListenerJob = null
    closeClock()
    _activeRoomCode.value = null
    _gameState.value = OnlineGameUiState()
  }

  fun cancelWaitingRoom(roomCode: String? = null) {
    val code = roomCode ?: _activeRoomCode.value ?: return
    if (_cancellingRoomCode.value == code) return
    _cancellingRoomCode.value = code
    _lobbyError.value = null
    viewModelScope.launch {
      val result = repository.cancelAndDeleteRoom(code)
      _cancellingRoomCode.value = null
      result.fold(
        onSuccess = {
          if (_activeRoomCode.value == code) {
            leaveMatchView()
          }
          _lobbyNotice.value = "Room $code cancelled."
        },
        onFailure = { e ->
          val msg = friendlyFirestoreMessage(e)
          if (_activeRoomCode.value == code) {
            _gameState.update { it.copy(errorMessage = msg) }
          } else {
            _lobbyError.value = msg
          }
        },
      )
    }
  }

  private fun applyRemoteMatch(match: OnlineMatch) {
    if (match.matchStatus == OnlineMatchStatus.CANCELLED) {
      leaveMatchView()
      _lobbyNotice.value = "Room ${match.roomCode} was cancelled."
      return
    }
    val (states, records) = ChessViewModel.replayFromUci(match.movesUci)
    val board = states.last()
    val lastRec = records.lastOrNull()
    val checkSq = if (ChessEngine.isInCheck(board, board.turn)) board.kingSquare(board.turn) else Square.INVALID
    val isFirstSnapshot = lastSeenMoveCount == -1L
    val newMoveArrived = !isFirstSnapshot && match.moveCount > lastSeenMoveCount
    val statusJustEnded = !isFirstSnapshot &&
      lastSeenStatus == OnlineMatchStatus.ACTIVE &&
      match.matchStatus.isTerminal

    lastSeenMoveCount = match.moveCount
    lastSeenStatus = match.matchStatus

    val mySide = match.myColor(currentUserId)
    val prev = _gameState.value
    val flipped = if (isFirstSnapshot) mySide == PieceColor.BLACK else prev.isFlipped

    clockBaseWhite = match.whiteTimeMillis
    clockBaseBlack = match.blackTimeMillis
    val remoteMillis = match.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    clockAnchorMillis = minOf(System.currentTimeMillis(), remoteMillis)

    _gameState.value = prev.copy(
      match = match,
      boardState = board,
      moves = records,
      selectedSquare = if (newMoveArrived || match.matchStatus.isTerminal) Square.INVALID else prev.selectedSquare,
      legalTargets = if (newMoveArrived || match.matchStatus.isTerminal) emptySet() else prev.legalTargets,
      lastMove = lastRec?.let { Square(it.fromIndex) to Square(it.toIndex) },
      inCheckSquare = checkSq,
      pendingPromotion = if (newMoveArrived || match.matchStatus.isTerminal) null else prev.pendingPromotion,
      isFlipped = flipped,
      whiteClockMillis = match.whiteTimeMillis,
      blackClockMillis = match.blackTimeMillis,
      isSubmittingMove = false,
      showGameOverDialog = if (statusJustEnded || (isFirstSnapshot && match.matchStatus.isTerminal)) true else prev.showGameOverDialog,
    )

    if (statusJustEnded) {
      _haptics.tryEmit(HapticCue.GAME_OVER)
    } else if (newMoveArrived && lastRec != null) {
      when {
        lastRec.isCheck -> _haptics.tryEmit(HapticCue.CHECK)
        lastRec.captured != null -> _haptics.tryEmit(HapticCue.CAPTURE)
        else -> _haptics.tryEmit(HapticCue.MOVE)
      }
    }

    if (match.matchStatus == OnlineMatchStatus.ACTIVE && match.parsedTimeControl.isTimed && match.moveCount > 0L) {
      startClockTicker()
    } else {
      closeClock()
    }
  }

  private fun startClockTicker() {
    if (clockJob?.isActive == true) return
    clockJob = viewModelScope.launch {
      while (true) {
        delay(250L)
        val g = _gameState.value
        val m = g.match ?: break
        if (m.matchStatus != OnlineMatchStatus.ACTIVE || !m.parsedTimeControl.isTimed || m.moveCount == 0L) break

        val elapsed = (System.currentTimeMillis() - clockAnchorMillis).coerceAtLeast(0L)
        val nextWhite = if (m.parsedTurn == PieceColor.WHITE) (clockBaseWhite - elapsed).coerceAtLeast(0L) else clockBaseWhite
        val nextBlack = if (m.parsedTurn == PieceColor.BLACK) (clockBaseBlack - elapsed).coerceAtLeast(0L) else clockBaseBlack

        _gameState.update { it.copy(whiteClockMillis = nextWhite, blackClockMillis = nextBlack) }

        val opponentColor = m.myColor(currentUserId).opposite
        val opponentFlagged = (opponentColor == PieceColor.WHITE && nextWhite == 0L) ||
          (opponentColor == PieceColor.BLACK && nextBlack == 0L)
        if (opponentFlagged && timeoutClaimedForRoom != m.roomCode) {
          timeoutClaimedForRoom = m.roomCode
          repository.claimTimeout(m.roomCode, opponentColor, nextWhite, nextBlack)
          break
        }
      }
    }
  }

  private fun closeClock() {
    clockJob?.cancel()
    clockJob = null
  }

  fun onSquareTapped(square: Square) {
    val g = _gameState.value
    if (!g.isMyTurn(currentUserId) || g.pendingPromotion != null) return
    if (g.selectedSquare.isValid && square in g.legalTargets) {
      attemptMove(g.selectedSquare, square)
      return
    }
    if (g.selectedSquare == square) {
      _gameState.update { it.copy(selectedSquare = Square.INVALID, legalTargets = emptySet()) }
      return
    }
    val piece = g.boardState.pieceAt(square)
    if (piece != null && piece.color == g.boardState.turn) {
      val targets = ChessEngine.legalMovesFrom(g.boardState, square).map { it.to }.toSet()
      _gameState.update { it.copy(selectedSquare = square, legalTargets = targets) }
    } else {
      _gameState.update { it.copy(selectedSquare = Square.INVALID, legalTargets = emptySet()) }
    }
  }

  fun onPieceDragged(from: Square, to: Square) {
    val g = _gameState.value
    if (!g.isMyTurn(currentUserId) || g.pendingPromotion != null) return
    if (from == to || !from.isValid || !to.isValid) return
    if (ChessEngine.legalMovesFrom(g.boardState, from).any { it.to == to }) {
      attemptMove(from, to)
    }
  }

  private fun attemptMove(from: Square, to: Square) {
    val g = _gameState.value
    if (ChessEngine.isPromotionMove(g.boardState, from, to)) {
      _gameState.update {
        it.copy(
          pendingPromotion = PendingPromotion(from, to, g.boardState.turn),
          selectedSquare = Square.INVALID,
          legalTargets = emptySet(),
        )
      }
      return
    }
    val move = ChessEngine.findLegalMove(g.boardState, from, to) ?: return
    pushMove(move)
  }

  fun confirmPromotion(pieceType: PieceType) {
    val g = _gameState.value
    val pending = g.pendingPromotion ?: return
    val move = ChessEngine.findLegalMove(g.boardState, pending.from, pending.to, pieceType) ?: return
    _gameState.update { it.copy(pendingPromotion = null) }
    pushMove(move)
  }

  fun cancelPromotion() {
    _gameState.update { it.copy(pendingPromotion = null) }
  }

  private fun pushMove(move: ChessMove) {
    val g = _gameState.value
    val match = g.match ?: return
    val currentBoard = g.boardState
    val nextBoard = ChessEngine.applyMoveUnchecked(currentBoard, move)
    val nextLegal = ChessEngine.generateLegalMoves(nextBoard)
    val (allStates, _) = ChessViewModel.replayFromUci(
      if (match.movesUci.isBlank()) move.toUci() else "${match.movesUci} ${move.toUci()}",
    )
    val posCounts = mutableMapOf<String, Int>()
    allStates.forEach { s ->
      val key = s.positionKey()
      posCounts[key] = (posCounts[key] ?: 0) + 1
    }
    val (outcome, reason) = ChessEngine.evaluateOutcome(nextBoard, posCounts, nextLegal)

    val tc = match.parsedTimeControl
    var whiteLeft = g.whiteClockMillis
    var blackLeft = g.blackClockMillis
    if (tc.isTimed && match.moveCount > 0L && outcome == GameStatus.IN_PROGRESS) {
      if (currentBoard.turn == PieceColor.WHITE) whiteLeft += tc.incrementMillis
      else blackLeft += tc.incrementMillis
    }

    val updatedUci = if (match.movesUci.isBlank()) move.toUci() else "${match.movesUci} ${move.toUci()}"

    _gameState.update {
      it.copy(
        selectedSquare = Square.INVALID,
        legalTargets = emptySet(),
        pendingPromotion = null,
        isSubmittingMove = true,
        errorMessage = null,
      )
    }

    viewModelScope.launch {
      repository.submitMove(
        roomCode = match.roomCode,
        fen = nextBoard.toFen(),
        movesUci = updatedUci,
        lastMoveUci = move.toUci(),
        nextTurn = nextBoard.turn,
        moveCount = match.moveCount + 1L,
        whiteTimeMillis = whiteLeft,
        blackTimeMillis = blackLeft,
        outcome = outcome,
        endReason = reason,
      ).onFailure { e ->
        _gameState.update {
          it.copy(isSubmittingMove = false, errorMessage = friendlyFirestoreMessage(e))
        }
      }
    }
  }

  fun flipBoard() {
    _gameState.update { it.copy(isFlipped = !it.isFlipped) }
  }

  fun offerDraw() {
    val code = _gameState.value.match?.roomCode ?: return
    viewModelScope.launch {
      repository.offerDraw(code).onFailure { e ->
        _gameState.update { it.copy(errorMessage = friendlyFirestoreMessage(e)) }
      }
    }
  }

  fun acceptDraw() {
    val code = _gameState.value.match?.roomCode ?: return
    viewModelScope.launch {
      repository.acceptDraw(code).onFailure { e ->
        _gameState.update { it.copy(errorMessage = friendlyFirestoreMessage(e)) }
      }
    }
  }

  fun declineDraw() {
    val code = _gameState.value.match?.roomCode ?: return
    viewModelScope.launch {
      repository.clearDrawOffer(code).onFailure { e ->
        _gameState.update { it.copy(errorMessage = friendlyFirestoreMessage(e)) }
      }
    }
  }

  fun resignMatch() {
    val m = _gameState.value.match ?: return
    viewModelScope.launch {
      repository.resign(m.roomCode, m.myColor(currentUserId)).onFailure { e ->
        _gameState.update { it.copy(errorMessage = friendlyFirestoreMessage(e)) }
      }
    }
  }

  fun dismissGameOverDialog() {
    _gameState.update { it.copy(showGameOverDialog = false) }
  }

  fun showGameOverDialog() {
    if (_gameState.value.match?.matchStatus?.isTerminal == true) {
      _gameState.update { it.copy(showGameOverDialog = true) }
    }
  }

  override fun onCleared() {
    super.onCleared()
    matchListenerJob?.cancel()
    closeClock()
  }

  private companion object {
    const val TAG = "OnlineChessVM"
  }
}
