package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.BlackPieceAccent
import com.example.ui.theme.BlackPieceFill
import com.example.ui.theme.BlackPieceOutline
import com.example.ui.theme.BlackPieceShade
import com.example.ui.theme.WhitePieceFill
import com.example.ui.theme.WhitePieceOutline
import com.example.ui.theme.WhitePieceShade

@Composable
fun ChessPieceIcon(
  piece: Piece,
  modifier: Modifier = Modifier,
  size: Dp = 24.dp,
) {
  Canvas(modifier = modifier.size(size)) {
    val dim = minOf(this.size.width, this.size.height)
    drawChessPiece(
      piece = piece,
      topLeft = Offset((this.size.width - dim) / 2f, (this.size.height - dim) / 2f),
      squareSize = dim,
      drawShadow = false,
    )
  }
}

/**
 * Draws a crisp, classic Staunton-inspired chess piece scaled inside [squareSize].
 * All coordinates are authored in a 100x100 virtual canvas for crisp DPI scaling.
 */
fun DrawScope.drawChessPiece(
  piece: Piece,
  topLeft: Offset,
  squareSize: Float,
  drawShadow: Boolean = true,
  scaleFactor: Float = 1f,
) {
  val pad = squareSize * 0.08f
  val baseSize = squareSize - pad * 2f
  val s = (baseSize / 100f) * scaleFactor
  val offsetX = topLeft.x + (squareSize - 100f * s) / 2f
  val offsetY = topLeft.y + (squareSize - 100f * s) / 2f

  val isWhite = piece.color == PieceColor.WHITE
  val fillTop = if (isWhite) WhitePieceFill else BlackPieceAccent
  val fillBottom = if (isWhite) WhitePieceShade else BlackPieceShade
  val fillMid = if (isWhite) WhitePieceFill else BlackPieceFill
  val strokeColor = if (isWhite) WhitePieceOutline else BlackPieceOutline
  val innerDetail = if (isWhite) WhitePieceOutline.copy(alpha = 0.68f) else BlackPieceOutline.copy(alpha = 0.78f)
  val strokeWidth = (if (isWhite) 3.4f else 2.8f) * s

  val fillBrush = Brush.verticalGradient(
    colors = listOf(fillTop, fillMid, fillBottom),
    startY = 10f * s,
    endY = 92f * s,
  )

  if (drawShadow) {
    translate(left = offsetX, top = offsetY + 2.5f * s) {
      drawOval(
        color = Color.Black.copy(alpha = if (scaleFactor > 1.05f) 0.34f else 0.24f),
        topLeft = Offset(19f * s, 82f * s),
        size = Size(62f * s, 11f * s),
      )
    }
  }

  translate(left = offsetX, top = offsetY) {
    val outline = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailStroke = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (piece.type) {
      PieceType.PAWN -> drawPawn(s, fillBrush, strokeColor, innerDetail, outline, detailStroke)
      PieceType.ROOK -> drawRook(s, fillBrush, strokeColor, innerDetail, outline, detailStroke)
      PieceType.KNIGHT -> drawKnight(s, fillBrush, strokeColor, innerDetail, outline, detailStroke, isWhite)
      PieceType.BISHOP -> drawBishop(s, fillBrush, strokeColor, innerDetail, outline, detailStroke)
      PieceType.QUEEN -> drawQueen(s, fillBrush, strokeColor, innerDetail, outline, detailStroke)
      PieceType.KING -> drawKing(s, fillBrush, strokeColor, innerDetail, outline, detailStroke)
    }
  }
}

