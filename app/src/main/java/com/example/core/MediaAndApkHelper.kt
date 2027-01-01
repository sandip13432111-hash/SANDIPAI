package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.SelectedApkInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

object MediaAndApkHelper {

    const val APK_CHUNK_RAW_BYTES = 450_000
    const val MAX_CLOUD_APK_CHUNKS = 24
    const val MAX_STORAGE_APK_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB via Firebase Storage

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "Size pending"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format("%.2f GB", gb)
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    suspend fun encodeUriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        jpegQuality: Int = 78,
        maxBase64Chars: Int = 0
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image."))
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext Result.failure(IllegalStateException("Unsupported image format."))

            var currentDim = maxDimension
            var currentQuality = jpegQuality
            var encoded = ""
            try {
                repeat(5) {
                    val largest = max(decoded.width, decoded.height).coerceAtLeast(1)
                    val scale = if (largest > currentDim) currentDim.toFloat() / largest.toFloat() else 1f
                    val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                    val resized = if (scale < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded
                    val out = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
                    if (resized !== decoded) resized.recycle()
                    encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    if (maxBase64Chars <= 0 || encoded.length <= maxBase64Chars) {
                        return@withContext Result.success(encoded)
                    }
                    currentQuality = (currentQuality - 12).coerceAtLeast(42)
                    currentDim = (currentDim * 0.78f).roundToInt().coerceAtLeast(96)
                }
            } finally {
                if (!decoded.isRecycled) decoded.recycle()
            }
            if (maxBase64Chars > 0 && encoded.length > maxBase64Chars) {
                Result.failure(IllegalStateException("Selected image is too large to upload."))
            } else {
                Result.success(encoded)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private val BLOCKED_NON_APK_EXTENSIONS = setOf(
        ".html", ".htm", ".xhtml", ".mhtml", ".shtml",
        ".xml", ".js", ".mjs", ".css", ".txt", ".php", ".pdf", ".json"
    )

    private val APK_ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    fun isAllowedApkFile(
        fileName: String?,
        mimeType: String?,
        headerBytes: ByteArray
    ): Pair<Boolean, String?> {
        val cleanName = fileName?.trim().orEmpty().lowercase()
        val cleanMime = mimeType?.trim().orEmpty().lowercase()

        if (BLOCKED_NON_APK_EXTENSIONS.any { cleanName.endsWith(it) } ||
            cleanMime.startsWith("text/") ||
            cleanMime.contains("html") ||
            cleanMime.contains("javascript")
        ) {
            return false to "Only Android .apk files are allowed. HTML/HTM files are not allowed."
        }

        val isApkMime = cleanMime == "application/vnd.android.package-archive"
        val isApkExt = cleanName.endsWith(".apk")
        if (!isApkExt && !isApkMime) {
            return false to "Please select a valid Android .apk file only (HTML/HTM files are blocked)."
        }

        if (headerBytes.size < 4 ||
            headerBytes[0] != APK_ZIP_MAGIC[0] ||
            headerBytes[1] != APK_ZIP_MAGIC[1] ||
            headerBytes[2] != APK_ZIP_MAGIC[2] ||
            headerBytes[3] != APK_ZIP_MAGIC[3]
        ) {
            return false to "Invalid APK file. Renamed HTML/HTM or corrupted files cannot be uploaded."
        }

        return true to null
    }

    fun hasValidApkMagicHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            val header = ByteArray(4)
            FileInputStream(file).use { input ->
                val read = input.read(header)
                read == 4 &&
                    header[0] == APK_ZIP_MAGIC[0] &&
                    header[1] == APK_ZIP_MAGIC[1] &&
                    header[2] == APK_ZIP_MAGIC[2] &&
                    header[3] == APK_ZIP_MAGIC[3]
            }
        }.getOrDefault(false)
    }

