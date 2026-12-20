package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.SetupConfig
import com.example.chess.AiDifficulty
import com.example.chess.ChessBoardState
import com.example.chess.GameMode
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.SideChoice
import com.example.chess.TimeControl
import com.example.data.SavedGameEntity
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.MiniChessBoardPreview
import com.example.ui.theme.BoardPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayHubScreen(
  setupConfig: SetupConfig,
  activeSavedGame: SavedGameEntity?,
  boardPalette: BoardPalette,
  onUpdateSetup: ((SetupConfig) -> SetupConfig) -> Unit,
  onStartGame: () -> Unit,
  onResumeGame: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val scrollState = rememberScrollState()

  Box(
    modifier = modifier
      .fillMaxSize()
      .drawBehind {
        drawRect(
          brush = Brush.radialGradient(
            colors = listOf(primaryColor.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.08f),
            radius = size.width * 0.85f,
          ),
        )
      },
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Brand Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.size(60.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            ChessPieceIcon(
              piece = Piece(PieceType.KNIGHT, PieceColor.WHITE),
              size = 40.dp,
            )
          }
        }
      }

      // Continue Active Game Card
      AnimatedVisibility(visible = activeSavedGame != null && activeSavedGame.moveCount > 0) {
        activeSavedGame?.let { saved ->
          ContinueGameCard(
            savedGame = saved,
            boardPalette = boardPalette,
            onResume = onResumeGame,
          )
        }
      }

      // Game Mode Section
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Game Mode")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ModeOptionCard(
            title = stringResource(R.string.mode_computer),
            subtitle = "Offline AI engine",
            selected = setupConfig.mode == GameMode.VS_COMPUTER,
            icon = {
              Icon(
                imageVector = Icons.Filled.Memory,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
              )
            },
            onClick = { onUpdateSetup { it.copy(mode = GameMode.VS_COMPUTER) } },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_computer_card"),
          )
          ModeOptionCard(
            title = stringResource(R.string.mode_pass_and_play),
            subtitle = "2 players locally",
            selected = setupConfig.mode == GameMode.PASS_AND_PLAY,
            icon = {
              Icon(
                imageVector = Icons.Filled.Group,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
              )
            },
            onClick = { onUpdateSetup { it.copy(mode = GameMode.PASS_AND_PLAY) } },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_pvp_card"),
          )
        }
      }

      // AI Options (only when vs Computer)
      AnimatedVisibility(visible = setupConfig.mode == GameMode.VS_COMPUTER) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
          // Difficulty Picker
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.difficulty))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                DifficultyTile(
                  difficulty = AiDifficulty.BEGINNER,
                  selected = setupConfig.difficulty == AiDifficulty.BEGINNER,
                  onClick = { onUpdateSetup { it.copy(difficulty = AiDifficulty.BEGINNER) } },
                  modifier = Modifier.weight(1f),
                )
                DifficultyTile(
                  difficulty = AiDifficulty.CASUAL,
                  selected = setupConfig.difficulty == AiDifficulty.CASUAL,
                  onClick = { onUpdateSetup { it.copy(difficulty = AiDifficulty.CASUAL) } },
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                DifficultyTile(
                  difficulty = AiDifficulty.CLUB,
                  selected = setupConfig.difficulty == AiDifficulty.CLUB,
                  onClick = { onUpdateSetup { it.copy(difficulty = AiDifficulty.CLUB) } },
                  modifier = Modifier.weight(1f),
                )
                DifficultyTile(
                  difficulty = AiDifficulty.MASTER,
                  selected = setupConfig.difficulty == AiDifficulty.MASTER,
                  onClick = { onUpdateSetup { it.copy(difficulty = AiDifficulty.MASTER) } },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          // Side Picker
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.play_as))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              SideOptionChip(
                choice = SideChoice.WHITE,
                selected = setupConfig.sideChoice == SideChoice.WHITE,
                onClick = { onUpdateSetup { it.copy(sideChoice = SideChoice.WHITE) } },
                modifier = Modifier.weight(1f),
              )
              SideOptionChip(
                choice = SideChoice.RANDOM,
                selected = setupConfig.sideChoice == SideChoice.RANDOM,
                onClick = { onUpdateSetup { it.copy(sideChoice = SideChoice.RANDOM) } },
                modifier = Modifier.weight(1f),
              )
              SideOptionChip(
                choice = SideChoice.BLACK,
                selected = setupConfig.sideChoice == SideChoice.BLACK,
                onClick = { onUpdateSetup { it.copy(sideChoice = SideChoice.BLACK) } },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Time Control Section
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          SectionLabel(stringResource(R.string.time_control))
        }
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TimeControl.entries.forEach { tc ->
            val selected = setupConfig.timeControl == tc
            Surface(
              onClick = { onUpdateSetup { it.copy(timeControl = tc) } },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
              modifier = Modifier.testTag("time_control_${tc.name.lowercase()}"),
            ) {
              Text(
                text = tc.label,
                style = if (tc.isTimed) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      // Primary Start Button
      Button(
        onClick = onStartGame,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = PaddingValues(vertical = 16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("start_game_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.start_game),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ContinueGameCard(
  savedGame: SavedGameEntity,
  boardPalette: BoardPalette,
  onResume: () -> Unit,
) {
  val board = ChessBoardState.fromFen(savedGame.currentFen)
  val mode = GameMode.entries.firstOrNull { it.name == savedGame.mode } ?: GameMode.VS_COMPUTER
  val difficulty = AiDifficulty.entries.firstOrNull { it.name == savedGame.difficulty } ?: AiDifficulty.CASUAL
  val turnText = if (board.turn == PieceColor.WHITE) "White to move" else "Black to move"
  val subtitle = if (mode == GameMode.VS_COMPUTER) {
    "vs Computer (${difficulty.label})"
  } else {
    "Pass & Play"
  }

  Surface(
    onClick = onResume,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("continue_game_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      MiniChessBoardPreview(
        fen = savedGame.currentFen,
        palette = boardPalette,
        modifier = Modifier.size(72.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.continue_game),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "$turnText · Move ${board.fullMoveNumber}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = stringResource(R.string.resume),
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun ModeOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  icon: @Composable () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else MaterialTheme.colorScheme.surfaceVariant,
          ),
        contentAlignment = Alignment.Center,
      ) {
        val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        androidx.compose.runtime.CompositionLocalProvider(
          androidx.compose.material3.LocalContentColor provides tint,
        ) {
          icon()
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DifficultyTile(
  difficulty: AiDifficulty,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = modifier.testTag("difficulty_${difficulty.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = difficulty.label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = difficulty.eloLabel,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SideOptionChip(
  choice: SideChoice,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = modifier.testTag("side_${choice.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp, horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      when (choice) {
        SideChoice.WHITE -> ChessPieceIcon(piece = Piece(PieceType.KING, PieceColor.WHITE), size = 22.dp)
        SideChoice.BLACK -> ChessPieceIcon(piece = Piece(PieceType.KING, PieceColor.BLACK), size = 22.dp)
        SideChoice.RANDOM -> Icon(
          imageVector = Icons.Filled.Shuffle,
          contentDescription = null,
          tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = choice.label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    fontWeight = FontWeight.SemiBold,
  )
}
