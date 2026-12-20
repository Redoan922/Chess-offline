package com.example.chess

import kotlin.math.max
import kotlin.random.Random

/**
 * Fast, offline chess AI using negamax alpha-beta search, quiescence search,
 * MVV-LVA move ordering, tapered piece-square tables, and a compact opening book.
 */
object ChessAi {

  private const val MATE_SCORE = 30_000
  private const val INF = 32_000

  private const val EMPTY = 0
  private const val W_PAWN = 1
  private const val W_KNIGHT = 2
  private const val W_BISHOP = 3
  private const val W_ROOK = 4
  private const val W_QUEEN = 5
  private const val W_KING = 6
  private const val B_PAWN = 9
  private const val B_KNIGHT = 10
  private const val B_BISHOP = 11
  private const val B_ROOK = 12
  private const val B_QUEEN = 13
  private const val B_KING = 14

  private fun pieceTypeOf(code: Int): Int = code and 7
  private fun isBlack(code: Int): Boolean = (code and 8) != 0
  private fun isWhite(code: Int): Boolean = code != 0 && (code and 8) == 0

  private val PIECE_VALUES = intArrayOf(0, 100, 320, 330, 500, 900, 20_000)

  // Piece-square tables from White's perspective (index 0 = a8, index 63 = h1)
  private val PST_PAWN = intArrayOf(
    0, 0, 0, 0, 0, 0, 0, 0,
    50, 50, 50, 50, 50, 50, 50, 50,
    10, 10, 20, 30, 30, 20, 10, 10,
    5, 5, 10, 27, 27, 10, 5, 5,
    0, 0, 0, 24, 24, 0, 0, 0,
    5, -5, -10, 0, 0, -10, -5, 5,
    5, 10, 10, -22, -22, 10, 10, 5,
    0, 0, 0, 0, 0, 0, 0, 0,
  )

  private val PST_KNIGHT = intArrayOf(
    -50, -40, -30, -30, -30, -30, -40, -50,
    -40, -20, 0, 0, 0, 0, -20, -40,
    -30, 0, 10, 15, 15, 10, 0, -30,
    -30, 5, 15, 22, 22, 15, 5, -30,
    -30, 0, 15, 22, 22, 15, 0, -30,
    -30, 5, 10, 15, 15, 10, 5, -30,
    -40, -20, 0, 5, 5, 0, -20, -40,
    -50, -40, -30, -30, -30, -30, -40, -50,
  )

  private val PST_BISHOP = intArrayOf(
    -20, -10, -10, -10, -10, -10, -10, -20,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -10, 0, 5, 10, 10, 5, 0, -10,
    -10, 5, 5, 10, 10, 5, 5, -10,
    -10, 0, 10, 12, 12, 10, 0, -10,
    -10, 10, 10, 10, 10, 10, 10, -10,
    -10, 8, 0, 0, 0, 0, 8, -10,
    -20, -10, -10, -10, -10, -10, -10, -20,
  )

  private val PST_ROOK = intArrayOf(
    0, 0, 0, 0, 0, 0, 0, 0,
    5, 10, 10, 10, 10, 10, 10, 5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    0, 0, 0, 6, 6, 0, 0, 0,
  )

  private val PST_QUEEN = intArrayOf(
    -20, -10, -10, -5, -5, -10, -10, -20,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -10, 0, 5, 5, 5, 5, 0, -10,
    -5, 0, 5, 5, 5, 5, 0, -5,
    0, 0, 5, 5, 5, 5, 0, -5,
    -10, 5, 5, 5, 5, 5, 0, -10,
    -10, 0, 5, 0, 0, 0, 0, -10,
    -20, -10, -10, -5, -5, -10, -10, -20,
  )

