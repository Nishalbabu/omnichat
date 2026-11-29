package com.omnichat.app.integration.telegram

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Memory-bounded LRU image cache and off-main-thread sampled bitmap decoder
 * for TDLib avatars, inline photo previews, and zoomed media views.
 */
object TelegramMediaDecoder {
    private const val MAX_CACHE_BYTES = 32 * 1024 * 1024 // 32 MiB cap keeps avatars & media hot during fast scroll

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(3)

    private val memoryCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.asAndroidBitmap().allocationByteCount
    }

    private val decodeLocks = ConcurrentHashMap<String, Any>()

    fun getCachedBitmap(localPath: String?, maxDimPx: Int): ImageBitmap? {
        val clean = localPath?.takeIf { it.isNotBlank() } ?: return null
        return memoryCache.get(cacheKey(clean, maxDimPx))
    }

    suspend fun decodeSampledBitmap(localPath: String, maxDimPx: Int): ImageBitmap? {
        if (localPath.isBlank()) return null
        val key = cacheKey(localPath, maxDimPx)
        memoryCache.get(key)?.let { return it }

        return withContext(decodeDispatcher) {
            val lock = decodeLocks.computeIfAbsent(key) { Any() }
            synchronized(lock) {
                memoryCache.get(key)?.let { return@synchronized it }

                val file = File(localPath)
                if (!file.exists() || !file.canRead() || file.length() <= 0L) {
                    return@synchronized null
                }

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(localPath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return@synchronized null
                }

                val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bitmap = BitmapFactory.decodeFile(localPath, decodeOpts) ?: return@synchronized null
                val imageBitmap = bitmap.asImageBitmap()
                memoryCache.put(key, imageBitmap)
                imageBitmap
            }
        }
    }

    fun clearCache() {
        memoryCache.evictAll()
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxDimPx: Int): Int {
        if (maxDimPx <= 0) return 1
        var sampleSize = 1
        while ((width / sampleSize) > maxDimPx * 2 || (height / sampleSize) > maxDimPx * 2) {
            sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }

    private fun cacheKey(localPath: String, maxDimPx: Int): String = "$localPath@$maxDimPx"
}

/**
 * Decodes local TDLib image/WebP files safely on [Dispatchers.IO] while hitting the RAM cache
 * synchronously on frame 0 so LazyColumn scrolling remains smooth with zero flicker.
 */
@Composable
fun rememberTelegramBitmap(localPath: String?, maxDimPx: Int): ImageBitmap? {
    val cached = remember(localPath, maxDimPx) {
        TelegramMediaDecoder.getCachedBitmap(localPath, maxDimPx)
    }
    if (cached != null || localPath.isNullOrBlank()) {
        return cached
    }
    val decoded by produceState<ImageBitmap?>(initialValue = null, key1 = localPath, key2 = maxDimPx) {
        value = TelegramMediaDecoder.decodeSampledBitmap(localPath, maxDimPx)
    }
    return decoded
}

/**
 * Opens downloaded Telegram documents or videos in Android's native viewer via [FileProvider].
 * Returns `null` on success or a user-facing error message if unavailable.
 */
fun openTelegramFileWithSystemApp(
    context: Context,
    localPath: String,
    mimeType: String?
): String? {
    val file = File(localPath)
    if (!file.exists()) {
        return "Downloaded file no longer exists on disk. Tap to download again."
    }
    return try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType?.takeIf { it.isNotBlank() } ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        "No installed app can open this file type (${mimeType ?: file.extension})."
    } catch (e: Exception) {
        e.message ?: "Unable to open downloaded file."
    }
}

data class SavedTelegramDownloadResult(
    val displayName: String,
    val displayPath: String,
    val alreadyExisted: Boolean = false
)

/**
 * Exports a completed TDLib local file into public storage under `Downloads/Telegram`
 * using [MediaStore.Downloads] on Android 10+ (API 29+) and public external Downloads on API 26–28.
 */