    suspend fun copyAndHashApk(
        context: Context,
        uri: Uri
    ): Result<SelectedApkInfo> = withContext(Dispatchers.IO) {
        try {
            val rawName = queryDisplayName(context, uri)
            val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()

            // Quick extension/MIME reject before copying huge files
            val quickLower = rawName?.trim().orEmpty().lowercase()
            val quickMime = mimeType?.trim().orEmpty().lowercase()
            if (BLOCKED_NON_APK_EXTENSIONS.any { quickLower.endsWith(it) } ||
                quickMime.startsWith("text/") ||
                quickMime.contains("html")
            ) {
                return@withContext Result.failure(
                    IllegalArgumentException("Only Android .apk files are allowed. HTML/HTM files are not allowed.")
                )
            }
            val isApkMime = quickMime == "application/vnd.android.package-archive"
            val isApkExt = quickLower.endsWith(".apk")
            if (!isApkExt && !isApkMime) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please select a valid .apk file only (HTML/HTM files are blocked).")
                )
            }

            // Read first 4 bytes to verify genuine APK (ZIP magic PK\x03\x04)
            val header = ByteArray(4)
            val headerRead = context.contentResolver.openInputStream(uri)?.use { it.read(header) } ?: 0
            val (allowed, reason) = isAllowedApkFile(rawName, mimeType, header.copyOf(headerRead.coerceAtLeast(0)))
            if (!allowed) {
                return@withContext Result.failure(
                    IllegalArgumentException(reason ?: "Invalid .apk file selected.")
                )
            }

            val fileName = rawName?.takeIf { it.isNotBlank() }?.let {
                if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk"
            } ?: "app_upload.apk"

            val dir = File(context.filesDir, "zeno_apks").apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(dir, "${System.currentTimeMillis()}_$safeName")

            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open selected APK file."))

