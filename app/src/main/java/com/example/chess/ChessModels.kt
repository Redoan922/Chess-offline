package com.example.chess

enum class PieceColor {
  WHITE,
  BLACK;

  val opposite: PieceColor get() = if (this == WHITE) BLACK else WHITE
  val fenChar: Char get() = if (this == WHITE) 'w' else 'b'
}

enum class PieceType(val fenChar: Char, val sanChar: String, val materialValue: Int) {
  PAWN('p', "", 1),
  KNIGHT('n', "N", 3),
  BISHOP('b', "B", 3),
  ROOK('r', "R", 5),
  QUEEN('q', "Q", 9),
  KING('k', "K", 0);

  companion object {
    fun fromFenChar(c: Char): PieceType? = when (c.lowercaseChar()) {
      'p' -> PAWN
      'n' -> KNIGHT
      'b' -> BISHOP
      'r' -> ROOK
      'q' -> QUEEN
      'k' -> KING
      else -> null
    }
  }
}

data class Piece(val type: PieceType, val color: PieceColor) {
  val fenChar: Char
    get() = if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar

  companion object {
    fun fromFenChar(c: Char): Piece? {
      val type = PieceType.fromFenChar(c) ?: return null
      val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
      return Piece(type, color)
    }
  }
}

/**
 * Row 0 = rank 8 (top / black home rank), Row 7 = rank 1 (bottom / white home rank).
 * Col 0 = file 'a', Col 7 = file 'h'.
 */
@JvmInline
value class Square(val index: Int) {
  val row: Int get() = index shr 3
  val col: Int get() = index and 7
  val isValid: Boolean get() = index in 0..63

  fun toAlgebraic(): String = "${('a' + col)}${8 - row}"

  companion object {
    const val NONE = -1
    val INVALID = Square(NONE)

    fun of(row: Int, col: Int): Square =
      if (row in 0..7 && col in 0..7) Square((row shl 3) or col) else INVALID

    fun fromAlgebraic(s: String): Square {
      if (s.length != 2) return INVALID
      val col = s[0] - 'a'
      val row = 8 - (s[1] - '0')
      return of(row, col)
    }
  }
}

data class ChessMove(
  val from: Square,
  val to: Square,
  val promotion: PieceType? = null,
  val isEnPassant: Boolean = false,
  val isCastleKingside: Boolean = false,
  val isCastleQueenside: Boolean = false,
) {
  fun toUci(): String = buildString {
    append(from.toAlgebraic())
    append(to.toAlgebraic())
    promotion?.let { append(it.fenChar) }
  }

  companion object {
    fun fromUci(uci: String): ChessMove? {
      if (uci.length < 4) return null
      val from = Square.fromAlgebraic(uci.substring(0, 2))
      val to = Square.fromAlgebraic(uci.substring(2, 4))
      if (!from.isValid || !to.isValid) return null
      val promo = if (uci.length >= 5) PieceType.fromFenChar(uci[4]) else null
      return ChessMove(from, to, promo)
    }
  }
}

data class CastlingRights(
  val whiteKingside: Boolean = true,
  val whiteQueenside: Boolean = true,
  val blackKingside: Boolean = true,
  val blackQueenside: Boolean = true,
) {
  fun isEmpty(): Boolean = !whiteKingside && !whiteQueenside && !blackKingside && !blackQueenside

  fun toFen(): String = buildString {
    if (whiteKingside) append('K')
    if (whiteQueenside) append('Q')
    if (blackKingside) append('k')
    if (blackQueenside) append('q')
    if (isEmpty()) append('-')
  }

  companion object {
    val ALL = CastlingRights(true, true, true, true)
    val NONE = CastlingRights(false, false, false, false)

    fun fromFen(s: String): CastlingRights {
      if (s == "-") return NONE
      return CastlingRights(
        whiteKingside = 'K' in s,
        whiteQueenside = 'Q' in s,
        blackKingside = 'k' in s,
        blackQueenside = 'q' in s,
      )
    }
  }
}

enum class GameStatus {
  IN_PROGRESS,
  WHITE_WINS,
  BLACK_WINS,
  DRAW,
}

enum class GameEndReason(val label: String) {
  NONE(""),
  CHECKMATE("Checkmate"),
  STALEMATE("Stalemate"),
  INSUFFICIENT_MATERIAL("Insufficient material"),
  FIFTY_MOVE_RULE("50-move rule"),
  THREEFOLD_REPETITION("Threefold repetition"),
  TIMEOUT("Time out"),
  RESIGNATION("Resignation"),
  AGREED_DRAW("Draw agreed"),
}

enum class GameMode(val label: String) {
  VS_COMPUTER("vs Computer"),
  PASS_AND_PLAY("Pass & Play"),
}

enum class AiDifficulty(val label: String, val subtitle: String, val eloLabel: String) {
  BEGINNER("Beginner", "Friendly pace, great for learning", "~600"),
  CASUAL("Casual", "Balanced everyday opponent", "~1050"),
  CLUB("Club", "Solid tactics and positional play", "~1450"),
  MASTER("Master", "Deep calculation and sharp defense", "~1850"),
}

enum class SideChoice(val label: String) {
  WHITE("White"),
  RANDOM("Random"),
  BLACK("Black"),
}

