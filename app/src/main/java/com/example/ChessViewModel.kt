package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChessSoundPlayer
import com.example.chess.AiDifficulty
import com.example.chess.ChessAi
import com.example.chess.ChessBoardState
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.GameEndReason
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.MoveRecord
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.SideChoice
import com.example.chess.Square
import com.example.chess.TimeControl
import com.example.data.ChessDatabase
import com.example.data.ChessRepository
import com.example.data.ChessSettings
import com.example.data.SavedGameEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

sealed interface AppScreen {
  data object PlayHub : AppScreen
  data object Online : AppScreen
  data object ActiveGame : AppScreen
  data object History : AppScreen
  data class Review(val gameId: String) : AppScreen
  data object Settings : AppScreen
}

data class PendingPromotion(
  val from: Square,
  val to: Square,
  val color: PieceColor,
)

enum class HapticCue {
  MOVE,
  CAPTURE,
  CHECK,
  GAME_OVER,
}

data class GameUiState(
  val gameId: String = "",
  val mode: GameMode = GameMode.VS_COMPUTER,
  val difficulty: AiDifficulty = AiDifficulty.CASUAL,
  val playerColor: PieceColor = PieceColor.WHITE,
  val timeControl: TimeControl = TimeControl.RAPID_10_0,
  val boardState: ChessBoardState = ChessBoardState.initial(),
  val moves: List<MoveRecord> = emptyList(),
  val selectedSquare: Square = Square.INVALID,
  val legalTargets: Set<Square> = emptySet(),
  val lastMove: Pair<Square, Square>? = null,
  val hintMove: Pair<Square, Square>? = null,
  val inCheckSquare: Square = Square.INVALID,
  val pendingPromotion: PendingPromotion? = null,
  val isFlipped: Boolean = false,
  val isAiThinking: Boolean = false,
  val isHintLoading: Boolean = false,
  val whiteTimeMillis: Long = TimeControl.RAPID_10_0.initialMillis,
  val blackTimeMillis: Long = TimeControl.RAPID_10_0.initialMillis,
  val status: GameStatus = GameStatus.IN_PROGRESS,
  val endReason: GameEndReason = GameEndReason.NONE,
  val createdAt: Long = 0L,
  val showGameOverDialog: Boolean = false,
) {
  val isHumanTurn: Boolean
    get() = status == GameStatus.IN_PROGRESS &&
      (mode == GameMode.PASS_AND_PLAY || boardState.turn == playerColor)

  val canUndo: Boolean
    get() = moves.isNotEmpty() && status == GameStatus.IN_PROGRESS && !isAiThinking
}

data class ReviewUiState(
  val game: SavedGameEntity? = null,
  val states: List<ChessBoardState> = listOf(ChessBoardState.initial()),
  val moves: List<MoveRecord> = emptyList(),
  val currentPly: Int = 0, // 0 = starting position, N = after move N
  val isFlipped: Boolean = false,
) {
  val currentBoard: ChessBoardState
    get() = states.getOrElse(currentPly) { states.first() }

  val lastMove: Pair<Square, Square>?
    get() = if (currentPly > 0 && currentPly <= moves.size) {
      val m = moves[currentPly - 1]
      Square(m.fromIndex) to Square(m.toIndex)
    } else null

  val inCheckSquare: Square
    get() {
      val b = currentBoard
      return if (ChessEngine.isInCheck(b, b.turn)) b.kingSquare(b.turn) else Square.INVALID
    }
}

data class SetupConfig(
  val mode: GameMode = GameMode.VS_COMPUTER,
  val difficulty: AiDifficulty = AiDifficulty.CASUAL,
  val sideChoice: SideChoice = SideChoice.WHITE,
  val timeControl: TimeControl = TimeControl.RAPID_10_0,
)

class ChessViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = ChessRepository(
    dao = ChessDatabase.getInstance(application).savedGameDao(),
    context = application,
  )
  private val soundPlayer = ChessSoundPlayer()

  private val _screen = MutableStateFlow<AppScreen>(AppScreen.PlayHub)
  val screen: StateFlow<AppScreen> = _screen.asStateFlow()

  private val _setupConfig = MutableStateFlow(SetupConfig())
  val setupConfig: StateFlow<SetupConfig> = _setupConfig.asStateFlow()

  private val _gameState = MutableStateFlow(GameUiState())
  val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

  private val _reviewState = MutableStateFlow(ReviewUiState())
  val reviewState: StateFlow<ReviewUiState> = _reviewState.asStateFlow()

  private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 4)
  val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

  val settings: StateFlow<ChessSettings> = repository.settings

  val activeSavedGame: StateFlow<SavedGameEntity?> = repository.activeGame
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val completedGames: StateFlow<List<SavedGameEntity>> = repository.completedGames
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private var stateStack: MutableList<ChessBoardState> = mutableListOf(ChessBoardState.initial())
  private var positionCounts: MutableMap<String, Int> = mutableMapOf()
  private var aiJob: Job? = null
  private var hintJob: Job? = null
  private var clockJob: Job? = null
  private var isClockActive = false

  fun navigateTo(destination: AppScreen) {
    val prev = _screen.value
    if (prev == AppScreen.ActiveGame && destination != AppScreen.ActiveGame) {
      pauseClock()
      persistCurrentGame()
    }
    _screen.value = destination
    if (destination == AppScreen.ActiveGame && _gameState.value.status == GameStatus.IN_PROGRESS) {
      startClockIfNeeded()
      maybeTriggerAiTurn()
    }
  }

  fun navigateBack() {
    when (val current = _screen.value) {
      is AppScreen.Review -> navigateTo(AppScreen.History)
      AppScreen.ActiveGame,
      AppScreen.Online,
      AppScreen.History,
      AppScreen.Settings,
      -> navigateTo(AppScreen.PlayHub)
      AppScreen.PlayHub -> Unit
    }
  }

  fun onAppPaused() {
    pauseClock()
    if (_gameState.value.gameId.isNotEmpty() && _gameState.value.moves.isNotEmpty()) {
      persistCurrentGame()
    }
  }

  fun onAppResumed() {
    if (_screen.value == AppScreen.ActiveGame && _gameState.value.status == GameStatus.IN_PROGRESS) {
      startClockIfNeeded()
    }
  }

  fun updateSetup(transform: (SetupConfig) -> SetupConfig) {
    _setupConfig.update(transform)
  }

  fun updateSettings(transform: (ChessSettings) -> ChessSettings) {
    repository.updateSettings(transform)
  }

  fun startNewGame(config: SetupConfig = _setupConfig.value) {
    cancelJobs()
    val playerColor = when (config.sideChoice) {
      SideChoice.WHITE -> PieceColor.WHITE
      SideChoice.BLACK -> PieceColor.BLACK
      SideChoice.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
    }
    val initialBoard = ChessBoardState.initial()
    stateStack = mutableListOf(initialBoard)
    positionCounts = mutableMapOf(initialBoard.positionKey() to 1)
    val now = System.currentTimeMillis()
    val newGame = GameUiState(
      gameId = UUID.randomUUID().toString(),
      mode = config.mode,
      difficulty = config.difficulty,
      playerColor = playerColor,
      timeControl = config.timeControl,
      boardState = initialBoard,
      moves = emptyList(),
      selectedSquare = Square.INVALID,
      legalTargets = emptySet(),
      lastMove = null,
      hintMove = null,
      inCheckSquare = Square.INVALID,
      pendingPromotion = null,
      isFlipped = config.mode == GameMode.VS_COMPUTER && playerColor == PieceColor.BLACK,
      isAiThinking = false,
      whiteTimeMillis = config.timeControl.initialMillis,
      blackTimeMillis = config.timeControl.initialMillis,
      status = GameStatus.IN_PROGRESS,
      endReason = GameEndReason.NONE,
      createdAt = now,
      showGameOverDialog = false,
    )
    _gameState.value = newGame
    viewModelScope.launch {
      repository.clearActiveGames()
      repository.upsertGame(newGame.toEntity(now))
    }
    _screen.value = AppScreen.ActiveGame
    startClockIfNeeded()
    maybeTriggerAiTurn()
  }

  fun rematch() {
    val g = _gameState.value
    val nextSide = if (g.mode == GameMode.VS_COMPUTER) {
      if (g.playerColor == PieceColor.WHITE) SideChoice.BLACK else SideChoice.WHITE
    } else {
      SideChoice.WHITE
    }
    startNewGame(
      SetupConfig(
        mode = g.mode,
        difficulty = g.difficulty,
        sideChoice = nextSide,
        timeControl = g.timeControl,
      ),
    )
  }

  fun resumeActiveGame() {
    val saved = activeSavedGame.value ?: return
    cancelJobs()
    loadGameIntoPlay(saved)
    _screen.value = AppScreen.ActiveGame
    startClockIfNeeded()
    maybeTriggerAiTurn()
  }

  fun openGameReview(gameId: String) {
    viewModelScope.launch {
      val entity = repository.getGameById(gameId) ?: return@launch
      val (states, records) = replayFromUci(entity.movesUci)
      val playerColor = PieceColor.entries.firstOrNull { it.name == entity.playerColor } ?: PieceColor.WHITE
      val mode = GameMode.entries.firstOrNull { it.name == entity.mode } ?: GameMode.VS_COMPUTER
      _reviewState.value = ReviewUiState(
        game = entity,
        states = states,
        moves = records,
        currentPly = records.size,
        isFlipped = mode == GameMode.VS_COMPUTER && playerColor == PieceColor.BLACK,
      )
      _screen.value = AppScreen.Review(gameId)
    }
  }

  fun reviewCurrentGame() {
    val id = _gameState.value.gameId
    if (id.isNotEmpty()) {
      _gameState.update { it.copy(showGameOverDialog = false) }
      openGameReview(id)
    }
  }

  fun setReviewPly(ply: Int) {
    _reviewState.update {
      it.copy(currentPly = ply.coerceIn(0, it.moves.size))
    }
  }

  fun flipReviewBoard() {
    _reviewState.update { it.copy(isFlipped = !it.isFlipped) }
  }

  fun deleteHistoryGame(gameId: String) {
    viewModelScope.launch {
      repository.deleteGame(gameId)
    }
  }

  fun dismissGameOverDialog() {
    _gameState.update { it.copy(showGameOverDialog = false) }
  }

  fun showGameOverDialog() {
    if (_gameState.value.status != GameStatus.IN_PROGRESS) {
      _gameState.update { it.copy(showGameOverDialog = true) }
    }
  }

  fun onSquareTapped(square: Square) {
    val g = _gameState.value
    if (!g.isHumanTurn || g.pendingPromotion != null) return

    // If a piece is already selected and tapped square is a legal target, move!
    if (g.selectedSquare.isValid && square in g.legalTargets) {
      attemptMove(g.selectedSquare, square)
      return
    }

    // Deselect if tapping the already selected square
    if (g.selectedSquare == square) {
      _gameState.update { it.copy(selectedSquare = Square.INVALID, legalTargets = emptySet()) }
      return
    }

    // Select own piece if present
    val piece = g.boardState.pieceAt(square)
    if (piece != null && piece.color == g.boardState.turn) {
      val targets = ChessEngine.legalMovesFrom(g.boardState, square).map { it.to }.toSet()
      _gameState.update {
        it.copy(
          selectedSquare = square,
          legalTargets = targets,
        )
      }
    } else {
      _gameState.update { it.copy(selectedSquare = Square.INVALID, legalTargets = emptySet()) }
    }
  }

  fun onPieceDragged(from: Square, to: Square) {
    val g = _gameState.value
    if (!g.isHumanTurn || g.pendingPromotion != null) return
    if (from == to || !from.isValid || !to.isValid) return
    val legal = ChessEngine.legalMovesFrom(g.boardState, from).any { it.to == to }
    if (legal) {
      attemptMove(from, to)
    } else {
      // Keep selection if user dropped illegally on another spot
      val piece = g.boardState.pieceAt(from)
      if (piece != null && piece.color == g.boardState.turn) {
        val targets = ChessEngine.legalMovesFrom(g.boardState, from).map { it.to }.toSet()
        _gameState.update { it.copy(selectedSquare = from, legalTargets = targets) }
      }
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
    commitMove(move, applyIncrement = true)
  }

  fun confirmPromotion(pieceType: PieceType) {
    val g = _gameState.value
    val pending = g.pendingPromotion ?: return
    val move = ChessEngine.findLegalMove(g.boardState, pending.from, pending.to, pieceType) ?: return
    _gameState.update { it.copy(pendingPromotion = null) }
    commitMove(move, applyIncrement = true)
  }

  fun cancelPromotion() {
    _gameState.update { it.copy(pendingPromotion = null) }
  }

  private fun commitMove(move: ChessMove, applyIncrement: Boolean) {
    hintJob?.cancel()
    val g = _gameState.value
    val currentBoard = g.boardState
    val legalMoves = ChessEngine.generateLegalMoves(currentBoard)
    val san = ChessEngine.toSan(currentBoard, move, legalMoves)
    val capturedType = when {
      move.isEnPassant -> PieceType.PAWN
      else -> currentBoard.pieceAt(move.to)?.type
    }
    val nextBoard = ChessEngine.applyMoveUnchecked(currentBoard, move)
    val nextLegal = ChessEngine.generateLegalMoves(nextBoard)
    val isCheck = ChessEngine.isInCheck(nextBoard, nextBoard.turn)
    val checkSq = if (isCheck) nextBoard.kingSquare(nextBoard.turn) else Square.INVALID

    stateStack.add(nextBoard)
    val key = nextBoard.positionKey()
    positionCounts[key] = (positionCounts[key] ?: 0) + 1

    val record = MoveRecord(
      uci = move.toUci(),
      san = san,
      fenAfter = nextBoard.toFen(),
      fromIndex = move.from.index,
      toIndex = move.to.index,
      captured = capturedType,
      isCheck = isCheck,
      isCastle = move.isCastleKingside || move.isCastleQueenside,
      isPromotion = move.promotion != null,
    )

    val (outcome, reason) = ChessEngine.evaluateOutcome(nextBoard, positionCounts, nextLegal)

    var wTime = g.whiteTimeMillis
    var bTime = g.blackTimeMillis
    if (applyIncrement && g.timeControl.isTimed && g.moves.isNotEmpty() && outcome == GameStatus.IN_PROGRESS) {
      if (currentBoard.turn == PieceColor.WHITE) wTime += g.timeControl.incrementMillis
      else bTime += g.timeControl.incrementMillis
    }

    val autoFlip = g.mode == GameMode.PASS_AND_PLAY &&
      settings.value.autoFlipPassAndPlay &&
      outcome == GameStatus.IN_PROGRESS

    val updated = g.copy(
      boardState = nextBoard,
      moves = g.moves + record,
      selectedSquare = Square.INVALID,
      legalTargets = emptySet(),
      lastMove = move.from to move.to,
      hintMove = null,
      inCheckSquare = checkSq,
      pendingPromotion = null,
      isFlipped = if (autoFlip) nextBoard.turn == PieceColor.BLACK else g.isFlipped,
      isAiThinking = false,
      isHintLoading = false,
      whiteTimeMillis = wTime,
      blackTimeMillis = bTime,
      status = outcome,
      endReason = reason,
      showGameOverDialog = outcome != GameStatus.IN_PROGRESS,
    )
    _gameState.value = updated
    triggerFeedback(record, outcome != GameStatus.IN_PROGRESS)
    persistCurrentGame()

    if (outcome != GameStatus.IN_PROGRESS) {
      pauseClock()
    } else {
      startClockIfNeeded()
      maybeTriggerAiTurn()
    }
  }

  private fun maybeTriggerAiTurn() {
    val g = _gameState.value
    if (g.status != GameStatus.IN_PROGRESS) return
    if (g.mode != GameMode.VS_COMPUTER) return
    if (g.boardState.turn == g.playerColor) return
    if (_screen.value != AppScreen.ActiveGame) return

    aiJob?.cancel()
    _gameState.update { it.copy(isAiThinking = true) }
    val snapshot = g.boardState
    val difficulty = g.difficulty
    val historyUci = g.moves.map { it.uci }

    aiJob = viewModelScope.launch {
      val thinkStart = System.currentTimeMillis()
      val bestMove = withContext(Dispatchers.Default) {
        ChessAi.findBestMove(snapshot, difficulty, historyUci)
      }
      val elapsed = System.currentTimeMillis() - thinkStart
      val minDelay = when (difficulty) {
        AiDifficulty.BEGINNER -> 360L
        AiDifficulty.CASUAL -> 420L
        AiDifficulty.CLUB -> 320L
        AiDifficulty.MASTER -> 220L
      }
      if (elapsed < minDelay) delay(minDelay - elapsed)

      if (_gameState.value.status == GameStatus.IN_PROGRESS && _gameState.value.boardState == snapshot) {
        if (bestMove != null) {
          commitMove(bestMove, applyIncrement = true)
        } else {
          _gameState.update { it.copy(isAiThinking = false) }
        }
      }
    }
  }

  fun requestHint() {
    val g = _gameState.value
    if (!g.isHumanTurn || g.isHintLoading || g.status != GameStatus.IN_PROGRESS) return
    hintJob?.cancel()
    _gameState.update { it.copy(isHintLoading = true, hintMove = null) }
    val snapshot = g.boardState
    val historyUci = g.moves.map { it.uci }

    hintJob = viewModelScope.launch {
      val suggestion = withContext(Dispatchers.Default) {
        ChessAi.findBestMove(snapshot, AiDifficulty.CLUB, historyUci)
      }
      if (_gameState.value.boardState == snapshot) {
        _gameState.update {
          it.copy(
            isHintLoading = false,
            hintMove = suggestion?.let { m -> m.from to m.to },
          )
        }
      }
    }
  }

  fun undoMove() {
    val g = _gameState.value
    if (!g.canUndo) return
    hintJob?.cancel()
    aiJob?.cancel()

    val pliesToUndo = if (g.mode == GameMode.VS_COMPUTER && g.boardState.turn == g.playerColor && g.moves.size >= 2) {
      2
    } else {
      1
    }

    val newMoves = g.moves.dropLast(pliesToUndo)
    val (states, rebuiltMoves) = replayFromUci(newMoves.joinToString(" ") { it.uci })
    stateStack = states.toMutableList()
    positionCounts = mutableMapOf()
    states.forEach { s ->
      val key = s.positionKey()
      positionCounts[key] = (positionCounts[key] ?: 0) + 1
    }
    val latestBoard = states.last()
    val lastRec = rebuiltMoves.lastOrNull()
    val checkSq = if (ChessEngine.isInCheck(latestBoard, latestBoard.turn)) {
      latestBoard.kingSquare(latestBoard.turn)
    } else Square.INVALID

    _gameState.update {
      it.copy(
        boardState = latestBoard,
        moves = rebuiltMoves,
        selectedSquare = Square.INVALID,
        legalTargets = emptySet(),
        lastMove = lastRec?.let { r -> Square(r.fromIndex) to Square(r.toIndex) },
        hintMove = null,
        inCheckSquare = checkSq,
        pendingPromotion = null,
        isAiThinking = false,
        isHintLoading = false,
        status = GameStatus.IN_PROGRESS,
        endReason = GameEndReason.NONE,
        showGameOverDialog = false,
      )
    }
    persistCurrentGame()
  }

  fun flipBoard() {
    _gameState.update { it.copy(isFlipped = !it.isFlipped) }
  }

  fun resignGame() {
    val g = _gameState.value
    if (g.status != GameStatus.IN_PROGRESS) return
    cancelJobs()
    val loser = if (g.mode == GameMode.VS_COMPUTER) g.playerColor else g.boardState.turn
    val status = if (loser == PieceColor.WHITE) GameStatus.BLACK_WINS else GameStatus.WHITE_WINS
    _gameState.update {
      it.copy(
        status = status,
        endReason = GameEndReason.RESIGNATION,
        isAiThinking = false,
        pendingPromotion = null,
        selectedSquare = Square.INVALID,
        legalTargets = emptySet(),
        showGameOverDialog = true,
      )
    }
    if (settings.value.soundEnabled) soundPlayer.playGameOver()
    _haptics.tryEmit(HapticCue.GAME_OVER)
    persistCurrentGame()
  }

  fun agreeDraw() {
    val g = _gameState.value
    if (g.status != GameStatus.IN_PROGRESS || g.mode != GameMode.PASS_AND_PLAY) return
    cancelJobs()
    _gameState.update {
      it.copy(
        status = GameStatus.DRAW,
        endReason = GameEndReason.AGREED_DRAW,
        selectedSquare = Square.INVALID,
        legalTargets = emptySet(),
        showGameOverDialog = true,
      )
    }
    if (settings.value.soundEnabled) soundPlayer.playGameOver()
    _haptics.tryEmit(HapticCue.GAME_OVER)
    persistCurrentGame()
  }

  private fun startClockIfNeeded() {
    val g = _gameState.value
    if (!g.timeControl.isTimed || g.status != GameStatus.IN_PROGRESS) return
    if (isClockActive && clockJob?.isActive == true) return
    isClockActive = true
    clockJob = viewModelScope.launch {
      var lastTick = System.currentTimeMillis()
      while (isClockActive) {
        delay(200L)
        val now = System.currentTimeMillis()
        val dt = now - lastTick
        lastTick = now
        val cur = _gameState.value
        if (cur.status != GameStatus.IN_PROGRESS || cur.moves.isEmpty()) continue
        if (cur.boardState.turn == PieceColor.WHITE) {
          val next = (cur.whiteTimeMillis - dt).coerceAtLeast(0L)
          if (next == 0L) {
            onTimeout(PieceColor.WHITE)
            break
          }
          _gameState.update { it.copy(whiteTimeMillis = next) }
        } else {
          val next = (cur.blackTimeMillis - dt).coerceAtLeast(0L)
          if (next == 0L) {
            onTimeout(PieceColor.BLACK)
            break
          }
          _gameState.update { it.copy(blackTimeMillis = next) }
        }
      }
    }
  }

  private fun onTimeout(flaggedColor: PieceColor) {
    pauseClock()
    aiJob?.cancel()
    val status = if (flaggedColor == PieceColor.WHITE) GameStatus.BLACK_WINS else GameStatus.WHITE_WINS
    _gameState.update {
      it.copy(
        whiteTimeMillis = if (flaggedColor == PieceColor.WHITE) 0L else it.whiteTimeMillis,
        blackTimeMillis = if (flaggedColor == PieceColor.BLACK) 0L else it.blackTimeMillis,
        status = status,
        endReason = GameEndReason.TIMEOUT,
        isAiThinking = false,
        showGameOverDialog = true,
      )
    }
    if (settings.value.soundEnabled) soundPlayer.playGameOver()
    _haptics.tryEmit(HapticCue.GAME_OVER)
    persistCurrentGame()
  }

  private fun pauseClock() {
    isClockActive = false
    clockJob?.cancel()
    clockJob = null
  }

  private fun cancelJobs() {
    aiJob?.cancel()
    hintJob?.cancel()
    pauseClock()
  }

  private fun triggerFeedback(record: MoveRecord, isGameOver: Boolean) {
    val s = settings.value
    if (s.soundEnabled) {
      when {
        isGameOver -> soundPlayer.playGameOver()
        record.isCheck -> soundPlayer.playCheck()
        record.isCastle -> soundPlayer.playCastle()
        record.captured != null -> soundPlayer.playCapture()
        else -> soundPlayer.playMove()
      }
    }
    if (s.hapticsEnabled) {
      val cue = when {
        isGameOver -> HapticCue.GAME_OVER
        record.isCheck -> HapticCue.CHECK
        record.captured != null -> HapticCue.CAPTURE
        else -> HapticCue.MOVE
      }
      _haptics.tryEmit(cue)
    }
  }

  private fun persistCurrentGame() {
    val g = _gameState.value
    if (g.gameId.isEmpty()) return
    val entity = g.toEntity(System.currentTimeMillis())
    viewModelScope.launch(Dispatchers.IO) {
      repository.upsertGame(entity)
    }
  }

  private fun loadGameIntoPlay(entity: SavedGameEntity) {
    val (states, records) = replayFromUci(entity.movesUci)
    stateStack = states.toMutableList()
    positionCounts = mutableMapOf()
    states.forEach { s ->
      val key = s.positionKey()
      positionCounts[key] = (positionCounts[key] ?: 0) + 1
    }
    val board = states.last()
    val mode = GameMode.entries.firstOrNull { it.name == entity.mode } ?: GameMode.VS_COMPUTER
    val difficulty = AiDifficulty.entries.firstOrNull { it.name == entity.difficulty } ?: AiDifficulty.CASUAL
    val playerColor = PieceColor.entries.firstOrNull { it.name == entity.playerColor } ?: PieceColor.WHITE
    val timeControl = TimeControl.entries.firstOrNull { it.name == entity.timeControl } ?: TimeControl.RAPID_10_0
    val status = GameStatus.entries.firstOrNull { it.name == entity.status } ?: GameStatus.IN_PROGRESS
    val reason = GameEndReason.entries.firstOrNull { it.name == entity.endReason } ?: GameEndReason.NONE
    val lastRec = records.lastOrNull()
    val checkSq = if (ChessEngine.isInCheck(board, board.turn)) board.kingSquare(board.turn) else Square.INVALID

    _gameState.value = GameUiState(
      gameId = entity.id,
      mode = mode,
      difficulty = difficulty,
      playerColor = playerColor,
      timeControl = timeControl,
      boardState = board,
      moves = records,
      selectedSquare = Square.INVALID,
      legalTargets = emptySet(),
      lastMove = lastRec?.let { Square(it.fromIndex) to Square(it.toIndex) },
      hintMove = null,
      inCheckSquare = checkSq,
      pendingPromotion = null,
      isFlipped = mode == GameMode.VS_COMPUTER && playerColor == PieceColor.BLACK,
      isAiThinking = false,
      whiteTimeMillis = entity.whiteTimeMillis,
      blackTimeMillis = entity.blackTimeMillis,
      status = status,
      endReason = reason,
      createdAt = entity.createdAt,
      showGameOverDialog = false,
    )
  }

  private fun GameUiState.toEntity(updatedAt: Long): SavedGameEntity = SavedGameEntity(
    id = gameId,
    mode = mode.name,
    difficulty = difficulty.name,
    playerColor = playerColor.name,
    timeControl = timeControl.name,
    currentFen = boardState.toFen(),
    movesUci = moves.joinToString(" ") { it.uci },
    movesSan = moves.joinToString(" ") { it.san },
    whiteTimeMillis = whiteTimeMillis,
    blackTimeMillis = blackTimeMillis,
    status = status.name,
    endReason = endReason.name,
    moveCount = moves.size,
    createdAt = if (createdAt == 0L) updatedAt else createdAt,
    updatedAt = updatedAt,
  )

  companion object {
    fun replayFromUci(movesUci: String): Pair<List<ChessBoardState>, List<MoveRecord>> {
      val initial = ChessBoardState.initial()
      val states = mutableListOf(initial)
      val records = mutableListOf<MoveRecord>()
      val tokens = movesUci.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
      var current = initial

      for (token in tokens) {
        val parsed = ChessMove.fromUci(token) ?: break
        val legalMoves = ChessEngine.generateLegalMoves(current)
        val matched = ChessEngine.findLegalMove(current, parsed.from, parsed.to, parsed.promotion) ?: break
        val san = ChessEngine.toSan(current, matched, legalMoves)
        val captured = if (matched.isEnPassant) PieceType.PAWN else current.pieceAt(matched.to)?.type
        val next = ChessEngine.applyMoveUnchecked(current, matched)
        val isCheck = ChessEngine.isInCheck(next, next.turn)
        states.add(next)
        records.add(
          MoveRecord(
            uci = matched.toUci(),
            san = san,
            fenAfter = next.toFen(),
            fromIndex = matched.from.index,
            toIndex = matched.to.index,
            captured = captured,
            isCheck = isCheck,
            isCastle = matched.isCastleKingside || matched.isCastleQueenside,
            isPromotion = matched.promotion != null,
          ),
        )
        current = next
      }
      return states to records
    }
  }
}
