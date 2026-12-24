package com.example.kinohub

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.ImageView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object ImageLoader {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    private val cache = object : LruCache<String, Bitmap>((maxKb / 8).coerceAtLeast(4096)) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun clear() {
        cache.evictAll()
    }

    fun load(
        scope: CoroutineScope,
        url: String,
        target: ImageView,
        onLoaded: (Boolean) -> Unit = {}
    ) {
        target.tag = url
        if (url.isBlank()) {
            target.setImageDrawable(null)
            onLoaded(false)
            return
        }
        cache.get(url)?.let {
            target.setImageBitmap(it)
            onLoaded(true)
            return
        }
        target.setImageDrawable(null)
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { fetchBitmap(url) }
            if (target.tag == url) {
                if (bmp != null) {
                    cache.put(url, bmp)
                    target.setImageBitmap(bmp)
                    onLoaded(true)
                } else {
                    onLoaded(false)
                }
            }
        }
    }

    private fun fetchBitmap(urlString: String): Bitmap? {
        return try {
            val conn = URL(urlString).openConnection() as HttpURLConnection
            conn.connectTimeout = 7000
            conn.readTimeout = 7000
            conn.instanceFollowRedirects = true
            try {
                conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }
}