  private val PST_KING_MID = intArrayOf(
    -30, -40, -40, -50, -50, -40, -40, -30,
    -30, -40, -40, -50, -50, -40, -40, -30,
    -30, -40, -40, -50, -50, -40, -40, -30,
    -30, -40, -40, -50, -50, -40, -40, -30,
    -20, -30, -30, -40, -40, -30, -30, -20,
    -10, -20, -20, -20, -20, -20, -20, -10,
    20, 20, 0, 0, 0, 0, 20, 20,
    20, 32, 10, 0, 0, 10, 32, 20,
  )

  private val PST_KING_END = intArrayOf(
    -50, -40, -30, -20, -20, -30, -40, -50,
    -30, -20, -10, 0, 0, -10, -20, -30,
    -30, -10, 20, 30, 30, 20, -10, -30,
    -30, -10, 30, 40, 40, 30, -10, -30,
    -30, -10, 30, 40, 40, 30, -10, -30,
    -30, -10, 20, 30, 30, 20, -10, -30,
    -30, -30, 0, 0, 0, 0, -30, -30,
    -50, -30, -30, -30, -30, -30, -30, -50,
  )

  // Compact opening book keyed by move sequence (space-separated UCI)
  private val OPENING_BOOK: Map<String, List<String>> = mapOf(
    "" to listOf("e2e4", "d2d4", "c2c4", "g1f3"),
    "e2e4" to listOf("e7e5", "c7c5", "e7e6", "c7c6"),
    "d2d4" to listOf("d7d5", "g8f6", "e7e6"),
    "c2c4" to listOf("e7e5", "g8f6", "c7c5"),
    "g1f3" to listOf("d7d5", "g8f6", "c7c5"),
    "e2e4 e7e5" to listOf("g1f3", "b1c3", "f1c4"),
    "e2e4 e7e5 g1f3" to listOf("b8c6", "g8f6"),
    "e2e4 e7e5 g1f3 b8c6" to listOf("f1b5", "f1c4", "d2d4"),
    "e2e4 c7c5" to listOf("g1f3", "b1c3"),
    "e2e4 c7c5 g1f3" to listOf("d7d6", "b8c6", "e7e6"),
    "d2d4 d7d5" to listOf("c2c4", "g1f3"),
    "d2d4 d7d5 c2c4" to listOf("e7e6", "c7c6", "d5c4"),
    "d2d4 g8f6" to listOf("c2c4", "g1f3"),
    "d2d4 g8f6 c2c4" to listOf("e7e6", "g7g6"),
  )

  fun findBestMove(
    state: ChessBoardState,
    difficulty: AiDifficulty,
    playedUciHistory: List<String> = emptyList(),
  ): ChessMove? {
    val legalMoves = ChessEngine.generateLegalMoves(state)
    if (legalMoves.isEmpty()) return null
    if (legalMoves.size == 1) return legalMoves[0]

    // Opening book lookup for natural variety (skip occasionally on Beginner)
    if (playedUciHistory.size <= 4 && difficulty != AiDifficulty.BEGINNER) {
      val key = playedUciHistory.joinToString(" ")
      val bookOptions = OPENING_BOOK[key]
      if (!bookOptions.isNullOrEmpty()) {
        val candidate = bookOptions.random()
        val match = legalMoves.firstOrNull { it.toUci() == candidate }
        if (match != null) return match
      }
    }

    val engine = FastBoard.fromState(state)
    val rng = Random(System.currentTimeMillis() xor state.fullMoveNumber.toLong())

    return when (difficulty) {
      AiDifficulty.BEGINNER -> {
        val scored = scoreRootMoves(engine, legalMoves, depth = 1, useQuiescence = false)
        // Pick from top 4 moves with bias toward better moves
        val pool = scored.sortedByDescending { it.second }.take(minOf(4, scored.size))
        if (rng.nextFloat() < 0.45f) pool.random(rng).first else pool.first().first
      }
      AiDifficulty.CASUAL -> {
        val scored = scoreRootMoves(engine, legalMoves, depth = 2, useQuiescence = false)
        val bestScore = scored.maxOf { it.second }
        val close = scored.filter { it.second >= bestScore - 35 }
        close.random(rng).first
      }
      AiDifficulty.CLUB -> {
        val scored = scoreRootMoves(engine, legalMoves, depth = 3, useQuiescence = true)
        scored.maxByOrNull { it.second }?.first ?: legalMoves.first()
      }
      AiDifficulty.MASTER -> {
        val deadline = System.currentTimeMillis() + 1400L
        var bestMove = legalMoves.first()
        var ordered = legalMoves
        for (depth in 1..4) {
          if (depth >= 3 && System.currentTimeMillis() >= deadline) break
          val scored = scoreRootMoves(
            board = engine,
            moves = ordered,
            depth = depth,
            useQuiescence = true,
            deadline = if (depth >= 4) deadline else Long.MAX_VALUE,
          )
          if (scored.isNotEmpty()) {
            val sorted = scored.sortedByDescending { it.second }
            bestMove = sorted.first().first
            ordered = sorted.map { it.first }
          }
        }
        bestMove
      }
    }
  }

