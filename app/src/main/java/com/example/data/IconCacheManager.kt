package com.example.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.CustomIconOverride
import com.example.model.CustomIconType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class IconCacheManager(
  context: Context,
  private val iconPackManager: IconPackManager,
) {

  private val packageManager = context.packageManager

  // Bounded 256-icon LRU cache tuned for low-RAM devices (e.g. MediaTek MT6750)
  private val cache = object : LruCache<String, ImageBitmap>(256) {}
  private val packPreviewCache = object : LruCache<String, ImageBitmap>(180) {}

  fun getCached(componentKey: String): ImageBitmap? = cache.get(componentKey)

  suspend fun loadIcon(
    componentKey: String,
    activePackPackage: String?,
    customOverride: CustomIconOverride?,
  ): ImageBitmap? {
    cache.get(componentKey)?.let { return it }
    return withContext(Dispatchers.IO) {
      cache.get(componentKey)?.let { return@withContext it }

      // 1. Check per-app custom icon override first
      if (customOverride != null) {
        val customBitmap = when (customOverride.type) {
          CustomIconType.IMAGE_FILE -> iconPackManager.loadCustomImageBitmap(customOverride.value)
          CustomIconType.ICON_PACK_DRAWABLE -> {
            iconPackManager.loadDrawableFromPack(customOverride.value, customOverride.extra)
              ?.let { drawableToBoundedBitmap(it, MAX_ICON_PX) }
          }
        }
        if (customBitmap != null) {
          val img = customBitmap.asImageBitmap()
          cache.put(componentKey, img)
          return@withContext img
        }
      }

      val parts = componentKey.split('/', limit = 2)
      if (parts.size != 2) return@withContext null
      val component = ComponentName(parts[0], parts[1])

      // 2. Check active global Icon Pack via appfilter.xml
      if (!activePackPackage.isNullOrBlank()) {
        val pack = iconPackManager.getParsedIconPack(activePackPackage)
        if (pack != null) {
          val drawableName = pack.componentToDrawable[componentKey]
            ?: pack.packageFallbackToDrawable[parts[0]]
          if (drawableName != null) {
            iconPackManager.loadDrawableFromPack(activePackPackage, drawableName)?.let { d ->
              val img = drawableToBoundedBitmap(d, MAX_ICON_PX).asImageBitmap()
              cache.put(componentKey, img)
              return@withContext img
            }
          }
          // Fallback: apply Icon Pack mask/back/upon to the system icon if available
          val sysDrawable = getSystemDrawable(parts[0], component)
          if (sysDrawable != null) {
            iconPackManager.applyIconPackMask(activePackPackage, pack, sysDrawable, MAX_ICON_PX)
              ?.let { masked ->
                val img = masked.asImageBitmap()
                cache.put(componentKey, img)
                return@withContext img
              }
          }
        }
      }

      // 3. Default system icon
      val drawable = getSystemDrawable(parts[0], component) ?: return@withContext null
      val imageBitmap = drawableToBoundedBitmap(drawable, MAX_ICON_PX).asImageBitmap()
      cache.put(componentKey, imageBitmap)
      imageBitmap
    }
  }

  suspend fun loadPackPreviewIcon(packPackage: String, drawableName: String): ImageBitmap? {
    val key = "$packPackage:$drawableName"
    packPreviewCache.get(key)?.let { return it }
    return withContext(Dispatchers.IO) {
      packPreviewCache.get(key)?.let { return@withContext it }
      val drawable = iconPackManager.loadDrawableFromPack(packPackage, drawableName)
        ?: return@withContext null
      val img = drawableToBoundedBitmap(drawable, MAX_PREVIEW_PX).asImageBitmap()
      packPreviewCache.put(key, img)
      img
    }
  }

  fun evictApp(componentKey: String) {
    cache.remove(componentKey)
  }

  fun evictPackage(packageName: String) {
    val prefix = "$packageName/"
    cache.snapshot().keys
      .filter { it.startsWith(prefix) }
      .forEach { cache.remove(it) }
  }

  fun clear() {
    cache.evictAll()
  }

  private fun getSystemDrawable(pkg: String, component: ComponentName): Drawable? {
    return runCatching { packageManager.getActivityIcon(component) }
      .getOrElse {
        runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull()
      }
  }

  private fun drawableToBoundedBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      val src = drawable.bitmap
      if (src.width <= maxSizePx && src.height <= maxSizePx) {
        return src.also { it.prepareToDraw() }
      }
      val scale = minOf(maxSizePx.toFloat() / src.width, maxSizePx.toFloat() / src.height)
      val targetW = (src.width * scale).toInt().coerceAtLeast(1)
      val targetH = (src.height * scale).toInt().coerceAtLeast(1)
      return Bitmap.createScaledBitmap(src, targetW, targetH, true).also { it.prepareToDraw() }
    }

    val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
    val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
    val scale = minOf(1f, minOf(maxSizePx.toFloat() / rawW, maxSizePx.toFloat() / rawH))
    val w = (rawW * scale).toInt().coerceAtLeast(1)
    val h = (rawH * scale).toInt().coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, w, h)
    drawable.draw(canvas)
    bitmap.prepareToDraw()
    return bitmap
  }

  private companion object {
    const val MAX_ICON_PX = 144
    const val MAX_PREVIEW_PX = 96
  }
}
