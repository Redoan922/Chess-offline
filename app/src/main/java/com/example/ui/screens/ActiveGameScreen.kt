package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.GameUiState
import com.example.R
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.MoveRecord
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.data.ChessSettings
import com.example.ui.components.ChessBoard
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.formatClockMillis
import com.example.ui.theme.BoardThemeOption
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldEdge
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WinGreen
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun ActiveGameScreen(
  gameState: GameUiState,
  settings: ChessSettings,
  onBack: () -> Unit,
  onSquareTap: (Square) -> Unit,
  onPieceDrag: (Square, Square) -> Unit,
  onUndo: () -> Unit,
  onHint: () -> Unit,
  onFlip: () -> Unit,
  onResign: () -> Unit,
  onAgreeDraw: () -> Unit,
  onConfirmPromotion: (PieceType) -> Unit,
  onCancelPromotion: () -> Unit,
  onRematch: () -> Unit,
  onReview: () -> Unit,
  onDismissGameOver: () -> Unit,
  onShowGameOver: () -> Unit,
) {
  BackHandler { onBack() }

  var showResignDialog by remember { mutableStateOf(false) }

  val palette = settings.boardTheme.palette
  val isRoyal = settings.boardTheme == BoardThemeOption.ROYAL_EMERALD
  val bgBase = if (isRoyal) EmeraldEdge else MaterialTheme.colorScheme.background
  val headerContent = if (isRoyal) Color.White else MaterialTheme.colorScheme.onBackground
  val headerSub = if (isRoyal) Color(0xFFB7D6D2) else MaterialTheme.colorScheme.onSurfaceVariant
  val material = remember(gameState.boardState) { gameState.boardState.computeMaterial() }
  val topColor = if (gameState.isFlipped) PieceColor.WHITE else PieceColor.BLACK
  val bottomColor = topColor.opposite

  val topLabel = playerLabel(topColor, gameState)
  val bottomLabel = playerLabel(bottomColor, gameState)
  val topCaptured = if (topColor == PieceColor.WHITE) material.whiteCaptured else material.blackCaptured
  val bottomCaptured = if (bottomColor == PieceColor.WHITE) material.whiteCaptured else material.blackCaptured
  val topAdv = if (topColor == PieceColor.WHITE) material.whiteAdvantage else -material.whiteAdvantage
  val bottomAdv = -topAdv
  val topClock = if (topColor == PieceColor.WHITE) gameState.whiteTimeMillis else gameState.blackTimeMillis
  val bottomClock = if (bottomColor == PieceColor.WHITE) gameState.whiteTimeMillis else gameState.blackTimeMillis

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBase)
      .then(
        if (isRoyal) {
          Modifier.drawBehind {
            drawRect(
              brush = Brush.radialGradient(
                colors = listOf(EmeraldGlow.copy(alpha = 0.62f), EmeraldDeep.copy(alpha = 0.55f), EmeraldEdge),
                center = Offset(size.width * 0.5f, size.height * 0.48f),
                radius = size.maxDimension * 0.68f,
              ),
            )
          }
        } else {
          Modifier
        },
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top Header Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("game_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.home),
          tint = headerContent,
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = if (gameState.mode == GameMode.VS_COMPUTER) {
            "vs Computer · ${gameState.difficulty.label}"
          } else {
            stringResource(R.string.mode_pass_and_play)
          },
          style = MaterialTheme.typography.titleMedium,
          color = headerContent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = statusSubtitle(gameState),
          style = MaterialTheme.typography.bodySmall,
          color = when {
            gameState.status != GameStatus.IN_PROGRESS -> if (isRoyal) Color(0xFFE7BA6B) else MaterialTheme.colorScheme.primary
            gameState.inCheckSquare.isValid -> LossRed
            else -> headerSub
          },
          maxLines = 1,
        )
      }

      if (gameState.status != GameStatus.IN_PROGRESS) {
        TextButton(onClick = onShowGameOver) {
          Text(
            text = "Result",
            color = if (isRoyal) Color(0xFFE7BA6B) else MaterialTheme.colorScheme.primary,
          )
        }
      } else {
        Spacer(modifier = Modifier.width(48.dp))
      }
    }

    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      val isWide = maxWidth >= 700.dp

      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            ChessBoard(
              boardState = gameState.boardState,
              palette = palette,
              isFlipped = gameState.isFlipped,
              interactive = gameState.isHumanTurn,
              selectedSquare = gameState.selectedSquare,
              legalTargets = gameState.legalTargets,
              lastMove = gameState.lastMove,
              hintMove = gameState.hintMove,
              inCheckSquare = gameState.inCheckSquare,
              showLegalMoves = settings.showLegalMoves,
              showCoordinates = settings.showCoordinates,
              highlightLastMove = settings.highlightLastMove,
              onSquareTap = onSquareTap,
              onPieceDrag = onPieceDrag,
              modifier = Modifier.fillMaxHeight(0.95f),
            )
          }

          Column(
            modifier = Modifier
              .width(300.dp)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            PlayerStrip(
              label = topLabel,
              color = topColor,
              captured = topCaptured,
              advantage = topAdv,
              clockMillis = topClock,
              isTimed = gameState.timeControl.isTimed,
              isActive = gameState.status == GameStatus.IN_PROGRESS && gameState.boardState.turn == topColor,
              isThinking = gameState.isAiThinking && gameState.boardState.turn == topColor,
            )

            MoveTickerStrip(
              moves = gameState.moves,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              PlayerStrip(
                label = bottomLabel,
                color = bottomColor,
                captured = bottomCaptured,
                advantage = bottomAdv,
                clockMillis = bottomClock,
                isTimed = gameState.timeControl.isTimed,
                isActive = gameState.status == GameStatus.IN_PROGRESS && gameState.boardState.turn == bottomColor,
                isThinking = gameState.isAiThinking && gameState.boardState.turn == bottomColor,
              )
              GameActionBar(
                gameState = gameState,
                onUndo = onUndo,
                onHint = onHint,
                onFlip = onFlip,
                onResignClick = { showResignDialog = true },
                onAgreeDraw = onAgreeDraw,
              )
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MoveTickerStrip(
              moves = gameState.moves,
              modifier = Modifier.fillMaxWidth(),
            )
            PlayerStrip(
              label = topLabel,
              color = topColor,
              captured = topCaptured,
              advantage = topAdv,
              clockMillis = topClock,
              isTimed = gameState.timeControl.isTimed,
              isActive = gameState.status == GameStatus.IN_PROGRESS && gameState.boardState.turn == topColor,
              isThinking = gameState.isAiThinking && gameState.boardState.turn == topColor,
            )
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            ChessBoard(
              boardState = gameState.boardState,
              palette = palette,
              isFlipped = gameState.isFlipped,
              interactive = gameState.isHumanTurn,
              selectedSquare = gameState.selectedSquare,
              legalTargets = gameState.legalTargets,
              lastMove = gameState.lastMove,
              hintMove = gameState.hintMove,
              inCheckSquare = gameState.inCheckSquare,
              showLegalMoves = settings.showLegalMoves,
              showCoordinates = settings.showCoordinates,
              highlightLastMove = settings.highlightLastMove,
              onSquareTap = onSquareTap,
              onPieceDrag = onPieceDrag,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 8.dp),
          ) {
            PlayerStrip(
              label = bottomLabel,
              color = bottomColor,
              captured = bottomCaptured,
              advantage = bottomAdv,
              clockMillis = bottomClock,
              isTimed = gameState.timeControl.isTimed,
              isActive = gameState.status == GameStatus.IN_PROGRESS && gameState.boardState.turn == bottomColor,
              isThinking = gameState.isAiThinking && gameState.boardState.turn == bottomColor,
            )
            GameActionBar(
              gameState = gameState,
              onUndo = onUndo,
              onHint = onHint,
              onFlip = onFlip,
              onResignClick = { showResignDialog = true },
              onAgreeDraw = onAgreeDraw,
            )
          }
        }
      }
    }
  }

  // Promotion Picker Dialog
  gameState.pendingPromotion?.let { pending ->
    AlertDialog(
      onDismissRequest = onCancelPromotion,
      title = {
        Text(
          text = stringResource(R.string.promote_title),
          style = MaterialTheme.typography.headlineSmall,
        )
      },
      text = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
            Surface(
              onClick = { onConfirmPromotion(type) },
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .size(64.dp)
                .testTag("promote_${type.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                ChessPieceIcon(piece = Piece(type, pending.color), size = 46.dp)
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = onCancelPromotion) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  // Resign Confirm Dialog
  if (showResignDialog) {
    AlertDialog(
      onDismissRequest = { showResignDialog = false },
      title = { Text(stringResource(R.string.resign_confirm_title)) },
      text = { Text(stringResource(R.string.resign_confirm_body)) },
      confirmButton = {
        Button(
          onClick = {
            showResignDialog = false
            onResign()
          },
          modifier = Modifier.testTag("confirm_resign_button"),
        ) {
          Text(stringResource(R.string.resign))
        }
      },
      dismissButton = {
        TextButton(onClick = { showResignDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  // Game Over Dialog
  if (gameState.showGameOverDialog && gameState.status != GameStatus.IN_PROGRESS) {
    val headline = when (gameState.status) {
      GameStatus.WHITE_WINS -> if (gameState.mode == GameMode.VS_COMPUTER && gameState.playerColor == PieceColor.WHITE) "Victory" else "White Wins"
      GameStatus.BLACK_WINS -> if (gameState.mode == GameMode.VS_COMPUTER && gameState.playerColor == PieceColor.BLACK) "Victory" else "Black Wins"
      GameStatus.DRAW -> "Draw"
      GameStatus.IN_PROGRESS -> ""
    }
    val accentColor = when (gameState.status) {
      GameStatus.DRAW -> DrawAmber
      GameStatus.WHITE_WINS -> if (gameState.mode == GameMode.VS_COMPUTER && gameState.playerColor == PieceColor.BLACK) LossRed else WinGreen
      GameStatus.BLACK_WINS -> if (gameState.mode == GameMode.VS_COMPUTER && gameState.playerColor == PieceColor.WHITE) LossRed else WinGreen
      GameStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
    }

    AlertDialog(
      onDismissRequest = onDismissGameOver,
      icon = {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(30.dp),
          )
        }
      },
      title = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = headline,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${gameState.endReason.label} · ${gameState.moves.size} plies",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onRematch,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("rematch_button"),
          ) {
            Text(stringResource(R.string.rematch))
          }
          OutlinedButton(
            onClick = onReview,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("review_game_button"),
          ) {
            Text(stringResource(R.string.review))
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = onDismissGameOver) {
          Text("Inspect Board")
        }
      },
    )
  }
}

@Composable
private fun PlayerStrip(
  label: String,
  color: PieceColor,
  captured: List<PieceType>,
  advantage: Int,
  clockMillis: Long,
  isTimed: Boolean,
  isActive: Boolean,
  isThinking: Boolean,
) {
  val lowTime = isTimed && clockMillis < 30_000L
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            ChessPieceIcon(piece = Piece(PieceType.KING, color), size = 28.dp)
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            AnimatedVisibility(visible = isThinking) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(12.dp),
                  strokeWidth = 1.8.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = stringResource(R.string.thinking),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
          ) {
            captured.take(10).forEach { type ->
              ChessPieceIcon(
                piece = Piece(type, color.opposite),
                size = 15.dp,
              )
            }
            if (advantage > 0) {
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "+$advantage",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (isTimed) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = when {
            lowTime && isActive -> LossRed
            isActive -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
          },
        ) {
          Text(
            text = formatClockMillis(clockMillis),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = when {
              lowTime && isActive -> MaterialTheme.colorScheme.onPrimary
              isActive -> MaterialTheme.colorScheme.onPrimaryContainer
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun MoveTickerStrip(
  moves: List<MoveRecord>,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val pairs = remember(moves) { moves.chunked(2) }

  LaunchedEffect(pairs.size) {
    if (pairs.isNotEmpty()) {
      listState.animateScrollToItem(pairs.lastIndex)
    }
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.height(40.dp),
  ) {
    if (pairs.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        Text(
          text = "Tap or drag a piece to start",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxSize(),
      ) {
        itemsIndexed(pairs) { index, pair ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "${index + 1}.",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = pair[0].san,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = if (index == pairs.lastIndex && pair.size == 1) FontWeight.Bold else FontWeight.Medium,
            )
            if (pair.size > 1) {
              Text(
                text = pair[1].san,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (index == pairs.lastIndex) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GameActionBar(
  gameState: GameUiState,
  onUndo: () -> Unit,
  onHint: () -> Unit,
  onFlip: () -> Unit,
  onResignClick: () -> Unit,
  onAgreeDraw: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ActionBarButton(
        icon = Icons.AutoMirrored.Filled.Undo,
        label = stringResource(R.string.undo),
        enabled = gameState.canUndo,
        onClick = onUndo,
        modifier = Modifier
          .weight(1f)
          .testTag("action_undo"),
      )
      ActionBarButton(
        icon = Icons.Filled.Lightbulb,
        label = stringResource(R.string.hint),
        enabled = gameState.isHumanTurn && !gameState.isHintLoading,
        isLoading = gameState.isHintLoading,
        onClick = onHint,
        modifier = Modifier
          .weight(1f)
          .testTag("action_hint"),
      )
      ActionBarButton(
        icon = Icons.Filled.SwapVert,
        label = stringResource(R.string.flip),
        enabled = true,
        onClick = onFlip,
        modifier = Modifier
          .weight(1f)
          .testTag("action_flip"),
      )
      if (gameState.mode == GameMode.PASS_AND_PLAY) {
        ActionBarButton(
          icon = Icons.Filled.Handshake,
          label = stringResource(R.string.draw),
          enabled = gameState.status == GameStatus.IN_PROGRESS,
          onClick = onAgreeDraw,
          modifier = Modifier
            .weight(1f)
            .testTag("action_draw"),
        )
      }
      ActionBarButton(
        icon = Icons.Filled.Flag,
        label = stringResource(R.string.resign),
        enabled = gameState.status == GameStatus.IN_PROGRESS,
        onClick = onResignClick,
        modifier = Modifier
          .weight(1f)
          .testTag("action_resign"),
      )
    }
  }
}

@Composable
private fun ActionBarButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isLoading: Boolean = false,
) {
  val contentColor = if (enabled) MaterialTheme.colorScheme.onSurface
  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(12.dp),
    color = androidx.compose.ui.graphics.Color.Transparent,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.primary,
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = contentColor,
          modifier = Modifier.size(21.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
      )
    }
  }
}

private fun playerLabel(color: PieceColor, gameState: GameUiState): String {
  return if (gameState.mode == GameMode.VS_COMPUTER) {
    if (color == gameState.playerColor) "You (${color.label()})" else "Computer (${color.label()})"
  } else {
    color.label()
  }
}

private fun PieceColor.label(): String = if (this == PieceColor.WHITE) "White" else "Black"

private fun statusSubtitle(g: GameUiState): String = when {
  g.status == GameStatus.WHITE_WINS -> "White won · ${g.endReason.label}"
  g.status == GameStatus.BLACK_WINS -> "Black won · ${g.endReason.label}"
  g.status == GameStatus.DRAW -> "Draw · ${g.endReason.label}"
  g.inCheckSquare.isValid -> "${g.boardState.turn.label()} is in check"
  else -> "${g.boardState.turn.label()} to move · Move ${g.boardState.fullMoveNumber}"
}
