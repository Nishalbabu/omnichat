package com.omnichat.app.integration.telegram

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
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
