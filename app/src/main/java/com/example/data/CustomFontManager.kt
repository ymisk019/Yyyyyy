package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import com.example.model.CustomFontInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class CustomFontManager(private val context: Context) {

  private val fontsDir: File = File(context.filesDir, "custom_fonts").apply { mkdirs() }
  private val loadedFamilies = mutableMapOf<String, FontFamily>()

  suspend fun importFontFromUri(uri: Uri): CustomFontInfo? = withContext(Dispatchers.IO) {
    runCatching {
      val displayName = resolveDisplayName(uri)
      val ext = displayName.substringAfterLast('.', "").lowercase()
      val tempFile = File(context.cacheDir, "tmp_font_${UUID.randomUUID()}.${ext.ifBlank { "ttf" }}")

      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(tempFile).use { output ->
          input.copyTo(output)
        }
      } ?: return@withContext null

      if (!isValidFontHeader(tempFile)) {
        tempFile.delete()
        return@withContext null
      }

      // Validate that Android's Skia/FreeType engine can actually parse this font file
      val typeface = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
      if (typeface == null) {
        tempFile.delete()
        return@withContext null
      }

      val id = UUID.randomUUID().toString()
      val safeExt = if (ext == "otf") "otf" else "ttf"
      val destName = "font_${id}.$safeExt"
      val destFile = File(fontsDir, destName)
      tempFile.copyTo(destFile, overwrite = true)
      tempFile.delete()

      val cleanLabel = displayName
        .substringBeforeLast('.')
        .ifBlank { "Custom Font" }

      loadedFamilies[destName] = FontFamily(Typeface.createFromFile(destFile))
      CustomFontInfo(id = id, displayName = cleanLabel, fileName = destName)
    }.getOrNull()
  }

  fun getFontFamily(fileName: String): FontFamily? {
    loadedFamilies[fileName]?.let { return it }
    val file = File(fontsDir, fileName)
    if (!file.exists()) return null
    return runCatching {
      val typeface = Typeface.createFromFile(file)
      FontFamily(typeface).also { loadedFamilies[fileName] = it }
    }.getOrNull()
  }

  fun deleteFontFile(fileName: String) {
    loadedFamilies.remove(fileName)
    runCatching { File(fontsDir, fileName).delete() }
  }

  fun clearAllFonts() {
    loadedFamilies.clear()
    runCatching { fontsDir.listFiles()?.forEach { it.delete() } }
  }

  private fun resolveDisplayName(uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) {
            cursor.getString(idx)?.takeIf { it.isNotBlank() }?.let { return it }
          }
        }
      }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "custom_font.ttf"
  }

  private fun isValidFontHeader(file: File): Boolean {
    if (!file.exists() || file.length() < 12) return false
    val header = ByteArray(4)
    file.inputStream().use { if (it.read(header) < 4) return false }
    val b0 = header[0].toInt() and 0xFF
    val b1 = header[1].toInt() and 0xFF
    val b2 = header[2].toInt() and 0xFF
    val b3 = header[3].toInt() and 0xFF

    val isTtf = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
    val isTrue = b0 == 't'.code && b1 == 'r'.code && b2 == 'u'.code && b3 == 'e'.code
    val isOtf = b0 == 'O'.code && b1 == 'T'.code && b2 == 'T'.code && b3 == 'O'.code
    val isTtc = b0 == 't'.code && b1 == 't'.code && b2 == 'c'.code && b3 == 'f'.code
    return isTtf || isTrue || isOtf || isTtc
  }
}
