package com.tagpot.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.io.InputStream

/** 极简异步图片加载：内存 LruCache + 线程池，不依赖第三方库。 */
object ImageLoader {
    private val cache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L) / 6L).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
    private val pool = java.util.concurrent.Executors.newFixedThreadPool(4)
    private val main = Handler(Looper.getMainLooper())

    fun bind(iv: ImageView, key: String, fetcher: () -> Bitmap?) {
        iv.tag = key
        val hit = cache.get(key)
        if (hit != null) {
            iv.setImageBitmap(hit)
            return
        }
        iv.setImageDrawable(null)
        pool.execute {
            val bmp = try {
                fetcher()
            } catch (_: Exception) {
                null
            }
            if (bmp != null) cache.put(key, bmp)
            main.post {
                if (iv.tag == key && bmp != null) iv.setImageBitmap(bmp)
            }
        }
    }

    fun decodeBytes(bytes: ByteArray, reqW: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val opts = BitmapFactory.Options()
        opts.inSampleSize = sampleSize(bounds.outWidth, reqW)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun decodeLocal(ctx: Context, uri: Uri, reqW: Int): Bitmap? {
        var input: InputStream = ctx.contentResolver.openInputStream(uri) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(input, null, bounds)
        input.close()
        val opts = BitmapFactory.Options()
        opts.inSampleSize = sampleSize(bounds.outWidth, reqW)
        input = ctx.contentResolver.openInputStream(uri) ?: return null
        val bmp = BitmapFactory.decodeStream(input, null, opts)
        input.close()
        return bmp
    }

    fun localBounds(ctx: Context, uri: Uri): Pair<Int, Int>? {
        return try {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(input, null, o)
                if (o.outWidth > 0 && o.outHeight > 0) o.outWidth to o.outHeight else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun sampleSize(w: Int, reqW: Int): Int {
        var s = 1
        if (w > 0 && reqW > 0) {
            while (w / (s * 2) >= reqW) s *= 2
        }
        return s
    }
}
