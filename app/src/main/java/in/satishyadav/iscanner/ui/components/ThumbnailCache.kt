package `in`.satishyadav.iscanner.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared in-memory LRU thumbnail cache for S1 and S5 so scrolling document lists and
 * thumbnail strips never re-decodes full-size JPEGs on every recomposition.
 */
object ThumbnailCache {

    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun loadThumbnail(path: String, maxDimensionPx: Int = 280): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null

        val key = "$path@${file.lastModified()}#$maxDimensionPx"
        cache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            var longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / 2 >= maxDimensionPx) {
                longest /= 2
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
            if (decoded != null) {
                cache.put(key, decoded)
            }
            decoded
        }
    }
}
