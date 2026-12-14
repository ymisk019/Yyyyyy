package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class WallpaperMediaManager(private val context: Context) {

  private val wallpaperDir: File = File(context.filesDir, "wallpapers").apply { mkdirs() }

  suspend fun saveWallpaperImage(uri: Uri, maxDimPx: Int = 1920): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
          BitmapFactory.decodeStream(it, null, bounds)
        }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return@withContext null

        var sample = 1
        while ((rawW / sample) > maxDimPx || (rawH / sample) > maxDimPx) {
          sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
          BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@withContext null

        val scale = minOf(maxDimPx.toFloat() / decoded.width, maxDimPx.toFloat() / decoded.height, 1f)
        val outBitmap = if (scale < 1f) {
          Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
          ).also { if (it !== decoded) decoded.recycle() }
        } else {
          decoded
        }

        clearOldWallpapers()
        val fileName = "wall_img_${UUID.randomUUID()}.jpg"
        val outFile = File(wallpaperDir, fileName)
        FileOutputStream(outFile).use { fos ->
          outBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        outBitmap.recycle()
        fileName
      }.getOrNull()
    }

  suspend fun saveWallpaperVideo(uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      clearOldWallpapers()
      val fileName = "wall_vid_${UUID.randomUUID()}.mp4"
      val outFile = File(wallpaperDir, fileName)
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(outFile).use { output ->
          input.copyTo(output)
        }
      } ?: return@withContext null
      if (outFile.length() == 0L) {
        outFile.delete()
        return@withContext null
      }
      fileName
    }.getOrNull()
  }

  suspend fun loadWallpaperBitmap(fileName: String, blurRadius: Int): Bitmap? =
    withContext(Dispatchers.IO) {
      val file = File(wallpaperDir, fileName)
      if (!file.exists()) return@withContext null
      if (blurRadius <= 0) {
        return@withContext BitmapFactory.decodeFile(file.absolutePath)?.also { it.prepareToDraw() }
      }
      // Fast lightweight downsampled blur tuned for MediaTek MT6750
      val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
      val small = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
      val targetW = small.width.coerceAtMost(360).coerceAtLeast(16)
      val targetH = ((small.height.toFloat() / small.width) * targetW).toInt().coerceAtLeast(16)
      val scaled = if (small.width > 360) {
        Bitmap.createScaledBitmap(small, targetW, targetH, true).also {
          if (it !== small) small.recycle()
        }
      } else {
        small
      }
      val mutable = scaled.copy(Bitmap.Config.ARGB_8888, true)
      if (mutable !== scaled) scaled.recycle()
      fastBoxBlur(mutable, (blurRadius / 2).coerceIn(1, 12))
      mutable.prepareToDraw()
      mutable
    }

  fun getVideoFile(fileName: String): File? {
    val file = File(wallpaperDir, fileName)
    return file.takeIf { it.exists() }
  }

  fun clearOldWallpapers() {
    runCatching {
      wallpaperDir.listFiles()?.forEach { it.delete() }
    }
  }

  suspend fun writeTextToUri(uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(content.toByteArray(Charsets.UTF_8))
      } ?: return@withContext false
      true
    }.getOrDefault(false)
  }

  suspend fun readTextFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openInputStream(uri)?.use { input ->
        input.bufferedReader(Charsets.UTF_8).readText()
      }
    }.getOrNull()
  }

  private fun fastBoxBlur(bitmap: Bitmap, radius: Int) {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    val temp = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val div = radius * 2 + 1

    // Horizontal pass
    for (y in 0 until h) {
      val rowOffset = y * w
      var rSum = 0
      var gSum = 0
      var bSum = 0
      for (i in -radius..radius) {
        val c = pixels[rowOffset + i.coerceIn(0, w - 1)]
        rSum += (c ushr 16) and 0xFF
        gSum += (c ushr 8) and 0xFF
        bSum += c and 0xFF
      }
      for (x in 0 until w) {
        temp[rowOffset + x] = (0xFF shl 24) or
          ((rSum / div) shl 16) or
          ((gSum / div) shl 8) or
          (bSum / div)

        val addIdx = (x + radius + 1).coerceIn(0, w - 1)
        val remIdx = (x - radius).coerceIn(0, w - 1)
        val cAdd = pixels[rowOffset + addIdx]
        val cRem = pixels[rowOffset + remIdx]
        rSum += ((cAdd ushr 16) and 0xFF) - ((cRem ushr 16) and 0xFF)
        gSum += ((cAdd ushr 8) and 0xFF) - ((cRem ushr 8) and 0xFF)
        bSum += (cAdd and 0xFF) - (cRem and 0xFF)
      }
    }

    // Vertical pass
    for (x in 0 until w) {
      var rSum = 0
      var gSum = 0
      var bSum = 0
      for (i in -radius..radius) {
        val c = temp[i.coerceIn(0, h - 1) * w + x]
        rSum += (c ushr 16) and 0xFF
        gSum += (c ushr 8) and 0xFF
        bSum += c and 0xFF
      }
      for (y in 0 until h) {
        pixels[y * w + x] = (0xFF shl 24) or
          ((rSum / div) shl 16) or
          ((gSum / div) shl 8) or
          (bSum / div)

        val addIdx = (y + radius + 1).coerceIn(0, h - 1)
        val remIdx = (y - radius).coerceIn(0, h - 1)
        val cAdd = temp[addIdx * w + x]
        val cRem = temp[remIdx * w + x]
        rSum += ((cAdd ushr 16) and 0xFF) - ((cRem ushr 16) and 0xFF)
        gSum += ((cAdd ushr 8) and 0xFF) - ((cRem ushr 8) and 0xFF)
        bSum += (cAdd and 0xFF) - (cRem and 0xFF)
      }
    }

    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
  }
}
