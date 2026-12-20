package com.example.chess

import kotlin.math.abs

object ChessEngine {

  private val KNIGHT_DELTAS = arrayOf(
    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
    1 to -2, 1 to 2, 2 to -1, 2 to 1,
  )
  private val BISHOP_DIRS = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
  private val ROOK_DIRS = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
  private val KING_DELTAS = arrayOf(
    -1 to -1, -1 to 0, -1 to 1,
    0 to -1, 0 to 1,
    1 to -1, 1 to 0, 1 to 1,
  )

  fun generateLegalMoves(state: ChessBoardState): List<ChessMove> {
    val pseudo = generatePseudoLegalMoves(state)
    return pseudo.filter { move ->
      val next = applyMoveUnchecked(state, move)
      !isInCheck(next, state.turn)
    }
  }

  fun legalMovesFrom(state: ChessBoardState, from: Square): List<ChessMove> {
    val piece = state.pieceAt(from) ?: return emptyList()
    if (piece.color != state.turn) return emptyList()
    return generateLegalMoves(state).filter { it.from == from }
  }

  fun findLegalMove(
    state: ChessBoardState,
    from: Square,
    to: Square,
    promotion: PieceType? = null,
  ): ChessMove? {
    val candidates = legalMovesFrom(state, from).filter { it.to == to }
    if (candidates.isEmpty()) return null
    if (promotion != null) {
      return candidates.firstOrNull { it.promotion == promotion }
    }
    return candidates.first()
  }

  fun isPromotionMove(state: ChessBoardState, from: Square, to: Square): Boolean {
    val piece = state.pieceAt(from) ?: return false
    if (piece.type != PieceType.PAWN || piece.color != state.turn) return false
    val targetRow = if (piece.color == PieceColor.WHITE) 0 else 7
    if (to.row != targetRow) return false
    return legalMovesFrom(state, from).any { it.to == to && it.promotion != null }
  }

  fun isInCheck(state: ChessBoardState, color: PieceColor): Boolean {
    val kingSq = state.kingSquare(color)
    if (!kingSq.isValid) return false
    return isSquareAttacked(state.pieces, kingSq, color.opposite)
  }

  fun isSquareAttacked(pieces: List<Piece?>, target: Square, byColor: PieceColor): Boolean {
    val r = target.row
    val c = target.col

    // Pawn attacks
    val pawnRow = if (byColor == PieceColor.WHITE) r + 1 else r - 1
    if (pawnRow in 0..7) {
      if (c - 1 >= 0) {
        val p = pieces[(pawnRow shl 3) or (c - 1)]
        if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
      }
      if (c + 1 <= 7) {
        val p = pieces[(pawnRow shl 3) or (c + 1)]
        if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
      }
    }

    // Knight attacks
    for ((dr, dc) in KNIGHT_DELTAS) {
      val nr = r + dr
      val nc = c + dc
      if (nr in 0..7 && nc in 0..7) {
        val p = pieces[(nr shl 3) or nc]
        if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
      }
    }

    // King attacks
    for ((dr, dc) in KING_DELTAS) {
      val nr = r + dr
      val nc = c + dc
      if (nr in 0..7 && nc in 0..7) {
        val p = pieces[(nr shl 3) or nc]
        if (p != null && p.color == byColor && p.type == PieceType.KING) return true
      }
    }

    // Bishop / Queen diagonals
    for ((dr, dc) in BISHOP_DIRS) {
      var nr = r + dr
      var nc = c + dc
      while (nr in 0..7 && nc in 0..7) {
        val p = pieces[(nr shl 3) or nc]
        if (p != null) {
          if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
            return true
          }
          break
        }
        nr += dr
        nc += dc
      }
    }

