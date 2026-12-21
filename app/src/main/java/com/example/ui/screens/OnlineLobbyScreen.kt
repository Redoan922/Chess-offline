package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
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
  noticeMessage: String?,
  cancellingRoomCode: String?,
  onUpdateCreateConfig: ((OnlineRoomCreateConfig) -> OnlineRoomCreateConfig) -> Unit,
  onCreateRoom: () -> Unit,
  onJoinRoom: (String) -> Unit,
  onOpenMatch: (String) -> Unit,
  onCancelRoom: (String) -> Unit,
  onSignOut: () -> Unit,
  onDismissError: () -> Unit,
  onDismissNotice: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var codeInput by remember { mutableStateOf("") }
  val scrollState = rememberScrollState()
  val hasActiveMatches = (myMatchesState as? UiState.Success)?.data
    ?.any { it.matchStatus != OnlineMatchStatus.CANCELLED } == true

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

        // Notice banner (e.g. room created / cancelled)
        noticeMessage?.let { msg ->
          Surface(
            onClick = onDismissNotice,
            shape = RoundedCornerShape(14.dp),
            color = WinGreen.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, WinGreen.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFD6FFE9),
              modifier = Modifier.padding(12.dp),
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

        // Show Your Matches right at the top whenever a waiting/active room exists
        if (hasActiveMatches) {
          MyMatchesSection(
            userId = userId,
            myMatchesState = myMatchesState,
            cancellingRoomCode = cancellingRoomCode,
            onOpenMatch = onOpenMatch,
            onCancelRoom = onCancelRoom,
          )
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

        if (!hasActiveMatches) {
          MyMatchesSection(
            userId = userId,
            myMatchesState = myMatchesState,
            cancellingRoomCode = cancellingRoomCode,
            onOpenMatch = onOpenMatch,
            onCancelRoom = onCancelRoom,
          )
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
private fun MyMatchesSection(
  userId: String,
  myMatchesState: UiState<List<OnlineMatch>>,
  cancellingRoomCode: String?,
  onOpenMatch: (String) -> Unit,
  onCancelRoom: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
              isCancelling = cancellingRoomCode == match.roomCode,
              onPlay = { onOpenMatch(match.roomCode) },
              onCancel = { onCancelRoom(match.roomCode) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MyMatchCard(
  match: OnlineMatch,
  userId: String,
  isCancelling: Boolean,
  onPlay: () -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  var copied by remember(match.roomCode) { mutableStateOf(false) }
  val isWaiting = match.matchStatus == OnlineMatchStatus.WAITING
  val isReadyToStart = match.matchStatus == OnlineMatchStatus.ACTIVE && match.moveCount == 0L
  val isMyTurn = match.matchStatus == OnlineMatchStatus.ACTIVE && match.parsedTurn == match.myColor(userId)

  val accent = when {
    isReadyToStart -> WinGreen
    isMyTurn -> WinGreen
    isWaiting -> GoldBright
    match.matchStatus.isTerminal -> Color(0xFF8FB5B2)
    else -> GoldRich
  }

  val subtitle = when {
    isWaiting -> "Waiting for player to join…"
    isReadyToStart -> "Opponent joined! Tap PLAY to start"
    match.matchStatus == OnlineMatchStatus.ACTIVE -> if (isMyTurn) "Your turn" else "Opponent's turn"
    match.matchStatus == OnlineMatchStatus.WHITE_WINS -> if (match.myColor(userId) == PieceColor.WHITE) "You won" else "You lost"
    match.matchStatus == OnlineMatchStatus.BLACK_WINS -> if (match.myColor(userId) == PieceColor.BLACK) "You won" else "You lost"
    match.matchStatus == OnlineMatchStatus.DRAW -> "Draw"
    else -> "Cancelled"
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isReadyToStart) Color(0xFF0B3530).copy(alpha = 0.96f) else Color(0xFF0A2A31).copy(alpha = 0.94f),
    border = BorderStroke(if (isReadyToStart || isWaiting) 1.4.dp else 1.dp, accent.copy(alpha = 0.65f)),
    modifier = Modifier
      .fillMaxWidth()
      .then(if (!isWaiting) Modifier.clickable(onClick = onPlay) else Modifier)
      .testTag("my_match_${match.roomCode}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          ChessPieceIcon(piece = Piece(PieceType.KING, match.myColor(userId)), size = 30.dp)
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = if (isWaiting) "Room ${match.roomCode}" else match.opponentName(userId),
              style = MaterialTheme.typography.titleSmall,
              fontFamily = if (isWaiting) MonoFontFamily else null,
              color = if (isWaiting) GoldBright else Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = if (isReadyToStart || isMyTurn) WinGreen else Color(0xFF9AC0BD),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${match.parsedTimeControl.label} · ${if (match.publicRoom) "Public" else "Private"} · ${match.roomCode}",
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF83ABA8),
            )
          }
        }

        if (!isWaiting) {
          Button(
            onClick = onPlay,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isReadyToStart || isMyTurn) GoldBright else Color(0xFF1A4B52),
              contentColor = if (isReadyToStart || isMyTurn) Color(0xFF211403) else Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("play_match_${match.roomCode}"),
          ) {
            if (!match.matchStatus.isTerminal) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
              text = if (match.matchStatus.isTerminal) "VIEW" else "PLAY",
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }

      if (isWaiting && match.hostId == userId) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              clipboard.setPrimaryClip(ClipData.newPlainText("Chess Room Code", match.roomCode))
              copied = true
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.7f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (copied) "Copied!" else "Copy", color = GoldBright, maxLines = 1)
          }
          OutlinedButton(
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
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.7f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Share", color = GoldBright, maxLines = 1)
          }
          OutlinedButton(
            onClick = onCancel,
            enabled = !isCancelling,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, LossRed.copy(alpha = 0.65f)),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("cancel_match_${match.roomCode}"),
          ) {
            if (isCancelling) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), color = LossRed, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.Close, contentDescription = null, tint = LossRed, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Cancel", color = LossRed, maxLines = 1)
            }
          }
        }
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
