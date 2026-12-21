package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.data.ChessSettings
import com.example.ui.components.BoardThemeSwatch
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BoardThemeOption
import com.example.ui.theme.GoldBright

@Composable
fun SettingsScreen(
  settings: ChessSettings,
  onUpdateSettings: ((ChessSettings) -> ChessSettings) -> Unit,
  modifier: Modifier = Modifier,
) {
  RoyalEmeraldBackdrop(modifier = modifier, showParticles = false, spotlightYFraction = 0.28f) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.displaySmall,
          color = GoldBright,
        )

      // Board Theme
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSectionHeader(stringResource(R.string.board_theme))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          BoardThemeOption.entries.forEach { option ->
            val selected = settings.boardTheme == option
            Surface(
              onClick = { onUpdateSettings { it.copy(boardTheme = option) } },
              shape = RoundedCornerShape(16.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("board_theme_${option.name.lowercase()}"),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                BoardThemeSwatch(
                  palette = option.palette,
                  modifier = Modifier.size(46.dp),
                )
                Text(
                  text = option.displayName,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // App Theme
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSectionHeader(stringResource(R.string.appearance))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AppThemeMode.entries.forEach { mode ->
            val selected = settings.appTheme == mode
            Surface(
              onClick = { onUpdateSettings { it.copy(appTheme = mode) } },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("app_theme_${mode.name.lowercase()}"),
            ) {
              Box(
                modifier = Modifier.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = mode.displayName,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      // Gameplay Toggles
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader(stringResource(R.string.gameplay))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column {
            SettingToggleRow(
              title = stringResource(R.string.show_legal_moves),
              subtitle = "Show dots and capture rings for valid squares",
              checked = settings.showLegalMoves,
              onCheckedChange = { v -> onUpdateSettings { it.copy(showLegalMoves = v) } },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            SettingToggleRow(
              title = stringResource(R.string.show_coordinates),
              subtitle = "Display rank numbers (1–8) and file letters (a–h)",
              checked = settings.showCoordinates,
              onCheckedChange = { v -> onUpdateSettings { it.copy(showCoordinates = v) } },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            SettingToggleRow(
              title = stringResource(R.string.highlight_last_move),
              subtitle = "Tint the origin and destination of the previous move",
              checked = settings.highlightLastMove,
              onCheckedChange = { v -> onUpdateSettings { it.copy(highlightLastMove = v) } },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            SettingToggleRow(
              title = stringResource(R.string.auto_flip_pvp),
              subtitle = "Rotate the board automatically between turns",
              checked = settings.autoFlipPassAndPlay,
              onCheckedChange = { v -> onUpdateSettings { it.copy(autoFlipPassAndPlay = v) } },
            )
          }
        }
      }

      // Sound & Haptics
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionHeader(stringResource(R.string.audio_haptics))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column {
            SettingToggleRow(
              title = stringResource(R.string.sound_effects),
              subtitle = "Soft wooden piece clicks and check chimes",
              checked = settings.soundEnabled,
              onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            SettingToggleRow(
              title = stringResource(R.string.haptic_feedback),
              subtitle = "Subtle vibration on moves and captures",
              checked = settings.hapticsEnabled,
              onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } },
            )
          }
        }
      }

      // Royal Games Credit
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("royal_games_credit"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ChessPieceIcon(
            piece = Piece(PieceType.KING, PieceColor.WHITE),
            size = 28.dp,
          )
          Text(
            text = stringResource(R.string.created_by_royal_games),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.studio_footer_subtitle).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.2.sp,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
  }
}

@Composable
private fun SettingsSectionHeader(title: String) {
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    fontWeight = FontWeight.SemiBold,
  )
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
    )
  }
}