    // Rook / Queen straight lines
    for ((dr, dc) in ROOK_DIRS) {
      var nr = r + dr
      var nc = c + dc
      while (nr in 0..7 && nc in 0..7) {
        val p = pieces[(nr shl 3) or nc]
        if (p != null) {
          if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
            return true
          }
          break
        }
        nr += dr
        nc += dc
      }
    }

    return false
  }

  private fun generatePseudoLegalMoves(state: ChessBoardState): List<ChessMove> {
    val moves = ArrayList<ChessMove>(48)
    val color = state.turn
    val pieces = state.pieces

    for (idx in 0 until 64) {
      val piece = pieces[idx] ?: continue
      if (piece.color != color) continue
      val from = Square(idx)
      val r = from.row
      val c = from.col

      when (piece.type) {
        PieceType.PAWN -> addPawnMoves(state, from, color, moves)
        PieceType.KNIGHT -> {
          for ((dr, dc) in KNIGHT_DELTAS) {
            val nr = r + dr
            val nc = c + dc
            if (nr in 0..7 && nc in 0..7) {
              val dest = Square.of(nr, nc)
              val target = pieces[dest.index]
              if (target == null || target.color != color) {
                moves.add(ChessMove(from, dest))
              }
            }
          }
        }
        PieceType.BISHOP -> addSlidingMoves(pieces, from, color, BISHOP_DIRS, moves)
        PieceType.ROOK -> addSlidingMoves(pieces, from, color, ROOK_DIRS, moves)
        PieceType.QUEEN -> {
          addSlidingMoves(pieces, from, color, BISHOP_DIRS, moves)
          addSlidingMoves(pieces, from, color, ROOK_DIRS, moves)
        }
        PieceType.KING -> {
          for ((dr, dc) in KING_DELTAS) {
            val nr = r + dr
            val nc = c + dc
            if (nr in 0..7 && nc in 0..7) {
              val dest = Square.of(nr, nc)
              val target = pieces[dest.index]
              if (target == null || target.color != color) {
                moves.add(ChessMove(from, dest))
              }
            }
          }
          addCastlingMoves(state, from, color, moves)
        }
      }
    }
    return moves
  }

  private fun addPawnMoves(
    state: ChessBoardState,
    from: Square,
    color: PieceColor,
    out: MutableList<ChessMove>,
  ) {
    val dir = if (color == PieceColor.WHITE) -1 else 1
    val startRow = if (color == PieceColor.WHITE) 6 else 1
    val promoRow = if (color == PieceColor.WHITE) 0 else 7
    val r = from.row
    val c = from.col
    val oneRow = r + dir
    if (oneRow !in 0..7) return

    val promoTypes = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

    // Single push
    val oneSq = Square.of(oneRow, c)
    if (state.pieces[oneSq.index] == null) {
      if (oneRow == promoRow) {
        promoTypes.forEach { out.add(ChessMove(from, oneSq, promotion = it)) }
      } else {
        out.add(ChessMove(from, oneSq))
        // Double push
        if (r == startRow) {
          val twoSq = Square.of(r + 2 * dir, c)
          if (state.pieces[twoSq.index] == null) {
            out.add(ChessMove(from, twoSq))
          }
        }
      }
    }

    // Diagonal captures & en passant
    for (dc in listOf(-1, 1)) {
      val nc = c + dc
      if (nc !in 0..7) continue
      val dest = Square.of(oneRow, nc)
      val target = state.pieces[dest.index]
      if (target != null && target.color != color) {
        if (oneRow == promoRow) {
          promoTypes.forEach { out.add(ChessMove(from, dest, promotion = it)) }
        } else {
          out.add(ChessMove(from, dest))
        }
      } else if (state.enPassant == dest) {
        out.add(ChessMove(from, dest, isEnPassant = true))
      }
    }
  }

  private fun addSlidingMoves(
    pieces: List<Piece?>,
    from: Square,
    color: PieceColor,
    dirs: Array<Pair<Int, Int>>,
    out: MutableList<ChessMove>,
  ) {
    for ((dr, dc) in dirs) {
      var nr = from.row + dr
      var nc = from.col + dc
      while (nr in 0..7 && nc in 0..7) {
        val dest = Square.of(nr, nc)
        val target = pieces[dest.index]
        if (target == null) {
          out.add(ChessMove(from, dest))
        } else {
          if (target.color != color) out.add(ChessMove(from, dest))
          break
        }
        nr += dr
        nc += dc
      }
    }
  }

  private fun addCastlingMoves(
    state: ChessBoardState,
    from: Square,
    color: PieceColor,
    out: MutableList<ChessMove>,
  ) {
    val homeRow = if (color == PieceColor.WHITE) 7 else 0
    if (from.row != homeRow || from.col != 4) return
    val enemy = color.opposite
    if (isSquareAttacked(state.pieces, from, enemy)) return

    val canKing = if (color == PieceColor.WHITE) state.castling.whiteKingside else state.castling.blackKingside
    val canQueen = if (color == PieceColor.WHITE) state.castling.whiteQueenside else state.castling.blackQueenside

    if (canKing) {
      val f = Square.of(homeRow, 5)
      val g = Square.of(homeRow, 6)
      val h = Square.of(homeRow, 7)
      val rook = state.pieces[h.index]
      if (rook != null && rook.type == PieceType.ROOK && rook.color == color &&
        state.pieces[f.index] == null && state.pieces[g.index] == null &&
        !isSquareAttacked(state.pieces, f, enemy) && !isSquareAttacked(state.pieces, g, enemy)
      ) {
        out.add(ChessMove(from, g, isCastleKingside = true))
      }
    }

    if (canQueen) {
      val d = Square.of(homeRow, 3)
      val c = Square.of(homeRow, 2)
      val b = Square.of(homeRow, 1)
      val a = Square.of(homeRow, 0)
      val rook = state.pieces[a.index]
      if (rook != null && rook.type == PieceType.ROOK && rook.color == color &&
        state.pieces[d.index] == null && state.pieces[c.index] == null && state.pieces[b.index] == null &&
        !isSquareAttacked(state.pieces, d, enemy) && !isSquareAttacked(state.pieces, c, enemy)
      ) {
        out.add(ChessMove(from, c, isCastleQueenside = true))
      }
    }
  }

  fun applyMoveUnchecked(state: ChessBoardState, move: ChessMove): ChessBoardState {
    val nextPieces = state.pieces.toMutableList()
    val movingPiece = nextPieces[move.from.index] ?: return state
    val capturedPiece = nextPieces[move.to.index]

    nextPieces[move.from.index] = null

    if (move.isEnPassant) {
      val capturedPawnRow = move.from.row
      val capturedPawnSq = Square.of(capturedPawnRow, move.to.col)
      nextPieces[capturedPawnSq.index] = null
    }

    if (move.isCastleKingside) {
      val row = move.from.row
      val rookFrom = Square.of(row, 7)
      val rookTo = Square.of(row, 5)
      nextPieces[rookTo.index] = nextPieces[rookFrom.index]
      nextPieces[rookFrom.index] = null
    } else if (move.isCastleQueenside) {
      val row = move.from.row
      val rookFrom = Square.of(row, 0)
      val rookTo = Square.of(row, 3)
      nextPieces[rookTo.index] = nextPieces[rookFrom.index]
      nextPieces[rookFrom.index] = null
    }

    val placedPiece = if (move.promotion != null) Piece(move.promotion, movingPiece.color) else movingPiece
    nextPieces[move.to.index] = placedPiece

    // Update castling rights
    var wk = state.castling.whiteKingside
    var wq = state.castling.whiteQueenside
    var bk = state.castling.blackKingside
    var bq = state.castling.blackQueenside

    if (movingPiece.type == PieceType.KING) {
      if (movingPiece.color == PieceColor.WHITE) {
        wk = false
        wq = false
      } else {
        bk = false
        bq = false
      }
    }
    if (move.from.index == 63 || move.to.index == 63) wk = false
    if (move.from.index == 56 || move.to.index == 56) wq = false
    if (move.from.index == 7 || move.to.index == 7) bk = false
    if (move.from.index == 0 || move.to.index == 0) bq = false

    // Update en passant square
    val nextEp = if (movingPiece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
      Square.of((move.from.row + move.to.row) / 2, move.from.col)
    } else {
      Square.INVALID
    }

    val nextHalfMove = if (movingPiece.type == PieceType.PAWN || capturedPiece != null || move.isEnPassant) {
      0
    } else {
      state.halfMoveClock + 1
    }
    val nextFullMove = if (state.turn == PieceColor.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber

    return ChessBoardState(
      pieces = nextPieces,
      turn = state.turn.opposite,
      castling = CastlingRights(wk, wq, bk, bq),
      enPassant = nextEp,
      halfMoveClock = nextHalfMove,
      fullMoveNumber = nextFullMove,
    )
  }

  /** Computes Standard Algebraic Notation for a legal move before applying it. */
  fun toSan(state: ChessBoardState, move: ChessMove, legalMoves: List<ChessMove> = generateLegalMoves(state)): String {
    val piece = state.pieceAt(move.from) ?: return move.toUci()
    val nextState = applyMoveUnchecked(state, move)
    val nextLegal = generateLegalMoves(nextState)
    val givesCheck = isInCheck(nextState, nextState.turn)
    val givesMate = givesCheck && nextLegal.isEmpty()

    val base = when {
      move.isCastleKingside -> "O-O"
      move.isCastleQueenside -> "O-O-O"
      piece.type == PieceType.PAWN -> {
        val isCapture = state.pieceAt(move.to) != null || move.isEnPassant
        buildString {
          if (isCapture) {
            append('a' + move.from.col)
            append('x')
          }
          append(move.to.toAlgebraic())
          move.promotion?.let {
            append('=')
            append(it.sanChar)
          }
        }
      }
      else -> {
        val isCapture = state.pieceAt(move.to) != null
        val ambiguous = legalMoves.filter {
          it.from != move.from && it.to == move.to && state.pieceAt(it.from)?.type == piece.type
        }
        val disambiguation = when {
          ambiguous.isEmpty() -> ""
          ambiguous.none { it.from.col == move.from.col } -> ('a' + move.from.col).toString()
          ambiguous.none { it.from.row == move.from.row } -> (8 - move.from.row).toString()
          else -> move.from.toAlgebraic()
        }
        buildString {
          append(piece.type.sanChar)
          append(disambiguation)
          if (isCapture) append('x')
          append(move.to.toAlgebraic())
        }
      }
    }

    return when {
      givesMate -> "$base#"
      givesCheck -> "$base+"
      else -> base
    }
  }

  fun evaluateOutcome(
    state: ChessBoardState,
    positionCounts: Map<String, Int> = emptyMap(),
    legalMoves: List<ChessMove> = generateLegalMoves(state),
  ): Pair<GameStatus, GameEndReason> {
    if (legalMoves.isEmpty()) {
      return if (isInCheck(state, state.turn)) {
        val winner = if (state.turn == PieceColor.WHITE) GameStatus.BLACK_WINS else GameStatus.WHITE_WINS
        winner to GameEndReason.CHECKMATE
      } else {
        GameStatus.DRAW to GameEndReason.STALEMATE
      }
    }
    if (isInsufficientMaterial(state)) {
      return GameStatus.DRAW to GameEndReason.INSUFFICIENT_MATERIAL
    }
    if (state.halfMoveClock >= 100) {
      return GameStatus.DRAW to GameEndReason.FIFTY_MOVE_RULE
    }
    val key = state.positionKey()
    if ((positionCounts[key] ?: 0) >= 3) {
      return GameStatus.DRAW to GameEndReason.THREEFOLD_REPETITION
    }
    return GameStatus.IN_PROGRESS to GameEndReason.NONE
  }

  fun isInsufficientMaterial(state: ChessBoardState): Boolean {
    val nonKings = mutableListOf<Pair<Square, Piece>>()
    for (i in 0 until 64) {
      val p = state.pieces[i] ?: continue
      if (p.type != PieceType.KING) nonKings.add(Square(i) to p)
    }
    if (nonKings.isEmpty()) return true
    if (nonKings.size == 1) {
      val type = nonKings[0].second.type
      return type == PieceType.BISHOP || type == PieceType.KNIGHT
    }
    if (nonKings.size == 2) {
      val (sq1, p1) = nonKings[0]
      val (sq2, p2) = nonKings[1]
      if (p1.type == PieceType.BISHOP && p2.type == PieceType.BISHOP && p1.color != p2.color) {
        val sameColor = ((sq1.row + sq1.col) and 1) == ((sq2.row + sq2.col) and 1)
        if (sameColor) return true
      }
    }
    return false
  }
}
