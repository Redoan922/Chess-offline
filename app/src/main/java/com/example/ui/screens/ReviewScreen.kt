package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ReviewUiState
import com.example.chess.GameEndReason
import com.example.chess.GameStatus
import com.example.data.ChessSettings
import com.example.ui.components.ChessBoard
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.theme.GoldBright
import androidx.compose.ui.graphics.Color

@Composable
fun ReviewScreen(
  reviewState: ReviewUiState,
  settings: ChessSettings,
  onBack: () -> Unit,
  onSetPly: (Int) -> Unit,
  onFlip: () -> Unit,
) {
  BackHandler { onBack() }

  val listState = rememberLazyListState()
  val totalPlies = reviewState.moves.size
  val activePly = reviewState.currentPly

  LaunchedEffect(activePly) {
    if (activePly > 0) {
      listState.animateScrollToItem((activePly - 1).coerceAtLeast(0))
    }
  }

  val game = reviewState.game
  val outcomeText = if (game != null) {
    val st = GameStatus.entries.firstOrNull { it.name == game.status } ?: GameStatus.DRAW
    val rs = GameEndReason.entries.firstOrNull { it.name == game.endReason } ?: GameEndReason.NONE
    val winner = when (st) {
      GameStatus.WHITE_WINS -> "White won"
      GameStatus.BLACK_WINS -> "Black won"
      GameStatus.DRAW -> "Draw"
      GameStatus.IN_PROGRESS -> "In progress"
    }
    "$winner · ${rs.label}"
  } else ""

  RoyalEmeraldBackdrop(showParticles = false, spotlightYFraction = 0.48f) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = onBack) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.history_title),
            tint = GoldBright,
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = stringResource(R.string.review_title),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          if (outcomeText.isNotEmpty()) {
            Text(
              text = outcomeText,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFA7C9C6),
            )
          }
        }
        IconButton(onClick = onFlip) {
          Icon(
            imageVector = Icons.Filled.SwapVert,
            contentDescription = stringResource(R.string.flip),
            tint = GoldBright,
          )
        }
      }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .weight(1f)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Current Move Label
      val currentLabel = if (activePly == 0) {
        stringResource(R.string.starting_position)
      } else {
        val moveNum = (activePly + 1) / 2
        val side = if (activePly % 2 == 1) "." else "…"
        "Move $moveNum$side ${reviewState.moves[activePly - 1].san}"
      }
      Text(
        text = currentLabel,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .padding(bottom = 8.dp),
      )

      // Board
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        ChessBoard(
          boardState = reviewState.currentBoard,
          palette = settings.boardTheme.palette,
          isFlipped = reviewState.isFlipped,
          interactive = false,
          lastMove = reviewState.lastMove,
          inCheckSquare = reviewState.inCheckSquare,
          showLegalMoves = false,
          showCoordinates = settings.showCoordinates,
          highlightLastMove = settings.highlightLastMove,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Interactive Move List
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        LazyRow(
          state = listState,
          contentPadding = PaddingValues(horizontal = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          itemsIndexed(reviewState.moves) { idx, rec ->
            val ply = idx + 1
            val isSelected = ply == activePly
            val prefix = if (idx % 2 == 0) "${idx / 2 + 1}. " else ""
            Surface(
              onClick = { onSetPly(ply) },
              shape = RoundedCornerShape(8.dp),
              color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
              else androidx.compose.ui.graphics.Color.Transparent,
            ) {
              Text(
                text = "$prefix${rec.san}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Playback Transport Controls
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onSetPly(0) },
            enabled = activePly > 0,
            modifier = Modifier.testTag("review_first"),
          ) {
            Icon(
              imageVector = Icons.Filled.FirstPage,
              contentDescription = "First move",
              modifier = Modifier.size(28.dp),
            )
          }
          IconButton(
            onClick = { onSetPly(activePly - 1) },
            enabled = activePly > 0,
            modifier = Modifier.testTag("review_prev"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = "Previous move",
              modifier = Modifier.size(30.dp),
            )
          }
          Text(
            text = "$activePly / $totalPlies",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
          )
          IconButton(
            onClick = { onSetPly(activePly + 1) },
            enabled = activePly < totalPlies,
            modifier = Modifier.testTag("review_next"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Next move",
              modifier = Modifier.size(30.dp),
            )
          }
          IconButton(
            onClick = { onSetPly(totalPlies) },
            enabled = activePly < totalPlies,
            modifier = Modifier.testTag("review_last"),
          ) {
            Icon(
              imageVector = Icons.Filled.LastPage,
              contentDescription = "Last move",
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
    }
  }
  }
}