private fun DrawScope.drawPawn(
  s: Float,
  fill: Brush,
  stroke: Color,
  detail: Color,
  outline: Stroke,
  detailStroke: Stroke,
) {
  val body = Path().apply {
    moveTo(26f * s, 86f * s)
    lineTo(74f * s, 86f * s)
    lineTo(71f * s, 77f * s)
    cubicTo(65f * s, 72f * s, 60f * s, 60f * s, 57f * s, 47f * s)
    lineTo(43f * s, 47f * s)
    cubicTo(40f * s, 60f * s, 35f * s, 72f * s, 29f * s, 77f * s)
    close()
  }
  drawPath(body, fill)
  drawPath(body, stroke, style = outline)

  // Collar ring
  drawRoundRect(
    brush = fill,
    topLeft = Offset(36f * s, 41f * s),
    size = Size(28f * s, 8f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(36f * s, 41f * s),
    size = Size(28f * s, 8f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
    style = outline,
  )

  // Head
  drawCircle(brush = fill, radius = 14f * s, center = Offset(50f * s, 28f * s))
  drawCircle(color = stroke, radius = 14f * s, center = Offset(50f * s, 28f * s), style = outline)

  // Base plinth
  drawRoundRect(
    brush = fill,
    topLeft = Offset(22f * s, 82f * s),
    size = Size(56f * s, 8f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(22f * s, 82f * s),
    size = Size(56f * s, 8f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
    style = outline,
  )

  drawLine(detail, Offset(32f * s, 77f * s), Offset(68f * s, 77f * s), detailStroke.width, StrokeCap.Round)
}

private fun DrawScope.drawRook(
  s: Float,
  fill: Brush,
  stroke: Color,
  detail: Color,
  outline: Stroke,
  detailStroke: Stroke,
) {
  val body = Path().apply {
    moveTo(22f * s, 86f * s)
    lineTo(78f * s, 86f * s)
    lineTo(73f * s, 75f * s)
    lineTo(66f * s, 71f * s)
    lineTo(64f * s, 37f * s)
    lineTo(74f * s, 31f * s)
    lineTo(74f * s, 16f * s)
    lineTo(62f * s, 16f * s)
    lineTo(62f * s, 25f * s)
    lineTo(55f * s, 25f * s)
    lineTo(55f * s, 16f * s)
    lineTo(45f * s, 16f * s)
    lineTo(45f * s, 25f * s)
    lineTo(38f * s, 25f * s)
    lineTo(38f * s, 16f * s)
    lineTo(26f * s, 16f * s)
    lineTo(26f * s, 31f * s)
    lineTo(36f * s, 37f * s)
    lineTo(34f * s, 71f * s)
    lineTo(27f * s, 75f * s)
    close()
  }
  drawPath(body, fill)
  drawPath(body, stroke, style = outline)

  // Base plinth
  drawRoundRect(
    brush = fill,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
    style = outline,
  )

  // Detail lines
  drawLine(detail, Offset(28f * s, 31f * s), Offset(72f * s, 31f * s), detailStroke.width, StrokeCap.Round)
  drawLine(detail, Offset(36f * s, 37f * s), Offset(64f * s, 37f * s), detailStroke.width, StrokeCap.Round)
  drawLine(detail, Offset(33f * s, 71f * s), Offset(67f * s, 71f * s), detailStroke.width, StrokeCap.Round)
}

private fun DrawScope.drawKnight(
  s: Float,
  fill: Brush,
  stroke: Color,
  detail: Color,
  outline: Stroke,
  detailStroke: Stroke,
  isWhite: Boolean,
) {
  val body = Path().apply {
    moveTo(22f * s, 86f * s)
    lineTo(79f * s, 86f * s)
    lineTo(75f * s, 74f * s)
    // Back of neck sweeping up
    cubicTo(77f * s, 46f * s, 69f * s, 24f * s, 50f * s, 16f * s)
    // Ear
    lineTo(44f * s, 10f * s)
    lineTo(41f * s, 20f * s)
    // Forehead to muzzle
    cubicTo(34f * s, 22f * s, 28f * s, 29f * s, 23f * s, 38f * s)
    lineTo(18f * s, 48f * s)
    cubicTo(17f * s, 53f * s, 23f * s, 57f * s, 29f * s, 54f * s)
    lineTo(39f * s, 48f * s)
    // Jaw / throat curve inward
    cubicTo(45f * s, 52f * s, 44f * s, 63f * s, 34f * s, 70f * s)
    lineTo(25f * s, 75f * s)
    close()
  }
  drawPath(body, fill)
  drawPath(body, stroke, style = outline)

  // Mane ridge line
  val mane = Path().apply {
    moveTo(52f * s, 20f * s)
    cubicTo(64f * s, 28f * s, 70f * s, 47f * s, 68f * s, 70f * s)
  }
  drawPath(mane, detail, style = detailStroke)

  // Base plinth
  drawRoundRect(
    brush = fill,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
    style = outline,
  )

  // Eye & nostril
  val eyeColor = if (isWhite) stroke else detail
  drawCircle(eyeColor, radius = 2.6f * s, center = Offset(38f * s, 30f * s))
  drawCircle(eyeColor, radius = 1.6f * s, center = Offset(24.5f * s, 47f * s))
  drawLine(detail, Offset(27f * s, 75f * s), Offset(74f * s, 75f * s), detailStroke.width, StrokeCap.Round)
}

private fun DrawScope.drawBishop(
  s: Float,
  fill: Brush,
  stroke: Color,
  detail: Color,
  outline: Stroke,
  detailStroke: Stroke,
) {
  // Top finial
  drawCircle(brush = fill, radius = 5f * s, center = Offset(50f * s, 14f * s))
  drawCircle(color = stroke, radius = 5f * s, center = Offset(50f * s, 14f * s), style = outline)

  val head = Path().apply {
    moveTo(50f * s, 19f * s)
    cubicTo(65f * s, 27f * s, 68f * s, 45f * s, 58f * s, 56f * s)
    lineTo(42f * s, 56f * s)
    cubicTo(32f * s, 45f * s, 35f * s, 27f * s, 50f * s, 19f * s)
    close()
  }
  drawPath(head, fill)
  drawPath(head, stroke, style = outline)

  // Mitre diagonal slash
  drawLine(detail, Offset(54f * s, 29f * s), Offset(43f * s, 43f * s), detailStroke.width * 1.1f, StrokeCap.Round)

  // Stem & skirt
  val body = Path().apply {
    moveTo(41f * s, 56f * s)
    lineTo(59f * s, 56f * s)
    cubicTo(62f * s, 65f * s, 67f * s, 72f * s, 74f * s, 76f * s)
    lineTo(76f * s, 82f * s)
    lineTo(24f * s, 82f * s)
    lineTo(26f * s, 76f * s)
    cubicTo(33f * s, 72f * s, 38f * s, 65f * s, 41f * s, 56f * s)
    close()
  }
  drawPath(body, fill)
  drawPath(body, stroke, style = outline)

  // Collar
  drawRoundRect(
    brush = fill,
    topLeft = Offset(34f * s, 52f * s),
    size = Size(32f * s, 7.5f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(34f * s, 52f * s),
    size = Size(32f * s, 7.5f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
    style = outline,
  )

  // Base plinth
  drawRoundRect(
    brush = fill,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
    style = outline,
  )
}

private fun DrawScope.drawQueen(
  s: Float,
  fill: Brush,
  stroke: Color,
  detail: Color,
  outline: Stroke,
  detailStroke: Stroke,
) {
  val crown = Path().apply {
    moveTo(26f * s, 74f * s)
    lineTo(17f * s, 31f * s)
    lineTo(35f * s, 51f * s)
    lineTo(38f * s, 21f * s)
    lineTo(50f * s, 46f * s)
    lineTo(62f * s, 21f * s)
    lineTo(65f * s, 51f * s)
    lineTo(83f * s, 31f * s)
    lineTo(74f * s, 74f * s)
    close()
  }
  drawPath(crown, fill)
  drawPath(crown, stroke, style = outline)

  // Crown pearls
  val pearls = listOf(
    Offset(17f * s, 27f * s),
    Offset(37f * s, 17f * s),
    Offset(50f * s, 14f * s),
    Offset(63f * s, 17f * s),
    Offset(83f * s, 27f * s),
  )
  drawLine(stroke, Offset(50f * s, 18f * s), Offset(50f * s, 44f * s), strokeWidthOrFallback(outline))
  pearls.forEach { center ->
    drawCircle(brush = fill, radius = 4.6f * s, center = center)
    drawCircle(color = stroke, radius = 4.6f * s, center = center, style = outline)
  }

  // Band & base
  drawRoundRect(
    brush = fill,
    topLeft = Offset(24f * s, 71f * s),
    size = Size(52f * s, 9f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(24f * s, 71f * s),
    size = Size(52f * s, 9f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
    style = outline,
  )

  drawRoundRect(
    brush = fill,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
    style = outline,
  )

  drawLine(detail, Offset(27f * s, 63f * s), Offset(73f * s, 63f * s), detailStroke.width, StrokeCap.Round)
}

private fun strokeWidthOrFallback(outline: Stroke): Float = outline.width

private fun DrawScope.drawKing(
  s: Float,
  fill: Brush,
  stroke: Color,
  detail: Color,
  outline: Stroke,
  detailStroke: Stroke,
) {
  // Cross finial
  drawLine(stroke, Offset(50f * s, 7f * s), Offset(50f * s, 26f * s), outline.width * 1.45f, StrokeCap.Round)
  drawLine(stroke, Offset(41f * s, 14f * s), Offset(59f * s, 14f * s), outline.width * 1.45f, StrokeCap.Round)

  // Center lobe
  drawCircle(brush = fill, radius = 9.5f * s, center = Offset(50f * s, 31f * s))
  drawCircle(color = stroke, radius = 9.5f * s, center = Offset(50f * s, 31f * s), style = outline)

  // Crown arches
  val body = Path().apply {
    moveTo(27f * s, 74f * s)
    cubicTo(15f * s, 56f * s, 14f * s, 35f * s, 30f * s, 32f * s)
    cubicTo(40f * s, 30f * s, 46f * s, 39f * s, 50f * s, 46f * s)
    cubicTo(54f * s, 39f * s, 60f * s, 30f * s, 70f * s, 32f * s)
    cubicTo(86f * s, 35f * s, 85f * s, 56f * s, 73f * s, 74f * s)
    close()
  }
  drawPath(body, fill)
  drawPath(body, stroke, style = outline)

  // Inner arch detail
  drawLine(detail, Offset(50f * s, 46f * s), Offset(50f * s, 70f * s), detailStroke.width, StrokeCap.Round)
  drawLine(detail, Offset(28f * s, 64f * s), Offset(72f * s, 64f * s), detailStroke.width, StrokeCap.Round)

  // Collar & base
  drawRoundRect(
    brush = fill,
    topLeft = Offset(24f * s, 71f * s),
    size = Size(52f * s, 9f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(24f * s, 71f * s),
    size = Size(52f * s, 9f * s),
    cornerRadius = CornerRadius(4f * s, 4f * s),
    style = outline,
  )

  drawRoundRect(
    brush = fill,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
  )
  drawRoundRect(
    color = stroke,
    topLeft = Offset(19f * s, 81f * s),
    size = Size(62f * s, 9f * s),
    cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
    style = outline,
  )
}
