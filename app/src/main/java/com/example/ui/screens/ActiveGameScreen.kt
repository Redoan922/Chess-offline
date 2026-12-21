package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GameUiState
import com.example.R
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.MoveRecord
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.PlayerRankCalculator
import com.example.chess.Square
import com.example.data.ChessSettings
import com.example.ui.components.ChessBoard
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.components.VictorySparkleBurst
import com.example.ui.components.formatClockMillis
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldRich
import com.example.ui.theme.LossRed
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WinGreen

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

  RoyalEmeraldBackdrop(showParticles = false, spotlightYFraction = 0.46f) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Polished Top Bar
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
            tint = GoldBright,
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
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = statusSubtitle(gameState),
            style = MaterialTheme.typography.bodySmall,
            color = when {
              gameState.status != GameStatus.IN_PROGRESS -> GoldBright
              gameState.inCheckSquare.isValid -> LossRed
              else -> Color(0xFFA7C9C6)
            },
            maxLines = 1,
          )
        }

        if (gameState.status != GameStatus.IN_PROGRESS) {
          TextButton(onClick = onShowGameOver) {
            Text(text = "Result", color = GoldBright)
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
                .width(310.dp)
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

              Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                MahoganyActionRow(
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
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(bottom = 10.dp),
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
              MahoganyActionRow(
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
  }

  // Promotion Picker Dialog
  gameState.pendingPromotion?.let { pending ->
    AlertDialog(
      onDismissRequest = onCancelPromotion,
      containerColor = Color(0xFF0A272E),
      title = {
        Text(
          text = stringResource(R.string.promote_title),
          style = MaterialTheme.typography.headlineSmall,
          color = GoldBright,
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
              color = Color(0xFF143C45),
              border = BorderStroke(1.5.dp, GoldRich.copy(alpha = 0.7f)),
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
          Text(stringResource(R.string.cancel), color = Color(0xFFA7C9C6))
        }
      },
    )
  }

  // Resign Confirm Dialog
  if (showResignDialog) {
    AlertDialog(
      onDismissRequest = { showResignDialog = false },
      containerColor = Color(0xFF0A272E),
      title = { Text(stringResource(R.string.resign_confirm_title), color = GoldBright) },
      text = { Text(stringResource(R.string.resign_confirm_body), color = Color(0xFFE0EEEE)) },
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
          Text(stringResource(R.string.cancel), color = Color(0xFFA7C9C6))
        }
      },
    )
  }

  // Game Over Celebration Dialog with Victory Sparkle Burst & ELO delta
  if (gameState.showGameOverDialog && gameState.status != GameStatus.IN_PROGRESS) {
    val isDraw = gameState.status == GameStatus.DRAW
    val humanWon = gameState.mode == GameMode.PASS_AND_PLAY ||
      (gameState.status == GameStatus.WHITE_WINS && gameState.playerColor == PieceColor.WHITE) ||
      (gameState.status == GameStatus.BLACK_WINS && gameState.playerColor == PieceColor.BLACK)

    val headline = when {
      isDraw -> "Draw"
      gameState.mode == GameMode.PASS_AND_PLAY ->
        if (gameState.status == GameStatus.WHITE_WINS) "White Wins!" else "Black Wins!"
      humanWon -> "Victory!"
      else -> "Defeat"
    }
    val accentColor = when {
      isDraw -> DrawAmber
      humanWon -> WinGreen
      else -> LossRed
    }
    val eloDelta = if (gameState.mode == GameMode.VS_COMPUTER) {
      PlayerRankCalculator.deltaForDifficulty(gameState.difficulty, won = humanWon && !isDraw, draw = isDraw)
    } else null

    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
      if (humanWon && !isDraw) {
        burst.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
      }
    }

    AlertDialog(
      onDismissRequest = onDismissGameOver,
      containerColor = Color(0xFF0A272E),
      icon = {
        Box(
          modifier = Modifier.size(112.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (humanWon && !isDraw) {
            VictorySparkleBurst(
              progress = burst.value,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.22f))
              .border(2.dp, accentColor, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(34.dp),
            )
          }
        }
      },
      title = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = headline,
            style = MaterialTheme.typography.headlineMedium,
            color = GoldBright,
          )
          Text(
            text = "${gameState.endReason.label} · ${(gameState.moves.size + 1) / 2} moves",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFBBDAD6),
          )
          if (eloDelta != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = (if (eloDelta >= 0) WinGreen else LossRed).copy(alpha = 0.18f),
              border = BorderStroke(1.dp, (if (eloDelta >= 0) WinGreen else LossRed).copy(alpha = 0.6f)),
            ) {
              Text(
                text = "${if (eloDelta >= 0) "+" else ""}$eloDelta ELO",
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = if (eloDelta >= 0) WinGreen else LossRed,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              )
            }
          }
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
            Text(stringResource(R.string.rematch), fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onReview,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.7f)),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("review_game_button"),
          ) {
            Text(stringResource(R.string.review), color = GoldBright)
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = onDismissGameOver) {
          Text("Inspect Board", color = Color(0xFFA7C9C6))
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
    color = if (isActive) Color(0xFF0E353D).copy(alpha = 0.94f) else Color(0xFF072128).copy(alpha = 0.85f),
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) GoldBright.copy(alpha = 0.82f) else Color(0xFF214B50),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 9.dp),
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
          color = Color(0xFF143C45),
          border = BorderStroke(1.dp, if (isActive) GoldRich else Color(0xFF2A585E)),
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
              color = if (isActive) GoldBright else Color.White,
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
                  color = GoldBright,
                )
                Text(
                  text = stringResource(R.string.thinking),
                  style = MaterialTheme.typography.bodySmall,
                  color = GoldBright,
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
                color = GoldRich,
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
            isActive -> Color(0xFF422F0F)
            else -> Color(0xFF0E2F36)
          },
          border = BorderStroke(1.dp, if (isActive && !lowTime) GoldRich else Color.Transparent),
        ) {
          Text(
            text = formatClockMillis(clockMillis),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = when {
              lowTime && isActive -> Color.White
              isActive -> GoldBright
              else -> Color(0xFF9ABCB9)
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
    color = Color(0xFF072128).copy(alpha = 0.88f),
    border = BorderStroke(1.dp, Color(0xFF214B50)),
    modifier = modifier.height(38.dp),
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
          color = Color(0xFF8EBAB7),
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
              color = Color(0xFF86ABA8),
            )
            Text(
              text = pair[0].san,
              style = MaterialTheme.typography.labelMedium,
              color = if (index == pairs.lastIndex && pair.size == 1) GoldBright else Color.White,
              fontWeight = if (index == pairs.lastIndex && pair.size == 1) FontWeight.Bold else FontWeight.Medium,
            )
            if (pair.size > 1) {
              Text(
                text = pair[1].san,
                style = MaterialTheme.typography.labelMedium,
                color = if (index == pairs.lastIndex) GoldBright else Color.White,
                fontWeight = if (index == pairs.lastIndex) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Glossy beveled mahogany & burnished gold circular action buttons matching the reference aesthetic.
 */
@Composable
private fun MahoganyActionRow(
  gameState: GameUiState,
  onUndo: () -> Unit,
  onHint: () -> Unit,
  onFlip: () -> Unit,
  onResignClick: () -> Unit,
  onAgreeDraw: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.Top,
  ) {
    MahoganyRoundButton(
      icon = Icons.AutoMirrored.Filled.Undo,
      label = stringResource(R.string.undo),
      enabled = gameState.canUndo,
      onClick = onUndo,
      modifier = Modifier.testTag("action_undo"),
    )
    MahoganyRoundButton(
      icon = Icons.Filled.Lightbulb,
      label = stringResource(R.string.hint),
      enabled = gameState.isHumanTurn && !gameState.isHintLoading,
      isLoading = gameState.isHintLoading,
      onClick = onHint,
      modifier = Modifier.testTag("action_hint"),
    )
    MahoganyRoundButton(
      icon = Icons.Filled.SwapVert,
      label = stringResource(R.string.flip),
      enabled = true,
      onClick = onFlip,
      modifier = Modifier.testTag("action_flip"),
    )
    if (gameState.mode == GameMode.PASS_AND_PLAY) {
      MahoganyRoundButton(
        icon = Icons.Filled.Handshake,
        label = stringResource(R.string.draw),
        enabled = gameState.status == GameStatus.IN_PROGRESS,
        onClick = onAgreeDraw,
        modifier = Modifier.testTag("action_draw"),
      )
    }
    MahoganyRoundButton(
      icon = Icons.Filled.Flag,
      label = stringResource(R.string.resign),
      enabled = gameState.status == GameStatus.IN_PROGRESS,
      onClick = onResignClick,
      modifier = Modifier.testTag("action_resign"),
    )
  }
}

@Composable
private fun MahoganyRoundButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isLoading: Boolean = false,
) {
  Column(
    modifier = modifier.alpha(if (enabled) 1f else 0.48f),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier = Modifier
        .size(54.dp)
        .shadow(elevation = if (enabled) 6.dp else 0.dp, shape = CircleShape)
        .clip(CircleShape)
        .background(
          brush = Brush.verticalGradient(
            colors = listOf(MahoganyLight, MahoganyMid, MahoganyDark),
          ),
        )
        .border(
          width = 2.dp,
          brush = Brush.verticalGradient(
            colors = if (enabled) listOf(GoldBright, GoldRich, GoldDeep) else listOf(Color(0xFF5D5346), Color(0xFF342C24)),
          ),
          shape = CircleShape,
        )
        .clickable(enabled = enabled, onClick = onClick),
      contentAlignment = Alignment.Center,
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(22.dp),
          strokeWidth = 2.dp,
          color = GoldBright,
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = GoldBright,
          modifier = Modifier.size(25.dp),
        )
      }
    }
    Text(
      text = label.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      fontSize = 10.sp,
      letterSpacing = 0.6.sp,
      fontWeight = FontWeight.Bold,
      color = Color.White,
      maxLines = 1,
    )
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
