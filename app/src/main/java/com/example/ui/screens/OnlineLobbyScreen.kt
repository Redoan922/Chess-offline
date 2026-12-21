package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.TimeControl
import com.example.online.OnlineMatch
import com.example.online.OnlineMatchStatus
import com.example.online.OnlineRoomCreateConfig
import com.example.online.UiState
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldRich
import com.example.ui.theme.LossRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WinGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineLobbyScreen(
  userId: String,
  userName: String,
  createConfig: OnlineRoomCreateConfig,
  myMatchesState: UiState<List<OnlineMatch>>,
  publicLobbyState: UiState<List<OnlineMatch>>,
  isBusy: Boolean,
  errorMessage: String?,
  onUpdateCreateConfig: ((OnlineRoomCreateConfig) -> OnlineRoomCreateConfig) -> Unit,
  onCreateRoom: () -> Unit,
  onJoinRoom: (String) -> Unit,
  onOpenMatch: (String) -> Unit,
  onSignOut: () -> Unit,
  onDismissError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var codeInput by remember { mutableStateOf("") }
  val scrollState = rememberScrollState()

  RoyalEmeraldBackdrop(
    modifier = modifier,
    showParticles = true,
    spotlightYFraction = 0.2f,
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
        // Header + Profile bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "Online Arena",
              style = MaterialTheme.typography.displaySmall,
              color = GoldBright,
            )
            Text(
              text = "Signed in as $userName",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF9AC5C2),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onSignOut,
            modifier = Modifier.testTag("online_sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = "Sign out",
              tint = GoldBright,
            )
          }
        }

        // Error banner
        errorMessage?.let { msg ->
          Surface(
            onClick = onDismissError,
            shape = RoundedCornerShape(14.dp),
            color = LossRed.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, LossRed.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFFFD8D8),
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        // Join by Room Code Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF08252C).copy(alpha = 0.92f),
          border = BorderStroke(1.dp, Color(0xFF28555A)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            LobbyLabel("Join by Room Code")
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = codeInput,
                onValueChange = { raw ->
                  codeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                },
                placeholder = { Text("e.g. K7M9QX", color = Color(0xFF6B9896)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldBright,
                  unfocusedBorderColor = Color(0xFF2D5E63),
                  focusedTextColor = GoldBright,
                  unfocusedTextColor = Color.White,
                  cursorColor = GoldBright,
                ),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = MonoFontFamily,
                  letterSpacing = 2.sp,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("room_code_input"),
              )
              Button(
                onClick = { onJoinRoom(codeInput) },
                enabled = !isBusy && codeInput.length == 6,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GoldRich,
                  contentColor = Color(0xFF211403),
                ),
                modifier = Modifier
                  .height(54.dp)
                  .testTag("join_room_button"),
              ) {
                Text("JOIN", fontWeight = FontWeight.ExtraBold)
              }
            }
          }
        }

        // Create New Online Match Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF08252C).copy(alpha = 0.92f),
          border = BorderStroke(1.2.dp, GoldRich.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LobbyLabel("Create a Match")

            // Side selection
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              listOf(PieceColor.WHITE, PieceColor.BLACK).forEach { color ->
                val selected = createConfig.hostSide == color
                Surface(
                  onClick = { onUpdateCreateConfig { it.copy(hostSide = color) } },
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) Color(0xFF3E2B0D) else Color(0xFF0C2E35),
                  border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) GoldBright else Color(0xFF28555A),
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("online_side_${color.name.lowercase()}"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    ChessPieceIcon(piece = Piece(PieceType.KING, color), size = 22.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (color == PieceColor.WHITE) "Play White" else "Play Black",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (selected) GoldBright else Color.White,
                    )
                  }
                }
              }
            }

            // Time control chips
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TimeControl.entries.forEach { tc ->
                val selected = createConfig.timeControl == tc
                Surface(
                  onClick = { onUpdateCreateConfig { it.copy(timeControl = tc) } },
                  shape = RoundedCornerShape(10.dp),
                  color = if (selected) Color(0xFF3E2B0D) else Color(0xFF0C2E35),
                  border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) GoldBright else Color(0xFF28555A),
                  ),
                ) {
                  Text(
                    text = tc.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) GoldBright else Color(0xFFD5E8E6),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  )
                }
              }
            }

            // Public / Private toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = if (createConfig.publicRoom) Icons.Filled.Public else Icons.Filled.Lock,
                  contentDescription = null,
                  tint = GoldBright,
                  modifier = Modifier.size(18.dp),
                )
                Column {
                  Text(
                    text = if (createConfig.publicRoom) "Public Lobby" else "Private Code Only",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                  )
                  Text(
                    text = if (createConfig.publicRoom) {
                      "Anyone online can join this room"
                    } else {
                      "Only friends with your 6-letter code"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9AC0BD),
                  )
                }
              }
              Switch(
                checked = createConfig.publicRoom,
                onCheckedChange = { checked -> onUpdateCreateConfig { it.copy(publicRoom = checked) } },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color(0xFF211403),
                  checkedTrackColor = GoldBright,
                ),
                modifier = Modifier.testTag("public_room_switch"),
              )
            }

            Button(
              onClick = onCreateRoom,
              enabled = !isBusy,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = GoldRich,
                contentColor = Color(0xFF211403),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("create_room_button"),
            ) {
              if (isBusy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  color = Color(0xFF211403),
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("CREATE ROOM", fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
              }
            }
          }
        }

        // My Active / Waiting Matches
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LobbyLabel("Your Matches")
          when (myMatchesState) {
            is UiState.Loading -> LoadingRow("Loading your matches…")
            is UiState.Error -> ErrorRow(myMatchesState.message)
            is UiState.Success -> {
              val active = myMatchesState.data.filter { it.matchStatus != OnlineMatchStatus.CANCELLED }
              if (active.isEmpty()) {
                EmptyRow("No online matches yet. Create a room or join one below.")
              } else {
                active.take(10).forEach { match ->
                  MyMatchCard(
                    match = match,
                    userId = userId,
                    onClick = { onOpenMatch(match.roomCode) },
                  )
                }
              }
            }
          }
        }

        // Public Waiting Lobby
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LobbyLabel("Open Public Rooms")
          when (publicLobbyState) {
            is UiState.Loading -> LoadingRow("Finding open rooms…")
            is UiState.Error -> ErrorRow(publicLobbyState.message)
            is UiState.Success -> {
              if (publicLobbyState.data.isEmpty()) {
                EmptyRow("No public rooms waiting right now. Create one to invite players!")
              } else {
                publicLobbyState.data.forEach { match ->
                  PublicLobbyCard(
                    match = match,
                    enabled = !isBusy,
                    onJoin = { onJoinRoom(match.roomCode) },
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun MyMatchCard(
  match: OnlineMatch,
  userId: String,
  onClick: () -> Unit,
) {
  val statusLabel = when (match.matchStatus) {
    OnlineMatchStatus.WAITING -> "Waiting · ${match.roomCode}"
    OnlineMatchStatus.ACTIVE -> if (match.parsedTurn == match.myColor(userId)) "Your turn" else "Opponent's turn"
    OnlineMatchStatus.WHITE_WINS -> if (match.myColor(userId) == PieceColor.WHITE) "You won" else "You lost"
    OnlineMatchStatus.BLACK_WINS -> if (match.myColor(userId) == PieceColor.BLACK) "You won" else "You lost"
    OnlineMatchStatus.DRAW -> "Draw"
    OnlineMatchStatus.CANCELLED -> "Cancelled"
  }
  val accent = when {
    match.matchStatus == OnlineMatchStatus.ACTIVE && match.parsedTurn == match.myColor(userId) -> WinGreen
    match.matchStatus == OnlineMatchStatus.WAITING -> GoldBright
    match.matchStatus.isTerminal -> Color(0xFF8FB5B2)
    else -> GoldRich
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF0A2A31).copy(alpha = 0.92f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("my_match_${match.roomCode}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        ChessPieceIcon(piece = Piece(PieceType.KING, match.myColor(userId)), size = 28.dp)
        Column {
          Text(
            text = match.opponentName(userId),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${match.parsedTimeControl.label} · ${match.roomCode}",
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9AC0BD),
          )
        }
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
      ) {
        Text(
          text = statusLabel,
          style = MaterialTheme.typography.labelSmall,
          color = accent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
private fun PublicLobbyCard(
  match: OnlineMatch,
  enabled: Boolean,
  onJoin: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF0A2A31).copy(alpha = 0.90f),
    border = BorderStroke(1.dp, Color(0xFF28555A)),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = enabled, onClick = onJoin)
      .testTag("public_room_${match.roomCode}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        ChessPieceIcon(piece = Piece(PieceType.KING, match.parsedHostSide.opposite), size = 28.dp)
        Column {
          Text(
            text = match.hostName,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${match.parsedTimeControl.label} · You play ${if (match.parsedHostSide == PieceColor.WHITE) "Black" else "White"}",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9AC0BD),
          )
        }
      }
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(Brush.verticalGradient(listOf(GoldBright, GoldDeep)))
          .border(1.dp, Color(0xFFFFF0C2), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = "Join match",
          tint = Color(0xFF211403),
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
private fun LobbyLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = Color(0xFF9EC7C4),
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.1.sp,
  )
}

@Composable
private fun LoadingRow(text: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldBright, strokeWidth = 2.dp)
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AC0BD))
  }
}

@Composable
private fun ErrorRow(text: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = LossRed.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, LossRed.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = Color(0xFFFFD8D8),
      modifier = Modifier.padding(12.dp),
    )
  }
}

@Composable
private fun EmptyRow(text: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color(0xFF072128).copy(alpha = 0.72f),
    border = BorderStroke(1.dp, Color(0xFF1D4449)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = Color(0xFF8EBAB7),
      modifier = Modifier.padding(14.dp),
    )
  }
}
