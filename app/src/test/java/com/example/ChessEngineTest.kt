package com.example

import com.example.chess.AiDifficulty
import com.example.chess.ChessAi
import com.example.chess.ChessBoardState
import com.example.chess.ChessEngine
import com.example.chess.GameEndReason
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

  @Test
  fun startingPosition_hasTwentyLegalMoves() {
    val state = ChessBoardState.initial()
    val moves = ChessEngine.generateLegalMoves(state)
    assertEquals(20, moves.size)
  }

  @Test
  fun foolsMate_detectsCheckmateAndSan() {
    var state = ChessBoardState.initial()
    val sequence = listOf("f2f3", "e7e5", "g2g4", "d8h4")
    var lastSan = ""
    for (uci in sequence) {
      val from = Square.fromAlgebraic(uci.substring(0, 2))
      val to = Square.fromAlgebraic(uci.substring(2, 4))
      val move = ChessEngine.findLegalMove(state, from, to)
      assertNotNull("Expected legal move $uci", move)
      lastSan = ChessEngine.toSan(state, move!!)
      state = ChessEngine.applyMoveUnchecked(state, move)
    }
    assertEquals("Qh4#", lastSan)
    val (status, reason) = ChessEngine.evaluateOutcome(state)
    assertEquals(GameStatus.BLACK_WINS, status)
    assertEquals(GameEndReason.CHECKMATE, reason)
  }

  @Test
  fun stalemate_detectedProperly() {
    val state = ChessBoardState.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
    val (status, reason) = ChessEngine.evaluateOutcome(state)
    assertEquals(GameStatus.DRAW, status)
    assertEquals(GameEndReason.STALEMATE, reason)
  }

  @Test
  fun enPassant_isLegalAndRemovesCapturedPawn() {
    var state = ChessBoardState.fromFen("rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 2")
    val move = ChessEngine.findLegalMove(
      state,
      Square.fromAlgebraic("e5"),
      Square.fromAlgebraic("d6"),
    )
    assertNotNull(move)
    assertTrue(move!!.isEnPassant)
    state = ChessEngine.applyMoveUnchecked(state, move)
    assertEquals(null, state.pieceAt(Square.fromAlgebraic("d5")))
    assertEquals(PieceType.PAWN, state.pieceAt(Square.fromAlgebraic("d6"))?.type)
  }

  @Test
  fun castling_allowedWhenClearAndSafe() {
    val state = ChessBoardState.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
    val kingMoves = ChessEngine.legalMovesFrom(state, Square.fromAlgebraic("e1"))
    assertTrue(kingMoves.any { it.isCastleKingside && it.to == Square.fromAlgebraic("g1") })
    assertTrue(kingMoves.any { it.isCastleQueenside && it.to == Square.fromAlgebraic("c1") })
  }

  @Test
  fun castling_blockedWhenPassingThroughCheck() {
    val state = ChessBoardState.fromFen("4k2r/8/8/8/8/8/5r2/4K2R w Kk - 0 1")
    val kingMoves = ChessEngine.legalMovesFrom(state, Square.fromAlgebraic("e1"))
    assertFalse(kingMoves.any { it.isCastleKingside })
  }

  @Test
  fun promotion_generatesAllFourChoices() {
    val state = ChessBoardState.fromFen("8/4P3/8/8/8/8/6k1/4K3 w - - 0 1")
    val moves = ChessEngine.legalMovesFrom(state, Square.fromAlgebraic("e7"))
      .filter { it.to == Square.fromAlgebraic("e8") }
    assertEquals(4, moves.size)
    assertTrue(moves.any { it.promotion == PieceType.QUEEN })
    assertTrue(moves.any { it.promotion == PieceType.ROOK })
    assertTrue(moves.any { it.promotion == PieceType.BISHOP })
    assertTrue(moves.any { it.promotion == PieceType.KNIGHT })
  }

  @Test
  fun insufficientMaterial_detected() {
    assertTrue(ChessEngine.isInsufficientMaterial(ChessBoardState.fromFen("8/8/4k3/8/8/8/4K3/8 w - - 0 1")))
    assertTrue(ChessEngine.isInsufficientMaterial(ChessBoardState.fromFen("8/8/4k3/8/3N4/8/4K3/8 w - - 0 1")))
    assertTrue(ChessEngine.isInsufficientMaterial(ChessBoardState.fromFen("8/8/4k3/8/3B4/8/4K3/8 w - - 0 1")))
    assertFalse(ChessEngine.isInsufficientMaterial(ChessBoardState.fromFen("8/8/4k3/8/3Q4/8/4K3/8 w - - 0 1")))
  }

  @Test
  fun fen_roundTripPreservesState() {
    val fen = "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3"
    val state = ChessBoardState.fromFen(fen)
    assertEquals(fen, state.toFen())
  }

  @Test
  fun ai_findsMateInOne() {
    val state = ChessBoardState.fromFen("6k1/5ppp/8/8/8/8/5PPP/4R1K1 w - - 0 1")
    val best = ChessAi.findBestMove(state, AiDifficulty.CLUB)
    assertNotNull(best)
    val after = ChessEngine.applyMoveUnchecked(state, best!!)
    assertEquals(GameStatus.WHITE_WINS, ChessEngine.evaluateOutcome(after).first)
    assertEquals(PieceColor.BLACK, after.turn)
  }

  @Test
  fun ai_returnsLegalMoveAcrossAllDifficulties() {
    val state = ChessBoardState.fromFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")
    val legal = ChessEngine.generateLegalMoves(state)
    for (diff in AiDifficulty.entries) {
      val move = ChessAi.findBestMove(state, diff)
      assertNotNull("Null move for $diff", move)
      assertTrue("Illegal move for $diff: $move", move in legal)
    }
  }
}
