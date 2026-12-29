package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireAdminEmail(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google first.")
        val email = user.email?.trim()
            ?: throw IllegalStateException("Verified Google email is required.")
        if (!AdminAccess.isAdmin(email)) {
            throw SecurityException("Admin access is restricted to ${AdminAccess.ADMIN_EMAIL}.")
        }
        return email
    }

    suspend fun syncCurrentUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val email = user.email?.takeIf { it.isNotBlank() && it.length in 3..200 }
            ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val safeName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?.take(120)
                ?: email.substringBefore("@").ifBlank { "SANDIP AI User" }.take(120)
            val safePhoto = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotEmpty() && it.length <= 500 }

            if (!snapshot.exists()) {
                val createPayload = buildMap<String, Any?> {
                    put("userId", uid)
                    put("email", email)
                    put("displayName", safeName)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("lastSeenAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = buildMap<String, Any?> {
                    put("displayName", safeName)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("lastSeenAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(AppConfig())
            return@flow
        }
        val path = "appConfig/global"
        emitAll(
            db.collection("appConfig").document("global")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        AppConfig()
                    } else {
                        snapshot.toObject(
                            AppConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AppConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(AppConfig())
                }
        )
    }

    suspend fun saveAppConfig(
        announcement: String,
        announcementEnabled: Boolean,
        voiceStudioEnabled: Boolean,
        imageGenEnabled: Boolean,
        maintenanceMode: Boolean
    ): Result<Unit> {
        val path = "appConfig/global"
        return try {
            val adminEmail = requireAdminEmail()
            val payload = mapOf(
                "announcement" to announcement.trim().take(300),
                "announcementEnabled" to announcementEnabled,
                "voiceStudioEnabled" to voiceStudioEnabled,
                "imageGenEnabled" to imageGenEnabled,
                "maintenanceMode" to maintenanceMode,
                "updatedBy" to adminEmail,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appConfig").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid
        val email = auth.currentUser?.email
        if (uid.isNullOrBlank() || !AdminAccess.isAdmin(email)) {
            throw SecurityException("Admin access required.")
        }
        val path = "users"
        emitAll(
            db.collection("users")
                .orderBy("lastSeenAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun deleteUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireAdminEmail()
            require(userId.isNotBlank()) { "User ID cannot be blank." }
            db.collection("users").document(userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
