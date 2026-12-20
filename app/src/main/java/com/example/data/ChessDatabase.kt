package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_games")
data class SavedGameEntity(
  @PrimaryKey val id: String,
  val mode: String, // GameMode.name
  val difficulty: String, // AiDifficulty.name
  val playerColor: String, // PieceColor.name (relevant for VS_COMPUTER)
  val timeControl: String, // TimeControl.name
  val currentFen: String,
  val movesUci: String, // space-separated UCI moves
  val movesSan: String, // space-separated SAN moves
  val whiteTimeMillis: Long,
  val blackTimeMillis: Long,
  val status: String, // GameStatus.name
  val endReason: String, // GameEndReason.name
  val moveCount: Int,
  val createdAt: Long,
  val updatedAt: Long,
)

@Dao
interface SavedGameDao {
  @Query("SELECT * FROM saved_games WHERE status = 'IN_PROGRESS' ORDER BY updatedAt DESC LIMIT 1")
  fun observeActiveGame(): Flow<SavedGameEntity?>

  @Query("SELECT * FROM saved_games WHERE status != 'IN_PROGRESS' ORDER BY updatedAt DESC")
  fun observeCompletedGames(): Flow<List<SavedGameEntity>>

  @Query("SELECT * FROM saved_games WHERE id = :id LIMIT 1")
  suspend fun getGameById(id: String): SavedGameEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGame(game: SavedGameEntity)

  @Query("DELETE FROM saved_games WHERE id = :id")
  suspend fun deleteGameById(id: String)

  @Query("DELETE FROM saved_games WHERE status = 'IN_PROGRESS'")
  suspend fun clearActiveGames()
}

@Database(entities = [SavedGameEntity::class], version = 1, exportSchema = false)
abstract class ChessDatabase : RoomDatabase() {
  abstract fun savedGameDao(): SavedGameDao

  companion object {
    @Volatile
    private var INSTANCE: ChessDatabase? = null

    fun getInstance(context: Context): ChessDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ChessDatabase::class.java,
          "chess_offline.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
