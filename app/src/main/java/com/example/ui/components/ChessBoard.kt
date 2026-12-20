package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.chess.ChessBoardState
import com.example.chess.PieceColor
import com.example.chess.Square
import com.example.ui.theme.BoardPalette
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChessBoard(
  boardState: ChessBoardState,
  palette: BoardPalette,
  modifier: Modifier = Modifier,
  isFlipped: Boolean = false,
  interactive: Boolean = true,
  selectedSquare: Square = Square.INVALID,
  legalTargets: Set<Square> = emptySet(),
  lastMove: Pair<Square, Square>? = null,
  hintMove: Pair<Square, Square>? = null,
  inCheckSquare: Square = Square.INVALID,
  showLegalMoves: Boolean = true,
  showCoordinates: Boolean = true,
  highlightLastMove: Boolean = true,
  onSquareTap: (Square) -> Unit = {},
  onPieceDrag: (Square, Square) -> Unit = { _, _ -> },
) {
  var dragFrom by remember { mutableStateOf(Square.INVALID) }
  var dragOffset by remember { mutableStateOf(Offset.Zero) }
  var hoveredSquare by remember { mutableStateOf(Square.INVALID) }

  // Slide animation for the most recently moved piece (skipped if it just finished a drag)
  val slideProgress = remember { Animatable(1f) }
  var animatingLastMove by remember { mutableStateOf<Pair<Square, Square>?>(null) }
  var skipNextSlide by remember { mutableStateOf(false) }

  LaunchedEffect(lastMove) {
    if (lastMove != null && !skipNextSlide) {
      animatingLastMove = lastMove
      slideProgress.snapTo(0f)
      slideProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
      )
    }
    skipNextSlide = false
  }

  val frameShape = RoundedCornerShape(12.dp)
  val innerShape = RoundedCornerShape(6.dp)

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .shadow(elevation = 10.dp, shape = frameShape, clip = false)
      .clip(frameShape)
      .background(palette.border)
      .border(1.dp, Color.White.copy(alpha = 0.08f), frameShape)
      .padding(6.dp)
      .clip(innerShape)
      .testTag("chess_board"),
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .then(
          if (interactive) {
            Modifier
              .pointerInput(isFlipped) {
                detectTapGestures { offset ->
                  val sqSize = size.width / 8f
                  val sq = offsetToSquare(offset, sqSize, isFlipped)
                  if (sq.isValid) onSquareTap(sq)
                }
              }
              .pointerInput(isFlipped, boardState.turn) {
                detectDragGestures(
                  onDragStart = { start ->
                    val sqSize = size.width / 8f
                    val sq = offsetToSquare(start, sqSize, isFlipped)
                    val piece = boardState.pieceAt(sq)
                    if (sq.isValid && piece != null && piece.color == boardState.turn) {
                      dragFrom = sq
                      dragOffset = start
                      hoveredSquare = sq
                      onSquareTap(sq)
                    }
                  },
                  onDrag = { change, _ ->
                    if (dragFrom.isValid) {
                      change.consume()
                      dragOffset = change.position
                      val sqSize = size.width / 8f
                      hoveredSquare = offsetToSquare(change.position, sqSize, isFlipped)
                    }
                  },
                  onDragEnd = {
                    val from = dragFrom
                    val to = hoveredSquare
                    if (from.isValid && to.isValid && from != to) {
                      skipNextSlide = true
                      onPieceDrag(from, to)
                    }
                    dragFrom = Square.INVALID
                    hoveredSquare = Square.INVALID
                    dragOffset = Offset.Zero
                  },
                  onDragCancel = {
                    dragFrom = Square.INVALID
                    hoveredSquare = Square.INVALID
                    dragOffset = Offset.Zero
                  },
                )
              }
          } else {
            Modifier
          },
        ),
    ) {
      val sqSize = size.width / 8f

      // 1. Squares & highlights
      for (displayRow in 0..7) {
        for (displayCol in 0..7) {
          val boardRow = if (isFlipped) 7 - displayRow else displayRow
          val boardCol = if (isFlipped) 7 - displayCol else displayCol
          val sq = Square.of(boardRow, boardCol)
          val isLight = ((boardRow + boardCol) and 1) == 0

          var tileColor = if (isLight) palette.lightSquare else palette.darkSquare

          if (highlightLastMove && lastMove != null && (sq == lastMove.first || sq == lastMove.second)) {
            tileColor = if (isLight) palette.lastMoveLight else palette.lastMoveDark
          }
          if (hintMove != null && (sq == hintMove.first || sq == hintMove.second)) {
            tileColor = if (sq == hintMove.first) palette.hintFrom else palette.hintTo
          }
          if (sq == selectedSquare) {
            tileColor = palette.selectedSquare.copy(alpha = 0.88f)
          }

          val topLeft = Offset(displayCol * sqSize, displayRow * sqSize)
          drawRect(
            color = tileColor,
            topLeft = topLeft,
            size = Size(sqSize + 0.5f, sqSize + 0.5f),
          )

          // Hover ring during drag
          if (dragFrom.isValid && sq == hoveredSquare && sq != dragFrom) {
            drawRect(
              color = Color.White.copy(alpha = 0.45f),
              topLeft = topLeft,
              size = Size(sqSize, sqSize),
              style = Stroke(width = sqSize * 0.06f),
            )
          }

          // King in check radial glow
          if (sq == inCheckSquare) {
            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
            drawRect(
              brush = Brush.radialGradient(
                colors = listOf(
                  palette.checkGlow.copy(alpha = 0.92f),
                  palette.checkGlow.copy(alpha = 0.45f),
                  Color.Transparent,
                ),
                center = center,
                radius = sqSize * 0.62f,
              ),
              topLeft = topLeft,
              size = Size(sqSize, sqSize),
            )
          }
        }
      }

      // 2. Coordinates (ranks on left column, files on bottom row)
      if (showCoordinates) {
        val textPaint = android.graphics.Paint().apply {
          isAntiAlias = true
          textSize = sqSize * 0.21f
          typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        for (displayRow in 0..7) {
          val boardRow = if (isFlipped) 7 - displayRow else displayRow
          val isLight = ((boardRow + (if (isFlipped) 7 else 0)) and 1) == 0
          textPaint.color = (if (isLight) palette.darkSquare else palette.lightSquare).toArgb()
          val label = (8 - boardRow).toString()
          drawContext.canvas.nativeCanvas.drawText(
            label,
            sqSize * 0.07f,
            displayRow * sqSize + sqSize * 0.24f,
            textPaint,
          )
        }
        for (displayCol in 0..7) {
          val boardCol = if (isFlipped) 7 - displayCol else displayCol
          val isLight = (((if (isFlipped) 0 else 7) + boardCol) and 1) == 0
          textPaint.color = (if (isLight) palette.darkSquare else palette.lightSquare).toArgb()
          val label = ('a' + boardCol).toString()
          val width = textPaint.measureText(label)
          drawContext.canvas.nativeCanvas.drawText(
            label,
            (displayCol + 1) * sqSize - width - sqSize * 0.07f,
            8 * sqSize - sqSize * 0.08f,
            textPaint,
          )
        }
      }

      // 3. Static & animating pieces
      val activeAnim = if (slideProgress.value < 1f) animatingLastMove else null
      for (idx in 0 until 64) {
        val sq = Square(idx)
        val piece = boardState.pieces[idx] ?: continue
        if (sq == dragFrom) continue // drawn elevated below
        if (activeAnim != null && sq == activeAnim.second) {
          val fromOffset = squareToTopLeft(activeAnim.first, sqSize, isFlipped)
          val toOffset = squareToTopLeft(activeAnim.second, sqSize, isFlipped)
          val t = slideProgress.value
          val lerp = Offset(
            x = fromOffset.x + (toOffset.x - fromOffset.x) * t,
            y = fromOffset.y + (toOffset.y - fromOffset.y) * t,
          )
          drawChessPiece(piece = piece, topLeft = lerp, squareSize = sqSize)
        } else {
          val topLeft = squareToTopLeft(sq, sqSize, isFlipped)
          drawChessPiece(piece = piece, topLeft = topLeft, squareSize = sqSize)
        }
      }

      // 4. Legal move markers (on top of empty/capture squares so always legible)
      if (showLegalMoves && legalTargets.isNotEmpty()) {
        for (target in legalTargets) {
          val topLeft = squareToTopLeft(target, sqSize, isFlipped)
          val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
          val hasEnemy = boardState.pieceAt(target) != null
          if (hasEnemy) {
            drawCircle(
              color = Color.Black.copy(alpha = 0.24f),
              radius = sqSize * 0.42f,
              center = center,
              style = Stroke(width = sqSize * 0.09f),
            )
          } else {
            drawCircle(
              color = Color.Black.copy(alpha = 0.22f),
              radius = sqSize * 0.16f,
              center = center,
            )
          }
        }
      }

      // 5. Hint arrow
      if (hintMove != null) {
        val fromCenter = squareToTopLeft(hintMove.first, sqSize, isFlipped) + Offset(sqSize / 2f, sqSize / 2f)
        val toCenter = squareToTopLeft(hintMove.second, sqSize, isFlipped) + Offset(sqSize / 2f, sqSize / 2f)
        drawHintArrow(fromCenter, toCenter, sqSize, Color(0xFF1F6DA8).copy(alpha = 0.85f))
      }

      // 6. Dragged piece on top, lifted slightly under finger
      if (dragFrom.isValid) {
        val draggedPiece = boardState.pieceAt(dragFrom)
        if (draggedPiece != null) {
          val topLeft = Offset(dragOffset.x - sqSize / 2f, dragOffset.y - sqSize * 0.62f)
          drawChessPiece(
            piece = draggedPiece,
            topLeft = topLeft,
            squareSize = sqSize,
            drawShadow = true,
            scaleFactor = 1.18f,
          )
        }
      }
    }
  }
}

