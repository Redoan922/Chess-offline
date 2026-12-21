package com.example.chess

import com.example.data.SavedGameEntity

data class RankTier(
  val title: String,
  val minElo: Int,
  val maxElo: Int,
)

data class PlayerStatsSummary(
  val elo: Int,
  val wins: Int,
  val draws: Int,
  val losses: Int,
  val currentStreak: Int,
  val bestStreak: Int,
  val rankTitle: String,
  val nextRankTitle: String?,
  val rankProgress: Float, // 0f..1f
)

object PlayerRankCalculator {
  private const val BASE_ELO = 400

  private val TIERS = listOf(
    RankTier("Novice", 0, 600),
    RankTier("Apprentice", 600, 850),
    RankTier("Club Player", 850, 1150),
    RankTier("Tactician", 1150, 1450),
    RankTier("Master", 1450, 1800),
    RankTier("Grandmaster", 1800, 2400),
  )

  fun deltaForDifficulty(difficulty: AiDifficulty, won: Boolean, draw: Boolean): Int = when {
    draw -> when (difficulty) {
      AiDifficulty.BEGINNER -> 2
      AiDifficulty.CASUAL -> 6
      AiDifficulty.CLUB -> 12
      AiDifficulty.MASTER -> 20
    }
    won -> when (difficulty) {
      AiDifficulty.BEGINNER -> 18
      AiDifficulty.CASUAL -> 28
      AiDifficulty.CLUB -> 42
      AiDifficulty.MASTER -> 60
    }
    else -> when (difficulty) {
      AiDifficulty.BEGINNER -> -18
      AiDifficulty.CASUAL -> -14
      AiDifficulty.CLUB -> -10
      AiDifficulty.MASTER -> -6
    }
  }

  fun compute(completedGames: List<SavedGameEntity>): PlayerStatsSummary {
    val chronological = completedGames.sortedBy { it.updatedAt }
    var elo = BASE_ELO
    var wins = 0
    var draws = 0
    var losses = 0
    var streak = 0
    var bestStreak = 0

    for (game in chronological) {
      val mode = GameMode.entries.firstOrNull { it.name == game.mode } ?: GameMode.VS_COMPUTER
      val difficulty = AiDifficulty.entries.firstOrNull { it.name == game.difficulty } ?: AiDifficulty.CASUAL
      val status = GameStatus.entries.firstOrNull { it.name == game.status } ?: GameStatus.DRAW
      val playerColor = PieceColor.entries.firstOrNull { it.name == game.playerColor } ?: PieceColor.WHITE

      if (status == GameStatus.DRAW) {
        draws++
        streak = 0
        if (mode == GameMode.VS_COMPUTER) {
          elo = (elo + deltaForDifficulty(difficulty, won = false, draw = true)).coerceAtLeast(200)
        }
      } else {
        val whiteWon = status == GameStatus.WHITE_WINS
        val humanWon = mode == GameMode.PASS_AND_PLAY ||
          (whiteWon && playerColor == PieceColor.WHITE) ||
          (!whiteWon && playerColor == PieceColor.BLACK)

        if (humanWon) {
          wins++
          streak++
          if (streak > bestStreak) bestStreak = streak
          if (mode == GameMode.VS_COMPUTER) {
            elo = (elo + deltaForDifficulty(difficulty, won = true, draw = false)).coerceAtMost(2400)
          }
        } else {
          losses++
          streak = 0
          if (mode == GameMode.VS_COMPUTER) {
            elo = (elo + deltaForDifficulty(difficulty, won = false, draw = false)).coerceAtLeast(200)
          }
        }
      }
    }

    val tierIndex = TIERS.indexOfLast { elo >= it.minElo }.coerceAtLeast(0)
    val currentTier = TIERS[tierIndex]
    val nextTier = TIERS.getOrNull(tierIndex + 1)
    val span = (currentTier.maxElo - currentTier.minElo).coerceAtLeast(1)
    val progress = ((elo - currentTier.minElo).toFloat() / span.toFloat()).coerceIn(0f, 1f)

    return PlayerStatsSummary(
      elo = elo,
      wins = wins,
      draws = draws,
      losses = losses,
      currentStreak = streak,
      bestStreak = bestStreak,
      rankTitle = currentTier.title,
      nextRankTitle = nextTier?.title,
      rankProgress = if (nextTier == null) 1f else progress,
    )
  }
}
