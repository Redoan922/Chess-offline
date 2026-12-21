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

private data class MetallicPalette(
  val bodyBrush: Brush,
  val baseBrush: Brush,
  val rimHighlight: Color,
  val specular: Color,
  val groove: Color,
  val stroke: Color,
  val eye: Color,
)

private fun buildMetallicPalette(isWhite: Boolean, s: Float): MetallicPalette {
  return if (isWhite) {
    // Glossy champagne-ivory / brushed pearl-gold finish
    MetallicPalette(
      bodyBrush = Brush.horizontalGradient(
        0.0f to Color(0xFFFFF8EE),
        0.18f to Color(0xFFFFFFFF),
        0.42f to Color(0xFFF6E3CA),
        0.72f to Color(0xFFCDA57B),
        0.92f to Color(0xFF9C724A),
        1.0f to Color(0xFFC7A178),
        startX = 18f * s,
        endX = 82f * s,
      ),
      baseBrush = Brush.horizontalGradient(
        0.0f to Color(0xFFF8E6CE),
        0.22f to Color(0xFFFFFFFF),
        0.55f to Color(0xFFE3C099),
        0.85f to Color(0xFF966B43),
        1.0f to Color(0xFFC0986D),
        startX = 16f * s,
        endX = 84f * s,
      ),
      rimHighlight = Color.White.copy(alpha = 0.88f),
      specular = Color.White.copy(alpha = 0.92f),
      groove = Color(0xFF6B421E).copy(alpha = 0.72f),
      stroke = Color(0xFF472B12),
      eye = Color(0xFF472B12),
    )
  } else {
    // Brushed gunmetal / dark silver-obsidian finish
    MetallicPalette(
      bodyBrush = Brush.horizontalGradient(
        0.0f to Color(0xFF8C96A0),
        0.16f to Color(0xFFBDC7D1),
        0.38f to Color(0xFF565E67),
        0.68f to Color(0xFF262A2F),
        0.90f to Color(0xFF0E1013),
        1.0f to Color(0xFF4D555E),
        startX = 18f * s,
        endX = 82f * s,
      ),
      baseBrush = Brush.horizontalGradient(
        0.0f to Color(0xFF7D8791),
        0.20f to Color(0xFFBAC4CE),
        0.52f to Color(0xFF3E444C),
        0.85f to Color(0xFF101215),
        1.0f to Color(0xFF4E565F),
        startX = 16f * s,
        endX = 84f * s,
      ),
      rimHighlight = Color(0xFFE0E8F0).copy(alpha = 0.76f),
      specular = Color(0xFFF0F6FC).copy(alpha = 0.88f),
      groove = Color(0xFF080A0C).copy(alpha = 0.85f),
      stroke = Color(0xFF111417),
      eye = Color(0xFFD5DFE8),
    )
  }
}

private fun orbBrush(isWhite: Boolean, center: Offset, radius: Float): Brush {
  return if (isWhite) {
    Brush.radialGradient(
      colors = listOf(Color.White, Color(0xFFFAF0E1), Color(0xFFD7B28A), Color(0xFF8F6640)),
      center = Offset(center.x - radius * 0.35f, center.y - radius * 0.35f),
      radius = radius * 1.65f,
    )
  } else {
    Brush.radialGradient(
      colors = listOf(Color(0xFFDAE2EA), Color(0xFF7D8791), Color(0xFF343940), Color(0xFF0D0F12)),
      center = Offset(center.x - radius * 0.35f, center.y - radius * 0.35f),
      radius = radius * 1.65f,
    )
  }
}

/**
 * Draws a sculpted 3D glossy metallic Staunton chess piece scaled cleanly inside [squareSize].
 */