  private fun scoreRootMoves(
    board: FastBoard,
    moves: List<ChessMove>,
    depth: Int,
    useQuiescence: Boolean,
    deadline: Long = Long.MAX_VALUE,
  ): List<Pair<ChessMove, Int>> {
    val results = ArrayList<Pair<ChessMove, Int>>(moves.size)
    var alpha = -INF
    val beta = INF

    for (move in moves) {
      if (System.currentTimeMillis() >= deadline && results.isNotEmpty()) break
      val packed = packMove(move, board)
      val undo = board.makeMove(packed)
      val score = -negamax(
        board = board,
        depth = depth - 1,
        alphaInit = -beta,
        beta = -alpha,
        ply = 1,
        useQuiescence = useQuiescence,
        deadline = deadline,
      )
      board.unmakeMove(packed, undo)
      results.add(move to score)
      if (score > alpha) {
        // Keep a tiny window slack for non-master so root scoring stays comparable
        if (depth >= 3) alpha = max(alpha, score - 1)
      }
    }
    return results
  }

  private fun negamax(
    board: FastBoard,
    depth: Int,
    alphaInit: Int,
    beta: Int,
    ply: Int,
    useQuiescence: Boolean,
    deadline: Long,
  ): Int {
    if (System.currentTimeMillis() >= deadline) {
      return board.evaluate()
    }
    if (depth <= 0) {
      return if (useQuiescence) quiescence(board, alphaInit, beta, 0, deadline) else board.evaluate()
    }

    var alpha = alphaInit
    val moves = board.generateLegalMovesPacked()
    if (moves.isEmpty()) {
      return if (board.isSideToMoveInCheck()) -MATE_SCORE + ply else 0
    }

    sortMoves(board, moves)

    for (m in moves) {
      val undo = board.makeMove(m)
      val score = -negamax(board, depth - 1, -beta, -alpha, ply + 1, useQuiescence, deadline)
      board.unmakeMove(m, undo)
      if (score >= beta) return beta
      if (score > alpha) alpha = score
    }
    return alpha
  }

  private fun quiescence(
    board: FastBoard,
    alphaInit: Int,
    beta: Int,
    qDepth: Int,
    deadline: Long,
  ): Int {
    val standPat = board.evaluate()
    if (qDepth >= 4 || System.currentTimeMillis() >= deadline) return standPat
    var alpha = alphaInit
    if (standPat >= beta) return beta
    if (standPat > alpha) alpha = standPat

    val captures = board.generateLegalCapturesPacked()
    sortMoves(board, captures)
    for (m in captures) {
      val undo = board.makeMove(m)
      val score = -quiescence(board, -beta, -alpha, qDepth + 1, deadline)
      board.unmakeMove(m, undo)
      if (score >= beta) return beta
      if (score > alpha) alpha = score
    }
    return alpha
  }

