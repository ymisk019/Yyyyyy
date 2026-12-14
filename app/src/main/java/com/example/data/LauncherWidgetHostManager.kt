package com.example.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WidgetProviderEntry(
  val info: AppWidgetProviderInfo,
  val appName: String,
  val label: String,
  val packageName: String,
  val className: String,
  val defaultColSpan: Int,
  val defaultRowSpan: Int,
)

class LauncherWidgetHostManager(private val context: Context) {

  val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
  val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

  fun startListening() {
    runCatching { appWidgetHost.startListening() }
  }

  fun stopListening() {
    runCatching { appWidgetHost.stopListening() }
  }

  fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

  fun deleteWidgetId(appWidgetId: Int) {
    runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
  }

  fun deleteAllHostWidgets() {
    runCatching {
      appWidgetHost.appWidgetIds.forEach { id ->
        appWidgetHost.deleteAppWidgetId(id)
      }
    }
  }

  fun tryBindWidget(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
    return runCatching {
      appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
    }.getOrDefault(false)
  }

  fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent {
    return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
    }
  }

  fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
    return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
  }

  fun findProvider(packageName: String, className: String): AppWidgetProviderInfo? {
    val target = ComponentName(packageName, className)
    return appWidgetManager.installedProviders.firstOrNull { it.provider == target }
  }

  fun createHostView(
    activityContext: Context,
    appWidgetId: Int,
    info: AppWidgetProviderInfo,
  ): AppWidgetHostView {
    val view = appWidgetHost.createView(activityContext, appWidgetId, info)
    view.setAppWidget(appWidgetId, info)
    return view
  }

  fun updateWidgetSizeOptions(
    hostView: AppWidgetHostView,
    widthDp: Int,
    heightDp: Int,
  ) {
    val w = widthDp.coerceAtLeast(48)
    val h = heightDp.coerceAtLeast(48)
    val options = Bundle().apply {
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
    }
    runCatching { hostView.updateAppWidgetOptions(options) }
  }

  suspend fun loadInstalledProviders(
    maxCols: Int,
    maxRows: Int,
  ): List<WidgetProviderEntry> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
    providers.mapNotNull { info ->
      val pkg = info.provider?.packageName ?: return@mapNotNull null
      val cls = info.provider?.className ?: return@mapNotNull null
      val appLabel = runCatching {
        val appInfo = pm.getApplicationInfo(pkg, 0)
        pm.getApplicationLabel(appInfo).toString()
      }.getOrDefault(pkg)
      val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: appLabel

      val cols = ((info.minWidth + 36) / 76).coerceIn(1, maxCols.coerceAtLeast(1))
      val rows = ((info.minHeight + 36) / 76).coerceIn(1, maxRows.coerceAtLeast(1))

      WidgetProviderEntry(
        info = info,
        appName = appLabel,
        label = widgetLabel,
        packageName = pkg,
        className = cls,
        defaultColSpan = cols,
        defaultRowSpan = rows,
      )
    }.sortedWith(
      compareBy<WidgetProviderEntry> {
        // Surface KWGT widgets prominently if installed, then alphabetical
        if (it.packageName.contains("kustom", ignoreCase = true)) 0 else 1
      }.thenBy { it.appName.lowercase() }.thenBy { it.label.lowercase() }
    )
  }

  fun loadProviderPreview(info: AppWidgetProviderInfo): Drawable? {
    val density = context.resources.displayMetrics.densityDpi
    return runCatching {
      info.loadPreviewImage(context, density) ?: info.loadIcon(context, density)
    }.getOrNull()
  }

  companion object {
    const val HOST_ID = 1024
    const val REQUEST_CONFIGURE_WIDGET = 9001
  }
}