private fun DrawScope.drawHintArrow(start: Offset, end: Offset, sqSize: Float, color: Color) {
  val angle = atan2(end.y - start.y, end.x - start.x)
  val headLen = sqSize * 0.34f
  val shaftEnd = Offset(
    end.x - cos(angle) * headLen * 0.65f,
    end.y - sin(angle) * headLen * 0.65f,
  )
  drawLine(
    color = color,
    start = start,
    end = shaftEnd,
    strokeWidth = sqSize * 0.13f,
    cap = StrokeCap.Round,
  )
  val left = Offset(
    end.x - headLen * cos(angle - 0.55f),
    end.y - headLen * sin(angle - 0.55f),
  )
  val right = Offset(
    end.x - headLen * cos(angle + 0.55f),
    end.y - headLen * sin(angle + 0.55f),
  )
  val path = Path().apply {
    moveTo(end.x, end.y)
    lineTo(left.x, left.y)
    lineTo(right.x, right.y)
    close()
  }
  drawPath(path, color = color)
}

private fun squareToTopLeft(square: Square, sqSize: Float, isFlipped: Boolean): Offset {
  val displayRow = if (isFlipped) 7 - square.row else square.row
  val displayCol = if (isFlipped) 7 - square.col else square.col
  return Offset(displayCol * sqSize, displayRow * sqSize)
}