  private fun sortMoves(board: FastBoard, moves: IntArray) {
    // Insertion sort (very fast for typical 20-45 moves)
    for (i in 1 until moves.size) {
      val key = moves[i]
      val keyScore = moveOrderScore(board, key)
      var j = i - 1
      while (j >= 0 && moveOrderScore(board, moves[j]) < keyScore) {
        moves[j + 1] = moves[j]
        j--
      }
      moves[j + 1] = key
    }
  }

  private fun moveOrderScore(board: FastBoard, m: Int): Int {
    val from = m and 63
    val to = (m shr 6) and 63
    val promo = (m shr 12) and 7
    val flags = (m shr 15) and 7
    val attacker = pieceTypeOf(board.sq[from])
    val victim = if (flags == FLAG_EP) 1 else pieceTypeOf(board.sq[to])
    var score = 0
    if (victim != 0) score += 10 * PIECE_VALUES[victim] - PIECE_VALUES[attacker]
    if (promo != 0) score += 800 + PIECE_VALUES[promo]
    if (flags == FLAG_CASTLE_K || flags == FLAG_CASTLE_Q) score += 60
    return score
  }

  private const val FLAG_NONE = 0
  private const val FLAG_EP = 1
  private const val FLAG_CASTLE_K = 2
  private const val FLAG_CASTLE_Q = 3

  private fun packMove(move: ChessMove, board: FastBoard): Int {
    val promo = when (move.promotion) {
      PieceType.KNIGHT -> 2
      PieceType.BISHOP -> 3
      PieceType.ROOK -> 4
      PieceType.QUEEN -> 5
      else -> 0
    }
    val flags = when {
      move.isEnPassant -> FLAG_EP
      move.isCastleKingside -> FLAG_CASTLE_K
      move.isCastleQueenside -> FLAG_CASTLE_Q
      else -> FLAG_NONE
    }
    return move.from.index or (move.to.index shl 6) or (promo shl 12) or (flags shl 15)
  }

  private class Undo(
    val captured: Int,
    val castling: Int,
    val epSquare: Int,
  )

