package com.example.viewmodel

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.CustomFontManager
import com.example.data.IconCacheManager
import com.example.data.IconPackManager
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherWidgetHostManager
import com.example.data.WallpaperMediaManager
import com.example.data.WidgetProviderEntry
import com.example.model.AppInfo
import com.example.model.AppLanguage
import com.example.model.AppSortOrder
import com.example.model.CustomFontInfo
import com.example.model.CustomIconOverride
import com.example.model.CustomIconType
import com.example.model.GestureAction
import com.example.model.GestureSettings
import com.example.model.GradientDirection
import com.example.model.GridSettings
import com.example.model.HomeItem
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.model.LauncherFolder
import com.example.model.LauncherPreferencesState
import com.example.model.PresetFont
import com.example.model.SavedThemeProfile
import com.example.model.ThemeMode
import com.example.model.WallpaperSettings
import com.example.model.WallpaperType
import com.example.ui.theme.builtinFontFamily
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class ActiveOverlay {
  NONE,
  APP_DRAWER,
  SETTINGS,
}

enum class DrawerTab {
  ALL,
  FOLDERS,
  HIDDEN,
}

sealed interface LauncherEvent {
  data object AddedToHome : LauncherEvent
  data object AddedToDock : LauncherEvent
  data object PageFull : LauncherEvent
  data object DockFull : LauncherEvent
  data object CannotRemoveLastPage : LauncherEvent
  data object IconPackApplied : LauncherEvent
  data object IconUpdated : LauncherEvent
  data object IconLoadError : LauncherEvent
  data object FontImported : LauncherEvent
  data object InvalidFontFile : LauncherEvent
  data object WidgetAdded : LauncherEvent
  data object WidgetBindFailed : LauncherEvent
  data object SpaceUnavailable : LauncherEvent
  data object WallpaperSaved : LauncherEvent
  data object WallpaperError : LauncherEvent
  data object ThemeSaved : LauncherEvent
  data object ThemeApplied : LauncherEvent
  data object SettingsExported : LauncherEvent
  data object SettingsImported : LauncherEvent
  data object SettingsFileError : LauncherEvent
}

