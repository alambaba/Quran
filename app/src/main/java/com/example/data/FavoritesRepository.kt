package com.example.data

import android.content.Context
import com.example.R
import com.example.model.FavoriteRecitation
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UserPreferences
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FavoritesRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Google Sign-In required before accessing Firestore.")
  }

  fun observeFavorites(userId: String): Flow<List<FavoriteRecitation>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "User ID mismatch while observing favorites." }
    val path = "users/$uid/favorites"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("favorites")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              FavoriteRecitation::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observePreferences(userId: String): Flow<UserPreferences?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "User ID mismatch while observing preferences." }
    val path = "users/$uid/preferences/settings"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("preferences")
        .document("settings")
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserPreferences::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun toggleFavorite(
    userId: String,
    reciter: Reciter,
    surah: SurahInfo,
    language: TranslationLanguage,
  ): Result<Boolean> {
    val safeReciterId = reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
    val docId = "${safeReciterId}_${surah.number}_${language.code}"
    val docPath = "users/$userId/favorites/$docId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(surah.number in 1..114) { "Surah number must be 1..114" }

      val docRef =
        db.collection("users").document(uid).collection("favorites").document(docId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.delete().await()
        Result.success(false)
      } else {
        val payload = mapOf(
          "userId" to uid,
          "reciterId" to safeReciterId.ifBlank { "qari" },
          "reciterName" to reciter.name.trim().take(120).ifBlank { "قاري" },
          "surahNumber" to surah.number,
          "surahName" to surah.nameArabic.trim().take(120).ifBlank { "سورة" },
          "translationLanguage" to language.code,
          "audioUrl" to reciter.surahAudioUrl(surah.number).take(500),
          "createdAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
        Result.success(true)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun removeFavorite(userId: String, favoriteId: String): Result<Unit> {
    val docPath = "users/$userId/favorites/$favoriteId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
      require(favoriteId.isNotBlank()) { "Favorite ID must not be blank" }
      db.collection("users")
        .document(uid)
        .collection("favorites")
        .document(favoriteId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun savePreferences(
    userId: String,
    fontSizeSp: Int,
    preferredLanguage: TranslationLanguage,
    lastReciterId: String? = null,
    lastSurahNumber: Int? = null,
  ): Result<Unit> {
    val docPath = "users/$userId/preferences/settings"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      val boundedFont = fontSizeSp.coerceIn(20, 48)
      val boundedSurah = lastSurahNumber?.takeIf { it in 1..114 }
      val boundedReciter = lastReciterId?.take(64)?.takeIf { it.isNotBlank() }

      val docRef =
        db.collection("users").document(uid).collection("preferences").document("settings")
      val existing = docRef.get().await()
      if (existing.exists()) {
        val updateMap =
          mutableMapOf<String, Any>(
            "readerFontSizeSp" to boundedFont,
            "preferredLanguage" to preferredLanguage.code,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (boundedReciter != null) updateMap["lastReciterId"] = boundedReciter
        if (boundedSurah != null) updateMap["lastSurahNumber"] = boundedSurah
        docRef.update(updateMap).await()
      } else {
        val createMap =
          mapOf(
            "userId" to uid,
            "readerFontSizeSp" to boundedFont,
            "preferredLanguage" to preferredLanguage.code,
            "lastReciterId" to boundedReciter,
            "lastSurahNumber" to boundedSurah,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(createMap).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }
}
