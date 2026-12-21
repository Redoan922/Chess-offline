package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.SetupConfig
import com.example.chess.AiDifficulty
import com.example.chess.ChessBoardState
import com.example.chess.GameMode
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.PlayerStatsSummary
import com.example.chess.SideChoice
import com.example.chess.TimeControl
import com.example.data.SavedGameEntity
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.MiniChessBoardPreview
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.theme.BoardPalette
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldRich
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayHubScreen(
  setupConfig: SetupConfig,
  activeSavedGame: SavedGameEntity?,
  playerStats: PlayerStatsSummary,
  boardPalette: BoardPalette,
  onUpdateSetup: ((SetupConfig) -> SetupConfig) -> Unit,
  onStartGame: () -> Unit,
  onResumeGame: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  RoyalEmeraldBackdrop(
    modifier = modifier,
    showParticles = true,
    spotlightYFraction = 0.24f,
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .verticalScroll(scrollState)
          .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Royal Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.displayLarge,
              color = GoldBright,
            )
            Text(
              text = "ROYAL GAMES · CHESS ARENA",
              style = MaterialTheme.typography.labelSmall,
              letterSpacing = 1.6.sp,
              color = Color(0xFF9AC5C2),
            )
          }
          Surface(
            shape = CircleShape,
            color = Color(0xFF0A2E35),
            border = BorderStroke(
              width = 2.dp,
              brush = Brush.verticalGradient(listOf(GoldBright, GoldDeep)),
            ),
            modifier = Modifier
              .size(60.dp)
              .shadow(8.dp, CircleShape),
          ) {
            Box(contentAlignment = Alignment.Center) {
              ChessPieceIcon(
                piece = Piece(PieceType.KING, PieceColor.WHITE),
                size = 42.dp,
              )
            }
          }
        }

        // Player Rank / ELO / Streak Card
        PlayerRankCard(stats = playerStats)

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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionLabel("Game Mode")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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

        // AI Options
        AnimatedVisibility(visible = setupConfig.mode == GameMode.VS_COMPUTER) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Schedule,
              contentDescription = null,
              tint = Color(0xFF9AC5C2),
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
                color = if (selected) Color(0xFF3F2C0E) else Color(0xFF0A272E).copy(alpha = 0.88f),
                border = BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) GoldBright else Color(0xFF28555A),
                ),
                modifier = Modifier.testTag("time_control_${tc.name.lowercase()}"),
              ) {
                Text(
                  text = tc.label,
                  style = if (tc.isTimed) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                  color = if (selected) GoldBright else Color(0xFFE6EFEF),
                  modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Glossy Gold PLAY NOW button with moving shimmer
        RoyalPlayButton(
          text = "PLAY NOW",
          onClick = onStartGame,
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("start_game_button"),
        )

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun PlayerRankCard(stats: PlayerStatsSummary) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color(0xFF08252C).copy(alpha = 0.90f),
    border = BorderStroke(
      width = 1.2.dp,
      brush = Brush.horizontalGradient(
        listOf(GoldBright.copy(alpha = 0.65f), Color(0xFF245457), GoldRich.copy(alpha = 0.45f)),
      ),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(listOf(GoldBright, GoldDeep)),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.EmojiEvents,
              contentDescription = null,
              tint = Color(0xFF211403),
              modifier = Modifier.size(22.dp),
            )
          }
          Column {
            Text(
              text = stats.rankTitle,
              style = MaterialTheme.typography.titleMedium,
              color = GoldBright,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "ELO ${stats.elo} · ${stats.wins} Wins",
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFC2DCDA),
            )
          }
        }

        if (stats.currentStreak > 0) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF47230A),
            border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.7f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Win Streak",
                tint = Color(0xFFFFA83E),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "${stats.currentStreak}",
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = GoldBright,
              )
            }
          }
        } else {
          Text(
            text = stats.nextRankTitle?.let { "Next: $it" } ?: "Max Rank",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF8EBAB7),
          )
        }
      }

      // Slim gold rank progress track
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(50))
          .background(MahoganyDark)
          .border(1.dp, MahoganyLight.copy(alpha = 0.7f), RoundedCornerShape(50)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(stats.rankProgress.coerceIn(0.04f, 1f))
            .clip(RoundedCornerShape(50))
            .background(
              Brush.horizontalGradient(listOf(GoldDeep, GoldRich, GoldBright)),
            ),
        )
      }
    }
  }
}

@Composable
private fun RoyalPlayButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(16.dp)
  val transition = rememberInfiniteTransition(label = "cta_shimmer")
  val sheenX by transition.animateFloat(
    initialValue = -0.35f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "sheen_x",
  )

  Box(
    modifier = modifier
      .shadow(elevation = 10.dp, shape = shape)
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(GoldBright, GoldRich, GoldDeep),
        ),
      )
      .border(
        width = 1.5.dp,
        brush = Brush.verticalGradient(listOf(Color(0xFFFFF4C9), MahoganyMid)),
        shape = shape,
      )
      .drawWithContent {
        drawContent()
        val x = sheenX * size.width
        drawRect(
          brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.36f), Color.Transparent),
            start = Offset(x - 60f, 0f),
            end = Offset(x + 60f, size.height),
          ),
        )
      }
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.PlayArrow,
        contentDescription = null,
        tint = Color(0xFF211403),
        modifier = Modifier.size(26.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        color = Color(0xFF211403),
      )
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
    color = Color(0xFF0C3037).copy(alpha = 0.94f),
    border = BorderStroke(1.5.dp, GoldRich.copy(alpha = 0.72f)),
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
        modifier = Modifier.size(68.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = stringResource(R.string.continue_game),
          style = MaterialTheme.typography.titleMedium,
          color = GoldBright,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "$turnText · Move ${board.fullMoveNumber}",
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFA7C9C6),
        )
      }
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(Brush.verticalGradient(listOf(GoldBright, GoldDeep))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = stringResource(R.string.resume),
          tint = Color(0xFF211403),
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
    color = if (selected) Color(0xFF3E2B0D).copy(alpha = 0.92f) else Color(0xFF0A272E).copy(alpha = 0.88f),
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) GoldBright else Color(0xFF28555A),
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
            if (selected) GoldRich.copy(alpha = 0.24f) else Color(0xFF143C45),
          ),
        contentAlignment = Alignment.Center,
      ) {
        val tint = if (selected) GoldBright else Color(0xFFA7C9C6)
        CompositionLocalProvider(LocalContentColor provides tint) {
          icon()
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (selected) GoldBright else Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFF9AC0BD),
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
    color = if (selected) Color(0xFF3E2B0D).copy(alpha = 0.92f) else Color(0xFF0A272E).copy(alpha = 0.88f),
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) GoldBright else Color(0xFF28555A),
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
        color = if (selected) GoldBright else Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = difficulty.eloLabel,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) GoldRich else Color(0xFF9AC0BD),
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
    color = if (selected) Color(0xFF3E2B0D).copy(alpha = 0.92f) else Color(0xFF0A272E).copy(alpha = 0.88f),
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) GoldBright else Color(0xFF28555A),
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
          tint = if (selected) GoldBright else Color(0xFFA7C9C6),
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = choice.label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) GoldBright else Color.White,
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
    color = Color(0xFF9EC7C4),
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.1.sp,
  )
}