            if (!hasValidApkMagicHeader(dest)) {
                dest.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid APK file. HTML/HTM or corrupted files cannot be uploaded.")
                )
            }

            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            Result.success(
                SelectedApkInfo(
                    uriString = uri.toString(),
                    fileName = fileName,
                    sizeBytes = totalBytes,
                    sha256 = sha256,
                    localPath = dest.absolutePath
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        appId: String,
        apkFileName: String,
        apkUrl: String,
        apkChunkCount: Int,
        expectedSha256: String,
        fetchChunk: suspend (Int) -> Result<String>,
        onProgress: (Float) -> Unit
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "zeno_downloads").apply { mkdirs() }
        val safeName = apkFileName.ifBlank { "$appId.apk" }.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(dir, "${appId}_$safeName")

        try {
            // 1. Check if a verified copy was saved locally on this device
            val localDir = File(context.filesDir, "zeno_apks")
            val matchingLocal = if (expectedSha256.isNotBlank() && localDir.exists()) {
                localDir.listFiles()?.firstOrNull { file ->
                    file.isFile && runCatching { computeSha256(file).equals(expectedSha256, true) }.getOrDefault(false)
                }
            } else null

            if (matchingLocal != null) {
                onProgress(0.35f)
                matchingLocal.copyTo(destFile, overwrite = true)
                onProgress(0.85f)
                val hash = computeSha256(destFile)
                exportToPublicDownloads(context, destFile, safeName)
                onProgress(1f)
                return@withContext Result.success(destFile to hash)
            }

            // 2. Direct cloud APK download via Firestore binary chunks (no HTTPS URL needed)
            if (apkChunkCount > 0) {
                val digest = MessageDigest.getInstance("SHA-256")
                FileOutputStream(destFile).use { output ->
                    for (idx in 0 until apkChunkCount) {
                        val chunkResult = fetchChunk(idx)
                        val b64 = chunkResult.getOrElse { err ->
                            if (destFile.exists()) destFile.delete()
                            val detail = err.cause?.message ?: err.message ?: "Network error"
                            return@withContext Result.failure(
                                IllegalStateException("Failed downloading APK part ${idx + 1}/$apkChunkCount: $detail")
                            )
                        }
                        val chunkBytes = Base64.decode(b64, Base64.DEFAULT)
                        digest.update(chunkBytes)
                        output.write(chunkBytes)
                        val pct = ((idx + 1).toFloat() / apkChunkCount.toFloat()).coerceIn(0.05f, 0.96f)
                        onProgress(pct)
                    }
                }
                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                if (expectedSha256.isNotBlank() && !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                    destFile.delete()
                    return@withContext Result.failure(
                        SecurityException("APK integrity verification failed (SHA-256 mismatch). File deleted for safety.")
                    )
                }
                if (!hasValidApkMagicHeader(destFile)) {
                    destFile.delete()
                    return@withContext Result.failure(
                        SecurityException("Downloaded file is not a valid Android APK (HTML/corrupted file blocked).")
                    )
                }
                exportToPublicDownloads(context, destFile, safeName)
                onProgress(1f)
                return@withContext Result.success(destFile to actualSha256)
            }

            // 3. Fallback for legacy HTTPS-only URL entries if any exist (never cleartext HTTP or HTML links)
            if (!isTrustedHttpsApkUrl(apkUrl)) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "This APK link is missing or blocked for security. Enable Firebase Storage in Firebase Console and re-publish a valid .apk file."
                    )
                )
            }

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "ZENO-STORE-Android/1.0")
            }

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Download server returned HTTP $code."))
                }
                val contentLength = conn.contentLengthLong
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (contentLength > 0L) {
                                onProgress((downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.96f))
                            } else {
                                onProgress(0.5f)
                            }
                        }
                    }
                }

                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                if (expectedSha256.isNotBlank() && !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                    destFile.delete()
                    return@withContext Result.failure(
                        SecurityException("APK integrity verification failed (SHA-256 mismatch). File deleted for safety.")
                    )
                }

                if (!hasValidApkMagicHeader(destFile)) {
                    destFile.delete()
                    return@withContext Result.failure(
                        SecurityException("Downloaded file is not a valid Android APK (HTML/corrupted response blocked).")
                    )
                }

                exportToPublicDownloads(context, destFile, safeName)
                onProgress(1f)
                Result.success(destFile to actualSha256)
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (destFile.exists()) destFile.delete()
            Result.failure(e)
        }
    }

    /**
     * Copies a verified APK into Downloads/ZENO_STORE on Android 10+ using zero-permission MediaStore.
     */
    private fun exportToPublicDownloads(context: Context, sourceFile: File, displayName: String) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return
        runCatching {
            val resolver = context.contentResolver
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, "${android.os.Environment.DIRECTORY_DOWNLOADS}/ZENO_STORE")
                put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                }
                val doneValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        }
    }

    fun findDownloadedApk(
        context: Context,
        appId: String,
        expectedSha256: String = "",
        verifyHash: Boolean = true
    ): File? {
        val dir = File(context.filesDir, "zeno_downloads")
        if (!dir.exists()) return null
        val candidate = dir.listFiles()?.firstOrNull { file ->
            file.isFile && file.name.startsWith("${appId}_") && file.length() > 0L
        } ?: return null
        if (verifyHash && expectedSha256.isNotBlank()) {
            val matches = runCatching { computeSha256(candidate).equals(expectedSha256, ignoreCase = true) }
                .getOrDefault(false)
            if (!matches) return null
        }
        return candidate
    }

    fun openDownloadsFolder(context: Context): Result<Unit> {
        return try {
            val intent = Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isTrustedHttpsApkUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isEmpty() || !clean.startsWith("https://", ignoreCase = true)) return false
        val parsed = runCatching { URL(clean) }.getOrNull() ?: return false
        val host = parsed.host?.lowercase().orEmpty()
        if (host.isBlank() || host == "localhost" || host == "127.0.0.1" || host.startsWith("10.") || host.startsWith("192.168.")) {
            return false
        }
        val pathLower = parsed.path.orEmpty().lowercase()
        if (BLOCKED_NON_APK_EXTENSIONS.any { pathLower.endsWith(it) }) {
            return false
        }
        return true
    }

    fun openInBrowserDownload(context: Context, apkUrl: String): Result<Unit> {
        val clean = apkUrl.trim()
        if (!isTrustedHttpsApkUrl(clean)) {
            return Result.failure(IllegalArgumentException("Direct browser download requires a valid HTTPS APK link (HTML/HTTP links blocked)."))
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.exists() || apkFile.length() <= 0L) {
                return Result.failure(IllegalStateException("APK file not found on device. Please download again."))
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(settingsIntent) }
                return Result.failure(
                    SecurityException("Please allow \"Install unknown apps\" for ZENO STORE, then tap Install APK again.")
                )
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
