package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BoardThemeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ChessSettings(
  val boardTheme: BoardThemeOption = BoardThemeOption.ROYAL_EMERALD,
  val appTheme: AppThemeMode = AppThemeMode.DARK,
  val showLegalMoves: Boolean = true,
  val showCoordinates: Boolean = true,
  val highlightLastMove: Boolean = true,
  val autoFlipPassAndPlay: Boolean = false,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
)

class ChessRepository(
  private val dao: SavedGameDao,
  context: Context,
) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences("chess_settings", Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(loadSettings())
  val settings: StateFlow<ChessSettings> = _settings.asStateFlow()

  val activeGame: Flow<SavedGameEntity?> = dao.observeActiveGame()
  val completedGames: Flow<List<SavedGameEntity>> = dao.observeCompletedGames()

  suspend fun getGameById(id: String): SavedGameEntity? = dao.getGameById(id)

  suspend fun upsertGame(game: SavedGameEntity) = dao.upsertGame(game)

  suspend fun deleteGame(id: String) = dao.deleteGameById(id)

  suspend fun clearActiveGames() = dao.clearActiveGames()

  fun updateSettings(transform: (ChessSettings) -> ChessSettings) {
    val updated = transform(_settings.value)
    _settings.value = updated
    saveSettings(updated)
  }

  private fun loadSettings(): ChessSettings {
    val migratedRoyal = prefs.getBoolean("royal_theme_v2", false)
    if (!migratedRoyal) {
      prefs.edit()
        .putString("board_theme", BoardThemeOption.ROYAL_EMERALD.name)
        .putBoolean("royal_theme_v2", true)
        .apply()
    }
    val boardName = prefs.getString("board_theme", BoardThemeOption.ROYAL_EMERALD.name)
    val appName = prefs.getString("app_theme", AppThemeMode.DARK.name)
    return ChessSettings(
      boardTheme = BoardThemeOption.entries.firstOrNull { it.name == boardName }
        ?: BoardThemeOption.ROYAL_EMERALD,
      appTheme = AppThemeMode.entries.firstOrNull { it.name == appName }
        ?: AppThemeMode.DARK,
      showLegalMoves = prefs.getBoolean("show_legal_moves", true),
      showCoordinates = prefs.getBoolean("show_coordinates", true),
      highlightLastMove = prefs.getBoolean("highlight_last_move", true),
      autoFlipPassAndPlay = prefs.getBoolean("auto_flip_pvp", false),
      soundEnabled = prefs.getBoolean("sound_enabled", true),
      hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
    )
  }

  private fun saveSettings(s: ChessSettings) {
    prefs.edit()
      .putString("board_theme", s.boardTheme.name)
      .putString("app_theme", s.appTheme.name)
      .putBoolean("show_legal_moves", s.showLegalMoves)
      .putBoolean("show_coordinates", s.showCoordinates)
      .putBoolean("highlight_last_move", s.highlightLastMove)
      .putBoolean("auto_flip_pvp", s.autoFlipPassAndPlay)
      .putBoolean("sound_enabled", s.soundEnabled)
      .putBoolean("haptics_enabled", s.hapticsEnabled)
      .apply()
  }
}
