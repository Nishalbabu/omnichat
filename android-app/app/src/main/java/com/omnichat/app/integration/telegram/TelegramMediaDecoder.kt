package com.omnichat.app.integration.telegram

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Immutable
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
                    inPreferredConfig = preferredBitmapConfig(localPath, maxDimPx)
                }
                val bitmap = BitmapFactory.decodeFile(localPath, decodeOpts) ?: return@synchronized null
                val imageBitmap = bitmap.asImageBitmap()
                memoryCache.put(key, imageBitmap)
                imageBitmap
            }
        }
    }

    /**
     * Warms the LRU bitmap cache off the main thread for upcoming visible chat thumbnails
     * so fast scroll hits RAM synchronously on frame 0.
     */
    suspend fun prefetchBitmaps(paths: List<String>, maxDimPx: Int = 640) {
        for (path in paths) {
            if (path.isBlank()) continue
            if (getCachedBitmap(path, maxDimPx) == null) {
                decodeSampledBitmap(path, maxDimPx)
            }
        }
    }

    fun clearCache() {
        memoryCache.evictAll()
    }

    /**
     * Uses 16-bit RGB_565 (50% less RAM, 2x LRU cache capacity) for opaque thumbnails and avatars,
     * keeping ARGB_8888 for stickers, transparent PNG/WebP images, and zoomed full-screen photos.
     */
    internal fun preferredBitmapConfig(localPath: String, maxDimPx: Int): Bitmap.Config {
        val ext = localPath.substringAfterLast('.', "").lowercase()
        val mayHaveAlpha = ext == "png" || ext == "webp" || ext == "gif"
        return if (maxDimPx <= 640 && !mayHaveAlpha) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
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
    val uriString: String,
    val mimeType: String,
    val sizeBytes: Long,
    val alreadyExisted: Boolean = false
)

@Immutable
data class DownloadedDeviceFile(
    val id: String,
    val displayName: String,
    val uriString: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateModifiedMillis: Long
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
                val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext()) {
                    val existingSize = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else -1L
                    if (existingSize == sourceFile.length() && idIdx >= 0) {
                        val existingUri = ContentUris.withAppendedId(collection, cursor.getLong(idIdx))
                        return@runCatching SavedTelegramDownloadResult(
                            displayName = finalFileName,
                            displayPath = "Downloads/Telegram/$finalFileName",
                            uriString = existingUri.toString(),
                            mimeType = resolvedMime,
                            sizeBytes = sourceFile.length(),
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
                uriString = destinationUri.toString(),
                mimeType = resolvedMime,
                sizeBytes = sourceFile.length(),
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
                    uriString = Uri.fromFile(targetFile).toString(),
                    mimeType = resolvedMime,
                    sizeBytes = targetFile.length(),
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
                uriString = Uri.fromFile(targetFile).toString(),
                mimeType = resolvedMime,
                sizeBytes = targetFile.length(),
                alreadyExisted = false
            )
        }
    }
}

/**
 * Lists files currently stored in public `Downloads/Telegram` so the Downloads tab reflects actual device storage.
 */
suspend fun loadDeviceTelegramDownloads(context: Context): List<DownloadedDeviceFile> = withContext(Dispatchers.IO) {
    val result = ArrayList<DownloadedDeviceFile>()
    val appCtx = context.applicationContext
    val mimeMap = MimeTypeMap.getSingleton()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.IS_PENDING
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("%Telegram%")
        runCatching {
            appCtx.contentResolver.query(
                collection,
                projection,
                selection,
                args,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val pendingIdx = cursor.getColumnIndex(MediaStore.MediaColumns.IS_PENDING)
                while (cursor.moveToNext()) {
                    if (pendingIdx >= 0 && cursor.getInt(pendingIdx) == 1) continue
                    val id = cursor.getLong(idIdx)
                    val name = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: "Telegram File"
                    val size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    if (size <= 0L) continue
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val mime = cursor.getString(mimeIdx)?.takeIf { it.isNotBlank() }
                        ?: ext.takeIf { it.isNotBlank() }?.let { mimeMap.getMimeTypeFromExtension(it) }
                        ?: "application/octet-stream"
                    val modifiedMs = cursor.getLong(modIdx) * 1000L
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    result.add(
                        DownloadedDeviceFile(
                            id = uri,
                            displayName = name,
                            uriString = uri,
                            mimeType = mime,
                            sizeBytes = size,
                            dateModifiedMillis = modifiedMs
                        )
                    )
                }
            }
        }
    } else {
        @Suppress("DEPRECATION")
        val telegramDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Telegram"
        )
        val files = telegramDir.listFiles()?.filter { it.isFile && it.length() > 0L }.orEmpty()
        files.sortedByDescending { it.lastModified() }.forEach { f ->
            val ext = f.extension.lowercase()
            val mime = ext.takeIf { it.isNotBlank() }?.let { mimeMap.getMimeTypeFromExtension(it) }
                ?: "application/octet-stream"
            val uri = Uri.fromFile(f).toString()
            result.add(
                DownloadedDeviceFile(
                    id = uri,
                    displayName = f.name,
                    uriString = uri,
                    mimeType = mime,
                    sizeBytes = f.length(),
                    dateModifiedMillis = f.lastModified()
                )
            )
        }
    }
    result
}

suspend fun doesDeviceDownloadExist(context: Context, uriString: String?): Boolean = withContext(Dispatchers.IO) {
    if (uriString.isNullOrBlank()) return@withContext false
    val uri = Uri.parse(uriString)
    return@withContext if (uri.scheme == "file") {
        val f = uri.path?.let { File(it) }
        f != null && f.exists() && f.length() > 0L
    } else {
        runCatching {
            context.applicationContext.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }
}

fun openDeviceDownloadWithSystemApp(
    context: Context,
    uriString: String,
    mimeType: String?
): String? {
    return try {
        val rawUri = Uri.parse(uriString)
        val launchUri = if (rawUri.scheme == "file") {
            val file = rawUri.path?.let { File(it) }
                ?: return "Downloaded file is unavailable."
            if (!file.exists()) return "Downloaded file no longer exists in Downloads/Telegram."
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } else {
            rawUri
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(launchUri, mimeType?.takeIf { it.isNotBlank() } ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        "No installed app can open this file type (${mimeType ?: "*/*"})."
    } catch (e: Exception) {
        e.message ?: "Unable to open downloaded file."
    }
}

suspend fun deleteDeviceDownload(context: Context, uriString: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            uri.path?.let { File(it).delete() } ?: false
        } else {
            context.applicationContext.contentResolver.delete(uri, null, null) > 0
        }
    }.getOrDefault(false)
}
