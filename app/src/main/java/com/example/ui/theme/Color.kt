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
  ROYAL_EMERALD(
    displayName = "Royal",
    palette = BoardPalette(
      lightSquare = Color(0xFFF3E2CC),
      darkSquare = Color(0xFF231F1B),
      lastMoveLight = Color(0xFFE3C66E),
      lastMoveDark = Color(0xFF7B6328),
      selectedSquare = Color(0xFF2E9C6F),
      hintFrom = Color(0xFF4F9BE0),
      hintTo = Color(0xFF2A72B5),
      border = Color(0xFF5D2B10),
      checkGlow = Color(0xFFE0392D),
    ),
  ),
  CLASSIC_WOOD(
    displayName = "Wood",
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
    displayName = "Green",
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
    displayName = "Slate",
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

// Royal Emerald atmosphere colors (matching splash & game backdrop)
val EmeraldEdge = Color(0xFF02141D)
val EmeraldDeep = Color(0xFF032D31)
val EmeraldGlow = Color(0xFF006B5E)

// Piece colors — Glossy Champagne-Ivory & Brushed Gunmetal-Obsidian
val WhitePieceFill = Color(0xFFFDF2DF)
val WhitePieceShade = Color(0xFFC8A57E)
val WhitePieceOutline = Color(0xFF4A2E14)
val WhitePieceHighlight = Color(0xFFFFFFFF)

val BlackPieceFill = Color(0xFF3B4046)
val BlackPieceShade = Color(0xFF14161A)
val BlackPieceOutline = Color(0xFF9BA3AC)
val BlackPieceAccent = Color(0xFF7A838C)

// Result semantic colors
val WinGreen = Color(0xFF4E8C57)
val LossRed = Color(0xFFC45247)
val DrawAmber = Color(0xFFC2923A)
