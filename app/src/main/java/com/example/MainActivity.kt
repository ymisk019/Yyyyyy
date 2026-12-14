package com.example

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LauncherWidgetHostManager
import com.example.i18n.LocalLauncherStrings
import com.example.i18n.layoutDirectionFor
import com.example.i18n.resolveLauncherStrings
import com.example.model.HomeItem
import com.example.ui.components.FolderOverlayDialog
import com.example.ui.components.IconPickerDialog
import com.example.ui.components.LocalIconRevision
import com.example.ui.components.LocalIconShape
import com.example.ui.components.LockScreenOverlay
import com.example.ui.drawer.AppDrawerScreen
import com.example.ui.home.HomeScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.TabDeckTheme
import com.example.ui.widgets.ClockEditorDialog
import com.example.ui.widgets.WidgetPickerDialog
import com.example.viewmodel.ActiveOverlay
import com.example.viewmodel.LauncherEvent
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

  private val viewModel: LauncherViewModel by viewModels()

  private var pendingConfigWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
  private var pendingConfigProvider: AppWidgetProviderInfo? = null
  private var pendingConfigIsNew: Boolean = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TabDeckRoot(
        viewModel = viewModel,
        onConfigureWidget = { widgetId, info, isNew ->
          launchWidgetConfigure(widgetId, info, isNew)
        },
      )
    }
  }

  private fun launchWidgetConfigure(
    widgetId: Int,
    info: AppWidgetProviderInfo,
    isNew: Boolean,
  ) {
    pendingConfigWidgetId = widgetId
    pendingConfigProvider = info
    pendingConfigIsNew = isNew
    runCatching {
      viewModel.widgetHostManager.appWidgetHost.startAppWidgetConfigureActivityForResult(
        this,
        widgetId,
        0,
        LauncherWidgetHostManager.REQUEST_CONFIGURE_WIDGET,
        null,
      )
    }.onFailure {
      if (isNew) {
        viewModel.widgetHostManager.deleteWidgetId(widgetId)
        viewModel.notifyWidgetBindFailed()
      }
      pendingConfigWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
      pendingConfigProvider = null
    }
  }

  @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
  @Suppress("DEPRECATION")
  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == LauncherWidgetHostManager.REQUEST_CONFIGURE_WIDGET) {
      val widgetId = pendingConfigWidgetId
      val provider = pendingConfigProvider
      val isNew = pendingConfigIsNew
      pendingConfigWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
      pendingConfigProvider = null

      if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
        if (resultCode == RESULT_OK) {
          if (isNew) {
            viewModel.addAppWidget(widgetId, provider)
          }
        } else if (isNew) {
          viewModel.widgetHostManager.deleteWidgetId(widgetId)
        }
      }
    }
  }
}