enum class TimeControl(val label: String, val initialMillis: Long, val incrementMillis: Long) {
  UNLIMITED("Unlimited", 0L, 0L),
  BLITZ_3_2("3+2", 3 * 60_000L, 2_000L),
  BLITZ_5_0("5+0", 5 * 60_000L, 0L),
  RAPID_10_0("10+0", 10 * 60_000L, 0L),
  RAPID_15_10("15+10", 15 * 60_000L, 10_000L),
  CLASSICAL_30_0("30+0", 30 * 60_000L, 0L);

  val isTimed: Boolean get() = initialMillis > 0L
}

data class MoveRecord(
  val uci: String,
  val san: String,
  val fenAfter: String,
  val fromIndex: Int,
  val toIndex: Int,
  val captured: PieceType? = null,
  val isCheck: Boolean = false,
  val isCastle: Boolean = false,
  val isPromotion: Boolean = false,
)

data class MaterialSummary(
  val whiteCaptured: List<PieceType>, // pieces white captured (black pieces)
  val blackCaptured: List<PieceType>, // pieces black captured (white pieces)
  val whiteAdvantage: Int, // positive = white ahead, negative = black ahead
)

data class ChessBoardState(
  val pieces: List<Piece?>,
  val turn: PieceColor = PieceColor.WHITE,
  val castling: CastlingRights = CastlingRights.ALL,
  val enPassant: Square = Square.INVALID,
  val halfMoveClock: Int = 0,
  val fullMoveNumber: Int = 1,
) {
  fun pieceAt(square: Square): Piece? =
    if (square.isValid) pieces[square.index] else null

  fun pieceAt(row: Int, col: Int): Piece? = pieceAt(Square.of(row, col))

  fun kingSquare(color: PieceColor): Square {
    for (i in 0 until 64) {
      val p = pieces[i]
      if (p != null && p.type == PieceType.KING && p.color == color) return Square(i)
    }
    return Square.INVALID
  }

  /** Normalized position key (without halfmove/fullmove clocks) for repetition detection. */
  fun positionKey(): String = buildString {
    append(boardPlacementFen())
    append(' ')
    append(turn.fenChar)
    append(' ')
    append(castling.toFen())
    append(' ')
    append(if (enPassant.isValid) enPassant.toAlgebraic() else "-")
  }

  fun toFen(): String =
    "${boardPlacementFen()} ${turn.fenChar} ${castling.toFen()} ${if (enPassant.isValid) enPassant.toAlgebraic() else "-"} $halfMoveClock $fullMoveNumber"

  private fun boardPlacementFen(): String = buildString {
    for (row in 0..7) {
      var empty = 0
      for (col in 0..7) {
        val p = pieces[(row shl 3) or col]
        if (p == null) {
          empty++
        } else {
          if (empty > 0) {
            append(empty)
            empty = 0
          }
          append(p.fenChar)
        }
      }
      if (empty > 0) append(empty)
      if (row < 7) append('/')
    }
  }

  fun computeMaterial(): MaterialSummary {
    val startCounts = mapOf(
      PieceType.QUEEN to 1,
      PieceType.ROOK to 2,
      PieceType.BISHOP to 2,
      PieceType.KNIGHT to 2,
      PieceType.PAWN to 8,
    )
    val whiteLeft = mutableMapOf<PieceType, Int>()
    val blackLeft = mutableMapOf<PieceType, Int>()
    var whiteScore = 0
    var blackScore = 0

    for (p in pieces) {
      if (p == null) continue
      if (p.color == PieceColor.WHITE) {
        whiteLeft[p.type] = (whiteLeft[p.type] ?: 0) + 1
        whiteScore += p.type.materialValue
      } else {
        blackLeft[p.type] = (blackLeft[p.type] ?: 0) + 1
        blackScore += p.type.materialValue
      }
    }

    val order = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)
    val whiteCaptured = buildList {
      for (type in order) {
        val missing = (startCounts[type] ?: 0) - (blackLeft[type] ?: 0)
        repeat(missing.coerceAtLeast(0)) { add(type) }
      }
    }
    val blackCaptured = buildList {
      for (type in order) {
        val missing = (startCounts[type] ?: 0) - (whiteLeft[type] ?: 0)
        repeat(missing.coerceAtLeast(0)) { add(type) }
      }
    }

    return MaterialSummary(
      whiteCaptured = whiteCaptured,
      blackCaptured = blackCaptured,
      whiteAdvantage = whiteScore - blackScore,
    )
  }

  companion object {
    const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    fun initial(): ChessBoardState = fromFen(STARTING_FEN)

    fun fromFen(fen: String): ChessBoardState {
      val parts = fen.trim().split(Regex("\\s+"))
      val board = arrayOfNulls<Piece>(64)
      val ranks = parts[0].split('/')
      for (row in 0..7) {
        if (row >= ranks.size) break
        var col = 0
        for (ch in ranks[row]) {
          if (ch.isDigit()) {
            col += ch - '0'
          } else {
            val piece = Piece.fromFenChar(ch)
            if (piece != null && col in 0..7) {
              board[(row shl 3) or col] = piece
            }
            col++
          }
        }
      }
      val turn = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
      val castling = parts.getOrNull(2)?.let { CastlingRights.fromFen(it) } ?: CastlingRights.NONE
      val ep = parts.getOrNull(3)?.let {
        if (it == "-") Square.INVALID else Square.fromAlgebraic(it)
      } ?: Square.INVALID
      val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
      val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1
      return ChessBoardState(
        pieces = board.toList(),
        turn = turn,
        castling = castling,
        enPassant = ep,
        halfMoveClock = halfMove,
        fullMoveNumber = fullMove,
      )
    }
  }
}
