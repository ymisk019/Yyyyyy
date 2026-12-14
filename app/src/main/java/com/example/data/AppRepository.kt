package com.example.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class AppRepository(
  private val context: Context,
  private val iconCache: IconCacheManager,
) {
  private val packageManager: PackageManager = context.packageManager

  suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
    val intent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.queryIntentActivities(
        intent,
        PackageManager.ResolveInfoFlags.of(0L),
      )
    } else {
      @Suppress("DEPRECATION")
      packageManager.queryIntentActivities(intent, 0)
    }

    val selfPackage = context.packageName
    resolveInfos
      .asSequence()
      .mapNotNull { info ->
        val activityInfo = info.activityInfo ?: return@mapNotNull null
        if (activityInfo.packageName == selfPackage) return@mapNotNull null
        val pkgName = activityInfo.packageName
        val actName = activityInfo.name
        val label = info.loadLabel(packageManager)?.toString()?.trim()
          ?.takeIf { it.isNotEmpty() } ?: pkgName
        val updatedAt = runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
              pkgName,
              PackageManager.PackageInfoFlags.of(0L),
            ).lastUpdateTime
          } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(pkgName, 0).lastUpdateTime
          }
        }.getOrDefault(0L)

        AppInfo(
          packageName = pkgName,
          activityName = actName,
          label = label,
          lastUpdateTime = updatedAt,
        )
      }
      .distinctBy { it.componentKey }
      .toList()
  }

  fun observePackageChanges(): Flow<Unit> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        val pkg = intent?.data?.schemeSpecificPart
        if (!pkg.isNullOrBlank()) {
          iconCache.evictPackage(pkg)
        }
        trySend(Unit)
      }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addAction(Intent.ACTION_PACKAGE_REPLACED)
      addDataScheme("package")
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
      @Suppress("UnspecifiedRegisterReceiverFlag")
      context.registerReceiver(receiver, filter)
    }
    awaitClose {
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  fun launchApp(app: AppInfo): Boolean {
    return runCatching {
      val launchIntent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = ComponentName(app.packageName, app.activityName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
      }
      context.startActivity(launchIntent)
      true
    }.getOrDefault(false)
  }

  fun openAppInfo(packageName: String) {
    runCatching {
      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  fun uninstallApp(packageName: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.fromParts("package", packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    }
  }

  fun openDefaultLauncherSettings() {
    val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    val started = runCatching { context.startActivity(homeSettings); true }.getOrDefault(false)
    if (!started) {
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        )
      }
    }
  }
}