@Composable
fun TabDeckRoot(
  viewModel: LauncherViewModel,
  onConfigureWidget: (Int, AppWidgetProviderInfo, Boolean) -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = resolveLauncherStrings(state.preferences.language)
  val layoutDirection = layoutDirectionFor(strings)
  val snackbarHostState = remember { SnackbarHostState() }
  val lifecycleOwner = LocalLifecycleOwner.current

  // Manage AppWidgetHost listening lifecycle cleanly
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> viewModel.widgetHostManager.startListening()
        Lifecycle.Event.ON_STOP -> viewModel.widgetHostManager.stopListening()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      viewModel.widgetHostManager.stopListening()
    }
  }

  var pendingBindWidgetId by remember { mutableStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
  var pendingBindProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

  val bindWidgetLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    val id = pendingBindWidgetId
    val provider = pendingBindProvider
    pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    pendingBindProvider = null
    if (id != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
      if (result.resultCode == Activity.RESULT_OK) {
        if (provider.configure != null) {
          onConfigureWidget(id, provider, true)
        } else {
          viewModel.addAppWidget(id, provider)
        }
      } else {
        viewModel.widgetHostManager.deleteWidgetId(id)
      }
    }
  }

  val activeFontFamily = remember(
    state.preferences.selectedFont,
    state.preferences.activeCustomFontId,
    state.preferences.importedFonts,
    strings.isRtl,
  ) {
    viewModel.resolveActiveFontFamily(isArabic = strings.isRtl)
  }

  LaunchedEffect(strings) {
    viewModel.events.collect { event ->
      val msg = when (event) {
        LauncherEvent.AddedToHome -> strings.addedToHome
        LauncherEvent.AddedToDock -> strings.addedToDock
        LauncherEvent.PageFull -> strings.pageFullMessage
        LauncherEvent.DockFull -> strings.dockFullMessage
        LauncherEvent.CannotRemoveLastPage -> strings.cannotRemoveLastPage
        LauncherEvent.IconPackApplied -> strings.iconPackApplied
        LauncherEvent.IconUpdated -> strings.iconUpdatedMessage
        LauncherEvent.IconLoadError -> strings.iconLoadErrorMessage
        LauncherEvent.FontImported -> strings.fontImportedMessage
        LauncherEvent.InvalidFontFile -> strings.invalidFontFileMessage
        LauncherEvent.WidgetAdded -> strings.widgetAddedMessage
        LauncherEvent.WidgetBindFailed -> strings.widgetBindFailedMessage
        LauncherEvent.SpaceUnavailable -> strings.spaceUnavailableForSize
        LauncherEvent.WallpaperSaved -> strings.wallpaperMediaSaved
        LauncherEvent.WallpaperError -> strings.wallpaperMediaError
        LauncherEvent.ThemeSaved -> strings.themeSavedMessage
        LauncherEvent.ThemeApplied -> strings.themeAppliedMessage
        LauncherEvent.SettingsExported -> strings.settingsExportedMessage
        LauncherEvent.SettingsImported -> strings.settingsImportedMessage
        LauncherEvent.SettingsFileError -> strings.settingsFileErrorMessage
      }
      snackbarHostState.showSnackbar(msg)
    }
  }

  BackHandler(
    enabled = state.activeOverlay == ActiveOverlay.NONE &&
      (state.isEditMode || state.draggingAppFromDrawer != null || state.movingHomeItemId != null)
  ) {
    viewModel.cancelDraggingFromDrawer()
    viewModel.setEditMode(false)
  }

  CompositionLocalProvider(
    LocalLauncherStrings provides strings,
    LocalLayoutDirection provides layoutDirection,
    LocalIconShape provides state.preferences.iconShape,
    LocalIconRevision provides state.iconRevision,
  ) {
    TabDeckTheme(
      themeMode = state.preferences.themeMode,
      primaryColor = Color(state.preferences.primaryColorArgb),
      fontFamily = activeFontFamily,
    ) {
      Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
              .navigationBarsPadding()
              .padding(bottom = 72.dp),
          )
        },
      ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
          HomeScreen(
            state = state,
            widgetHostManager = viewModel.widgetHostManager,
            getCachedIcon = viewModel::getCachedIcon,
            loadIcon = viewModel::loadIcon,
            loadWallpaperBitmap = viewModel::loadWallpaperBitmap,
            getWallpaperVideoFile = viewModel::getWallpaperVideoFile,
            resolveFontFamily = viewModel::resolveFontFamily,
            onPageChanged = viewModel::setCurrentPage,
            onLaunchApp = viewModel::launchApp,
            onOpenFolder = viewModel::openFolder,
            onOpenDrawer = { viewModel.setOverlay(ActiveOverlay.APP_DRAWER) },
            onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
            onExecuteGesture = viewModel::executeGesture,
            onSetEditMode = viewModel::setEditMode,
            onAddPage = viewModel::addPage,
            onRemovePage = viewModel::removePage,
            onOpenWidgetPicker = viewModel::openWidgetPicker,
            onAddClockWidget = viewModel::addClockWidgetToCurrentPage,
            onOpenClockEditor = viewModel::openClockEditor,
            onConfigureWidget = { widgetId ->
              val info = viewModel.widgetHostManager.getAppWidgetInfo(widgetId)
              if (info != null) {
                onConfigureWidget(widgetId, info, false)
              }
            },
            onResizeItem = viewModel::resizeHomeItem,
            onStartMovingItem = viewModel::startMovingHomeItem,
            onMoveItemToCell = viewModel::moveHomeItemToCell,
            onMoveItemToPage = viewModel::moveHomeItemToPage,
            onRemoveHomeItem = viewModel::removeHomeItem,
            onDropDrawerAppAt = viewModel::dropDrawerAppAt,
            onCancelDrawerDrag = viewModel::cancelDraggingFromDrawer,
            onRemoveFromDock = viewModel::removeFromDock,
            onOpenAppInfo = viewModel::openAppInfo,
            onChangeAppIcon = viewModel::openEditIconForApp,
            onUpdateGrid = viewModel::updateGridSettings,
          )

          when (state.activeOverlay) {
            ActiveOverlay.APP_DRAWER -> {
              AppDrawerScreen(
                state = state,
                getCachedIcon = viewModel::getCachedIcon,
                loadIcon = viewModel::loadIcon,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) },
                onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
                onSearchChanged = viewModel::updateSearchQuery,
                onTabSelected = viewModel::setDrawerTab,
                onSortOrderSelected = viewModel::setSortOrder,
                onLaunchApp = viewModel::launchApp,
                onAddToHome = viewModel::addAppToCurrentHomePage,
                onDragToHomeCell = viewModel::startDraggingFromDrawer,
                onAddToDock = viewModel::addToDock,
                onToggleHidden = viewModel::toggleAppHidden,
                onOpenAppInfo = viewModel::openAppInfo,
                onUninstallApp = viewModel::uninstallApp,
                onChangeAppIcon = viewModel::openEditIconForApp,
                onCreateFolder = { name, appKey ->
                  viewModel.createFolder(name = name, initialAppKey = appKey)
                },
                onAddAppToFolder = viewModel::addAppToFolder,
                onOpenFolder = viewModel::openFolder,
              )
            }

            ActiveOverlay.SETTINGS -> {
              SettingsScreen(
                state = state,
                getCachedIcon = viewModel::getCachedIcon,
                loadIcon = viewModel::loadIcon,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) },
                onLanguageSelected = viewModel::setLanguage,
                onSortOrderSelected = viewModel::setSortOrder,
                onUpdateGrid = viewModel::updateGridSettings,
                onIconShapeSelected = viewModel::setIconShape,
                onIconPackSelected = viewModel::setActiveIconPack,
                onRefreshIconPacks = viewModel::refreshIconPacks,
                onOpenCustomIconForApp = viewModel::openEditIconForApp,
                onPresetFontSelected = viewModel::setPresetFont,
                onSelectCustomFont = viewModel::selectCustomFont,
                onImportFontUri = viewModel::importCustomFont,
                onDeleteImportedFont = viewModel::deleteImportedFont,
                onUpdateWallpaper = viewModel::updateWallpaper,
                onPickWallpaperImageUri = viewModel::setWallpaperImageFromUri,
                onPickWallpaperVideoUri = viewModel::setWallpaperVideoFromUri,
                onThemeModeSelected = viewModel::setThemeMode,
                onPrimaryColorSelected = viewModel::setPrimaryColor,
                onSaveThemeProfile = viewModel::saveCurrentThemeAsProfile,
                onApplyThemeProfile = viewModel::applyThemeProfile,
                onDeleteThemeProfile = viewModel::deleteThemeProfile,
                onExportSettingsUri = viewModel::exportSettingsToUri,
                onImportSettingsUri = viewModel::importSettingsFromUri,
                onUpdateGestures = viewModel::updateGestures,
                onUnhideApp = viewModel::toggleAppHidden,
                onOpenDefaultLauncherSettings = viewModel::openDefaultLauncherSettings,
                onResetAllSettings = viewModel::resetAllSettings,
              )
            }

            ActiveOverlay.NONE -> Unit
          }

          val openFolder = state.openFolderId?.let { id ->
            state.preferences.folders.find { it.id == id }
          }
          if (openFolder != null) {
            Box(modifier = Modifier.align(Alignment.Center)) {
              FolderOverlayDialog(
                folder = openFolder,
                allApps = state.allApps,
                appByKey = state.appByKey,
                grid = state.preferences.grid,
                getCachedIcon = viewModel::getCachedIcon,
                loadIcon = viewModel::loadIcon,
                onDismiss = { viewModel.openFolder(null) },
                onLaunchApp = viewModel::launchApp,
                onRenameFolder = { newName -> viewModel.renameFolder(openFolder.id, newName) },
                onAddAppToFolder = { key -> viewModel.addAppToFolder(openFolder.id, key) },
                onRemoveAppFromFolder = { key -> viewModel.removeAppFromFolder(openFolder.id, key) },
                onPinFolderToHome = {
                  viewModel.pinFolderToHome(openFolder.id)
                  viewModel.openFolder(null)
                  viewModel.setOverlay(ActiveOverlay.NONE)
                },
                onDeleteFolder = { viewModel.deleteFolder(openFolder.id) },
              )
            }
          }

          val editingApp = state.editingIconForApp
          if (editingApp != null) {
            IconPickerDialog(
              app = editingApp,
              hasCustomOverride = editingApp.componentKey in state.preferences.customAppIcons,
              installedIconPacks = state.installedIconPacks,
              activePackPackage = state.preferences.activeIconPackPackage,
              getCachedIcon = viewModel::getCachedIcon,
              loadIcon = viewModel::loadIcon,
              loadIconPackDrawables = viewModel::loadIconPackDrawables,
              loadPackPreviewIcon = viewModel::loadPackPreviewIcon,
              onPickImageUri = { uri ->
                viewModel.setCustomIconFromUri(editingApp.componentKey, uri)
              },
              onSelectPackIcon = { packPkg, drawableName ->
                viewModel.setCustomIconFromPack(editingApp.componentKey, packPkg, drawableName)
              },
              onResetToDefault = {
                viewModel.resetCustomAppIcon(editingApp.componentKey)
              },
              onDismiss = { viewModel.openEditIconForApp(null) },
            )
          }

          if (state.showWidgetPicker) {
            WidgetPickerDialog(
              widgets = state.availableWidgets,
              widgetHostManager = viewModel.widgetHostManager,
              onSelectWidget = { entry ->
                viewModel.closeWidgetPicker()
                val newId = viewModel.widgetHostManager.allocateWidgetId()
                val bound = viewModel.widgetHostManager.tryBindWidget(newId, entry.info)
                if (bound) {
                  if (entry.info.configure != null) {
                    onConfigureWidget(newId, entry.info, true)
                  } else {
                    viewModel.addAppWidget(newId, entry.info)
                  }
                } else {
                  pendingBindWidgetId = newId
                  pendingBindProvider = entry.info
                  bindWidgetLauncher.launch(
                    viewModel.widgetHostManager.createBindIntent(newId, entry.info)
                  )
                }
              },
              onDismiss = viewModel::closeWidgetPicker,
            )
          }

          val editingClock = state.editingClockWidgetId?.let { id ->
            state.preferences.homeItems
              .filterIsInstance<HomeItem.ClockWidgetItem>()
              .find { it.id == id }
          }
          if (editingClock != null) {
            ClockEditorDialog(
              clock = editingClock,
              maxCols = state.preferences.grid.homeColumns,
              maxRows = state.preferences.grid.homeRows,
              importedFonts = state.preferences.importedFonts,
              onUpdateClock = viewModel::updateClockWidget,
              onResizeClock = { c, r -> viewModel.resizeHomeItem(editingClock.id, c, r) },
              onDismiss = { viewModel.openClockEditor(null) },
            )
          }

          if (state.isScreenLocked) {
            LockScreenOverlay(onUnlock = viewModel::unlockScreen)
          }
        }
      }
    }
  }
}
