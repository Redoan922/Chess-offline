package com.example.online

import androidx.annotation.Keep
import com.example.chess.ChessBoardState
import com.example.chess.GameEndReason
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.TimeControl
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class OnlineMatchStatus {
  WAITING,
  ACTIVE,
  WHITE_WINS,
  BLACK_WINS,
  DRAW,
  CANCELLED;

  val isTerminal: Boolean
    get() = this == WHITE_WINS || this == BLACK_WINS || this == DRAW || this == CANCELLED

  fun toGameStatus(): GameStatus = when (this) {
    WHITE_WINS -> GameStatus.WHITE_WINS
    BLACK_WINS -> GameStatus.BLACK_WINS
    DRAW -> GameStatus.DRAW
    WAITING, ACTIVE, CANCELLED -> GameStatus.IN_PROGRESS
  }

  companion object {
    fun fromRaw(raw: String): OnlineMatchStatus =
      entries.firstOrNull { it.name == raw } ?: WAITING
  }
}

@Keep
@IgnoreExtraProperties
data class OnlineMatch(
  @DocumentId val roomCode: String = "",
  val hostId: String = "",
  val hostName: String = "Player",
  val guestId: String = "",
  val guestName: String = "",
  val whitePlayerId: String = "",
  val blackPlayerId: String = "",
  val hostSide: String = PieceColor.WHITE.name,
  val timeControl: String = TimeControl.RAPID_10_0.name,
  val publicRoom: Boolean = true,
  val participantIds: List<String> = emptyList(),
  val status: String = OnlineMatchStatus.WAITING.name,
  val endReason: String = GameEndReason.NONE.name,
  val fen: String = ChessBoardState.STARTING_FEN,
  val movesUci: String = "",
  val lastMoveUci: String = "",
  val turn: String = PieceColor.WHITE.name,
  val moveCount: Long = 0L,
  val whiteTimeMillis: Long = TimeControl.RAPID_10_0.initialMillis,
  val blackTimeMillis: Long = TimeControl.RAPID_10_0.initialMillis,
  val drawOfferBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val matchStatus: OnlineMatchStatus
    get() = OnlineMatchStatus.fromRaw(status)

  val parsedTimeControl: TimeControl
    get() = TimeControl.entries.firstOrNull { it.name == timeControl } ?: TimeControl.RAPID_10_0

  val parsedEndReason: GameEndReason
    get() = GameEndReason.entries.firstOrNull { it.name == endReason } ?: GameEndReason.NONE

  val parsedTurn: PieceColor
    get() = PieceColor.entries.firstOrNull { it.name == turn } ?: PieceColor.WHITE

  val parsedHostSide: PieceColor
    get() = PieceColor.entries.firstOrNull { it.name == hostSide } ?: PieceColor.WHITE

  fun myColor(uid: String): PieceColor = when {
    whitePlayerId == uid -> PieceColor.WHITE
    blackPlayerId == uid -> PieceColor.BLACK
    hostId == uid -> parsedHostSide
    else -> parsedHostSide.opposite
  }

  fun opponentName(uid: String): String = when {
    hostId == uid -> guestName.ifBlank { "Waiting for opponent…" }
    else -> hostName.ifBlank { "Opponent" }
  }

  fun myName(uid: String): String = when {
    hostId == uid -> hostName.ifBlank { "You" }
    else -> guestName.ifBlank { "You" }
  }
}

data class OnlineRoomCreateConfig(
  val hostSide: PieceColor = PieceColor.WHITE,
  val timeControl: TimeControl = TimeControl.RAPID_10_0,
  val publicRoom: Boolean = true,
)

fun sanitizeDisplayName(raw: String?): String {
  val cleaned = raw?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
  if (cleaned.isEmpty()) return "Royal Player"
  return cleaned.take(40)
}
