package com.example.data

import android.net.Uri
import android.util.Base64
import com.example.core.MediaAndApkHelper
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class StoreRepository(
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage? = null
) {
    private fun unwrapFirestoreFailure(e: Throwable, op: OperationType, path: String): Throwable {
        val msg = handleFirestoreError(e, op, path)
        return IllegalStateException(msg, e)
    }

    // --- Public / Storefront ---

    fun observePublishedApps(): Flow<List<StoreApp>> = callbackFlow {
        val listener = db.collection("apps")
            .whereEqualTo("status", AppStatus.PUBLISHED)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.LIST, "apps[PUBLISHED]"))
                    return@addSnapshotListener
                }
                val items = snap?.documents
                    ?.mapNotNull { it.toObject(StoreApp::class.java) }
                    ?.sortedByDescending { it.downloadsCount }
                    .orEmpty()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun observeStoreConfig(): Flow<StoreConfig> = callbackFlow {
        val listener = db.collection("storeConfig").document("global")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(StoreConfig())
                    return@addSnapshotListener
                }
                val cfg = snap?.toObject(StoreConfig::class.java) ?: StoreConfig()
                trySend(cfg)
            }
        awaitClose { listener.remove() }
    }

    fun observeCategories(): Flow<List<StoreCategory>> = callbackFlow {
        val listener = db.collection("categories")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(StoreCategory::class.java) }
                    ?.sortedWith(compareBy({ it.order }, { it.name }))
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeNotifications(userId: String?): Flow<List<StoreNotification>> = callbackFlow {
        val listener = db.collection("notifications")
            .whereEqualTo("targetUserId", "ALL")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(StoreNotification::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeAppById(appId: String): Flow<StoreApp?> = callbackFlow {
        val listener = db.collection("apps").document(appId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.GET, "apps/$appId"))
                    return@addSnapshotListener
                }
                val app = snap?.toObject(StoreApp::class.java)
                trySend(app)
            }
        awaitClose { listener.remove() }
    }

    fun observeScreenshots(appId: String): Flow<List<AppScreenshot>> = callbackFlow {
        val listener = db.collection("apps").document(appId).collection("screenshots")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AppScreenshot::class.java) }
                    ?.sortedBy { it.order }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeReviews(appId: String): Flow<List<AppReview>> = callbackFlow {
        val listener = db.collection("apps").document(appId).collection("reviews")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AppReview::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    // --- User Account & Personal Lists ---

    fun observeUserProfile(userId: String): Flow<StoreUser?> = callbackFlow {
        val listener = db.collection("users").document(userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.GET, "users/$userId"))
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(StoreUser::class.java))
            }
        awaitClose { listener.remove() }
    }

    suspend fun syncUserProfile(user: FirebaseUser): Result<Unit> = try {
        val isVerifiedAdmin = isSuperAdminAccount(
            uid = user.uid,
            email = user.email,
            isEmailVerified = user.isEmailVerified
        )
        val ref = db.collection("users").document(user.uid)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val payload = hashMapOf<String, Any>(
                "uid" to user.uid,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "ZENO User").take(80),
                "email" to (user.email.orEmpty()).take(120),
                "photoUrl" to (user.photoUrl?.toString().orEmpty()).take(500),
                "photoBase64" to "",
                "role" to if (isVerifiedAdmin) "SUPER_ADMIN" else "USER",
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
        } else {
            val update = hashMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.getString("photoUrl").isNullOrBlank() && user.photoUrl != null) {
                update["photoUrl"] = user.photoUrl.toString().take(500)
            }
            if (isVerifiedAdmin && existing.getString("role") != "SUPER_ADMIN") {
                update["role"] = "SUPER_ADMIN"
            }
            ref.update(update).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.WRITE, "users/${user.uid}"))
    }

    suspend fun updateUserProfile(
        uid: String,
        displayName: String,
        photoBase64: String?
    ): Result<Unit> = try {
        val updates = hashMapOf<String, Any>(
            "displayName" to displayName.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (photoBase64 != null) {
            updates["photoBase64"] = photoBase64.take(150_000)
        }
        db.collection("users").document(uid).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.UPDATE, "users/$uid"))
    }

    fun observeMyApps(ownerId: String): Flow<List<StoreApp>> = callbackFlow {
        val listener = db.collection("apps")
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.LIST, "apps[ownerId=$ownerId]"))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(StoreApp::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeDownloads(userId: String): Flow<List<DownloadRecord>> = callbackFlow {
        val listener = db.collection("users").document(userId).collection("downloads")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(DownloadRecord::class.java) }
                    ?.sortedByDescending { it.downloadedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    // --- App Submission & Publishing ---

    suspend fun submitAppForReview(
        ownerId: String,
        developerName: String,
        name: String,
        shortDescription: String,
        fullDescription: String,
        category: String,
        isGame: Boolean,
        version: String,
        sizeBytes: Long,
        apkFileName: String,
        apkSha256: String,
        localApkFile: File?,
        hasLocalApk: Boolean,
        iconBase64: String,
        screenshotsBase64: List<String>,
        privacyPolicyUrl: String,
        contactEmail: String,
        onUploadProgress: (Float) -> Unit = {}
    ): Result<String> = try {
        val fallbackChunkCount = if (localApkFile != null && localApkFile.exists() && localApkFile.length() > 0L) {
            val needed = ((localApkFile.length() + MediaAndApkHelper.APK_CHUNK_RAW_BYTES - 1) / MediaAndApkHelper.APK_CHUNK_RAW_BYTES).toInt()
            if (needed <= MediaAndApkHelper.MAX_CLOUD_APK_CHUNKS) needed else 0
        } else 0

        val lowerName = apkFileName.trim().lowercase()
        if (!lowerName.endsWith(".apk")) {
            return Result.failure(IllegalArgumentException("Only Android .apk files are allowed. HTML/HTM and other files are blocked."))
        }
        if (localApkFile != null && localApkFile.exists() && !MediaAndApkHelper.hasValidApkMagicHeader(localApkFile)) {
            return Result.failure(IllegalArgumentException("Invalid APK file. Renamed HTML/HTM or corrupted files cannot be uploaded."))
        }
        if (localApkFile != null && localApkFile.length() > MediaAndApkHelper.MAX_STORAGE_APK_BYTES) {
            return Result.failure(IllegalArgumentException("APK size exceeds the 2 GB maximum limit."))
        }

        var activePath = "apps"
        val safeIcon = iconBase64.takeIf { it.length <= 180_000 }.orEmpty()
        val safeShots = screenshotsBase64.filter { it.isNotBlank() && it.length <= 400_000 }.take(5)
        val safeApkName = apkFileName.ifBlank { "app.apk" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { raw ->
                val base = if (raw.endsWith(".apk", ignoreCase = true)) raw.dropLast(4) else raw
                "${base.take(80).ifBlank { "app" }}.apk"
            }

        val appRef = db.collection("apps").document()
        val payload = hashMapOf<String, Any>(
            "ownerId" to ownerId,
            "developerName" to developerName.trim().ifBlank { "Developer" }.take(80),
            "name" to name.trim().take(60),
            "shortDescription" to shortDescription.trim().take(120),
            "fullDescription" to fullDescription.trim().take(4000),
            "category" to category.trim().take(40),
            "isGame" to isGame,
            "version" to version.trim().ifBlank { "1.0.0" }.take(24),
            "sizeBytes" to sizeBytes.coerceAtLeast(0L),
            "apkFileName" to apkFileName.take(160),
            "apkSha256" to apkSha256.take(128),
            "apkUrl" to "",
            "apkChunkCount" to 0,
            "hasLocalApk" to hasLocalApk,
            "iconBase64" to safeIcon,
            "screenshotsCount" to safeShots.size,
            "privacyPolicyUrl" to privacyPolicyUrl.trim().take(300),
            "contactEmail" to contactEmail.trim().take(120),
            "status" to AppStatus.SUBMITTED,
            "reviewNote" to "",
            "featuredOffer" to false,
            "offerText" to "",
            "downloadsCount" to 0L,
            "ratingSum" to 0L,
            "ratingCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            appRef.set(payload).await()
            onUploadProgress(0.08f)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(unwrapFirestoreFailure(e, OperationType.CREATE, activePath))
        }

        try {
            safeShots.forEachIndexed { idx, img ->
                activePath = "apps/${appRef.id}/screenshots/shot_$idx"
                val shotRef = appRef.collection("screenshots").document("shot_$idx")
                shotRef.set(
                    hashMapOf(
                        "ownerId" to ownerId,
                        "order" to idx,
                        "imageBase64" to img,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            onUploadProgress(0.18f)

            var uploadedToStorage = false
            var storageError: Exception? = null

            // Primary path: Firebase Storage resumable upload (supports up to 2 GB APKs)
            if (storage != null && localApkFile != null && localApkFile.exists() && localApkFile.length() > 0L) {
                activePath = "storage:apps/$ownerId/${appRef.id}/$safeApkName"
                try {
                    val apkRef = storage.reference.child("apps/$ownerId/${appRef.id}/$safeApkName")
                    val uploadTask = apkRef.putFile(Uri.fromFile(localApkFile))
                    uploadTask.addOnProgressListener { snap ->
                        if (snap.totalByteCount > 0L) {
                            val ratio = (snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat())
                                .coerceIn(0f, 1f)
                            onUploadProgress(0.18f + 0.78f * ratio)
                        }
                    }
                    uploadTask.await()
                    val downloadUrl = apkRef.downloadUrl.await().toString()
                    activePath = "apps/${appRef.id}"
                    appRef.update(
                        mapOf(
                            "apkUrl" to downloadUrl,
                            "apkChunkCount" to 0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    uploadedToStorage = true
                    onUploadProgress(1f)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    storageError = e
                }
            }

            if (!uploadedToStorage) {
                if (fallbackChunkCount > 0 && localApkFile != null) {
                    // Fallback for <=10 MB APKs if Firebase Storage bucket isn't enabled yet in Console
                    withContext(Dispatchers.IO) {
                        FileInputStream(localApkFile).use { input ->
                            val buffer = ByteArray(MediaAndApkHelper.APK_CHUNK_RAW_BYTES)
                            var chunkIdx = 0
                            while (chunkIdx < fallbackChunkCount) {
                                var offset = 0
                                while (offset < buffer.size) {
                                    val read = input.read(buffer, offset, buffer.size - offset)
                                    if (read == -1) break
                                    offset += read
                                }
                                if (offset <= 0) break
                                val slice = if (offset == buffer.size) buffer else buffer.copyOf(offset)
                                val b64 = Base64.encodeToString(slice, Base64.NO_WRAP)
                                activePath = "apps/${appRef.id}/apkChunks/chunk_$chunkIdx"
                                appRef.collection("apkChunks").document("chunk_$chunkIdx").set(
                                    hashMapOf(
                                        "ownerId" to ownerId,
                                        "index" to chunkIdx,
                                        "dataBase64" to b64,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                                chunkIdx++
                                onUploadProgress(0.18f + 0.78f * (chunkIdx.toFloat() / fallbackChunkCount.toFloat()))
                            }
                        }
                    }
                    appRef.update(
                        mapOf(
                            "apkChunkCount" to fallbackChunkCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    onUploadProgress(1f)
                } else if (storageError != null) {
                    val se = storageError
                    val message = if (se is StorageException) {
                        when (se.errorCode) {
                            StorageException.ERROR_BUCKET_NOT_FOUND,
                            StorageException.ERROR_OBJECT_NOT_FOUND ->
                                "Firebase Storage is not enabled yet. Enable Storage in Firebase Console (gen-lang-client-0630764088) and apply storage.rules to upload APKs over 10 MB."
                            StorageException.ERROR_NOT_AUTHENTICATED,
                            StorageException.ERROR_NOT_AUTHORIZED ->
                                "Firebase Storage permission denied. Apply storage.rules in Firebase Console -> Storage -> Rules."
                            else ->
                                "Firebase Storage upload failed (${se.errorCode}). Please enable Storage & apply storage.rules in Firebase Console."
                        }
                    } else {
                        "Firebase Storage upload failed: ${se.localizedMessage ?: "Check Storage setup in Firebase Console."}"
                    }
                    throw IllegalStateException(message, se)
                } else {
                    onUploadProgress(1f)
                }
            }
        } catch (uploadErr: CancellationException) {
            throw uploadErr
        } catch (uploadErr: Exception) {
            runCatching { deleteSubcollections(appRef.id, includeReviews = false) }
            runCatching { appRef.delete().await() }
            return if (uploadErr is IllegalStateException &&
                (uploadErr.cause is StorageException ||
                    uploadErr.message?.contains("Firebase Storage", ignoreCase = true) == true)
            ) {
                Result.failure(uploadErr)
            } else {
                Result.failure(unwrapFirestoreFailure(uploadErr, OperationType.CREATE, activePath))
            }
        }

        Result.success(appRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.CREATE, "apps"))
    }

    suspend fun fetchApkChunk(appId: String, index: Int): Result<String> = try {
        val snap = db.collection("apps").document(appId)
            .collection("apkChunks").document("chunk_$index")
            .get().await()
        val data = snap.getString("dataBase64")
        if (data.isNullOrBlank()) {
            Result.failure(IllegalStateException("APK part ${index + 1} is missing on server."))
        } else {
            Result.success(data)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.GET, "apps/$appId/apkChunks/chunk_$index"))
    }

    suspend fun recordDownloadAndIncrement(
        userId: String?,
        app: StoreApp,
        sha256: String,
        status: String
    ): Result<Unit> = try {
        if (status == "VERIFIED" && !userId.isNullOrBlank()) {
            db.collection("apps").document(app.id).update(
                mapOf(
                    "downloadsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        if (!userId.isNullOrBlank()) {
            db.collection("users").document(userId).collection("downloads").add(
                hashMapOf(
                    "appId" to app.id,
                    "appName" to app.name,
                    "version" to app.version,
                    "sizeBytes" to app.sizeBytes,
                    "sha256" to sha256,
                    "status" to status,
                    "downloadedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.WRITE, "downloads/${app.id}"))
    }

    suspend fun submitReview(
        appId: String,
        userId: String,
        userName: String,
        rating: Int,
        comment: String
    ): Result<Unit> = try {
        val cleanRating = rating.coerceIn(1, 5)
        val reviewRef = db.collection("apps").document(appId).collection("reviews").document(userId)
        val existing = reviewRef.get().await()
        val oldRating = (existing.getLong("rating") ?: 0L).toInt()

        val payload = hashMapOf<String, Any>(
            "userId" to userId,
            "userName" to userName.trim().ifBlank { "ZENO User" }.take(80),
            "rating" to cleanRating,
            "comment" to comment.trim().take(1000),
            "createdAt" to (existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        reviewRef.set(payload).await()

        val countDelta = if (existing.exists()) 0L else 1L
        val sumDelta = (cleanRating - oldRating).toLong()
        db.collection("apps").document(appId).update(
            mapOf(
                "ratingCount" to FieldValue.increment(countDelta),
                "ratingSum" to FieldValue.increment(sumDelta),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.WRITE, "apps/$appId/reviews/$userId"))
    }

    suspend fun submitReport(
        appId: String,
        appName: String,
        reporterId: String,
        reporterEmail: String,
        reason: String,
        details: String
    ): Result<Unit> = try {
        db.collection("reports").add(
            hashMapOf(
                "appId" to appId,
                "appName" to appName,
                "reporterId" to reporterId,
                "reporterEmail" to reporterEmail,
                "reason" to reason.trim().take(120),
                "details" to details.trim().take(600),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.CREATE, "reports"))
    }

    private suspend fun deleteSubcollections(appId: String, includeReviews: Boolean) {
        val collections = buildList {
            add("screenshots")
            add("apkChunks")
            if (includeReviews) add("reviews")
        }
        for (col in collections) {
            val snap = runCatching { db.collection("apps").document(appId).collection(col).get().await() }.getOrNull()
            snap?.documents?.forEach { doc -> runCatching { doc.reference.delete().await() } }
        }
    }

    private suspend fun deleteStorageApkIfPresent(appId: String) {
        val st = storage ?: return
        runCatching {
            val url = db.collection("apps").document(appId).get().await().getString("apkUrl").orEmpty()
            val parsed = Uri.parse(url)
            val scheme = parsed.scheme?.lowercase()
            val host = parsed.host?.lowercase().orEmpty()
            val isFirebaseStorageHost = host == "firebasestorage.googleapis.com" ||
                host.endsWith(".firebasestorage.app")
            if (scheme == "https" && isFirebaseStorageHost) {
                st.getReferenceFromUrl(url).delete().await()
            }
        }
    }

    suspend fun deleteDraftApp(appId: String): Result<Unit> = try {
        deleteStorageApkIfPresent(appId)
        deleteSubcollections(appId, includeReviews = false)
        db.collection("apps").document(appId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.DELETE, "apps/$appId"))
    }

    // --- Super Admin Operations (enforced server-side by firestore.rules) ---

    fun observeAllAppsAdmin(): Flow<List<StoreApp>> = callbackFlow {
        val listener = db.collection("apps")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.LIST, "apps[admin]"))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(StoreApp::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeAllUsersAdmin(): Flow<List<StoreUser>> = callbackFlow {
        val listener = db.collection("users")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.LIST, "users[admin]"))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(StoreUser::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeAllReportsAdmin(): Flow<List<AppReport>> = callbackFlow {
        val listener = db.collection("reports")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.LIST, "reports[admin]"))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AppReport::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun adminUpdateAppStatus(
        appId: String,
        newStatus: String,
        reviewNote: String
    ): Result<Unit> = try {
        db.collection("apps").document(appId).update(
            mapOf(
                "status" to newStatus,
                "reviewNote" to reviewNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.UPDATE, "apps/$appId"))
    }

    suspend fun adminToggleOffer(
        appId: String,
        featuredOffer: Boolean,
        offerText: String
    ): Result<Unit> = try {
        db.collection("apps").document(appId).update(
            mapOf(
                "featuredOffer" to featuredOffer,
                "offerText" to offerText.trim().take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.UPDATE, "apps/$appId"))
    }

    suspend fun adminDeleteApp(appId: String): Result<Unit> = try {
        deleteStorageApkIfPresent(appId)
        deleteSubcollections(appId, includeReviews = true)
        db.collection("apps").document(appId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.DELETE, "apps/$appId"))
    }

    suspend fun adminSetUserSuspended(uid: String, suspended: Boolean): Result<Unit> = try {
        db.collection("users").document(uid).update(
            mapOf(
                "suspended" to suspended,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.UPDATE, "users/$uid"))
    }

    suspend fun adminSaveBannerConfig(config: StoreConfig): Result<Unit> = try {
        db.collection("storeConfig").document("global").set(
            mapOf(
                "bannerTitle" to config.bannerTitle.trim().take(60),
                "bannerSubtitle" to config.bannerSubtitle.trim().take(100),
                "bannerCta" to config.bannerCta.trim().take(32),
                "bannerEnabled" to config.bannerEnabled,
                "reviewTargetMinutes" to config.reviewTargetMinutes.trim().ifBlank { "30-60 minutes" },
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.WRITE, "storeConfig/global"))
    }

    suspend fun adminAddCategory(name: String, isGame: Boolean): Result<Unit> = try {
        db.collection("categories").add(
            hashMapOf(
                "name" to name.trim().take(40),
                "isGame" to isGame,
                "order" to 10,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.CREATE, "categories"))
    }

    suspend fun adminDeleteCategory(catId: String): Result<Unit> = try {
        db.collection("categories").document(catId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.DELETE, "categories/$catId"))
    }

    suspend fun adminSendNotification(title: String, body: String, targetUserId: String = "ALL"): Result<Unit> = try {
        db.collection("notifications").add(
            hashMapOf(
                "title" to title.trim().take(100),
                "body" to body.trim().take(500),
                "targetUserId" to targetUserId.trim().ifBlank { "ALL" },
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.CREATE, "notifications"))
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String): Result<Unit> = try {
        db.collection("reports").document(reportId).update("status", status).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.UPDATE, "reports/$reportId"))
    }

    // --- Community Messages ---

    fun observeChatMessages(limit: Long = 100L): Flow<List<ChatMessage>> = callbackFlow {
        val listener = db.collection("messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(unwrapFirestoreFailure(err, OperationType.LIST, "messages"))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(ChatMessage::class.java) }
                    ?.reversed()
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun sendChatMessage(
        senderId: String,
        senderName: String,
        senderEmail: String,
        senderPhotoUrl: String,
        text: String,
        isAdmin: Boolean
    ): Result<Unit> = try {
        val cleanText = text.trim().take(1000)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        db.collection("messages").add(
            hashMapOf(
                "senderId" to senderId,
                "senderName" to senderName.trim().ifBlank { "ZENO User" }.take(80),
                // Do not broadcast private email addresses (including Super Admin email) in public chat
                "senderEmail" to "",
                "senderPhotoUrl" to senderPhotoUrl.trim().take(500),
                "text" to cleanText,
                "isAdmin" to isAdmin,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.CREATE, "messages"))
    }

    suspend fun deleteChatMessage(messageId: String): Result<Unit> = try {
        db.collection("messages").document(messageId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(unwrapFirestoreFailure(e, OperationType.DELETE, "messages/$messageId"))
    }
}