data class LauncherUiState(
  val isLoading: Boolean = true,
  val preferences: LauncherPreferencesState = LauncherPreferencesState(),
  val allApps: List<AppInfo> = emptyList(),
  val appByKey: Map<String, AppInfo> = emptyMap(),
  val filteredDrawerApps: List<AppInfo> = emptyList(),
  val hiddenAppsList: List<AppInfo> = emptyList(),
  val installedIconPacks: List<IconPackInfo> = emptyList(),
  val availableWidgets: List<WidgetProviderEntry> = emptyList(),
  val iconRevision: Int = 0,
  val drawerSearchQuery: String = "",
  val drawerTab: DrawerTab = DrawerTab.ALL,
  val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
  val isEditMode: Boolean = false,
  val currentPage: Int = 0,
  val openFolderId: String? = null,
  val movingHomeItemId: String? = null,
  val draggingAppFromDrawer: AppInfo? = null,
  val editingIconForApp: AppInfo? = null,
  val showWidgetPicker: Boolean = false,
  val editingClockWidgetId: String? = null,
  val isScreenLocked: Boolean = false,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  private val iconPackManager = IconPackManager(application)
  private val customFontManager = CustomFontManager(application)
  private val wallpaperMediaManager = WallpaperMediaManager(application)
  val iconCache = IconCacheManager(application, iconPackManager)
  val widgetHostManager = LauncherWidgetHostManager(application)
  private val prefsRepo = LauncherPreferencesRepository(application)
  private val appRepo = AppRepository(application, iconCache)

  private val installedAppsFlow = MutableStateFlow<List<AppInfo>>(emptyList())
  private val installedIconPacksFlow = MutableStateFlow<List<IconPackInfo>>(emptyList())
  private val availableWidgetsFlow = MutableStateFlow<List<WidgetProviderEntry>>(emptyList())
  private val iconRevisionFlow = MutableStateFlow(0)
  private val isLoadedFlow = MutableStateFlow(false)
  private val searchQueryFlow = MutableStateFlow("")
  private val drawerTabFlow = MutableStateFlow(DrawerTab.ALL)
  private val activeOverlayFlow = MutableStateFlow(ActiveOverlay.NONE)
  private val isEditModeFlow = MutableStateFlow(false)
  private val currentPageFlow = MutableStateFlow(0)
  private val openFolderIdFlow = MutableStateFlow<String?>(null)
  private val movingItemIdFlow = MutableStateFlow<String?>(null)
  private val draggingDrawerAppFlow = MutableStateFlow<AppInfo?>(null)
  private val editingIconAppFlow = MutableStateFlow<AppInfo?>(null)
  private val showWidgetPickerFlow = MutableStateFlow(false)
  private val editingClockIdFlow = MutableStateFlow<String?>(null)
  private val isScreenLockedFlow = MutableStateFlow(false)

  private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 8)
  val events = _events.asSharedFlow()

  private data class TransientState(
    val searchQuery: String,
    val drawerTab: DrawerTab,
    val activeOverlay: ActiveOverlay,
    val isEditMode: Boolean,
    val currentPage: Int,
    val openFolderId: String?,
    val movingItemId: String?,
    val draggingDrawerApp: AppInfo?,
    val editingIconApp: AppInfo?,
    val iconPacks: List<IconPackInfo>,
    val widgets: List<WidgetProviderEntry>,
    val iconRevision: Int,
    val showWidgetPicker: Boolean,
    val editingClockId: String?,
    val isScreenLocked: Boolean,
  )

  private val transientFlow = combine(
    searchQueryFlow,
    drawerTabFlow,
    activeOverlayFlow,
    isEditModeFlow,
    currentPageFlow,
    openFolderIdFlow,
    movingItemIdFlow,
    draggingDrawerAppFlow,
    editingIconAppFlow,
    installedIconPacksFlow,
    availableWidgetsFlow,
    iconRevisionFlow,
    showWidgetPickerFlow,
    editingClockIdFlow,
    isScreenLockedFlow,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    TransientState(
      searchQuery = values[0] as String,
      drawerTab = values[1] as DrawerTab,
      activeOverlay = values[2] as ActiveOverlay,
      isEditMode = values[3] as Boolean,
      currentPage = values[4] as Int,
      openFolderId = values[5] as String?,
      movingItemId = values[6] as String?,
      draggingDrawerApp = values[7] as AppInfo?,
      editingIconApp = values[8] as AppInfo?,
      iconPacks = values[9] as List<IconPackInfo>,
      widgets = values[10] as List<WidgetProviderEntry>,
      iconRevision = values[11] as Int,
      showWidgetPicker = values[12] as Boolean,
      editingClockId = values[13] as String?,
      isScreenLocked = values[14] as Boolean,
    )
  }

  val uiState: StateFlow<LauncherUiState> = combine(
    isLoadedFlow,
    prefsRepo.preferencesFlow,
    installedAppsFlow,
    transientFlow,
  ) { loaded, prefs, apps, transient ->
    val appMap = apps.associateBy { it.componentKey }
    val sortedApps = sortApps(apps, prefs.sortOrder, prefs.launchCounts)
    val query = transient.searchQuery.trim()
    val visibleApps = sortedApps.filter { it.componentKey !in prefs.hiddenAppKeys }
    val hiddenApps = sortedApps.filter { it.componentKey in prefs.hiddenAppKeys }

    val filteredVisible = if (query.isEmpty()) {
      visibleApps
    } else {
      visibleApps.filter {
        it.label.contains(query, ignoreCase = true) ||
          it.packageName.contains(query, ignoreCase = true)
      }
    }

    val filteredHidden = if (query.isEmpty()) {
      hiddenApps
    } else {
      hiddenApps.filter {
        it.label.contains(query, ignoreCase = true) ||
          it.packageName.contains(query, ignoreCase = true)
      }
    }

    LauncherUiState(
      isLoading = !loaded,
      preferences = prefs,
      allApps = sortedApps,
      appByKey = appMap,
      filteredDrawerApps = filteredVisible,
      hiddenAppsList = filteredHidden,
      installedIconPacks = transient.iconPacks,
      availableWidgets = transient.widgets,
      iconRevision = transient.iconRevision,
      drawerSearchQuery = transient.searchQuery,
      drawerTab = transient.drawerTab,
      activeOverlay = transient.activeOverlay,
      isEditMode = transient.isEditMode,
      currentPage = transient.currentPage.coerceIn(0, (prefs.pageCount - 1).coerceAtLeast(0)),
      openFolderId = transient.openFolderId,
      movingHomeItemId = transient.movingItemId,
      draggingAppFromDrawer = transient.draggingDrawerApp,
      editingIconForApp = transient.editingIconApp,
      showWidgetPicker = transient.showWidgetPicker,
      editingClockWidgetId = transient.editingClockId,
      isScreenLocked = transient.isScreenLocked,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = LauncherUiState(),
  )

  init {
    refreshInstalledApps(initializeLayout = true)
    refreshIconPacks()
    viewModelScope.launch {
      appRepo.observePackageChanges().collect {
        refreshInstalledApps(initializeLayout = false)
        refreshIconPacks()
        iconRevisionFlow.value += 1
      }
    }
  }

  private fun refreshInstalledApps(initializeLayout: Boolean) {
    viewModelScope.launch {
      val apps = appRepo.loadInstalledApps()
      installedAppsFlow.value = apps
      isLoadedFlow.value = true

      if (initializeLayout && apps.isNotEmpty()) {
        val sortedByName = apps.sortedBy { it.label.lowercase() }
        val dockDefaults = sortedByName.take(5).map { it.componentKey }
        val defaultClock = HomeItem.ClockWidgetItem(
          id = "init_clock_0",
          page = 0,
          row = 0,
          col = 0,
          colSpan = 3,
          rowSpan = 1,
        )
        val page0Defaults = listOf(defaultClock) + sortedByName.drop(5).take(6).mapIndexed { index, app ->
          val col = index % 6
          val row = 1 + (index / 6)
          HomeItem.AppShortcut(
            id = "init_${index}_${app.packageName}",
            page = 0,
            row = row,
            col = col,
            componentKey = app.componentKey,
          )
        }
        prefsRepo.initializeDefaultsIfNeeded(dockDefaults, page0Defaults)
      }
    }
  }

  // Phase 4: Wallpaper, Themes, Export/Import & Gestures
  suspend fun loadWallpaperBitmap(fileName: String, blurRadius: Int): ImageBitmap? {
    return wallpaperMediaManager.loadWallpaperBitmap(fileName, blurRadius)?.asImageBitmap()
  }

  fun getWallpaperVideoFile(fileName: String): File? {
    return wallpaperMediaManager.getVideoFile(fileName)
  }

  fun updateWallpaper(transform: (WallpaperSettings) -> WallpaperSettings) {
    viewModelScope.launch {
      val updated = transform(uiState.value.preferences.wallpaper)
      prefsRepo.updateWallpaper(updated)
    }
  }

  fun setWallpaperImageFromUri(uri: Uri) {
    viewModelScope.launch {
      val fileName = wallpaperMediaManager.saveWallpaperImage(uri)
      if (fileName == null) {
        _events.tryEmit(LauncherEvent.WallpaperError)
        return@launch
      }
      val current = uiState.value.preferences.wallpaper
      prefsRepo.updateWallpaper(
        current.copy(type = WallpaperType.IMAGE, mediaFileName = fileName)
      )
      _events.tryEmit(LauncherEvent.WallpaperSaved)
    }
  }

  fun setWallpaperVideoFromUri(uri: Uri) {
    viewModelScope.launch {
      val fileName = wallpaperMediaManager.saveWallpaperVideo(uri)
      if (fileName == null) {
        _events.tryEmit(LauncherEvent.WallpaperError)
        return@launch
      }
      val current = uiState.value.preferences.wallpaper
      prefsRepo.updateWallpaper(
        current.copy(type = WallpaperType.VIDEO, mediaFileName = fileName)
      )
      _events.tryEmit(LauncherEvent.WallpaperSaved)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun setPrimaryColor(argb: Long) {
    viewModelScope.launch { prefsRepo.setPrimaryColor(argb) }
  }

  fun saveCurrentThemeAsProfile(name: String) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      val profile = SavedThemeProfile(
        id = UUID.randomUUID().toString(),
        name = name.trim().ifEmpty { "Theme ${prefs.savedThemes.size + 1}" },
        themeMode = prefs.themeMode,
        primaryColorArgb = prefs.primaryColorArgb,
        iconShape = prefs.iconShape,
        selectedFont = if (prefs.selectedFont == PresetFont.CUSTOM_FILE) PresetFont.AUTO else prefs.selectedFont,
        wallpaper = prefs.wallpaper.copy(
          type = if (prefs.wallpaper.type == WallpaperType.IMAGE || prefs.wallpaper.type == WallpaperType.VIDEO) {
            WallpaperType.GRADIENT
          } else prefs.wallpaper.type,
          mediaFileName = null,
        ),
        homeColumns = prefs.grid.homeColumns,
        homeRows = prefs.grid.homeRows,
        iconSizeDp = prefs.grid.iconSizeDp,
      )
      prefsRepo.saveThemes(prefs.savedThemes + profile)
      _events.tryEmit(LauncherEvent.ThemeSaved)
    }
  }

  fun applyThemeProfile(profile: SavedThemeProfile) {
    viewModelScope.launch {
      prefsRepo.setThemeMode(profile.themeMode)
      prefsRepo.setPrimaryColor(profile.primaryColorArgb)
      prefsRepo.setIconShape(profile.iconShape)
      prefsRepo.setSelectedFont(profile.selectedFont, null)
      prefsRepo.updateWallpaper(profile.wallpaper)
      val currentGrid = uiState.value.preferences.grid
      val updatedGrid = currentGrid.copy(
        homeColumns = profile.homeColumns,
        homeRows = profile.homeRows,
        iconSizeDp = profile.iconSizeDp,
        useSystemWallpaper = profile.wallpaper.type == WallpaperType.SYSTEM_WALLPAPER,
      )
      prefsRepo.updateGridSettings(updatedGrid)
      _events.tryEmit(LauncherEvent.ThemeApplied)
    }
  }

  fun deleteThemeProfile(themeId: String) {
    viewModelScope.launch {
      val remaining = uiState.value.preferences.savedThemes.filterNot { it.id == themeId }
      prefsRepo.saveThemes(remaining)
    }
  }

  fun exportSettingsToUri(uri: Uri) {
    viewModelScope.launch {
      val json = prefsRepo.exportAllAsJson()
      val ok = wallpaperMediaManager.writeTextToUri(uri, json)
      _events.tryEmit(if (ok) LauncherEvent.SettingsExported else LauncherEvent.SettingsFileError)
    }
  }

  fun importSettingsFromUri(uri: Uri) {
    viewModelScope.launch {
      val raw = wallpaperMediaManager.readTextFromUri(uri)
      if (raw.isNullOrBlank()) {
        _events.tryEmit(LauncherEvent.SettingsFileError)
        return@launch
      }
      val ok = prefsRepo.importAllFromJson(raw)
      if (ok) {
        iconCache.clear()
        iconRevisionFlow.value += 1
        _events.tryEmit(LauncherEvent.SettingsImported)
      } else {
        _events.tryEmit(LauncherEvent.SettingsFileError)
      }
    }
  }

  fun updateGestures(transform: (GestureSettings) -> GestureSettings) {
    viewModelScope.launch {
      val updated = transform(uiState.value.preferences.gestures)
      prefsRepo.updateGestures(updated)
    }
  }

  fun executeGesture(action: GestureAction) {
    when (action) {
      GestureAction.NONE -> Unit
      GestureAction.OPEN_DRAWER -> setOverlay(ActiveOverlay.APP_DRAWER)
      GestureAction.OPEN_SETTINGS -> setOverlay(ActiveOverlay.SETTINGS)
      GestureAction.LOCK_SCREEN -> {
        isEditModeFlow.value = false
        isScreenLockedFlow.value = true
      }
      GestureAction.TOGGLE_EDIT_MODE -> setEditMode(!uiState.value.isEditMode)
      GestureAction.OPEN_WIDGET_PICKER -> openWidgetPicker()
    }
  }

  fun unlockScreen() {
    isScreenLockedFlow.value = false
  }

  fun refreshIconPacks() {
    viewModelScope.launch {
      installedIconPacksFlow.value = iconPackManager.getInstalledIconPacks()
    }
  }

  fun openWidgetPicker() {
    showWidgetPickerFlow.value = true
    viewModelScope.launch {
      val grid = uiState.value.preferences.grid
      availableWidgetsFlow.value = widgetHostManager.loadInstalledProviders(
        maxCols = grid.homeColumns,
        maxRows = grid.homeRows,
      )
    }
  }

  fun closeWidgetPicker() {
    showWidgetPickerFlow.value = false
  }

  fun openClockEditor(clockId: String?) {
    editingClockIdFlow.value = clockId
  }

  fun addClockWidgetToCurrentPage() {
    viewModelScope.launch {
      val state = uiState.value
      val prefs = state.preferences
      val grid = prefs.grid
      val desiredCols = 3.coerceAtMost(grid.homeColumns)
      val desiredRows = 1.coerceAtMost(grid.homeRows)

      val region = findFirstEmptyRegion(
        page = state.currentPage,
        rows = grid.homeRows,
        cols = grid.homeColumns,
        colSpan = desiredCols,
        rowSpan = desiredRows,
        items = prefs.homeItems,
      ) ?: findFirstEmptyRegion(
        page = state.currentPage,
        rows = grid.homeRows,
        cols = grid.homeColumns,
        colSpan = 2.coerceAtMost(grid.homeColumns),
        rowSpan = 1,
        items = prefs.homeItems,
      ) ?: findFirstEmptyRegion(
        page = state.currentPage,
        rows = grid.homeRows,
        cols = grid.homeColumns,
        colSpan = 1,
        rowSpan = 1,
        items = prefs.homeItems,
      )

      if (region == null) {
        _events.tryEmit(LauncherEvent.PageFull)
        return@launch
      }

      val (r, c, spanC, spanR) = region
      val clockId = UUID.randomUUID().toString()
      val newClock = HomeItem.ClockWidgetItem(
        id = clockId,
        page = state.currentPage,
        row = r,
        col = c,
        colSpan = spanC,
        rowSpan = spanR,
      )
      prefsRepo.saveHomeItems(prefs.homeItems + newClock)
      _events.tryEmit(LauncherEvent.AddedToHome)
    }
  }

  fun updateClockWidget(updated: HomeItem.ClockWidgetItem) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      val list = prefs.homeItems.map { item ->
        if (item.id == updated.id) updated else item
      }
      prefsRepo.saveHomeItems(list)
    }
  }

  fun addAppWidget(appWidgetId: Int, info: AppWidgetProviderInfo) {
    viewModelScope.launch {
      val state = uiState.value
      val prefs = state.preferences
      val grid = prefs.grid
      val prefCols = ((info.minWidth + 36) / 76).coerceIn(1, grid.homeColumns)
      val prefRows = ((info.minHeight + 36) / 76).coerceIn(1, grid.homeRows)

      var targetPage = state.currentPage
      var region = findFirstEmptyRegion(
        page = targetPage,
        rows = grid.homeRows,
        cols = grid.homeColumns,
        colSpan = prefCols,
        rowSpan = prefRows,
        items = prefs.homeItems,
      ) ?: findFirstEmptyRegion(
        page = targetPage,
        rows = grid.homeRows,
        cols = grid.homeColumns,
        colSpan = 1,
        rowSpan = 1,
        items = prefs.homeItems,
      )

      if (region == null) {
        for (p in 0 until prefs.pageCount) {
          val found = findFirstEmptyRegion(p, grid.homeRows, grid.homeColumns, prefCols, prefRows, prefs.homeItems)
            ?: findFirstEmptyRegion(p, grid.homeRows, grid.homeColumns, 1, 1, prefs.homeItems)
          if (found != null) {
            targetPage = p
            region = found
            break
          }
        }
      }

      if (region == null) {
        widgetHostManager.deleteWidgetId(appWidgetId)
        _events.tryEmit(LauncherEvent.PageFull)
        return@launch
      }

      val (r, c, spanC, spanR) = region
      val item = HomeItem.AppWidgetItem(
        id = UUID.randomUUID().toString(),
        page = targetPage,
        row = r,
        col = c,
        colSpan = spanC,
        rowSpan = spanR,
        appWidgetId = appWidgetId,
        providerPackage = info.provider.packageName,
        providerClass = info.provider.className,
      )
      prefsRepo.saveHomeItems(prefs.homeItems + item)
      currentPageFlow.value = targetPage
      showWidgetPickerFlow.value = false
      _events.tryEmit(LauncherEvent.WidgetAdded)
    }
  }

  fun notifyWidgetBindFailed() {
    _events.tryEmit(LauncherEvent.WidgetBindFailed)
  }

  fun resizeHomeItem(itemId: String, newColSpan: Int, newRowSpan: Int): Boolean {
    val state = uiState.value
    val prefs = state.preferences
    val grid = prefs.grid
    val item = prefs.homeItems.find { it.id == itemId } ?: return false

    val targetColSpan = newColSpan.coerceIn(1, grid.homeColumns)
    val targetRowSpan = newRowSpan.coerceIn(1, grid.homeRows)
    val targetCol = item.col.coerceAtMost((grid.homeColumns - targetColSpan).coerceAtLeast(0))
    val targetRow = item.row.coerceAtMost((grid.homeRows - targetRowSpan).coerceAtLeast(0))

    val others = prefs.homeItems.filter { it.page == item.page && it.id != itemId }
    val collides = rectanglesOverlap(
      rowA = targetRow,
      colA = targetCol,
      rowSpanA = targetRowSpan,
      colSpanA = targetColSpan,
      others = others,
    )
    if (collides) {
      _events.tryEmit(LauncherEvent.SpaceUnavailable)
      return false
    }

    viewModelScope.launch {
      val updated = prefs.homeItems.map { current ->
        if (current.id == itemId) {
          updateHomeItemBounds(current, current.page, targetRow, targetCol, targetColSpan, targetRowSpan)
        } else current
      }
      prefsRepo.saveHomeItems(updated)
    }
    return true
  }

  fun getCachedIcon(componentKey: String): ImageBitmap? = iconCache.getCached(componentKey)

  suspend fun loadIcon(componentKey: String): ImageBitmap? {
    val prefs = uiState.value.preferences
    return iconCache.loadIcon(
      componentKey = componentKey,
      activePackPackage = prefs.activeIconPackPackage,
      customOverride = prefs.customAppIcons[componentKey],
    )
  }

  suspend fun loadIconPackDrawables(packPackage: String): List<String> {
    return iconPackManager.getParsedIconPack(packPackage)?.allDrawableNames ?: emptyList()
  }

  suspend fun loadPackPreviewIcon(packPackage: String, drawableName: String): ImageBitmap? {
    return iconCache.loadPackPreviewIcon(packPackage, drawableName)
  }

  fun resolveFontFamily(
    preset: PresetFont,
    customFontId: String?,
    isArabic: Boolean,
  ): FontFamily {
    if (preset == PresetFont.CUSTOM_FILE && customFontId != null) {
      val info = uiState.value.preferences.importedFonts.find { it.id == customFontId }
      if (info != null) {
        customFontManager.getFontFamily(info.fileName)?.let { return it }
      }
    }
    return builtinFontFamily(preset, isArabic)
  }

  fun resolveActiveFontFamily(isArabic: Boolean): FontFamily {
    val prefs = uiState.value.preferences
    return resolveFontFamily(prefs.selectedFont, prefs.activeCustomFontId, isArabic)
  }

  fun setIconShape(shape: IconShape) {
    viewModelScope.launch { prefsRepo.setIconShape(shape) }
  }

  fun setActiveIconPack(packageName: String?) {
    viewModelScope.launch {
      prefsRepo.setActiveIconPack(packageName)
      iconCache.clear()
      iconRevisionFlow.value += 1
      _events.tryEmit(LauncherEvent.IconPackApplied)
    }
  }

  fun openEditIconForApp(app: AppInfo?) {
    editingIconAppFlow.value = app
  }

  fun setCustomIconFromPack(componentKey: String, packPackage: String, drawableName: String) {
    viewModelScope.launch {
      val current = uiState.value.preferences.customAppIcons.toMutableMap()
      val prev = current[componentKey]
      if (prev?.type == CustomIconType.IMAGE_FILE) {
        iconPackManager.deleteCustomImageFile(prev.value)
      }
      current[componentKey] = CustomIconOverride(
        type = CustomIconType.ICON_PACK_DRAWABLE,
        value = packPackage,
        extra = drawableName,
      )
      prefsRepo.saveCustomAppIcons(current)
      iconCache.evictApp(componentKey)
      iconRevisionFlow.value += 1
      editingIconAppFlow.value = null
      _events.tryEmit(LauncherEvent.IconUpdated)
    }
  }

  fun setCustomIconFromUri(componentKey: String, uri: Uri) {
    viewModelScope.launch {
      val savedFileName = iconPackManager.saveCustomImageFromUri(uri)
      if (savedFileName == null) {
        _events.tryEmit(LauncherEvent.IconLoadError)
        return@launch
      }
      val current = uiState.value.preferences.customAppIcons.toMutableMap()
      val prev = current[componentKey]
      if (prev?.type == CustomIconType.IMAGE_FILE) {
        iconPackManager.deleteCustomImageFile(prev.value)
      }
      current[componentKey] = CustomIconOverride(
        type = CustomIconType.IMAGE_FILE,
        value = savedFileName,
      )
      prefsRepo.saveCustomAppIcons(current)
      iconCache.evictApp(componentKey)
      iconRevisionFlow.value += 1
      editingIconAppFlow.value = null
      _events.tryEmit(LauncherEvent.IconUpdated)
    }
  }

  fun resetCustomAppIcon(componentKey: String) {
    viewModelScope.launch {
      val current = uiState.value.preferences.customAppIcons.toMutableMap()
      val prev = current.remove(componentKey)
      if (prev?.type == CustomIconType.IMAGE_FILE) {
        iconPackManager.deleteCustomImageFile(prev.value)
      }
      prefsRepo.saveCustomAppIcons(current)
      iconCache.evictApp(componentKey)
      iconRevisionFlow.value += 1
      editingIconAppFlow.value = null
      _events.tryEmit(LauncherEvent.IconUpdated)
    }
  }

  fun setPresetFont(preset: PresetFont) {
    viewModelScope.launch {
      prefsRepo.setSelectedFont(preset, customFontId = null)
    }
  }

  fun selectCustomFont(fontId: String) {
    viewModelScope.launch {
      prefsRepo.setSelectedFont(PresetFont.CUSTOM_FILE, customFontId = fontId)
    }
  }

  fun importCustomFont(uri: Uri) {
    viewModelScope.launch {
      val imported = customFontManager.importFontFromUri(uri)
      if (imported == null) {
        _events.tryEmit(LauncherEvent.InvalidFontFile)
        return@launch
      }
      val updatedList = uiState.value.preferences.importedFonts + imported
      prefsRepo.saveImportedFonts(updatedList)
      prefsRepo.setSelectedFont(PresetFont.CUSTOM_FILE, customFontId = imported.id)
      _events.tryEmit(LauncherEvent.FontImported)
    }
  }

  fun deleteImportedFont(font: CustomFontInfo) {
    viewModelScope.launch {
      customFontManager.deleteFontFile(font.fileName)
      val prefs = uiState.value.preferences
      val remaining = prefs.importedFonts.filterNot { it.id == font.id }
      prefsRepo.saveImportedFonts(remaining)
      if (prefs.selectedFont == PresetFont.CUSTOM_FILE && prefs.activeCustomFontId == font.id) {
        prefsRepo.setSelectedFont(PresetFont.AUTO, customFontId = null)
      }
    }
  }

  fun launchApp(app: AppInfo) {
    if (appRepo.launchApp(app)) {
      viewModelScope.launch { prefsRepo.incrementLaunchCount(app.componentKey) }
    }
  }

  fun openAppInfo(packageName: String) = appRepo.openAppInfo(packageName)

  fun uninstallApp(packageName: String) = appRepo.uninstallApp(packageName)

  fun openDefaultLauncherSettings() = appRepo.openDefaultLauncherSettings()

  fun setOverlay(overlay: ActiveOverlay) {
    activeOverlayFlow.value = overlay
    if (overlay != ActiveOverlay.NONE) {
      isEditModeFlow.value = false
      movingItemIdFlow.value = null
      openFolderIdFlow.value = null
    }
    if (overlay != ActiveOverlay.APP_DRAWER) {
      searchQueryFlow.value = ""
    }
  }

  fun setDrawerTab(tab: DrawerTab) {
    drawerTabFlow.value = tab
  }

  fun updateSearchQuery(query: String) {
    searchQueryFlow.value = query
  }

  fun setCurrentPage(page: Int) {
    val maxPage = (uiState.value.preferences.pageCount - 1).coerceAtLeast(0)
    currentPageFlow.value = page.coerceIn(0, maxPage)
  }

  fun setEditMode(enabled: Boolean) {
    isEditModeFlow.value = enabled
    if (!enabled) {
      movingItemIdFlow.value = null
    }
  }

  fun startMovingHomeItem(itemId: String?) {
    movingItemIdFlow.value = itemId
    if (itemId != null) {
      isEditModeFlow.value = true
    }
  }

  fun startDraggingFromDrawer(app: AppInfo) {
    draggingDrawerAppFlow.value = app
    activeOverlayFlow.value = ActiveOverlay.NONE
    isEditModeFlow.value = true
  }

  fun cancelDraggingFromDrawer() {
    draggingDrawerAppFlow.value = null
  }

  fun dropDrawerAppAt(page: Int, row: Int, col: Int) {
    val app = draggingDrawerAppFlow.value ?: return
    draggingDrawerAppFlow.value = null
    placeAppOnHomeAt(app.componentKey, page, row, col)
  }

  fun placeAppOnHomeAt(componentKey: String, page: Int, row: Int, col: Int) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      val existing = prefs.homeItems.toMutableList()
      val occupied = isCellOccupied(page, row, col, existing)
      if (occupied) {
        _events.tryEmit(LauncherEvent.PageFull)
        return@launch
      }
      existing.add(
        HomeItem.AppShortcut(
          id = UUID.randomUUID().toString(),
          page = page,
          row = row,
          col = col,
          componentKey = componentKey,
        )
      )
      prefsRepo.saveHomeItems(existing)
      _events.tryEmit(LauncherEvent.AddedToHome)
    }
  }

  fun addAppToCurrentHomePage(componentKey: String) {
    viewModelScope.launch {
      val state = uiState.value
      val prefs = state.preferences
      val targetSlot = findFirstEmptyRegion(
        page = state.currentPage,
        rows = prefs.grid.homeRows,
        cols = prefs.grid.homeColumns,
        colSpan = 1,
        rowSpan = 1,
        items = prefs.homeItems,
      ) ?: run {
        (0 until prefs.pageCount).firstNotNullOfOrNull { p ->
          findFirstEmptyRegion(p, prefs.grid.homeRows, prefs.grid.homeColumns, 1, 1, prefs.homeItems)
            ?.let { p to it }
        }?.let { (foundPage, slot) ->
          val updated = prefs.homeItems + HomeItem.AppShortcut(
            id = UUID.randomUUID().toString(),
            page = foundPage,
            row = slot.row,
            col = slot.col,
            componentKey = componentKey,
          )
          prefsRepo.saveHomeItems(updated)
          currentPageFlow.value = foundPage
          _events.tryEmit(LauncherEvent.AddedToHome)
          return@launch
        }
        _events.tryEmit(LauncherEvent.PageFull)
        return@launch
      }

      val updated = prefs.homeItems + HomeItem.AppShortcut(
        id = UUID.randomUUID().toString(),
        page = state.currentPage,
        row = targetSlot.row,
        col = targetSlot.col,
        componentKey = componentKey,
      )
      prefsRepo.saveHomeItems(updated)
      _events.tryEmit(LauncherEvent.AddedToHome)
    }
  }

  fun moveHomeItemToCell(itemId: String, targetPage: Int, targetRow: Int, targetCol: Int) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      val grid = prefs.grid
      val items = prefs.homeItems.toMutableList()
      val index = items.indexOfFirst { it.id == itemId }
      if (index == -1) {
        movingItemIdFlow.value = null
        return@launch
      }
      val moving = items[index]
      val clampedCol = targetCol.coerceAtMost((grid.homeColumns - moving.colSpan).coerceAtLeast(0))
      val clampedRow = targetRow.coerceAtMost((grid.homeRows - moving.rowSpan).coerceAtLeast(0))

      val others = items.filter { it.page == targetPage && it.id != itemId }
      val colliding = others.filter { item ->
        rectsIntersect(
          clampedRow, clampedCol, moving.rowSpan, moving.colSpan,
          item.row, item.col, item.rowSpan, item.colSpan,
        )
      }

      if (colliding.isEmpty()) {
        items[index] = updateHomeItemBounds(moving, targetPage, clampedRow, clampedCol, moving.colSpan, moving.rowSpan)
        prefsRepo.saveHomeItems(items)
        movingItemIdFlow.value = null
      } else if (colliding.size == 1 && moving.colSpan == 1 && moving.rowSpan == 1 &&
        colliding.first().colSpan == 1 && colliding.first().rowSpan == 1
      ) {
        val occupant = colliding.first()
        val occIndex = items.indexOfFirst { it.id == occupant.id }
        items[occIndex] = updateHomeItemBounds(occupant, moving.page, moving.row, moving.col, 1, 1)
        items[index] = updateHomeItemBounds(moving, targetPage, clampedRow, clampedCol, 1, 1)
        prefsRepo.saveHomeItems(items)
        movingItemIdFlow.value = null
      } else {
        _events.tryEmit(LauncherEvent.SpaceUnavailable)
      }
    }
  }

  fun moveHomeItemToPage(itemId: String, targetPage: Int) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      if (targetPage !in 0 until prefs.pageCount) return@launch
      val moving = prefs.homeItems.find { it.id == itemId } ?: return@launch
      val slot = findFirstEmptyRegion(
        page = targetPage,
        rows = prefs.grid.homeRows,
        cols = prefs.grid.homeColumns,
        colSpan = moving.colSpan,
        rowSpan = moving.rowSpan,
        items = prefs.homeItems,
      )
      if (slot == null) {
        _events.tryEmit(LauncherEvent.PageFull)
        return@launch
      }
      val updated = prefs.homeItems.map { item ->
        if (item.id == itemId) {
          updateHomeItemBounds(item, targetPage, slot.row, slot.col, item.colSpan, item.rowSpan)
        } else item
      }
      prefsRepo.saveHomeItems(updated)
      currentPageFlow.value = targetPage
      movingItemIdFlow.value = null
    }
  }

  fun removeHomeItem(itemId: String) {
    viewModelScope.launch {
      val target = uiState.value.preferences.homeItems.find { it.id == itemId }
      if (target is HomeItem.AppWidgetItem) {
        widgetHostManager.deleteWidgetId(target.appWidgetId)
      }
      val updated = uiState.value.preferences.homeItems.filterNot { it.id == itemId }
      prefsRepo.saveHomeItems(updated)
      if (movingItemIdFlow.value == itemId) {
        movingItemIdFlow.value = null
      }
      if (editingClockIdFlow.value == itemId) {
        editingClockIdFlow.value = null
      }
    }
  }

  fun addToDock(componentKey: String) {
    viewModelScope.launch {
      val current = uiState.value.preferences.dockAppKeys
      if (componentKey in current) {
        _events.tryEmit(LauncherEvent.AddedToDock)
        return@launch
      }
      if (current.size >= MAX_DOCK_ITEMS) {
        _events.tryEmit(LauncherEvent.DockFull)
        return@launch
      }
      prefsRepo.saveDockApps(current + componentKey)
      _events.tryEmit(LauncherEvent.AddedToDock)
    }
  }

  fun removeFromDock(componentKey: String) {
    viewModelScope.launch {
      val current = uiState.value.preferences.dockAppKeys
      prefsRepo.saveDockApps(current.filterNot { it == componentKey })
    }
  }

  fun addPage() {
    viewModelScope.launch {
      val currentCount = uiState.value.preferences.pageCount
      if (currentCount < 10) {
        val nextCount = currentCount + 1
        prefsRepo.setPageCount(nextCount)
        currentPageFlow.value = nextCount - 1
      }
    }
  }

  fun removePage(pageIndex: Int) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      if (prefs.pageCount <= 1) {
        _events.tryEmit(LauncherEvent.CannotRemoveLastPage)
        return@launch
      }
      prefs.homeItems
        .filter { it.page == pageIndex }
        .filterIsInstance<HomeItem.AppWidgetItem>()
        .forEach { widgetHostManager.deleteWidgetId(it.appWidgetId) }

      val remainingItems = prefs.homeItems
        .filterNot { it.page == pageIndex }
        .map { item ->
          if (item.page > pageIndex) {
            updateHomeItemBounds(item, item.page - 1, item.row, item.col, item.colSpan, item.rowSpan)
          } else {
            item
          }
        }
      val newCount = (prefs.pageCount - 1).coerceAtLeast(1)
      prefsRepo.saveHomeItems(remainingItems)
      prefsRepo.setPageCount(newCount)
      currentPageFlow.value = pageIndex.coerceAtMost(newCount - 1)
    }
  }

  fun toggleAppHidden(componentKey: String) {
    viewModelScope.launch {
      val current = uiState.value.preferences.hiddenAppKeys
      val updated = if (componentKey in current) current - componentKey else current + componentKey
      prefsRepo.saveHiddenApps(updated)
    }
  }

  fun createFolder(name: String, initialAppKey: String? = null, pinToHome: Boolean = false) {
    viewModelScope.launch {
      val trimmed = name.trim().ifEmpty { "Folder" }
      val folderId = UUID.randomUUID().toString()
      val folder = LauncherFolder(
        id = folderId,
        name = trimmed,
        appKeys = listOfNotNull(initialAppKey),
      )
      val prefs = uiState.value.preferences
      prefsRepo.saveFolders(prefs.folders + folder)
      if (pinToHome) {
        pinFolderToHome(folderId)
      }
    }
  }

  fun renameFolder(folderId: String, newName: String) {
    viewModelScope.launch {
      val trimmed = newName.trim()
      if (trimmed.isEmpty()) return@launch
      val updated = uiState.value.preferences.folders.map {
        if (it.id == folderId) it.copy(name = trimmed) else it
      }
      prefsRepo.saveFolders(updated)
    }
  }

  fun deleteFolder(folderId: String) {
    viewModelScope.launch {
      val prefs = uiState.value.preferences
      prefsRepo.saveFolders(prefs.folders.filterNot { it.id == folderId })
      prefsRepo.saveHomeItems(
        prefs.homeItems.filterNot { it is HomeItem.FolderShortcut && it.folderId == folderId }
      )
      if (openFolderIdFlow.value == folderId) {
        openFolderIdFlow.value = null
      }
    }
  }

  fun addAppToFolder(folderId: String, componentKey: String) {
    viewModelScope.launch {
      val updated = uiState.value.preferences.folders.map { folder ->
        if (folder.id == folderId && componentKey !in folder.appKeys) {
          folder.copy(appKeys = folder.appKeys + componentKey)
        } else {
          folder
        }
      }
      prefsRepo.saveFolders(updated)
    }
  }

  fun removeAppFromFolder(folderId: String, componentKey: String) {
    viewModelScope.launch {
      val updated = uiState.value.preferences.folders.map { folder ->
        if (folder.id == folderId) {
          folder.copy(appKeys = folder.appKeys.filterNot { it == componentKey })
        } else {
          folder
        }
      }
      prefsRepo.saveFolders(updated)
    }
  }

  fun pinFolderToHome(folderId: String) {
    viewModelScope.launch {
      val state = uiState.value
      val prefs = state.preferences
      val slot = findFirstEmptyRegion(
        page = state.currentPage,
        rows = prefs.grid.homeRows,
        cols = prefs.grid.homeColumns,
        colSpan = 1,
        rowSpan = 1,
        items = prefs.homeItems,
      )
      if (slot == null) {
        _events.tryEmit(LauncherEvent.PageFull)
        return@launch
      }
      val newShortcut = HomeItem.FolderShortcut(
        id = UUID.randomUUID().toString(),
        page = state.currentPage,
        row = slot.row,
        col = slot.col,
        folderId = folderId,
      )
      prefsRepo.saveHomeItems(prefs.homeItems + newShortcut)
      _events.tryEmit(LauncherEvent.AddedToHome)
    }
  }

  fun openFolder(folderId: String?) {
    openFolderIdFlow.value = folderId
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { prefsRepo.setLanguage(language) }
  }

  fun setSortOrder(sortOrder: AppSortOrder) {
    viewModelScope.launch { prefsRepo.setSortOrder(sortOrder) }
  }

  fun updateGridSettings(transform: (GridSettings) -> GridSettings) {
    viewModelScope.launch {
      val current = uiState.value.preferences.grid
      val updated = transform(current)
      prefsRepo.updateGridSettings(updated)
      val clampedItems = clampItemsToGrid(
        items = uiState.value.preferences.homeItems,
        pageCount = uiState.value.preferences.pageCount,
        rows = updated.homeRows,
        cols = updated.homeColumns,
      )
      if (clampedItems != uiState.value.preferences.homeItems) {
        prefsRepo.saveHomeItems(clampedItems)
      }
    }
  }

  fun resetAllSettings() {
    viewModelScope.launch {
      widgetHostManager.deleteAllHostWidgets()
      prefsRepo.resetAll()
      iconPackManager.clearCustomImages()
      customFontManager.clearAllFonts()
      wallpaperMediaManager.clearOldWallpapers()
      iconCache.clear()
      iconRevisionFlow.value += 1
      isEditModeFlow.value = false
      movingItemIdFlow.value = null
      openFolderIdFlow.value = null
      editingClockIdFlow.value = null
      showWidgetPickerFlow.value = false
      isScreenLockedFlow.value = false
      activeOverlayFlow.value = ActiveOverlay.NONE
      currentPageFlow.value = 0
      refreshInstalledApps(initializeLayout = true)
    }
  }

  private fun sortApps(
    apps: List<AppInfo>,
    order: AppSortOrder,
    launchCounts: Map<String, Int>,
  ): List<AppInfo> {
    return when (order) {
      AppSortOrder.NAME_ASC -> apps.sortedBy { it.label.lowercase() }
      AppSortOrder.NAME_DESC -> apps.sortedByDescending { it.label.lowercase() }
      AppSortOrder.RECENTLY_UPDATED -> apps.sortedByDescending { it.lastUpdateTime }
      AppSortOrder.MOST_USED -> apps.sortedWith(
        compareByDescending<AppInfo> { launchCounts[it.componentKey] ?: 0 }
          .thenBy { it.label.lowercase() }
      )
    }
  }

  private data class GridRegion(
    val row: Int,
    val col: Int,
    val colSpan: Int,
    val rowSpan: Int,
  )

  private fun isCellOccupied(page: Int, row: Int, col: Int, items: List<HomeItem>): Boolean {
    return items.any {
      it.page == page &&
        row in it.row until (it.row + it.rowSpan) &&
        col in it.col until (it.col + it.colSpan)
    }
  }

  private fun rectanglesOverlap(
    rowA: Int,
    colA: Int,
    rowSpanA: Int,
    colSpanA: Int,
    others: List<HomeItem>,
  ): Boolean {
    return others.any { b ->
      rectsIntersect(rowA, colA, rowSpanA, colSpanA, b.row, b.col, b.rowSpan, b.colSpan)
    }
  }

  private fun rectsIntersect(
    rA: Int,
    cA: Int,
    rsA: Int,
    csA: Int,
    rB: Int,
    cB: Int,
    rsB: Int,
    csB: Int,
  ): Boolean {
    return rA < rB + rsB && rA + rsA > rB && cA < cB + csB && cA + csA > cB
  }

  private fun findFirstEmptyRegion(
    page: Int,
    rows: Int,
    cols: Int,
    colSpan: Int,
    rowSpan: Int,
    items: List<HomeItem>,
  ): GridRegion? {
    val spanC = colSpan.coerceIn(1, cols)
    val spanR = rowSpan.coerceIn(1, rows)
    val pageItems = items.filter { it.page == page }
    for (r in 0..(rows - spanR)) {
      for (c in 0..(cols - spanC)) {
        if (!rectanglesOverlap(r, c, spanR, spanC, pageItems)) {
          return GridRegion(r, c, spanC, spanR)
        }
      }
    }
    return null
  }

  private fun clampItemsToGrid(
    items: List<HomeItem>,
    pageCount: Int,
    rows: Int,
    cols: Int,
  ): List<HomeItem> {
    val valid = mutableListOf<HomeItem>()
    val overflow = mutableListOf<HomeItem>()
    items.forEach { item ->
      val spanC = item.colSpan.coerceIn(1, cols)
      val spanR = item.rowSpan.coerceIn(1, rows)
      if (item.page in 0 until pageCount &&
        item.row in 0..(rows - spanR) &&
        item.col in 0..(cols - spanC) &&
        !rectanglesOverlap(item.row, item.col, spanR, spanC, valid.filter { it.page == item.page })
      ) {
        valid.add(updateHomeItemBounds(item, item.page, item.row, item.col, spanC, spanR))
      } else {
        overflow.add(item)
      }
    }
    overflow.forEach { item ->
      val spanC = item.colSpan.coerceIn(1, cols)
      val spanR = item.rowSpan.coerceIn(1, rows)
      val targetPage = item.page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
      val slot = findFirstEmptyRegion(targetPage, rows, cols, spanC, spanR, valid)
        ?: findFirstEmptyRegion(targetPage, rows, cols, 1, 1, valid)
      if (slot != null) {
        valid.add(updateHomeItemBounds(item, targetPage, slot.row, slot.col, slot.colSpan, slot.rowSpan))
      } else {
        for (p in 0 until pageCount) {
          val alt = findFirstEmptyRegion(p, rows, cols, spanC, spanR, valid)
            ?: findFirstEmptyRegion(p, rows, cols, 1, 1, valid)
          if (alt != null) {
            valid.add(updateHomeItemBounds(item, p, alt.row, alt.col, alt.colSpan, alt.rowSpan))
            break
          }
        }
      }
    }
    return valid
  }

  private fun updateHomeItemBounds(
    item: HomeItem,
    page: Int,
    row: Int,
    col: Int,
    colSpan: Int,
    rowSpan: Int,
  ): HomeItem {
    return when (item) {
      is HomeItem.AppShortcut -> item.copy(page = page, row = row, col = col, colSpan = colSpan, rowSpan = rowSpan)
      is HomeItem.FolderShortcut -> item.copy(page = page, row = row, col = col, colSpan = colSpan, rowSpan = rowSpan)
      is HomeItem.AppWidgetItem -> item.copy(page = page, row = row, col = col, colSpan = colSpan, rowSpan = rowSpan)
      is HomeItem.ClockWidgetItem -> item.copy(page = page, row = row, col = col, colSpan = colSpan, rowSpan = rowSpan)
    }
  }

  companion object {
    const val MAX_DOCK_ITEMS = 8

    val BUILTIN_THEME_PRESETS = listOf(
      SavedThemeProfile(
        id = "preset_midnight_cyan",
        name = "Midnight Cyan",
        themeMode = ThemeMode.DARK,
        primaryColorArgb = 0xFF38BDF8L,
        iconShape = IconShape.SQUIRCLE,
        selectedFont = PresetFont.AUTO,
        wallpaper = WallpaperSettings(
          type = WallpaperType.GRADIENT,
          gradientStartArgb = 0xFF0A111FL,
          gradientEndArgb = 0xFF132238L,
          gradientDirection = GradientDirection.VERTICAL,
        ),
        homeColumns = 6,
        homeRows = 4,
        iconSizeDp = 54,
      ),
      SavedThemeProfile(
        id = "preset_emerald_oled",
        name = "Emerald Dark",
        themeMode = ThemeMode.DARK,
        primaryColorArgb = 0xFF2DD4BFL,
        iconShape = IconShape.CIRCLE,
        selectedFont = PresetFont.CAIRO,
        wallpaper = WallpaperSettings(
          type = WallpaperType.GRADIENT,
          gradientStartArgb = 0xFF031412L,
          gradientEndArgb = 0xFF0D2E2AL,
          gradientDirection = GradientDirection.DIAGONAL,
        ),
        homeColumns = 6,
        homeRows = 4,
        iconSizeDp = 56,
      ),
      SavedThemeProfile(
        id = "preset_warm_daylight",
        name = "Daylight Blue",
        themeMode = ThemeMode.LIGHT,
        primaryColorArgb = 0xFF0284C7L,
        iconShape = IconShape.ROUNDED_SQUARE,
        selectedFont = PresetFont.PLUS_JAKARTA,
        wallpaper = WallpaperSettings(
          type = WallpaperType.GRADIENT,
          gradientStartArgb = 0xFF1E3A5FL,
          gradientEndArgb = 0xFF0F2540L,
          gradientDirection = GradientDirection.HORIZONTAL,
        ),
        homeColumns = 6,
        homeRows = 4,
        iconSizeDp = 54,
      ),
    )
  }
}
