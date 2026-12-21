package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.data.ChessSettings
import com.example.online.OnlineGameUiState
import com.example.online.OnlineMatchStatus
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
fun OnlineGameScreen(
  userId: String,
  state: OnlineGameUiState,
  settings: ChessSettings,
  onBack: () -> Unit,
  onSquareTap: (Square) -> Unit,
  onPieceDrag: (Square, Square) -> Unit,
  onConfirmPromotion: (PieceType) -> Unit,
  onCancelPromotion: () -> Unit,
  onFlip: () -> Unit,
  onOfferDraw: () -> Unit,
  onAcceptDraw: () -> Unit,
  onDeclineDraw: () -> Unit,
  onResign: () -> Unit,
  onCancelWaiting: () -> Unit,
  onDismissError: () -> Unit,
  onDismissGameOver: () -> Unit,
  onShowGameOver: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  var showResignDialog by remember { mutableStateOf(false) }
  var copiedHint by remember { mutableStateOf(false) }

  val match = state.match
  val palette = settings.boardTheme.palette
  val myColor = state.myColor(userId)
  val topColor = if (state.isFlipped) PieceColor.WHITE else PieceColor.BLACK
  val bottomColor = topColor.opposite
  val material = remember(state.boardState) { state.boardState.computeMaterial() }

  val topClock = if (topColor == PieceColor.WHITE) state.whiteClockMillis else state.blackClockMillis
  val bottomClock = if (bottomColor == PieceColor.WHITE) state.whiteClockMillis else state.blackClockMillis
  val topLabel = if (match != null) {
    if (topColor == myColor) "${match.myName(userId)} (You)" else match.opponentName(userId)
  } else "Opponent"
  val bottomLabel = if (match != null) {
    if (bottomColor == myColor) "${match.myName(userId)} (You)" else match.opponentName(userId)
  } else "You"

  RoyalEmeraldBackdrop(showParticles = false, spotlightYFraction = 0.46f) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Top bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("online_game_back"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = GoldBright)
        }

        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = match?.let { "Room ${it.roomCode}" } ?: "Connecting…",
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.titleMedium,
            color = GoldBright,
          )
          Text(
            text = when {
              match == null -> "Joining match…"
              match.matchStatus == OnlineMatchStatus.WAITING -> "Waiting for opponent to join"
              match.matchStatus.isTerminal -> match.parsedEndReason.label.ifBlank { "Match finished" }
              state.inCheckSquare.isValid -> "${if (match.parsedTurn == myColor) "You are" else "Opponent is"} in check!"
              state.isSubmittingMove -> "Sending move…"
              state.isMyTurn(userId) -> "Your turn"
              else -> "Opponent's turn"
            },
            style = MaterialTheme.typography.bodySmall,
            color = when {
              state.inCheckSquare.isValid -> LossRed
              state.isMyTurn(userId) -> WinGreen
              else -> Color(0xFFA7C9C6)
            },
            maxLines = 1,
          )
        }

        if (match?.matchStatus?.isTerminal == true) {
          TextButton(onClick = onShowGameOver) {
            Text("Result", color = GoldBright)
          }
        } else {
          Spacer(modifier = Modifier.width(48.dp))
        }
      }

      // Error banner
      state.errorMessage?.let { msg ->
        Surface(
          onClick = onDismissError,
          shape = RoundedCornerShape(10.dp),
          color = LossRed.copy(alpha = 0.2f),
          border = BorderStroke(1.dp, LossRed.copy(alpha = 0.65f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFFD8D8),
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      // Waiting Room Share Banner
      if (match?.matchStatus == OnlineMatchStatus.WAITING) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF0A2F37),
          border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.6f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (copiedHint) "Code copied!" else "Share this code with your friend",
              style = MaterialTheme.typography.bodySmall,
              color = if (copiedHint) WinGreen else Color(0xFFC2DCDA),
            )
            Text(
              text = match.roomCode,
              fontFamily = MonoFontFamily,
              fontSize = 28.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 5.sp,
              color = GoldBright,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = {
                  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  clipboard.setPrimaryClip(ClipData.newPlainText("Chess Room Code", match.roomCode))
                  copiedHint = true
                },
                border = BorderStroke(1.dp, GoldRich),
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Filled.ContentCopy, null, tint = GoldBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy", color = GoldBright)
              }
              Button(
                onClick = {
                  val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                      Intent.EXTRA_TEXT,
                      "Join my Chess match! Open Online Arena and enter room code: ${match.roomCode}",
                    )
                  }
                  context.startActivity(Intent.createChooser(share, "Share room code"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldRich, contentColor = Color(0xFF211403)),
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Incoming Draw Offer Banner
      val drawOfferFromOpponent = match?.matchStatus == OnlineMatchStatus.ACTIVE &&
        match.drawOfferBy.isNotEmpty() &&
        match.drawOfferBy != userId
      if (drawOfferFromOpponent) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF3E2C0E),
          border = BorderStroke(1.dp, GoldBright),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Draw offered", color = GoldBright, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TextButton(onClick = onDeclineDraw) {
                Text("Decline", color = Color(0xFFD5E8E6))
              }
              Button(
                onClick = onAcceptDraw,
                colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF211403)),
              ) {
                Text("Accept", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Main Board Layout
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        OnlinePlayerStrip(
          label = topLabel,
          color = topColor,
          captured = if (topColor == PieceColor.WHITE) material.whiteCaptured else material.blackCaptured,
          advantage = if (topColor == PieceColor.WHITE) material.whiteAdvantage else -material.whiteAdvantage,
          clockMillis = topClock,
          isTimed = match?.parsedTimeControl?.isTimed == true,
          isActive = match?.matchStatus == OnlineMatchStatus.ACTIVE && match.parsedTurn == topColor,
        )

        androidx.compose.foundation.layout.BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (match == null) {
            CircularProgressIndicator(color = GoldBright)
          } else {
            val boardSide = minOf(maxWidth, maxHeight)
            ChessBoard(
              boardState = state.boardState,
              palette = palette,
              isFlipped = state.isFlipped,
              interactive = state.isMyTurn(userId),
              selectedSquare = state.selectedSquare,
              legalTargets = state.legalTargets,
              lastMove = state.lastMove,
              hintMove = null,
              inCheckSquare = state.inCheckSquare,
              showLegalMoves = settings.showLegalMoves,
              showCoordinates = settings.showCoordinates,
              highlightLastMove = settings.highlightLastMove,
              onSquareTap = onSquareTap,
              onPieceDrag = onPieceDrag,
              modifier = Modifier.size(boardSide),
            )
          }
        }

        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(bottom = 10.dp),
        ) {
          OnlinePlayerStrip(
            label = bottomLabel,
            color = bottomColor,
            captured = if (bottomColor == PieceColor.WHITE) material.whiteCaptured else material.blackCaptured,
            advantage = if (bottomColor == PieceColor.WHITE) material.whiteAdvantage else -material.whiteAdvantage,
            clockMillis = bottomClock,
            isTimed = match?.parsedTimeControl?.isTimed == true,
            isActive = match?.matchStatus == OnlineMatchStatus.ACTIVE && match.parsedTurn == bottomColor,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            OnlineRoundButton(
              icon = Icons.Filled.SwapVert,
              label = "FLIP",
              enabled = true,
              onClick = onFlip,
            )
            if (match?.matchStatus == OnlineMatchStatus.WAITING && match.hostId == userId) {
              OnlineRoundButton(
                icon = Icons.Filled.Flag,
                label = "CANCEL",
                enabled = true,
                onClick = onCancelWaiting,
              )
            } else {
              val canOfferDraw = match?.matchStatus == OnlineMatchStatus.ACTIVE && match.drawOfferBy.isEmpty()
              OnlineRoundButton(
                icon = Icons.Filled.Handshake,
                label = if (match?.drawOfferBy == userId) "OFFERED" else "DRAW",
                enabled = canOfferDraw,
                onClick = onOfferDraw,
              )
              OnlineRoundButton(
                icon = Icons.Filled.Flag,
                label = "RESIGN",
                enabled = match?.matchStatus == OnlineMatchStatus.ACTIVE,
                onClick = { showResignDialog = true },
              )
            }
          }
        }
      }
    }
  }

  // Promotion picker
  state.pendingPromotion?.let { pending ->
    AlertDialog(
      onDismissRequest = onCancelPromotion,
      containerColor = Color(0xFF0A272E),
      title = { Text("Promote Pawn", color = GoldBright) },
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
              modifier = Modifier.size(64.dp),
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
          Text("Cancel", color = Color(0xFFA7C9C6))
        }
      },
    )
  }

  // Resign dialog
  if (showResignDialog) {
    AlertDialog(
      onDismissRequest = { showResignDialog = false },
      containerColor = Color(0xFF0A272E),
      title = { Text("Resign Match?", color = GoldBright) },
      text = { Text("Your opponent will win this online match.", color = Color(0xFFE0EEEE)) },
      confirmButton = {
        Button(
          onClick = {
            showResignDialog = false
            onResign()
          },
        ) { Text("Resign") }
      },
      dismissButton = {
        TextButton(onClick = { showResignDialog = false }) {
          Text("Cancel", color = Color(0xFFA7C9C6))
        }
      },
    )
  }

  // Game Over Dialog
  if (state.showGameOverDialog && match != null && match.matchStatus.isTerminal) {
    val isDraw = match.matchStatus == OnlineMatchStatus.DRAW
    val iWon = (match.matchStatus == OnlineMatchStatus.WHITE_WINS && myColor == PieceColor.WHITE) ||
      (match.matchStatus == OnlineMatchStatus.BLACK_WINS && myColor == PieceColor.BLACK)
    val accent = when {
      isDraw -> DrawAmber
      iWon -> WinGreen
      else -> LossRed
    }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
      if (iWon) burst.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    AlertDialog(
      onDismissRequest = onDismissGameOver,
      containerColor = Color(0xFF0A272E),
      icon = {
        Box(modifier = Modifier.size(100.dp), contentAlignment = Alignment.Center) {
          if (iWon) VictorySparkleBurst(progress = burst.value, modifier = Modifier.fillMaxSize())
          Box(
            modifier = Modifier
              .size(62.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = 0.22f))
              .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.EmojiEvents, null, tint = accent, modifier = Modifier.size(32.dp))
          }
        }
      },
      title = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = when {
              isDraw -> "Draw"
              iWon -> "Victory!"
              else -> "Defeat"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = GoldBright,
          )
          Text(
            text = "${match.parsedEndReason.label} · ${(state.moves.size + 1) / 2} moves",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFBBDAD6),
          )
        }
      },
      text = {
        Button(
          onClick = onBack,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) { Text("Back to Lobby", fontWeight = FontWeight.Bold) }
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
private fun OnlinePlayerStrip(
  label: String,
  color: PieceColor,
  captured: List<PieceType>,
  advantage: Int,
  clockMillis: Long,
  isTimed: Boolean,
  isActive: Boolean,
) {
  val lowTime = isTimed && clockMillis < 30_000L
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isActive) Color(0xFF0E353D).copy(alpha = 0.94f) else Color(0xFF072128).copy(alpha = 0.85f),
    border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) GoldBright.copy(alpha = 0.82f) else Color(0xFF214B50)),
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
        Column {
          Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (isActive) GoldBright else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            captured.take(10).forEach { type ->
              ChessPieceIcon(piece = Piece(type, color.opposite), size = 14.dp)
            }
            if (advantage > 0) {
              Spacer(modifier = Modifier.width(4.dp))
              Text("+$advantage", style = MaterialTheme.typography.labelMedium, color = GoldRich)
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
private fun OnlineRoundButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier = Modifier
        .size(54.dp)
        .shadow(elevation = if (enabled) 6.dp else 0.dp, shape = CircleShape)
        .clip(CircleShape)
        .background(Brush.verticalGradient(listOf(MahoganyLight, MahoganyMid, MahoganyDark)))
        .border(
          width = 2.dp,
          brush = Brush.verticalGradient(
            if (enabled) listOf(GoldBright, GoldRich, GoldDeep) else listOf(Color(0xFF5D5346), Color(0xFF342C24)),
          ),
          shape = CircleShape,
        )
        .clickable(enabled = enabled, onClick = onClick),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = label, tint = GoldBright, modifier = Modifier.size(25.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      color = Color.White,
    )
  }
}
