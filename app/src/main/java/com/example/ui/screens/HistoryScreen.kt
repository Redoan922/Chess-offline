package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.AiDifficulty
import com.example.chess.GameEndReason
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.data.SavedGameEntity
import com.example.ui.components.MiniChessBoardPreview
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LossRed
import com.example.ui.theme.WinGreen
import java.text.DateFormat
import java.util.Date

private enum class HistoryFilter(val label: String) {
  ALL("All"),
  WINS("Wins"),
  DRAWS("Draws"),
  LOSSES("Losses"),
}

@Composable
fun HistoryScreen(
  games: List<SavedGameEntity>,
  boardPalette: BoardPalette,
  onOpenReview: (String) -> Unit,
  onDeleteGame: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var filter by remember { mutableStateOf(HistoryFilter.ALL) }
  var pendingDelete by remember { mutableStateOf<SavedGameEntity?>(null) }

  val stats = remember(games) {
    var wins = 0
    var draws = 0
    var losses = 0
    games.forEach { g ->
      when (classifyResult(g)) {
        ResultCategory.WIN -> wins++
        ResultCategory.DRAW -> draws++
        ResultCategory.LOSS -> losses++
      }
    }
    Triple(wins, draws, losses)
  }

  val filteredGames = remember(games, filter) {
    games.filter { g ->
      when (filter) {
        HistoryFilter.ALL -> true
        HistoryFilter.WINS -> classifyResult(g) == ResultCategory.WIN
        HistoryFilter.DRAWS -> classifyResult(g) == ResultCategory.DRAW
        HistoryFilter.LOSSES -> classifyResult(g) == ResultCategory.LOSS
      }
    }
  }

  RoyalEmeraldBackdrop(modifier = modifier, showParticles = false, spotlightYFraction = 0.28f) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = stringResource(R.string.history_title),
          style = MaterialTheme.typography.displaySmall,
          color = GoldBright,
        )

      // Stats Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatCard(
          label = stringResource(R.string.stats_wins),
          value = stats.first,
          accent = WinGreen,
          modifier = Modifier.weight(1f),
        )
        StatCard(
          label = stringResource(R.string.stats_draws),
          value = stats.second,
          accent = DrawAmber,
          modifier = Modifier.weight(1f),
        )
        StatCard(
          label = stringResource(R.string.stats_losses),
          value = stats.third,
          accent = LossRed,
          modifier = Modifier.weight(1f),
        )
      }

      // Filter chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HistoryFilter.entries.forEach { option ->
          FilterChip(
            selected = filter == option,
            onClick = { filter = option },
            label = { Text(option.label) },
          )
        }
      }

      if (filteredGames.isEmpty()) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(24.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.HistoryEdu,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = stringResource(R.string.no_games_yet),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.no_games_tip),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 16.dp),
        ) {
          items(filteredGames, key = { it.id }) { game ->
            HistoryGameCard(
              game = game,
              boardPalette = boardPalette,
              onClick = { onOpenReview(game.id) },
              onDeleteClick = { pendingDelete = game },
            )
          }
        }
      }
    }
  }
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text(stringResource(R.string.delete_game_title)) },
      text = { Text(stringResource(R.string.delete_game_body)) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteGame(target.id)
            pendingDelete = null
          },
        ) {
          Text(stringResource(R.string.delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}

@Composable
private fun StatCard(
  label: String,
  value: Int,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value.toString(),
        style = MaterialTheme.typography.headlineMedium,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun HistoryGameCard(
  game: SavedGameEntity,
  boardPalette: BoardPalette,
  onClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  val mode = GameMode.entries.firstOrNull { it.name == game.mode } ?: GameMode.VS_COMPUTER
  val difficulty = AiDifficulty.entries.firstOrNull { it.name == game.difficulty } ?: AiDifficulty.CASUAL
  val reason = GameEndReason.entries.firstOrNull { it.name == game.endReason } ?: GameEndReason.NONE
  val category = classifyResult(game)
  val badgeLabel = resultBadgeLabel(game)
  val badgeColor = when (category) {
    ResultCategory.WIN -> WinGreen
    ResultCategory.DRAW -> DrawAmber
    ResultCategory.LOSS -> LossRed
  }
  val title = if (mode == GameMode.VS_COMPUTER) "vs Computer (${difficulty.label})" else "Pass & Play"
  val dateStr = remember(game.updatedAt) {
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(game.updatedAt))
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("history_item_${game.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      MiniChessBoardPreview(
        fen = game.currentFen,
        palette = boardPalette,
        modifier = Modifier.size(62.dp),
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeColor.copy(alpha = 0.16f),
          ) {
            Text(
              text = badgeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = badgeColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Text(
            text = reason.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "$dateStr · ${(game.moveCount + 1) / 2} moves",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(onClick = onDeleteClick) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = stringResource(R.string.delete),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

private enum class ResultCategory { WIN, DRAW, LOSS }

private fun classifyResult(game: SavedGameEntity): ResultCategory {
  val status = GameStatus.entries.firstOrNull { it.name == game.status } ?: GameStatus.DRAW
  val mode = GameMode.entries.firstOrNull { it.name == game.mode } ?: GameMode.VS_COMPUTER
  val playerColor = PieceColor.entries.firstOrNull { it.name == game.playerColor } ?: PieceColor.WHITE

  return when (status) {
    GameStatus.DRAW, GameStatus.IN_PROGRESS -> ResultCategory.DRAW
    GameStatus.WHITE_WINS -> if (mode == GameMode.PASS_AND_PLAY || playerColor == PieceColor.WHITE) {
      ResultCategory.WIN
    } else {
      ResultCategory.LOSS
    }
    GameStatus.BLACK_WINS -> if (mode == GameMode.PASS_AND_PLAY || playerColor == PieceColor.BLACK) {
      ResultCategory.WIN
    } else {
      ResultCategory.LOSS
    }
  }
}

private fun resultBadgeLabel(game: SavedGameEntity): String {
  val status = GameStatus.entries.firstOrNull { it.name == game.status } ?: GameStatus.DRAW
  val mode = GameMode.entries.firstOrNull { it.name == game.mode } ?: GameMode.VS_COMPUTER
  val playerColor = PieceColor.entries.firstOrNull { it.name == game.playerColor } ?: PieceColor.WHITE

  return when (status) {
    GameStatus.DRAW -> "Draw"
    GameStatus.WHITE_WINS -> if (mode == GameMode.VS_COMPUTER) {
      if (playerColor == PieceColor.WHITE) "Won" else "Lost"
    } else "White Won"
    GameStatus.BLACK_WINS -> if (mode == GameMode.VS_COMPUTER) {
      if (playerColor == PieceColor.BLACK) "Won" else "Lost"
    } else "Black Won"
    GameStatus.IN_PROGRESS -> "Active"
  }
}
