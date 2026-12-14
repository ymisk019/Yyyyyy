package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import com.example.model.IconPackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ParsedIconPack(
  val packageName: String,
  val componentToDrawable: Map<String, String>,
  val packageFallbackToDrawable: Map<String, String>,
  val allDrawableNames: List<String>,
  val iconBacks: List<String>,
  val iconMask: String?,
  val iconUpon: String?,
  val scale: Float,
)

class IconPackManager(private val context: Context) {

  private val packageManager: PackageManager = context.packageManager
  private val customIconsDir: File = File(context.filesDir, "custom_icons").apply { mkdirs() }
  private val parsedPackCache = mutableMapOf<String, ParsedIconPack>()

  suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
    val actions = listOf(
      "org.adw.launcher.THEMES",
      "com.novalauncher.THEME",
      "com.gau.go.launcherex.theme",
      "com.anddoes.launcher.THEME",
      "com.teslacoilsw.launcher.THEME",
    )
    val found = linkedMapOf<String, IconPackInfo>()
    for (action in actions) {
      val intent = Intent(action)
      val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
      } else {
        @Suppress("DEPRECATION")
        packageManager.queryIntentActivities(intent, 0)
      }
      for (info in list) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == context.packageName || pkg in found) continue
        val label = info.loadLabel(packageManager)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
          ?: pkg
        found[pkg] = IconPackInfo(packageName = pkg, label = label)
      }
    }
    found.values.sortedBy { it.label.lowercase() }
  }

  suspend fun getParsedIconPack(packageName: String): ParsedIconPack? = withContext(Dispatchers.IO) {
    parsedPackCache[packageName]?.let { return@withContext it }
    val packRes = runCatching { packageManager.getResourcesForApplication(packageName) }
      .getOrNull() ?: return@withContext null

    val componentMap = mutableMapOf<String, String>()
    val packageFallbackMap = mutableMapOf<String, String>()
    val allDrawables = linkedSetOf<String>()
    val iconBacks = mutableListOf<String>()
    var iconMask: String? = null
    var iconUpon: String? = null
    var scale = 1f

    fun parseXmlParser(parser: XmlPullParser, collectDrawablesOnly: Boolean = false) {
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG) {
          when (parser.name) {
            "item" -> {
              val componentAttr = parser.getAttributeValue(null, "component")
              val drawableAttr = parser.getAttributeValue(null, "drawable")
              if (!drawableAttr.isNullOrBlank()) {
                allDrawables.add(drawableAttr)
                if (!collectDrawablesOnly && !componentAttr.isNullOrBlank()) {
                  extractComponentKey(componentAttr)?.let { key ->
                    componentMap[key] = drawableAttr
                    val pkg = key.substringBefore('/')
                    packageFallbackMap.putIfAbsent(pkg, drawableAttr)
                  }
                }
              }
            }
            "iconback" -> if (!collectDrawablesOnly) {
              for (i in 0 until parser.attributeCount) {
                val attrVal = parser.getAttributeValue(i)
                if (!attrVal.isNullOrBlank()) iconBacks.add(attrVal)
              }
            }
            "iconmask" -> if (!collectDrawablesOnly) {
              val img = parser.getAttributeValue(null, "img1")
                ?: parser.getAttributeValue(null, "img")
              if (!img.isNullOrBlank()) iconMask = img
            }
            "iconupon" -> if (!collectDrawablesOnly) {
              val img = parser.getAttributeValue(null, "img1")
                ?: parser.getAttributeValue(null, "img")
              if (!img.isNullOrBlank()) iconUpon = img
            }
            "scale" -> if (!collectDrawablesOnly) {
              parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let {
                scale = it.coerceIn(0.4f, 1.2f)
              }
            }
          }
        }
        event = parser.next()
      }
    }

    // 1. Parse res/xml/appfilter.xml or assets/appfilter.xml
    val appfilterResId = packRes.getIdentifier("appfilter", "xml", packageName)
    if (appfilterResId != 0) {
      runCatching {
        packRes.getXml(appfilterResId).use { parser -> parseXmlParser(parser) }
      }
    } else {
      runCatching {
        packRes.assets.open("appfilter.xml").use { stream ->
          val parser = XmlPullParserFactory.newInstance().newPullParser()
          parser.setInput(stream, "UTF-8")
          parseXmlParser(parser)
        }
      }
    }

    // 2. Also inspect drawable.xml if present to enrich browsable icon gallery
    val drawableXmlId = packRes.getIdentifier("drawable", "xml", packageName)
    if (drawableXmlId != 0) {
      runCatching {
        packRes.getXml(drawableXmlId).use { parser -> parseXmlParser(parser, collectDrawablesOnly = true) }
      }
    } else {
      runCatching {
        packRes.assets.open("drawable.xml").use { stream ->
          val parser = XmlPullParserFactory.newInstance().newPullParser()
          parser.setInput(stream, "UTF-8")
          parseXmlParser(parser, collectDrawablesOnly = true)
        }
      }
    }

    val parsed = ParsedIconPack(
      packageName = packageName,
      componentToDrawable = componentMap,
      packageFallbackToDrawable = packageFallbackMap,
      allDrawableNames = allDrawables.toList(),
      iconBacks = iconBacks,
      iconMask = iconMask,
      iconUpon = iconUpon,
      scale = scale,
    )
    parsedPackCache[packageName] = parsed
    parsed
  }

  suspend fun loadDrawableFromPack(packageName: String, drawableName: String): Drawable? =
    withContext(Dispatchers.IO) {
      val packRes = runCatching { packageManager.getResourcesForApplication(packageName) }
        .getOrNull() ?: return@withContext null
      loadDrawableByName(packRes, packageName, drawableName)
    }

  suspend fun applyIconPackMask(
    packageName: String,
    pack: ParsedIconPack,
    sourceDrawable: Drawable,
    sizePx: Int,
  ): Bitmap? = withContext(Dispatchers.IO) {
    if (pack.iconBacks.isEmpty() && pack.iconMask == null && pack.iconUpon == null) {
      return@withContext null
    }
    val packRes = runCatching { packageManager.getResourcesForApplication(packageName) }
      .getOrNull() ?: return@withContext null

    val result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)

    val backName = pack.iconBacks.firstOrNull()
    val backDrawable = backName?.let { loadDrawableByName(packRes, packageName, it) }
    val maskDrawable = pack.iconMask?.let { loadDrawableByName(packRes, packageName, it) }
    val uponDrawable = pack.iconUpon?.let { loadDrawableByName(packRes, packageName, it) }

    val iconLayer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val iconCanvas = Canvas(iconLayer)
    val scaledSize = (sizePx * pack.scale).toInt().coerceIn(1, sizePx)
    val pad = (sizePx - scaledSize) / 2
    sourceDrawable.setBounds(pad, pad, pad + scaledSize, pad + scaledSize)
    sourceDrawable.draw(iconCanvas)

    if (maskDrawable != null) {
      val maskBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
      val maskCanvas = Canvas(maskBitmap)
      maskDrawable.setBounds(0, 0, sizePx, sizePx)
      maskDrawable.draw(maskCanvas)
      val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
      }
      iconCanvas.drawBitmap(maskBitmap, 0f, 0f, maskPaint)
      maskBitmap.recycle()
    }

    if (backDrawable != null) {
      backDrawable.setBounds(0, 0, sizePx, sizePx)
      backDrawable.draw(canvas)
    }
    canvas.drawBitmap(iconLayer, 0f, 0f, null)
    iconLayer.recycle()

    if (uponDrawable != null) {
      uponDrawable.setBounds(0, 0, sizePx, sizePx)
      uponDrawable.draw(canvas)
    }

    result.prepareToDraw()
    result
  }

  suspend fun saveCustomImageFromUri(uri: Uri, maxSizePx: Int = 144): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return@withContext null

        var sample = 1
        while ((rawW / sample) > maxSizePx * 2 || (rawH / sample) > maxSizePx * 2) {
          sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val scale = minOf(maxSizePx.toFloat() / decoded.width, maxSizePx.toFloat() / decoded.height, 1f)
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val finalBitmap = if (targetW != decoded.width || targetH != decoded.height) {
          Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it !== decoded) decoded.recycle()
          }
        } else {
          decoded
        }

        val fileName = "icon_${UUID.randomUUID()}.png"
        val outFile = File(customIconsDir, fileName)
        FileOutputStream(outFile).use { fos ->
          finalBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        finalBitmap.recycle()
        fileName
      }.getOrNull()
    }

  fun loadCustomImageBitmap(fileName: String): Bitmap? {
    val file = File(customIconsDir, fileName)
    if (!file.exists()) return null
    return BitmapFactory.decodeFile(file.absolutePath)?.also { it.prepareToDraw() }
  }

  fun deleteCustomImageFile(fileName: String) {
    runCatching { File(customIconsDir, fileName).delete() }
  }

  fun clearCustomImages() {
    runCatching {
      customIconsDir.listFiles()?.forEach { it.delete() }
    }
  }

  private fun loadDrawableByName(res: Resources, packageName: String, name: String): Drawable? {
    val id = res.getIdentifier(name, "drawable", packageName)
    if (id == 0) return null
    return runCatching { res.getDrawable(id, null) }.getOrNull()
  }

  private fun extractComponentKey(raw: String): String? {
    val start = raw.indexOf('{')
    val end = raw.lastIndexOf('}')
    val inner = if (start != -1 && end > start) raw.substring(start + 1, end) else raw
    return inner.takeIf { it.contains('/') }
  }
}
