package com.onek.rnbstar.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object RnBStarImageLoader {
    private const val MAX_MEM_KB = 24 * 1024
    private const val MAX_DIM_PX = 768

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val memCache = object : LruCache<String, Bitmap>(MAX_MEM_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    @Volatile
    private var diskDir: File? = null

    fun init(context: Context) {
        if (diskDir == null) {
            diskDir = File(context.applicationContext.cacheDir, "rnbstar_img_cache").apply {
                mkdirs()
            }
        }
    }

    suspend fun load(url: String): Bitmap? = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) return@withContext null

        memCache.get(cleanUrl)?.let { return@withContext it }

        val dir = diskDir
        val file = dir?.let { File(it, sha256(cleanUrl)) }
        if (file != null && file.exists() && file.length() > 0L) {
            decodeSampled(file.readBytes())?.let {
                memCache.put(cleanUrl, it)
                return@withContext it
            }
        }

        val bytes = runCatching {
            val req = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "RnBStar-Android/1.0")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) null else res.body?.bytes()
            }
        }.getOrNull() ?: return@withContext null

        val bmp = decodeSampled(bytes) ?: return@withContext null
        if (file != null) {
            runCatching { file.writeBytes(bytes) }
        }
        memCache.put(cleanUrl, bmp)
        bmp
    }

    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > MAX_DIM_PX || bounds.outHeight / sample > MAX_DIM_PX) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
