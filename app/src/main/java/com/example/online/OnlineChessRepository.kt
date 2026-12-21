package com.example.online

import com.example.chess.ChessBoardState
import com.example.chess.GameEndReason
import com.example.chess.GameStatus
import com.example.chess.PieceColor
import com.example.chess.TimeControl
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

private const val COLLECTION_MATCHES = "online_matches"
private const val ROOM_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{6}$")

class OnlineChessRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google to play online.")

  private fun generateRoomCode(): String =
    buildString(6) {
      repeat(6) {
        append(ROOM_ALPHABET[Random.nextInt(ROOM_ALPHABET.length)])
      }
    }

  private fun normalizeRoomCode(raw: String): String =
    raw.trim().uppercase()

  fun observeMyMatches(userId: String): Flow<List<OnlineMatch>> = flow {
    require(userId.isNotBlank()) { "Signed-in user ID is required." }
    val path = COLLECTION_MATCHES
    emitAll(
      db.collection(COLLECTION_MATCHES)
        .whereArrayContains("participantIds", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  fun observePublicLobby(currentUserId: String): Flow<List<OnlineMatch>> = flow {
    require(currentUserId.isNotBlank()) { "Signed-in user ID is required." }
    val path = COLLECTION_MATCHES
    emitAll(
      db.collection(COLLECTION_MATCHES)
        .whereEqualTo("status", OnlineMatchStatus.WAITING.name)
        .whereEqualTo("publicRoom", true)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.hostId != currentUserId }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  fun observeMatch(roomCode: String): Flow<OnlineMatch?> = flow {
    val uid = requireUserId()
    val code = normalizeRoomCode(roomCode)
    require(ROOM_CODE_REGEX.matches(code)) { "Invalid room code." }
    val docRef = db.collection(COLLECTION_MATCHES).document(code)
    emitAll(
      docRef.snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else snapshot.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.GET, docRef.path)
          }
          throw error
        },
    )
  }

  suspend fun createRoom(
    displayName: String,
    config: OnlineRoomCreateConfig,
  ): Result<String> {
    var docPath = COLLECTION_MATCHES
    return try {
      val uid = requireUserId()
      val safeName = sanitizeDisplayName(displayName)
      val code = generateRoomCode()
      val docRef = db.collection(COLLECTION_MATCHES).document(code)
      docPath = docRef.path
      val initialMillis = config.timeControl.initialMillis

      val payload = buildMap<String, Any> {
        put("hostId", uid)
        put("hostName", safeName)
        if (config.hostSide == PieceColor.WHITE) {
          put("whitePlayerId", uid)
        } else {
          put("blackPlayerId", uid)
        }
        put("hostSide", config.hostSide.name)
        put("timeControl", config.timeControl.name)
        put("publicRoom", config.publicRoom)
        put("participantIds", listOf(uid))
        put("status", OnlineMatchStatus.WAITING.name)
        put("endReason", GameEndReason.NONE.name)
        put("fen", ChessBoardState.STARTING_FEN)
        put("movesUci", "")
        put("lastMoveUci", "")
        put("turn", PieceColor.WHITE.name)
        put("moveCount", 0L)
        put("whiteTimeMillis", initialMillis)
        put("blackTimeMillis", initialMillis)
        put("drawOfferBy", "")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun joinRoom(rawCode: String, displayName: String): Result<String> {
    val code = normalizeRoomCode(rawCode)
    var docPath = "$COLLECTION_MATCHES/$code"
    return try {
      val uid = requireUserId()
      if (!ROOM_CODE_REGEX.matches(code)) {
        return Result.failure(IllegalArgumentException("Enter a 6-character room code (letters & numbers)."))
      }
      val docRef = db.collection(COLLECTION_MATCHES).document(code)
      docPath = docRef.path
      val snap = docRef.get().await()
      if (!snap.exists()) {
        return Result.failure(IllegalStateException("No room found with code $code."))
      }
      val match = snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: return Result.failure(IllegalStateException("Unable to read room $code."))

      // Already in this room — rejoin directly!
      if (uid in match.participantIds) {
        return Result.success(code)
      }
      if (match.matchStatus != OnlineMatchStatus.WAITING) {
        return Result.failure(IllegalStateException("This room is already full or finished."))
      }

      val safeName = sanitizeDisplayName(displayName)
      val whiteId = if (match.parsedHostSide == PieceColor.WHITE) match.hostId else uid
      val blackId = if (match.parsedHostSide == PieceColor.WHITE) uid else match.hostId
      val updates = mapOf(
        "guestId" to uid,
        "guestName" to safeName,
        "whitePlayerId" to whiteId,
        "blackPlayerId" to blackId,
        "participantIds" to listOf(match.hostId, uid),
        "status" to OnlineMatchStatus.ACTIVE.name,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.update(updates).await()
      Result.success(code)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitMove(
    roomCode: String,
    fen: String,
    movesUci: String,
    lastMoveUci: String,
    nextTurn: PieceColor,
    moveCount: Long,
    whiteTimeMillis: Long,
    blackTimeMillis: Long,
    outcome: GameStatus,
    endReason: GameEndReason,
  ): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      requireUserId()
      val statusName = when (outcome) {
        GameStatus.WHITE_WINS -> OnlineMatchStatus.WHITE_WINS.name
        GameStatus.BLACK_WINS -> OnlineMatchStatus.BLACK_WINS.name
        GameStatus.DRAW -> OnlineMatchStatus.DRAW.name
        GameStatus.IN_PROGRESS -> OnlineMatchStatus.ACTIVE.name
      }
      val updates = mapOf(
        "fen" to fen,
        "movesUci" to movesUci,
        "lastMoveUci" to lastMoveUci,
        "turn" to nextTurn.name,
        "moveCount" to moveCount,
        "whiteTimeMillis" to whiteTimeMillis.coerceIn(0L, 7_200_000L),
        "blackTimeMillis" to blackTimeMillis.coerceIn(0L, 7_200_000L),
        "status" to statusName,
        "endReason" to endReason.name,
        "drawOfferBy" to "",
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection(COLLECTION_MATCHES).document(code).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun offerDraw(roomCode: String): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      val uid = requireUserId()
      db.collection(COLLECTION_MATCHES).document(code).update(
        mapOf(
          "drawOfferBy" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun acceptDraw(roomCode: String): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      requireUserId()
      db.collection(COLLECTION_MATCHES).document(code).update(
        mapOf(
          "status" to OnlineMatchStatus.DRAW.name,
          "endReason" to GameEndReason.AGREED_DRAW.name,
          "drawOfferBy" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun clearDrawOffer(roomCode: String): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      requireUserId()
      db.collection(COLLECTION_MATCHES).document(code).update(
        mapOf(
          "drawOfferBy" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun resign(roomCode: String, myColor: PieceColor): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      requireUserId()
      val winnerStatus = if (myColor == PieceColor.WHITE) {
        OnlineMatchStatus.BLACK_WINS.name
      } else {
        OnlineMatchStatus.WHITE_WINS.name
      }
      db.collection(COLLECTION_MATCHES).document(code).update(
        mapOf(
          "status" to winnerStatus,
          "endReason" to GameEndReason.RESIGNATION.name,
          "drawOfferBy" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun claimTimeout(
    roomCode: String,
    flaggedColor: PieceColor,
    whiteRemaining: Long,
    blackRemaining: Long,
  ): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      requireUserId()
      val winnerStatus = if (flaggedColor == PieceColor.WHITE) {
        OnlineMatchStatus.BLACK_WINS.name
      } else {
        OnlineMatchStatus.WHITE_WINS.name
      }
      db.collection(COLLECTION_MATCHES).document(code).update(
        mapOf(
          "status" to winnerStatus,
          "endReason" to GameEndReason.TIMEOUT.name,
          "whiteTimeMillis" to if (flaggedColor == PieceColor.WHITE) 0L else whiteRemaining.coerceAtLeast(0L),
          "blackTimeMillis" to if (flaggedColor == PieceColor.BLACK) 0L else blackRemaining.coerceAtLeast(0L),
          "drawOfferBy" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun cancelAndDeleteRoom(roomCode: String): Result<Unit> {
    val code = normalizeRoomCode(roomCode)
    val docPath = "$COLLECTION_MATCHES/$code"
    return try {
      requireUserId()
      val ref = db.collection(COLLECTION_MATCHES).document(code)
      ref.update(
        mapOf(
          "status" to OnlineMatchStatus.CANCELLED.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