private fun offsetToSquare(offset: Offset, sqSize: Float, isFlipped: Boolean): Square {
  val displayCol = (offset.x / sqSize).toInt()
  val displayRow = (offset.y / sqSize).toInt()
  if (displayRow !in 0..7 || displayCol !in 0..7) return Square.INVALID
  val boardRow = if (isFlipped) 7 - displayRow else displayRow
  val boardCol = if (isFlipped) 7 - displayCol else displayCol
  return Square.of(boardRow, boardCol)
}

@Composable
fun MiniChessBoardPreview(
  fen: String,
  palette: BoardPalette,
  modifier: Modifier = Modifier,
  isFlipped: Boolean = false,
) {
  val state = remember(fen) { ChessBoardState.fromFen(fen) }
  Canvas(
    modifier = modifier
      .aspectRatio(1f)
      .clip(RoundedCornerShape(8.dp))
      .border(1.5.dp, palette.border, RoundedCornerShape(8.dp)),
  ) {
    val sqSize = size.width / 8f
    for (displayRow in 0..7) {
      for (displayCol in 0..7) {
        val boardRow = if (isFlipped) 7 - displayRow else displayRow
        val boardCol = if (isFlipped) 7 - displayCol else displayCol
        val isLight = ((boardRow + boardCol) and 1) == 0
        drawRect(
          color = if (isLight) palette.lightSquare else palette.darkSquare,
          topLeft = Offset(displayCol * sqSize, displayRow * sqSize),
          size = Size(sqSize + 0.5f, sqSize + 0.5f),
        )
        val piece = state.pieces[(boardRow shl 3) or boardCol]
        if (piece != null) {
          drawChessPiece(
            piece = piece,
            topLeft = Offset(displayCol * sqSize, displayRow * sqSize),
            squareSize = sqSize,
            drawShadow = false,
          )
        }
      }
    }
  }
}

@Composable
fun BoardThemeSwatch(
  palette: BoardPalette,
  modifier: Modifier = Modifier,
) {
  Canvas(
    modifier = modifier
      .aspectRatio(1f)
      .clip(RoundedCornerShape(8.dp))
      .border(1.5.dp, palette.border, RoundedCornerShape(8.dp)),
  ) {
    val s = size.width / 2f
    drawRect(palette.lightSquare, Offset.Zero, Size(s, s))
    drawRect(palette.darkSquare, Offset(s, 0f), Size(s, s))
    drawRect(palette.darkSquare, Offset(0f, s), Size(s, s))
    drawRect(palette.lastMoveDark, Offset(s, s), Size(s, s))
  }
}

fun formatClockMillis(millis: Long): String {
  val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0) {
    "%d:%02d:%02d".format(hours, minutes, seconds)
  } else {
    "%02d:%02d".format(minutes, seconds)
  }
}