fun DrawScope.drawChessPiece(
  piece: Piece,
  topLeft: Offset,
  squareSize: Float,
  drawShadow: Boolean = true,
  scaleFactor: Float = 1f,
) {
  val pad = squareSize * 0.06f
  val baseSize = squareSize - pad * 2f
  val s = (baseSize / 100f) * scaleFactor
  val offsetX = topLeft.x + (squareSize - 100f * s) / 2f
  val offsetY = topLeft.y + (squareSize - 100f * s) / 2f

  val isWhite = piece.color == PieceColor.WHITE
  val pal = buildMetallicPalette(isWhite, s)
  val outline = Stroke(width = 2.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
  val outerRim = Stroke(width = 1.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
  val grooveStroke = 2.0f * s

  if (drawShadow) {
    translate(left = offsetX, top = offsetY) {
      drawOval(
        color = Color.Black.copy(alpha = if (scaleFactor > 1.05f) 0.44f else 0.34f),
        topLeft = Offset(17f * s, 83.5f * s),
        size = Size(68f * s, 11.5f * s),
      )
    }
  }

  translate(left = offsetX, top = offsetY) {
    when (piece.type) {
      PieceType.PAWN -> drawPawn3D(s, isWhite, pal, outline, outerRim, grooveStroke)
      PieceType.ROOK -> drawRook3D(s, isWhite, pal, outline, outerRim, grooveStroke)
      PieceType.KNIGHT -> drawKnight3D(s, isWhite, pal, outline, outerRim, grooveStroke)
      PieceType.BISHOP -> drawBishop3D(s, isWhite, pal, outline, outerRim, grooveStroke)
      PieceType.QUEEN -> drawQueen3D(s, isWhite, pal, outline, outerRim, grooveStroke)
      PieceType.KING -> drawKing3D(s, isWhite, pal, outline, outerRim, grooveStroke)
    }
  }
}

private fun DrawScope.drawBeveledBase(
  s: Float,
  left: Float,
  right: Float,
  top: Float,
  height: Float,
  pal: MetallicPalette,
  outline: Stroke,
  rimWidth: Float,
) {
  val rectW = right - left
  drawRoundRect(
    brush = pal.baseBrush,
    topLeft = Offset(left * s, top * s),
    size = Size(rectW * s, height * s),
    cornerRadius = CornerRadius(4.2f * s, 4.2f * s),
  )
  // Top bright bevel edge
  drawLine(
    color = pal.rimHighlight,
    start = Offset((left + 4f) * s, (top + 1.6f) * s),
    end = Offset((right - 4f) * s, (top + 1.6f) * s),
    strokeWidth = rimWidth * s,
    cap = StrokeCap.Round,
  )
  // Bottom shadow edge
  drawLine(
    color = pal.groove,
    start = Offset((left + 3f) * s, (top + height - 1.6f) * s),
    end = Offset((right - 3f) * s, (top + height - 1.6f) * s),
    strokeWidth = 1.6f * s,
    cap = StrokeCap.Round,
  )
  drawRoundRect(
    color = pal.stroke,
    topLeft = Offset(left * s, top * s),
    size = Size(rectW * s, height * s),
    cornerRadius = CornerRadius(4.2f * s, 4.2f * s),
    style = outline,
  )
}

private fun DrawScope.drawPawn3D(
  s: Float,
  isWhite: Boolean,
  pal: MetallicPalette,
  outline: Stroke,
  outerRim: Stroke,
  grooveW: Float,
) {
  val body = Path().apply {
    moveTo(23f * s, 82f * s)
    cubicTo(24f * s, 74f * s, 32f * s, 70f * s, 37f * s, 63f * s)
    cubicTo(40f * s, 57f * s, 41f * s, 50f * s, 42f * s, 44f * s)
    lineTo(58f * s, 44f * s)
    cubicTo(59f * s, 50f * s, 60f * s, 57f * s, 63f * s, 63f * s)
    cubicTo(68f * s, 70f * s, 76f * s, 74f * s, 77f * s, 82f * s)
    close()
  }
  drawPath(body, pal.bodyBrush)
  drawLine(pal.rimHighlight.copy(alpha = 0.72f), Offset(43f * s, 47f * s), Offset(33f * s, 75f * s), 3.6f * s, StrokeCap.Round)
  drawPath(body, pal.stroke, style = outline)
  drawLine(pal.groove, Offset(28f * s, 74f * s), Offset(72f * s, 74f * s), grooveW, StrokeCap.Round)

  // Sculpted collar
  drawBeveledBase(s, 33f, 67f, 38.5f, 8f, pal, outline, 1.5f)
  // Plinth base
  drawBeveledBase(s, 19f, 81f, 79.5f, 10.5f, pal, outline, 1.9f)

  // Glossy orb head
  val headCenter = Offset(50f * s, 26f * s)
  val headR = 14.5f * s
  drawCircle(brush = orbBrush(isWhite, headCenter, headR), radius = headR, center = headCenter)
  drawOval(
    color = pal.specular,
    topLeft = Offset(40.5f * s, 16.5f * s),
    size = Size(8.5f * s, 5.5f * s),
  )
  drawCircle(color = pal.stroke, radius = headR, center = headCenter, style = outline)
  if (!isWhite) {
    drawArc(
      color = pal.rimHighlight.copy(alpha = 0.55f),
      startAngle = 195f,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = Offset(37f * s, 13f * s),
      size = Size(26f * s, 26f * s),
      style = outerRim,
    )
  }
}

private fun DrawScope.drawRook3D(
  s: Float,
  isWhite: Boolean,
  pal: MetallicPalette,
  outline: Stroke,
  @Suppress("UNUSED_PARAMETER") outerRim: Stroke,
  grooveW: Float,
) {
  val body = Path().apply {
    moveTo(23f * s, 80f * s)
    lineTo(25f * s, 73f * s)
    lineTo(31f * s, 68f * s)
    lineTo(33f * s, 36f * s)
    lineTo(23f * s, 30f * s)
    lineTo(23f * s, 14f * s)
    lineTo(35f * s, 14f * s)
    lineTo(35f * s, 22f * s)
    lineTo(43f * s, 22f * s)
    lineTo(43f * s, 14f * s)
    lineTo(57f * s, 14f * s)
    lineTo(57f * s, 22f * s)
    lineTo(65f * s, 22f * s)
    lineTo(65f * s, 14f * s)
    lineTo(77f * s, 14f * s)
    lineTo(77f * s, 30f * s)
    lineTo(67f * s, 36f * s)
    lineTo(69f * s, 68f * s)
    lineTo(75f * s, 73f * s)
    lineTo(77f * s, 80f * s)
    close()
  }
  drawPath(body, pal.bodyBrush)
  // Vertical specular pillar sheen
  drawLine(pal.specular.copy(alpha = 0.65f), Offset(39f * s, 39f * s), Offset(38f * s, 65f * s), 5.0f * s, StrokeCap.Round)
  drawLine(pal.rimHighlight.copy(alpha = 0.5f), Offset(27f * s, 17f * s), Offset(27f * s, 27f * s), 3.0f * s, StrokeCap.Round)
  drawPath(body, pal.stroke, style = outline)

  // Engraved battlement grooves
  drawLine(pal.groove, Offset(25f * s, 30f * s), Offset(75f * s, 30f * s), grooveW, StrokeCap.Round)
  drawLine(pal.rimHighlight.copy(alpha = 0.65f), Offset(27f * s, 32.5f * s), Offset(73f * s, 32.5f * s), 1.4f * s, StrokeCap.Round)
  drawLine(pal.groove, Offset(33f * s, 36.5f * s), Offset(67f * s, 36.5f * s), grooveW, StrokeCap.Round)
  drawLine(pal.groove, Offset(31f * s, 68.5f * s), Offset(69f * s, 68.5f * s), grooveW, StrokeCap.Round)

  // Double-tier beveled plinth
  drawBeveledBase(s, 21f, 79f, 72.5f, 8f, pal, outline, 1.5f)
  drawBeveledBase(s, 17f, 83f, 79.5f, 10.5f, pal, outline, 1.9f)
}

private fun DrawScope.drawKnight3D(
  s: Float,
  isWhite: Boolean,
  pal: MetallicPalette,
  outline: Stroke,
  @Suppress("UNUSED_PARAMETER") outerRim: Stroke,
  grooveW: Float,
) {
  val body = Path().apply {
    moveTo(22f * s, 81f * s)
    lineTo(25f * s, 72f * s)
    cubicTo(36f * s, 63f * s, 42f * s, 54f * s, 38f * s, 46f * s)
    lineTo(27f * s, 52f * s)
    cubicTo(20f * s, 55f * s, 15f * s, 50f * s, 17f * s, 44f * s)
    lineTo(24f * s, 33f * s)
    cubicTo(29f * s, 25f * s, 35f * s, 20f * s, 41f * s, 18f * s)
    lineTo(44f * s, 9f * s)
    lineTo(52f * s, 15f * s)
    cubicTo(71f * s, 22f * s, 79f * s, 44f * s, 76f * s, 73f * s)
    lineTo(79f * s, 81f * s)
    close()
  }
  drawPath(body, pal.bodyBrush)

  // Sculpted cheek & mane highlights
  val cheekHighlight = Path().apply {
    moveTo(31f * s, 33f * s)
    cubicTo(37f * s, 25f * s, 46f * s, 22f * s, 53f * s, 24f * s)
    cubicTo(60f * s, 32f * s, 62f * s, 50f * s, 56f * s, 68f * s)
    lineTo(38f * s, 68f * s)
    cubicTo(48f * s, 56f * s, 48f * s, 44f * s, 42f * s, 38f * s)
    close()
  }
  drawPath(cheekHighlight, pal.specular.copy(alpha = if (isWhite) 0.42f else 0.18f))

  // Mane ridge segments
  val mane = Path().apply {
    moveTo(54f * s, 18f * s)
    cubicTo(66f * s, 26f * s, 73f * s, 46f * s, 70f * s, 71f * s)
  }
  drawPath(mane, pal.groove, style = Stroke(width = 2.6f * s, cap = StrokeCap.Round))
  val maneLight = Path().apply {
    moveTo(51f * s, 21f * s)
    cubicTo(62f * s, 28f * s, 68f * s, 46f * s, 65f * s, 68f * s)
  }
  drawPath(maneLight, pal.rimHighlight.copy(alpha = 0.6f), style = Stroke(width = 2.0f * s, cap = StrokeCap.Round))

  drawPath(body, pal.stroke, style = outline)
  drawLine(pal.groove, Offset(26f * s, 73f * s), Offset(75f * s, 73f * s), grooveW, StrokeCap.Round)

  // Eye & nostril
  drawCircle(pal.eye, radius = 2.6f * s, center = Offset(37f * s, 29f * s))
  drawCircle(pal.specular, radius = 0.9f * s, center = Offset(36.2f * s, 28.2f * s))
  drawCircle(pal.eye, radius = 1.6f * s, center = Offset(23.5f * s, 45.5f * s))

  // Layered plinth base
  drawBeveledBase(s, 18f, 82f, 79.5f, 10.5f, pal, outline, 1.9f)
}

private fun DrawScope.drawBishop3D(
  s: Float,
  isWhite: Boolean,
  pal: MetallicPalette,
  outline: Stroke,
  @Suppress("UNUSED_PARAMETER") outerRim: Stroke,
  grooveW: Float,
) {
  // Finial sphere
  val finialCenter = Offset(50f * s, 12.5f * s)
  drawCircle(brush = orbBrush(isWhite, finialCenter, 5.2f * s), radius = 5.2f * s, center = finialCenter)
  drawCircle(color = pal.stroke, radius = 5.2f * s, center = finialCenter, style = outline)

  // Skirt & stem
  val stem = Path().apply {
    moveTo(39f * s, 54f * s)
    lineTo(61f * s, 54f * s)
    cubicTo(64f * s, 64f * s, 69f * s, 71f * s, 76f * s, 76f * s)
    lineTo(78f * s, 82f * s)
    lineTo(22f * s, 82f * s)
    lineTo(24f * s, 76f * s)
    cubicTo(31f * s, 71f * s, 36f * s, 64f * s, 39f * s, 54f * s)
    close()
  }
  drawPath(stem, pal.bodyBrush)
  drawLine(pal.specular.copy(alpha = 0.65f), Offset(43f * s, 58f * s), Offset(33f * s, 76f * s), 3.8f * s, StrokeCap.Round)
  drawPath(stem, pal.stroke, style = outline)
  drawLine(pal.groove, Offset(27f * s, 74f * s), Offset(73f * s, 74f * s), grooveW, StrokeCap.Round)

  // Mitre head
  val head = Path().apply {
    moveTo(50f * s, 17f * s)
    cubicTo(67f * s, 26f * s, 70f * s, 44f * s, 59f * s, 54f * s)
    lineTo(41f * s, 54f * s)
    cubicTo(30f * s, 44f * s, 33f * s, 26f * s, 50f * s, 17f * s)
    close()
  }
  drawPath(head, pal.bodyBrush)
  drawOval(
    color = pal.specular.copy(alpha = 0.78f),
    topLeft = Offset(39f * s, 26f * s),
    size = Size(7f * s, 14f * s),
  )
  // Diagonal mitre cut
  drawLine(pal.stroke, Offset(56f * s, 27f * s), Offset(45f * s, 40f * s), 2.8f * s, StrokeCap.Round)
  drawLine(pal.rimHighlight.copy(alpha = 0.6f), Offset(54.2f * s, 25.8f * s), Offset(43.2f * s, 38.8f * s), 1.3f * s, StrokeCap.Round)
  drawPath(head, pal.stroke, style = outline)

  // Collar & plinth
  drawBeveledBase(s, 33f, 67f, 50f, 8f, pal, outline, 1.5f)
  drawBeveledBase(s, 18f, 82f, 79.5f, 10.5f, pal, outline, 1.9f)
}

private fun DrawScope.drawQueen3D(
  s: Float,
  isWhite: Boolean,
  pal: MetallicPalette,
  outline: Stroke,
  @Suppress("UNUSED_PARAMETER") outerRim: Stroke,
  grooveW: Float,
) {
  val crown = Path().apply {
    moveTo(25f * s, 73f * s)
    lineTo(15f * s, 30f * s)
    lineTo(33f * s, 51f * s)
    lineTo(36f * s, 20f * s)
    lineTo(50f * s, 46f * s)
    lineTo(64f * s, 20f * s)
    lineTo(67f * s, 51f * s)
    lineTo(85f * s, 30f * s)
    lineTo(75f * s, 73f * s)
    close()
  }
  drawPath(crown, pal.bodyBrush)
  drawLine(pal.specular.copy(alpha = 0.62f), Offset(37f * s, 29f * s), Offset(34f * s, 68f * s), 4.2f * s, StrokeCap.Round)
  drawLine(pal.specular.copy(alpha = 0.48f), Offset(21f * s, 38f * s), Offset(28f * s, 67f * s), 3.0f * s, StrokeCap.Round)
  drawPath(crown, pal.stroke, style = outline)

  // Center crown spire
  drawLine(pal.stroke, Offset(50f * s, 16f * s), Offset(50f * s, 45f * s), 2.8f * s, StrokeCap.Round)

  // Glossy crown pearls
  val pearls = listOf(
    Offset(15f * s, 26f * s),
    Offset(36f * s, 16f * s),
    Offset(50f * s, 13f * s),
    Offset(64f * s, 16f * s),
    Offset(85f * s, 26f * s),
  )
  pearls.forEach { center ->
    val r = 4.9f * s
    drawCircle(brush = orbBrush(isWhite, center, r), radius = r, center = center)
    drawCircle(color = pal.stroke, radius = r, center = center, style = outline)
  }

  // Band groove & double beveled base
  drawLine(pal.groove, Offset(26f * s, 64f * s), Offset(74f * s, 64f * s), grooveW, StrokeCap.Round)
  drawBeveledBase(s, 22f, 78f, 70f, 9f, pal, outline, 1.6f)
  drawBeveledBase(s, 18f, 82f, 79.5f, 10.5f, pal, outline, 1.9f)
}

private fun DrawScope.drawKing3D(
  s: Float,
  isWhite: Boolean,
  pal: MetallicPalette,
  outline: Stroke,
  @Suppress("UNUSED_PARAMETER") outerRim: Stroke,
  grooveW: Float,
) {
  // Sculpted Royal Cross finial
  drawLine(pal.stroke, Offset(50f * s, 6f * s), Offset(50f * s, 24f * s), 5.6f * s, StrokeCap.Round)
  drawLine(pal.stroke, Offset(40f * s, 13.5f * s), Offset(60f * s, 13.5f * s), 5.6f * s, StrokeCap.Round)
  drawLine(pal.rimHighlight, Offset(50f * s, 7f * s), Offset(50f * s, 22.5f * s), 2.4f * s, StrokeCap.Round)
  drawLine(pal.rimHighlight, Offset(41.5f * s, 13.5f * s), Offset(58.5f * s, 13.5f * s), 2.4f * s, StrokeCap.Round)

  // Center jewel orb
  val orbC = Offset(50f * s, 30f * s)
  drawCircle(brush = orbBrush(isWhite, orbC, 9.2f * s), radius = 9.2f * s, center = orbC)
  drawCircle(color = pal.stroke, radius = 9.2f * s, center = orbC, style = outline)

  // Sculpted crown lobes
  val body = Path().apply {
    moveTo(25f * s, 73f * s)
    cubicTo(13f * s, 54f * s, 13f * s, 33f * s, 29f * s, 30f * s)
    cubicTo(40f * s, 28f * s, 46f * s, 37f * s, 50f * s, 45f * s)
    cubicTo(54f * s, 37f * s, 60f * s, 28f * s, 71f * s, 30f * s)
    cubicTo(87f * s, 33f * s, 87f * s, 54f * s, 75f * s, 73f * s)
    close()
  }
  drawPath(body, pal.bodyBrush)

  // Curved lobe speculars
  val leftSheen = Path().apply {
    moveTo(26f * s, 36f * s)
    cubicTo(19f * s, 41f * s, 21f * s, 56f * s, 30f * s, 66f * s)
  }
  drawPath(leftSheen, pal.specular.copy(alpha = 0.68f), style = Stroke(width = 4.2f * s, cap = StrokeCap.Round))

  drawPath(body, pal.stroke, style = outline)
  drawLine(pal.groove, Offset(50f * s, 45f * s), Offset(50f * s, 69f * s), grooveW, StrokeCap.Round)
  drawLine(pal.groove, Offset(27f * s, 64f * s), Offset(73f * s, 64f * s), grooveW, StrokeCap.Round)

  // Double beveled collar & base plinth
  drawBeveledBase(s, 22f, 78f, 70f, 9f, pal, outline, 1.6f)
  drawBeveledBase(s, 18f, 82f, 79.5f, 10.5f, pal, outline, 1.9f)
}
