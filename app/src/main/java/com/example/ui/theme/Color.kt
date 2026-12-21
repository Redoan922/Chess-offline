package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Royal Emerald & Burnished Gold — Primary Dark Palette (matches splash & board)
val DarkBackground = Color(0xFF02141D)
val DarkSurface = Color(0xFF072128)
val DarkSurfaceVariant = Color(0xFF0D2F37)
val DarkSurfaceContainerHigh = Color(0xFF143C45)
val DarkPrimary = Color(0xFFE7B85B)
val DarkOnPrimary = Color(0xFF211403)
val DarkPrimaryContainer = Color(0xFF3E2D0F)
val DarkOnPrimaryContainer = Color(0xFFFFE5AE)
val DarkSecondary = Color(0xFF38C98F)
val DarkOnSecondary = Color(0xFF042416)
val DarkSecondaryContainer = Color(0xFF0E3D2F)
val DarkOnSecondaryContainer = Color(0xFFB5F5DA)
val DarkTertiary = Color(0xFFC86D3A)
val DarkOnSurface = Color(0xFFF3EFE6)
val DarkOnSurfaceVariant = Color(0xFFA7C4C2)
val DarkOutline = Color(0xFF355E61)
val DarkOutlineVariant = Color(0xFF1B3F46)
val DarkError = Color(0xFFEF6B60)
val DarkErrorContainer = Color(0xFF561B1A)

// Optional Light Palette (warm ivory parchment with emerald & gold accents)
val LightBackground = Color(0xFFF4F1E8)
val LightSurface = Color(0xFFEAE5D7)
val LightSurfaceVariant = Color(0xFFDFD8C6)
val LightSurfaceContainerHigh = Color(0xFFD5CCB5)
val LightPrimary = Color(0xFF0D594F)
val LightOnPrimary = Color(0xFFFFFBF2)
val LightPrimaryContainer = Color(0xFFCBE5DF)
val LightOnPrimaryContainer = Color(0xFF042B26)
val LightSecondary = Color(0xFF9F6D1A)
val LightOnSecondary = Color(0xFFFFFBF2)
val LightSecondaryContainer = Color(0xFFF4E1B8)
val LightOnSecondaryContainer = Color(0xFF362100)
val LightTertiary = Color(0xFF7B3E1C)
val LightOnSurface = Color(0xFF152224)
val LightOnSurfaceVariant = Color(0xFF475C5E)
val LightOutline = Color(0xFF9DB0AD)
val LightOutlineVariant = Color(0xFFCFD9D6)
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

// Royal Emerald & Mahogany Gold atmosphere colors
val EmeraldEdge = Color(0xFF02141D)
val EmeraldDeep = Color(0xFF032D31)
val EmeraldGlow = Color(0xFF006B5E)
val GoldBright = Color(0xFFFFDE8A)
val GoldRich = Color(0xFFE2A83B)
val GoldDeep = Color(0xFF9B6816)
val MahoganyLight = Color(0xFF8B4318)
val MahoganyMid = Color(0xFF5A2508)
val MahoganyDark = Color(0xFF2D1002)

// Result semantic colors
val WinGreen = Color(0xFF3BC48D)
val LossRed = Color(0xFFEF6B60)
val DrawAmber = Color(0xFFE5B454)