suspend fun saveFileToPublicTelegramDownloads(
    context: Context,
    sourcePath: String,
    desiredFileName: String?,
    mimeType: String?
): Result<SavedTelegramDownloadResult> = withContext(Dispatchers.IO) {
    runCatching {
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists() || !sourceFile.canRead() || sourceFile.length() <= 0L) {
            throw IllegalStateException("File is not finished downloading yet.")
        }

        val mimeMap = MimeTypeMap.getSingleton()
        val rawBaseName = desiredFileName?.trim()?.takeIf { it.isNotBlank() } ?: sourceFile.name
        val cleanBase = rawBaseName.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").ifBlank { "telegram_file" }

        val sourceExt = sourceFile.extension.takeIf { it.isNotBlank() }
        val mimeExt = mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
            ?.let { mimeMap.getExtensionFromMimeType(it.lowercase()) }
        val resolvedExt = sourceExt ?: mimeExt ?: when {
            mimeType?.startsWith("image/") == true -> "jpg"
            mimeType?.startsWith("video/") == true -> "mp4"
            mimeType?.startsWith("audio/") == true -> "ogg"
            else -> null
        }

        val finalFileName = if (cleanBase.contains('.')) {
            cleanBase
        } else if (!resolvedExt.isNullOrBlank()) {
            "$cleanBase.$resolvedExt"
        } else {
            cleanBase
        }

        val fileExtForMime = finalFileName.substringAfterLast('.', "").lowercase()
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: fileExtForMime.takeIf { it.isNotBlank() }?.let { mimeMap.getMimeTypeFromExtension(it) }
            ?: "application/octet-stream"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.applicationContext.contentResolver
            val relativeFolder = "${Environment.DIRECTORY_DOWNLOADS}/Telegram"
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI

            // Avoid duplicate copies if identical filename + byte size is already present in Download/Telegram.
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.SIZE
            )
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            val args = arrayOf(finalFileName, "%Telegram%")
            resolver.query(collection, projection, selection, args, null)?.use { cursor ->
                val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext()) {
                    val existingSize = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else -1L
                    if (existingSize == sourceFile.length()) {
                        return@runCatching SavedTelegramDownloadResult(
                            displayName = finalFileName,
                            displayPath = "Downloads/Telegram/$finalFileName",
                            alreadyExisted = true
                        )
                    }
                }
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, finalFileName)
                put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destinationUri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Unable to create file inside Downloads/Telegram.")

            try {
                resolver.openOutputStream(destinationUri)?.use { output ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: throw IllegalStateException("Unable to open Downloads/Telegram output stream.")

                val doneValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(destinationUri, doneValues, null, null)
            } catch (e: Exception) {
                runCatching { resolver.delete(destinationUri, null, null) }
                throw e
            }

            SavedTelegramDownloadResult(
                displayName = finalFileName,
                displayPath = "Downloads/Telegram/$finalFileName",
                alreadyExisted = false
            )
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val telegramDir = File(downloadsDir, "Telegram").apply {
                if (!exists()) mkdirs()
            }
            var targetFile = File(telegramDir, finalFileName)
            if (targetFile.exists() && targetFile.length() == sourceFile.length()) {
                return@runCatching SavedTelegramDownloadResult(
                    displayName = targetFile.name,
                    displayPath = "Downloads/Telegram/${targetFile.name}",
                    alreadyExisted = true
                )
            }
            val dot = finalFileName.lastIndexOf('.')
            val stem = if (dot > 0) finalFileName.substring(0, dot) else finalFileName
            val suffixExt = if (dot > 0) finalFileName.substring(dot) else ""
            var counter = 1
            while (targetFile.exists()) {
                targetFile = File(telegramDir, "$stem ($counter)$suffixExt")
                counter++
            }
            try {
                sourceFile.inputStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
            } catch (sec: SecurityException) {
                throw IllegalStateException("Storage access denied when saving to Downloads/Telegram.", sec)
            }
            MediaScannerConnection.scanFile(
                context.applicationContext,
                arrayOf(targetFile.absolutePath),
                arrayOf(resolvedMime),
                null
            )
            SavedTelegramDownloadResult(
                displayName = targetFile.name,
                displayPath = "Downloads/Telegram/${targetFile.name}",
                alreadyExisted = false
            )
        }
    }
}
