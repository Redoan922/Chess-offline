package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Warm Tournament Study — Dark Palette (Deep Walnut & Burnished Gold)
val DarkBackground = Color(0xFF181411)
val DarkSurface = Color(0xFF211C18)
val DarkSurfaceVariant = Color(0xFF2D2621)
val DarkSurfaceContainerHigh = Color(0xFF362E28)
val DarkPrimary = Color(0xFFD9A85B)
val DarkOnPrimary = Color(0xFF261A08)
val DarkPrimaryContainer = Color(0xFF4A3519)
val DarkOnPrimaryContainer = Color(0xFFF6DFB3)
val DarkSecondary = Color(0xFF8FB08A)
val DarkOnSecondary = Color(0xFF152613)
val DarkSecondaryContainer = Color(0xFF2C3E2A)
val DarkOnSecondaryContainer = Color(0xFFCDE6C9)
val DarkTertiary = Color(0xFFC98C6E)
val DarkOnSurface = Color(0xFFF2EBE1)
val DarkOnSurfaceVariant = Color(0xFFC0B4A4)
val DarkOutline = Color(0xFF5A4E42)
val DarkOutlineVariant = Color(0xFF3A322B)
val DarkError = Color(0xFFE57373)
val DarkErrorContainer = Color(0xFF5A1F1F)

// Warm Tournament Study — Light Palette (Linen Parchment & Rich Walnut)
val LightBackground = Color(0xFFF6F1E9)
val LightSurface = Color(0xFFEDE6DA)
val LightSurfaceVariant = Color(0xFFE2D9C9)
val LightSurfaceContainerHigh = Color(0xFFD9CEBC)
val LightPrimary = Color(0xFF5E3A24)
val LightOnPrimary = Color(0xFFFFF8F0)
val LightPrimaryContainer = Color(0xFFEAD4B7)
val LightOnPrimaryContainer = Color(0xFF2E180A)
val LightSecondary = Color(0xFF476948)
val LightOnSecondary = Color(0xFFF6FAF5)
val LightSecondaryContainer = Color(0xFFCFE0CE)
val LightOnSecondaryContainer = Color(0xFF122B14)
val LightTertiary = Color(0xFF9C6F23)
val LightOnSurface = Color(0xFF211A14)
val LightOnSurfaceVariant = Color(0xFF5C5045)
val LightOutline = Color(0xFFB3A492)
val LightOutlineVariant = Color(0xFFD5CABC)
val LightError = Color(0xFFB3261E)
val LightErrorContainer = Color(0xFFF9DEDC)

// Chess Board Themes
data class BoardPalette(
  val lightSquare: Color,
  val darkSquare: Color,
  val lastMoveLight: Color,
  val lastMoveDark: Color,
  val selectedSquare: Color,
  val hintFrom: Color,
  val hintTo: Color,
  val border: Color,
  val checkGlow: Color,
)

enum class BoardThemeOption(val displayName: String, val palette: BoardPalette) {
  CLASSIC_WOOD(
    displayName = "Classic Wood",
    palette = BoardPalette(
      lightSquare = Color(0xFFEEDCC2),
      darkSquare = Color(0xFFA06E46),
      lastMoveLight = Color(0xFFD9C06A),
      lastMoveDark = Color(0xFFB0903E),
      selectedSquare = Color(0xFF6B8E5E),
      hintFrom = Color(0xFF5E9CD3),
      hintTo = Color(0xFF3E7CB1),
      border = Color(0xFF4B301E),
      checkGlow = Color(0xFFD63B30),
    ),
  ),
  TOURNAMENT_GREEN(
    displayName = "Tournament",
    palette = BoardPalette(
      lightSquare = Color(0xFFEEEED2),
      darkSquare = Color(0xFF769656),
      lastMoveLight = Color(0xFFF6F669),
      lastMoveDark = Color(0xFFBACA2B),
      selectedSquare = Color(0xFF4A7F9D),
      hintFrom = Color(0xFF5CA3E0),
      hintTo = Color(0xFF3574AD),
      border = Color(0xFF394A2A),
      checkGlow = Color(0xFFE03A30),
    ),
  ),
  MIDNIGHT_SLATE(
    displayName = "Midnight Slate",
    palette = BoardPalette(
      lightSquare = Color(0xFFDCE3EB),
      darkSquare = Color(0xFF5A6E82),
      lastMoveLight = Color(0xFF9AC0E0),
      lastMoveDark = Color(0xFF4A7CA4),
      selectedSquare = Color(0xFFCFA24E),
      hintFrom = Color(0xFF6CC084),
      hintTo = Color(0xFF44945B),
      border = Color(0xFF283440),
      checkGlow = Color(0xFFE04842),
    ),
  ),
}

// Piece colors (high-contrast Staunton ivory & obsidian)
val WhitePieceFill = Color(0xFFFAF5EA)
val WhitePieceShade = Color(0xFFD9CCB4)
val WhitePieceOutline = Color(0xFF2E2219)
val WhitePieceHighlight = Color(0xFFFFFFFF)

val BlackPieceFill = Color(0xFF2A2420)
val BlackPieceShade = Color(0xFF14110F)
val BlackPieceOutline = Color(0xFFE5D7BE)
val BlackPieceAccent = Color(0xFF63564B)

// Result semantic colors
val WinGreen = Color(0xFF4E8C57)
val LossRed = Color(0xFFC45247)
val DrawAmber = Color(0xFFC2923A)