  private class FastBoard(
    val sq: IntArray,
    var whiteToMove: Boolean,
    var castling: Int, // bits: 1=WK, 2=WQ, 4=BK, 8=BQ
    var epSquare: Int, // -1 if none
  ) {
    fun makeMove(m: Int): Undo {
      val from = m and 63
      val to = (m shr 6) and 63
      val promo = (m shr 12) and 7
      val flags = (m shr 15) and 7
      val moving = sq[from]
      val captured = sq[to]
      val prevCastling = castling
      val prevEp = epSquare

      sq[from] = EMPTY
      if (flags == FLAG_EP) {
        val capSq = (from and 56) or (to and 7)
        val epCap = sq[capSq]
        sq[capSq] = EMPTY
        sq[to] = moving
        updateRightsAndEp(from, to, moving)
        whiteToMove = !whiteToMove
        return Undo(epCap, prevCastling, prevEp)
      }

      if (flags == FLAG_CASTLE_K) {
        val row = from and 56
        sq[row + 5] = sq[row + 7]
        sq[row + 7] = EMPTY
      } else if (flags == FLAG_CASTLE_Q) {
        val row = from and 56
        sq[row + 3] = sq[row]
        sq[row] = EMPTY
      }

      sq[to] = if (promo != 0) (if (isBlack(moving)) promo or 8 else promo) else moving
      updateRightsAndEp(from, to, moving)
      whiteToMove = !whiteToMove
      return Undo(captured, prevCastling, prevEp)
    }

    private fun updateRightsAndEp(from: Int, to: Int, moving: Int) {
      val pt = pieceTypeOf(moving)
      if (pt == 6) {
        castling = if (isWhite(moving)) castling and 0b1100 else castling and 0b0011
      }
      if (from == 63 || to == 63) castling = castling and 0b1110
      if (from == 56 || to == 56) castling = castling and 0b1101
      if (from == 7 || to == 7) castling = castling and 0b1011
      if (from == 0 || to == 0) castling = castling and 0b0111

      epSquare = if (pt == 1) {
        val fr = from shr 3
        val tr = to shr 3
        if (tr - fr == 2) ((fr + 1) shl 3) or (from and 7)
        else if (fr - tr == 2) ((fr - 1) shl 3) or (from and 7)
        else -1
      } else {
        -1
      }
    }

    fun unmakeMove(m: Int, undo: Undo) {
      whiteToMove = !whiteToMove
      val from = m and 63
      val to = (m shr 6) and 63
      val promo = (m shr 12) and 7
      val flags = (m shr 15) and 7
      val colorBit = if (whiteToMove) 0 else 8
      val movedPiece = if (promo != 0) 1 or colorBit else sq[to]

      sq[from] = movedPiece
      if (flags == FLAG_EP) {
        sq[to] = EMPTY
        val capSq = (from and 56) or (to and 7)
        sq[capSq] = undo.captured
      } else {
        sq[to] = undo.captured
      }
      if (flags == FLAG_CASTLE_K) {
        val row = from and 56
        sq[row + 7] = sq[row + 5]
        sq[row + 5] = EMPTY
      } else if (flags == FLAG_CASTLE_Q) {
        val row = from and 56
        sq[row] = sq[row + 3]
        sq[row + 3] = EMPTY
      }
      castling = undo.castling
      epSquare = undo.epSquare
    }

    fun evaluate(): Int {
      var nonPawnMaterial = 0
      var scoreWhite = 0
      var scoreBlack = 0
      var wKingIdx = -1
      var bKingIdx = -1

      for (i in 0 until 64) {
        val p = sq[i]
        if (p == EMPTY) continue
        val pt = pieceTypeOf(p)
        val white = isWhite(p)
        val tblIdx = if (white) i else (i xor 56)

        val base = PIECE_VALUES[pt]
        val pos = when (pt) {
          1 -> PST_PAWN[tblIdx]
          2 -> { nonPawnMaterial += 3; PST_KNIGHT[tblIdx] }
          3 -> { nonPawnMaterial += 3; PST_BISHOP[tblIdx] }
          4 -> { nonPawnMaterial += 5; PST_ROOK[tblIdx] }
          5 -> { nonPawnMaterial += 9; PST_QUEEN[tblIdx] }
          6 -> {
            if (white) wKingIdx = i else bKingIdx = i
            0
          }
          else -> 0
        }
        if (white) scoreWhite += base + pos else scoreBlack += base + pos
      }

      val isEndgame = nonPawnMaterial <= 14
      if (wKingIdx != -1) {
        scoreWhite += if (isEndgame) PST_KING_END[wKingIdx] else PST_KING_MID[wKingIdx]
      }
      if (bKingIdx != -1) {
        val idx = bKingIdx xor 56
        scoreBlack += if (isEndgame) PST_KING_END[idx] else PST_KING_MID[idx]
      }

      val diff = scoreWhite - scoreBlack
      return if (whiteToMove) diff else -diff
    }

    fun isSideToMoveInCheck(): Boolean {
      val kingCode = if (whiteToMove) W_KING else B_KING
      var kIdx = -1
      for (i in 0 until 64) {
        if (sq[i] == kingCode) { kIdx = i; break }
      }
      if (kIdx == -1) return false
      return isAttacked(kIdx, byWhite = !whiteToMove)
    }

    private fun isAttacked(target: Int, byWhite: Boolean): Boolean {
      val r = target shr 3
      val c = target and 7
      val colorBit = if (byWhite) 0 else 8

      // Pawns
      val pr = if (byWhite) r + 1 else r - 1
      if (pr in 0..7) {
        val pawn = 1 or colorBit
        if (c > 0 && sq[(pr shl 3) or (c - 1)] == pawn) return true
        if (c < 7 && sq[(pr shl 3) or (c + 1)] == pawn) return true
      }

      // Knights
      val knight = 2 or colorBit
      for (i in 0 until 8) {
        val nr = r + KN_DR[i]
        val nc = c + KN_DC[i]
        if (nr in 0..7 && nc in 0..7 && sq[(nr shl 3) or nc] == knight) return true
      }

      // King
      val king = 6 or colorBit
      for (i in 0 until 8) {
        val nr = r + KG_DR[i]
        val nc = c + KG_DC[i]
        if (nr in 0..7 && nc in 0..7 && sq[(nr shl 3) or nc] == king) return true
      }

      // Diagonals
      val bishop = 3 or colorBit
      val queen = 5 or colorBit
      for (i in 0 until 4) {
        val dr = B_DR[i]
        val dc = B_DC[i]
        var nr = r + dr
        var nc = c + dc
        while (nr in 0..7 && nc in 0..7) {
          val p = sq[(nr shl 3) or nc]
          if (p != EMPTY) {
            if (p == bishop || p == queen) return true
            break
          }
          nr += dr
          nc += dc
        }
      }

      // Straights
      val rook = 4 or colorBit
      for (i in 0 until 4) {
        val dr = R_DR[i]
        val dc = R_DC[i]
        var nr = r + dr
        var nc = c + dc
        while (nr in 0..7 && nc in 0..7) {
          val p = sq[(nr shl 3) or nc]
          if (p != EMPTY) {
            if (p == rook || p == queen) return true
            break
          }
          nr += dr
          nc += dc
        }
      }
      return false
    }

    fun generateLegalMovesPacked(): IntArray {
      val list = IntArray(128)
      var count = 0
      val white = whiteToMove

      for (from in 0 until 64) {
        val p = sq[from]
        if (p == EMPTY || isWhite(p) != white) continue
        val r = from shr 3
        val c = from and 7
        when (pieceTypeOf(p)) {
          1 -> count = addPawns(from, r, c, white, false, list, count)
          2 -> {
            for (i in 0 until 8) {
              val nr = r + KN_DR[i]
              val nc = c + KN_DC[i]
              if (nr in 0..7 && nc in 0..7) {
                val to = (nr shl 3) or nc
                val t = sq[to]
                if (t == EMPTY || isWhite(t) != white) list[count++] = from or (to shl 6)
              }
            }
          }
          3 -> count = addSlides(from, r, c, white, B_DR, B_DC, false, list, count)
          4 -> count = addSlides(from, r, c, white, R_DR, R_DC, false, list, count)
          5 -> {
            count = addSlides(from, r, c, white, B_DR, B_DC, false, list, count)
            count = addSlides(from, r, c, white, R_DR, R_DC, false, list, count)
          }
          6 -> {
            for (i in 0 until 8) {
              val nr = r + KG_DR[i]
              val nc = c + KG_DC[i]
              if (nr in 0..7 && nc in 0..7) {
                val to = (nr shl 3) or nc
                val t = sq[to]
                if (t == EMPTY || isWhite(t) != white) list[count++] = from or (to shl 6)
              }
            }
            count = addCastles(from, white, list, count)
          }
        }
      }

      val legal = IntArray(count)
      var lCount = 0
      for (i in 0 until count) {
        val m = list[i]
        val undo = makeMove(m)
        val enemyInCheck = isAttacked(findKing(!whiteToMove), byWhite = whiteToMove)
        unmakeMove(m, undo)
        if (!enemyInCheck) legal[lCount++] = m
      }
      return legal.copyOf(lCount)
    }

    fun generateLegalCapturesPacked(): IntArray {
      val list = IntArray(64)
      var count = 0
      val white = whiteToMove

      for (from in 0 until 64) {
        val p = sq[from]
        if (p == EMPTY || isWhite(p) != white) continue
        val r = from shr 3
        val c = from and 7
        when (pieceTypeOf(p)) {
          1 -> count = addPawns(from, r, c, white, true, list, count)
          2 -> {
            for (i in 0 until 8) {
              val nr = r + KN_DR[i]
              val nc = c + KN_DC[i]
              if (nr in 0..7 && nc in 0..7) {
                val to = (nr shl 3) or nc
                val t = sq[to]
                if (t != EMPTY && isWhite(t) != white) list[count++] = from or (to shl 6)
              }
            }
          }
          3 -> count = addSlides(from, r, c, white, B_DR, B_DC, true, list, count)
          4 -> count = addSlides(from, r, c, white, R_DR, R_DC, true, list, count)
          5 -> {
            count = addSlides(from, r, c, white, B_DR, B_DC, true, list, count)
            count = addSlides(from, r, c, white, R_DR, R_DC, true, list, count)
          }
          6 -> {
            for (i in 0 until 8) {
              val nr = r + KG_DR[i]
              val nc = c + KG_DC[i]
              if (nr in 0..7 && nc in 0..7) {
                val to = (nr shl 3) or nc
                val t = sq[to]
                if (t != EMPTY && isWhite(t) != white) list[count++] = from or (to shl 6)
              }
            }
          }
        }
      }

      val legal = IntArray(count)
      var lCount = 0
      for (i in 0 until count) {
        val m = list[i]
        val undo = makeMove(m)
        val kingAttacked = isAttacked(findKing(!whiteToMove), byWhite = whiteToMove)
        unmakeMove(m, undo)
        if (!kingAttacked) legal[lCount++] = m
      }
      return legal.copyOf(lCount)
    }

    private fun findKing(white: Boolean): Int {
      val code = if (white) W_KING else B_KING
      for (i in 0 until 64) if (sq[i] == code) return i
      return 0
    }

    private fun addPawns(
      from: Int,
      r: Int,
      c: Int,
      white: Boolean,
      capturesOnly: Boolean,
      out: IntArray,
      startCount: Int,
    ): Int {
      var count = startCount
      val dir = if (white) -1 else 1
      val startRow = if (white) 6 else 1
      val promoRow = if (white) 0 else 7
      val nr = r + dir
      if (nr !in 0..7) return count

      if (!capturesOnly) {
        val oneTo = (nr shl 3) or c
        if (sq[oneTo] == EMPTY) {
          if (nr == promoRow) {
            out[count++] = from or (oneTo shl 6) or (5 shl 12)
            out[count++] = from or (oneTo shl 6) or (4 shl 12)
            out[count++] = from or (oneTo shl 6) or (3 shl 12)
            out[count++] = from or (oneTo shl 6) or (2 shl 12)
          } else {
            out[count++] = from or (oneTo shl 6)
            if (r == startRow) {
              val twoTo = ((r + 2 * dir) shl 3) or c
              if (sq[twoTo] == EMPTY) out[count++] = from or (twoTo shl 6)
            }
          }
        }
      }

      if (c > 0) {
        val to = (nr shl 3) or (c - 1)
        val t = sq[to]
        if (t != EMPTY && isWhite(t) != white) {
          if (nr == promoRow) {
            out[count++] = from or (to shl 6) or (5 shl 12)
            out[count++] = from or (to shl 6) or (4 shl 12)
            out[count++] = from or (to shl 6) or (3 shl 12)
            out[count++] = from or (to shl 6) or (2 shl 12)
          } else {
            out[count++] = from or (to shl 6)
          }
        } else if (to == epSquare) {
          out[count++] = from or (to shl 6) or (FLAG_EP shl 15)
        }
      }
      if (c < 7) {
        val to = (nr shl 3) or (c + 1)
        val t = sq[to]
        if (t != EMPTY && isWhite(t) != white) {
          if (nr == promoRow) {
            out[count++] = from or (to shl 6) or (5 shl 12)
            out[count++] = from or (to shl 6) or (4 shl 12)
            out[count++] = from or (to shl 6) or (3 shl 12)
            out[count++] = from or (to shl 6) or (2 shl 12)
          } else {
            out[count++] = from or (to shl 6)
          }
        } else if (to == epSquare) {
          out[count++] = from or (to shl 6) or (FLAG_EP shl 15)
        }
      }
      return count
    }

    private fun addSlides(
      from: Int,
      r: Int,
      c: Int,
      white: Boolean,
      drs: IntArray,
      dcs: IntArray,
      capturesOnly: Boolean,
      out: IntArray,
      startCount: Int,
    ): Int {
      var count = startCount
      for (i in 0 until 4) {
        val dr = drs[i]
        val dc = dcs[i]
        var nr = r + dr
        var nc = c + dc
        while (nr in 0..7 && nc in 0..7) {
          val to = (nr shl 3) or nc
          val t = sq[to]
          if (t == EMPTY) {
            if (!capturesOnly) out[count++] = from or (to shl 6)
          } else {
            if (isWhite(t) != white) out[count++] = from or (to shl 6)
            break
          }
          nr += dr
          nc += dc
        }
      }
      return count
    }

    private fun addCastles(from: Int, white: Boolean, out: IntArray, startCount: Int): Int {
      var count = startCount
      val row = if (white) 56 else 0
      if (from != row + 4) return count
      if (isAttacked(from, byWhite = !white)) return count
      val canK = if (white) (castling and 1) != 0 else (castling and 4) != 0
      val canQ = if (white) (castling and 2) != 0 else (castling and 8) != 0
      val rook = if (white) W_ROOK else B_ROOK

      if (canK && sq[row + 7] == rook && sq[row + 5] == EMPTY && sq[row + 6] == EMPTY &&
        !isAttacked(row + 5, !white) && !isAttacked(row + 6, !white)
      ) {
        out[count++] = from or ((row + 6) shl 6) or (FLAG_CASTLE_K shl 15)
      }
      if (canQ && sq[row] == rook && sq[row + 3] == EMPTY && sq[row + 2] == EMPTY && sq[row + 1] == EMPTY &&
        !isAttacked(row + 3, !white) && !isAttacked(row + 2, !white)
      ) {
        out[count++] = from or ((row + 2) shl 6) or (FLAG_CASTLE_Q shl 15)
      }
      return count
    }

    companion object {
      val KN_DR = intArrayOf(-2, -2, -1, -1, 1, 1, 2, 2)
      val KN_DC = intArrayOf(-1, 1, -2, 2, -2, 2, -1, 1)
      val KG_DR = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)
      val KG_DC = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
      val B_DR = intArrayOf(-1, -1, 1, 1)
      val B_DC = intArrayOf(-1, 1, -1, 1)
      val R_DR = intArrayOf(-1, 1, 0, 0)
      val R_DC = intArrayOf(0, 0, -1, 1)

      fun fromState(state: ChessBoardState): FastBoard {
        val arr = IntArray(64)
        for (i in 0 until 64) {
          val p = state.pieces[i] ?: continue
          val base = when (p.type) {
            PieceType.PAWN -> 1
            PieceType.KNIGHT -> 2
            PieceType.BISHOP -> 3
            PieceType.ROOK -> 4
            PieceType.QUEEN -> 5
            PieceType.KING -> 6
          }
          arr[i] = if (p.color == PieceColor.WHITE) base else base or 8
        }
        var castling = 0
        if (state.castling.whiteKingside) castling = castling or 1
        if (state.castling.whiteQueenside) castling = castling or 2
        if (state.castling.blackKingside) castling = castling or 4
        if (state.castling.blackQueenside) castling = castling or 8
        return FastBoard(arr, state.turn == PieceColor.WHITE, castling, state.enPassant.index)
      }
    }
  }
}
