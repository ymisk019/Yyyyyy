package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppSortOrder
import com.example.model.ClockWidgetStyle
import com.example.model.CustomFontInfo
import com.example.model.CustomIconOverride
import com.example.model.CustomIconType
import com.example.model.GestureAction
import com.example.model.GestureSettings
import com.example.model.GradientDirection
import com.example.model.GridSettings
import com.example.model.HomeItem
import com.example.model.IconShape
import com.example.model.LauncherFolder
import com.example.model.LauncherPreferencesState
import com.example.model.PresetFont
import com.example.model.SavedThemeProfile
import com.example.model.ThemeMode
import com.example.model.WallpaperSettings
import com.example.model.WallpaperType
import com.example.model.WeatherCondition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.tabDeckDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "tabdeck_preferences"
)

class LauncherPreferencesRepository(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val SORT_ORDER = stringPreferencesKey("sort_order")
    val HOME_COLUMNS = intPreferencesKey("home_columns")
    val HOME_ROWS = intPreferencesKey("home_rows")
    val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
    val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
    val LABEL_SIZE_SP = intPreferencesKey("label_size_sp")
    val HIDE_HOME_LABELS = booleanPreferencesKey("hide_home_labels")
    val HIDE_DRAWER_LABELS = booleanPreferencesKey("hide_drawer_labels")
    val USE_SYSTEM_WALLPAPER = booleanPreferencesKey("use_system_wallpaper")
    val PAGE_COUNT = intPreferencesKey("page_count")
    val HOME_ITEMS_JSON = stringPreferencesKey("home_items_json")
    val FOLDERS_JSON = stringPreferencesKey("folders_json")
    val DOCK_APPS_JSON = stringPreferencesKey("dock_apps_json")
    val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
    val LAUNCH_COUNTS_JSON = stringPreferencesKey("launch_counts_json")
    val INITIALIZED_DEFAULTS = booleanPreferencesKey("initialized_defaults")
    // Phase 2
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val ACTIVE_ICON_PACK = stringPreferencesKey("active_icon_pack")
    val CUSTOM_APP_ICONS_JSON = stringPreferencesKey("custom_app_icons_json")
    val SELECTED_FONT = stringPreferencesKey("selected_font")
    val ACTIVE_CUSTOM_FONT_ID = stringPreferencesKey("active_custom_font_id")
    val IMPORTED_FONTS_JSON = stringPreferencesKey("imported_fonts_json")
    // Phase 4
    val WALLPAPER_TYPE = stringPreferencesKey("wallpaper_type")
    val WALLPAPER_SOLID = longPreferencesKey("wallpaper_solid")
    val WALLPAPER_GRAD_START = longPreferencesKey("wallpaper_grad_start")
    val WALLPAPER_GRAD_END = longPreferencesKey("wallpaper_grad_end")
    val WALLPAPER_GRAD_DIR = stringPreferencesKey("wallpaper_grad_dir")
    val WALLPAPER_MEDIA_FILE = stringPreferencesKey("wallpaper_media_file")
    val WALLPAPER_BLUR = intPreferencesKey("wallpaper_blur")
    val WALLPAPER_OPACITY = floatPreferencesKey("wallpaper_opacity")
    val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PRIMARY_COLOR_ARGB = longPreferencesKey("primary_color_argb")
    val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
    val GESTURE_SWIPE_UP = stringPreferencesKey("gesture_swipe_up")
    val GESTURE_SWIPE_DOWN = stringPreferencesKey("gesture_swipe_down")
    val GESTURE_DOUBLE_TAP = stringPreferencesKey("gesture_double_tap")
  }

  val preferencesFlow: Flow<LauncherPreferencesState> = context.tabDeckDataStore.data.map { prefs ->
    val legacySysWallpaper = prefs[Keys.USE_SYSTEM_WALLPAPER] ?: false
    val rawWallType = prefs[Keys.WALLPAPER_TYPE]
    val wallpaperType = if (rawWallType != null) {
      parseEnum(rawWallType, WallpaperType.GRADIENT)
    } else if (legacySysWallpaper) {
      WallpaperType.SYSTEM_WALLPAPER
    } else {
      WallpaperType.GRADIENT
    }

    LauncherPreferencesState(
      language = parseEnum(prefs[Keys.LANGUAGE], AppLanguage.SYSTEM),
      sortOrder = parseEnum(prefs[Keys.SORT_ORDER], AppSortOrder.NAME_ASC),
      grid = GridSettings(
        homeColumns = (prefs[Keys.HOME_COLUMNS] ?: 6).coerceIn(4, 10),
        homeRows = (prefs[Keys.HOME_ROWS] ?: 4).coerceIn(3, 8),
        drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 6).coerceIn(4, 10),
        iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 54).coerceIn(36, 84),
        labelSizeSp = (prefs[Keys.LABEL_SIZE_SP] ?: 13).coerceIn(10, 18),
        hideHomeLabels = prefs[Keys.HIDE_HOME_LABELS] ?: false,
        hideDrawerLabels = prefs[Keys.HIDE_DRAWER_LABELS] ?: false,
        useSystemWallpaper = wallpaperType == WallpaperType.SYSTEM_WALLPAPER,
      ),
      pageCount = (prefs[Keys.PAGE_COUNT] ?: 2).coerceIn(1, 10),
      homeItems = decodeHomeItems(prefs[Keys.HOME_ITEMS_JSON]),
      folders = decodeFolders(prefs[Keys.FOLDERS_JSON]),
      dockAppKeys = decodeStringList(prefs[Keys.DOCK_APPS_JSON]),
      hiddenAppKeys = prefs[Keys.HIDDEN_APPS] ?: emptySet(),
      launchCounts = decodeLaunchCounts(prefs[Keys.LAUNCH_COUNTS_JSON]),
      hasInitializedDefaults = prefs[Keys.INITIALIZED_DEFAULTS] ?: false,
      iconShape = parseEnum(prefs[Keys.ICON_SHAPE], IconShape.SQUIRCLE),
      activeIconPackPackage = prefs[Keys.ACTIVE_ICON_PACK]?.takeIf { it.isNotBlank() },
      customAppIcons = decodeCustomIcons(prefs[Keys.CUSTOM_APP_ICONS_JSON]),
      selectedFont = parseEnum(prefs[Keys.SELECTED_FONT], PresetFont.AUTO),
      activeCustomFontId = prefs[Keys.ACTIVE_CUSTOM_FONT_ID]?.takeIf { it.isNotBlank() },
      importedFonts = decodeImportedFonts(prefs[Keys.IMPORTED_FONTS_JSON]),
      wallpaper = WallpaperSettings(
        type = wallpaperType,
        solidColorArgb = prefs[Keys.WALLPAPER_SOLID] ?: 0xFF0F172AL,
        gradientStartArgb = prefs[Keys.WALLPAPER_GRAD_START] ?: 0xFF0A111FL,
        gradientEndArgb = prefs[Keys.WALLPAPER_GRAD_END] ?: 0xFF132238L,
        gradientDirection = parseEnum(prefs[Keys.WALLPAPER_GRAD_DIR], GradientDirection.VERTICAL),
        mediaFileName = prefs[Keys.WALLPAPER_MEDIA_FILE]?.takeIf { it.isNotBlank() },
        blurRadius = (prefs[Keys.WALLPAPER_BLUR] ?: 0).coerceIn(0, 25),
        opacity = (prefs[Keys.WALLPAPER_OPACITY] ?: 1f).coerceIn(0.15f, 1f),
        dimAlpha = (prefs[Keys.WALLPAPER_DIM] ?: 0.15f).coerceIn(0f, 0.75f),
      ),
      themeMode = parseEnum(prefs[Keys.THEME_MODE], ThemeMode.DARK),
      primaryColorArgb = prefs[Keys.PRIMARY_COLOR_ARGB] ?: 0xFF38BDF8L,
      savedThemes = decodeSavedThemes(prefs[Keys.SAVED_THEMES_JSON]),
      gestures = GestureSettings(
        swipeUp = parseEnum(prefs[Keys.GESTURE_SWIPE_UP], GestureAction.OPEN_DRAWER),
        swipeDown = parseEnum(prefs[Keys.GESTURE_SWIPE_DOWN], GestureAction.OPEN_SETTINGS),
        doubleTap = parseEnum(prefs[Keys.GESTURE_DOUBLE_TAP], GestureAction.LOCK_SCREEN),
      ),
    )
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.tabDeckDataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setSortOrder(order: AppSortOrder) {
    context.tabDeckDataStore.edit { it[Keys.SORT_ORDER] = order.name }
  }

  suspend fun updateGridSettings(grid: GridSettings) {
    context.tabDeckDataStore.edit { prefs ->
      prefs[Keys.HOME_COLUMNS] = grid.homeColumns.coerceIn(4, 10)
      prefs[Keys.HOME_ROWS] = grid.homeRows.coerceIn(3, 8)
      prefs[Keys.DRAWER_COLUMNS] = grid.drawerColumns.coerceIn(4, 10)
      prefs[Keys.ICON_SIZE_DP] = grid.iconSizeDp.coerceIn(36, 84)
      prefs[Keys.LABEL_SIZE_SP] = grid.labelSizeSp.coerceIn(10, 18)
      prefs[Keys.HIDE_HOME_LABELS] = grid.hideHomeLabels
      prefs[Keys.HIDE_DRAWER_LABELS] = grid.hideDrawerLabels
      prefs[Keys.USE_SYSTEM_WALLPAPER] = grid.useSystemWallpaper
    }
  }

  suspend fun setPageCount(count: Int) {
    context.tabDeckDataStore.edit { it[Keys.PAGE_COUNT] = count.coerceIn(1, 10) }
  }

  suspend fun saveHomeItems(items: List<HomeItem>) {
    context.tabDeckDataStore.edit { it[Keys.HOME_ITEMS_JSON] = encodeHomeItems(items) }
  }

  suspend fun saveFolders(folders: List<LauncherFolder>) {
    context.tabDeckDataStore.edit { it[Keys.FOLDERS_JSON] = encodeFolders(folders) }
  }

  suspend fun saveDockApps(dockKeys: List<String>) {
    context.tabDeckDataStore.edit { it[Keys.DOCK_APPS_JSON] = encodeStringList(dockKeys) }
  }

  suspend fun saveHiddenApps(hiddenKeys: Set<String>) {
    context.tabDeckDataStore.edit { it[Keys.HIDDEN_APPS] = hiddenKeys }
  }

  suspend fun incrementLaunchCount(componentKey: String) {
    context.tabDeckDataStore.edit { prefs ->
      val current = decodeLaunchCounts(prefs[Keys.LAUNCH_COUNTS_JSON]).toMutableMap()
      current[componentKey] = (current[componentKey] ?: 0) + 1
      prefs[Keys.LAUNCH_COUNTS_JSON] = encodeLaunchCounts(current)
    }
  }

  suspend fun setIconShape(shape: IconShape) {
    context.tabDeckDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
  }

  suspend fun setActiveIconPack(packageName: String?) {
    context.tabDeckDataStore.edit {
      if (packageName.isNullOrBlank()) {
        it.remove(Keys.ACTIVE_ICON_PACK)
      } else {
        it[Keys.ACTIVE_ICON_PACK] = packageName
      }
    }
  }

  suspend fun saveCustomAppIcons(map: Map<String, CustomIconOverride>) {
    context.tabDeckDataStore.edit {
      it[Keys.CUSTOM_APP_ICONS_JSON] = encodeCustomIcons(map)
    }
  }

  suspend fun setSelectedFont(font: PresetFont, customFontId: String? = null) {
    context.tabDeckDataStore.edit {
      it[Keys.SELECTED_FONT] = font.name
      if (customFontId.isNullOrBlank()) {
        it.remove(Keys.ACTIVE_CUSTOM_FONT_ID)
      } else {
        it[Keys.ACTIVE_CUSTOM_FONT_ID] = customFontId
      }
    }
  }

  suspend fun saveImportedFonts(fonts: List<CustomFontInfo>) {
    context.tabDeckDataStore.edit {
      it[Keys.IMPORTED_FONTS_JSON] = encodeImportedFonts(fonts)
    }
  }

  suspend fun updateWallpaper(w: WallpaperSettings) {
    context.tabDeckDataStore.edit { prefs ->
      prefs[Keys.WALLPAPER_TYPE] = w.type.name
      prefs[Keys.WALLPAPER_SOLID] = w.solidColorArgb
      prefs[Keys.WALLPAPER_GRAD_START] = w.gradientStartArgb
      prefs[Keys.WALLPAPER_GRAD_END] = w.gradientEndArgb
      prefs[Keys.WALLPAPER_GRAD_DIR] = w.gradientDirection.name
      if (w.mediaFileName.isNullOrBlank()) {
        prefs.remove(Keys.WALLPAPER_MEDIA_FILE)
      } else {
        prefs[Keys.WALLPAPER_MEDIA_FILE] = w.mediaFileName
      }
      prefs[Keys.WALLPAPER_BLUR] = w.blurRadius.coerceIn(0, 25)
      prefs[Keys.WALLPAPER_OPACITY] = w.opacity.coerceIn(0.15f, 1f)
      prefs[Keys.WALLPAPER_DIM] = w.dimAlpha.coerceIn(0f, 0.75f)
      prefs[Keys.USE_SYSTEM_WALLPAPER] = (w.type == WallpaperType.SYSTEM_WALLPAPER)
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.tabDeckDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setPrimaryColor(argb: Long) {
    context.tabDeckDataStore.edit { it[Keys.PRIMARY_COLOR_ARGB] = argb }
  }

  suspend fun saveThemes(themes: List<SavedThemeProfile>) {
    context.tabDeckDataStore.edit { it[Keys.SAVED_THEMES_JSON] = encodeSavedThemes(themes) }
  }

  suspend fun updateGestures(gestures: GestureSettings) {
    context.tabDeckDataStore.edit { prefs ->
      prefs[Keys.GESTURE_SWIPE_UP] = gestures.swipeUp.name
      prefs[Keys.GESTURE_SWIPE_DOWN] = gestures.swipeDown.name
      prefs[Keys.GESTURE_DOUBLE_TAP] = gestures.doubleTap.name
    }
  }

  suspend fun exportAllAsJson(): String {
    val state = preferencesFlow.first()
    val root = JSONObject()
    root.put("version", 1)
    root.put("language", state.language.name)
    root.put("sortOrder", state.sortOrder.name)
    root.put("pageCount", state.pageCount)

    val gridObj = JSONObject().apply {
      put("homeColumns", state.grid.homeColumns)
      put("homeRows", state.grid.homeRows)
      put("drawerColumns", state.grid.drawerColumns)
      put("iconSizeDp", state.grid.iconSizeDp)
      put("labelSizeSp", state.grid.labelSizeSp)
      put("hideHomeLabels", state.grid.hideHomeLabels)
      put("hideDrawerLabels", state.grid.hideDrawerLabels)
    }
    root.put("grid", gridObj)

    root.put("homeItems", JSONArray(encodeHomeItems(state.homeItems)))
    root.put("folders", JSONArray(encodeFolders(state.folders)))
    root.put("dockApps", JSONArray(encodeStringList(state.dockAppKeys)))
    root.put("hiddenApps", JSONArray(encodeStringList(state.hiddenAppKeys.toList())))
    root.put("iconShape", state.iconShape.name)
    root.put("activeIconPack", state.activeIconPackPackage ?: "")
    root.put("selectedFont", state.selectedFont.name)
    root.put("themeMode", state.themeMode.name)
    root.put("primaryColorArgb", state.primaryColorArgb)
    root.put("wallpaper", encodeWallpaperObj(state.wallpaper))
    root.put("savedThemes", JSONArray(encodeSavedThemes(state.savedThemes)))

    val gestureObj = JSONObject().apply {
      put("swipeUp", state.gestures.swipeUp.name)
      put("swipeDown", state.gestures.swipeDown.name)
      put("doubleTap", state.gestures.doubleTap.name)
    }
    root.put("gestures", gestureObj)

    return root.toString(2)
  }

  suspend fun importAllFromJson(rawJson: String): Boolean {
    return runCatching {
      val root = JSONObject(rawJson)
      if (!root.has("grid") && !root.has("themeMode")) return false
      context.tabDeckDataStore.edit { prefs ->
        if (root.has("language")) {
          prefs[Keys.LANGUAGE] = parseEnum(root.optString("language"), AppLanguage.SYSTEM).name
        }
        if (root.has("sortOrder")) {
          prefs[Keys.SORT_ORDER] = parseEnum(root.optString("sortOrder"), AppSortOrder.NAME_ASC).name
        }
        if (root.has("pageCount")) {
          prefs[Keys.PAGE_COUNT] = root.optInt("pageCount", 2).coerceIn(1, 10)
        }
        root.optJSONObject("grid")?.let { g ->
          prefs[Keys.HOME_COLUMNS] = g.optInt("homeColumns", 6).coerceIn(4, 10)
          prefs[Keys.HOME_ROWS] = g.optInt("homeRows", 4).coerceIn(3, 8)
          prefs[Keys.DRAWER_COLUMNS] = g.optInt("drawerColumns", 6).coerceIn(4, 10)
          prefs[Keys.ICON_SIZE_DP] = g.optInt("iconSizeDp", 54).coerceIn(36, 84)
          prefs[Keys.LABEL_SIZE_SP] = g.optInt("labelSizeSp", 13).coerceIn(10, 18)
          prefs[Keys.HIDE_HOME_LABELS] = g.optBoolean("hideHomeLabels", false)
          prefs[Keys.HIDE_DRAWER_LABELS] = g.optBoolean("hideDrawerLabels", false)
        }
        root.optJSONArray("homeItems")?.let { arr ->
          // Filter out device-specific AppWidgetIds on restore since IDs belong to local host,
          // keeping Apps, Folders, and ClockWidgets cleanly!
          val decoded = decodeHomeItems(arr.toString())
            .filterNot { it is HomeItem.AppWidgetItem }
          prefs[Keys.HOME_ITEMS_JSON] = encodeHomeItems(decoded)
        }
        root.optJSONArray("folders")?.let { arr ->
          prefs[Keys.FOLDERS_JSON] = arr.toString()
        }
        root.optJSONArray("dockApps")?.let { arr ->
          prefs[Keys.DOCK_APPS_JSON] = arr.toString()
        }
        root.optJSONArray("hiddenApps")?.let { arr ->
          prefs[Keys.HIDDEN_APPS] = decodeStringList(arr.toString()).toSet()
        }
        if (root.has("iconShape")) {
          prefs[Keys.ICON_SHAPE] = parseEnum(root.optString("iconShape"), IconShape.SQUIRCLE).name
        }
        if (root.has("activeIconPack")) {
          val pack = root.optString("activeIconPack")
          if (pack.isBlank()) prefs.remove(Keys.ACTIVE_ICON_PACK) else prefs[Keys.ACTIVE_ICON_PACK] = pack
        }
        if (root.has("selectedFont")) {
          val font = parseEnum(root.optString("selectedFont"), PresetFont.AUTO)
          prefs[Keys.SELECTED_FONT] = if (font == PresetFont.CUSTOM_FILE) PresetFont.AUTO.name else font.name
        }
        if (root.has("themeMode")) {
          prefs[Keys.THEME_MODE] = parseEnum(root.optString("themeMode"), ThemeMode.DARK).name
        }
        if (root.has("primaryColorArgb")) {
          prefs[Keys.PRIMARY_COLOR_ARGB] = root.optLong("primaryColorArgb", 0xFF38BDF8L)
        }
        root.optJSONObject("wallpaper")?.let { wObj ->
          val w = decodeWallpaperObj(wObj)
          prefs[Keys.WALLPAPER_TYPE] = w.type.name
          prefs[Keys.WALLPAPER_SOLID] = w.solidColorArgb
          prefs[Keys.WALLPAPER_GRAD_START] = w.gradientStartArgb
          prefs[Keys.WALLPAPER_GRAD_END] = w.gradientEndArgb
          prefs[Keys.WALLPAPER_GRAD_DIR] = w.gradientDirection.name
          prefs[Keys.WALLPAPER_BLUR] = w.blurRadius
          prefs[Keys.WALLPAPER_OPACITY] = w.opacity
          prefs[Keys.WALLPAPER_DIM] = w.dimAlpha
        }
        root.optJSONArray("savedThemes")?.let { arr ->
          prefs[Keys.SAVED_THEMES_JSON] = arr.toString()
        }
        root.optJSONObject("gestures")?.let { gObj ->
          prefs[Keys.GESTURE_SWIPE_UP] = parseEnum(gObj.optString("swipeUp"), GestureAction.OPEN_DRAWER).name
          prefs[Keys.GESTURE_SWIPE_DOWN] = parseEnum(gObj.optString("swipeDown"), GestureAction.OPEN_SETTINGS).name
          prefs[Keys.GESTURE_DOUBLE_TAP] = parseEnum(gObj.optString("doubleTap"), GestureAction.LOCK_SCREEN).name
        }
        prefs[Keys.INITIALIZED_DEFAULTS] = true
      }
      true
    }.getOrDefault(false)
  }

  suspend fun initializeDefaultsIfNeeded(
    dockDefaults: List<String>,
    homeDefaults: List<HomeItem>,
  ) {
    context.tabDeckDataStore.edit { prefs ->
      if (prefs[Keys.INITIALIZED_DEFAULTS] != true) {
        prefs[Keys.DOCK_APPS_JSON] = encodeStringList(dockDefaults)
        prefs[Keys.HOME_ITEMS_JSON] = encodeHomeItems(homeDefaults)
        prefs[Keys.INITIALIZED_DEFAULTS] = true
      }
    }
  }

  suspend fun resetAll() {
    context.tabDeckDataStore.edit { it.clear() }
  }

  private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
    if (raw.isNullOrBlank()) return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
  }

  private fun encodeWallpaperObj(w: WallpaperSettings): JSONObject {
    return JSONObject().apply {
      put("type", w.type.name)
      put("solid", w.solidColorArgb)
      put("gradStart", w.gradientStartArgb)
      put("gradEnd", w.gradientEndArgb)
      put("gradDir", w.gradientDirection.name)
      put("blur", w.blurRadius)
      put("opacity", w.opacity.toDouble())
      put("dim", w.dimAlpha.toDouble())
    }
  }

  private fun decodeWallpaperObj(obj: JSONObject): WallpaperSettings {
    val rawType = parseEnum(obj.optString("type"), WallpaperType.GRADIENT)
    // Local file URI isn't portable across devices, fall back cleanly to Gradient if IMAGE/VIDEO
    val safeType = if (rawType == WallpaperType.IMAGE || rawType == WallpaperType.VIDEO) {
      WallpaperType.GRADIENT
    } else rawType
    return WallpaperSettings(
      type = safeType,
      solidColorArgb = obj.optLong("solid", 0xFF0F172AL),
      gradientStartArgb = obj.optLong("gradStart", 0xFF0A111FL),
      gradientEndArgb = obj.optLong("gradEnd", 0xFF132238L),
      gradientDirection = parseEnum(obj.optString("gradDir"), GradientDirection.VERTICAL),
      mediaFileName = null,
      blurRadius = obj.optInt("blur", 0).coerceIn(0, 25),
      opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.15f, 1f),
      dimAlpha = obj.optDouble("dim", 0.15).toFloat().coerceIn(0f, 0.75f),
    )
  }

  private fun encodeSavedThemes(themes: List<SavedThemeProfile>): String {
    val array = JSONArray()
    themes.forEach { t ->
      val obj = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("themeMode", t.themeMode.name)
        put("primaryColor", t.primaryColorArgb)
        put("iconShape", t.iconShape.name)
        put("font", t.selectedFont.name)
        put("wallpaper", encodeWallpaperObj(t.wallpaper))
        put("homeCols", t.homeColumns)
        put("homeRows", t.homeRows)
        put("iconSize", t.iconSizeDp)
      }
      array.put(obj)
    }
    return array.toString()
  }

  private fun decodeSavedThemes(raw: String?): List<SavedThemeProfile> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val id = obj.optString("id")
          val name = obj.optString("name")
          if (id.isNotBlank() && name.isNotBlank()) {
            val wObj = obj.optJSONObject("wallpaper") ?: JSONObject()
            add(
              SavedThemeProfile(
                id = id,
                name = name,
                themeMode = parseEnum(obj.optString("themeMode"), ThemeMode.DARK),
                primaryColorArgb = obj.optLong("primaryColor", 0xFF38BDF8L),
                iconShape = parseEnum(obj.optString("iconShape"), IconShape.SQUIRCLE),
                selectedFont = parseEnum(obj.optString("font"), PresetFont.AUTO),
                wallpaper = decodeWallpaperObj(wObj),
                homeColumns = obj.optInt("homeCols", 6).coerceIn(4, 10),
                homeRows = obj.optInt("homeRows", 4).coerceIn(3, 8),
                iconSizeDp = obj.optInt("iconSize", 54).coerceIn(36, 84),
              )
            )
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeHomeItems(items: List<HomeItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      val obj = JSONObject()
      obj.put("id", item.id)
      obj.put("page", item.page)
      obj.put("row", item.row)
      obj.put("col", item.col)
      obj.put("colSpan", item.colSpan)
      obj.put("rowSpan", item.rowSpan)
      when (item) {
        is HomeItem.AppShortcut -> {
          obj.put("type", "app")
          obj.put("key", item.componentKey)
        }
        is HomeItem.FolderShortcut -> {
          obj.put("type", "folder")
          obj.put("folderId", item.folderId)
        }
        is HomeItem.AppWidgetItem -> {
          obj.put("type", "widget")
          obj.put("widgetId", item.appWidgetId)
          obj.put("providerPkg", item.providerPackage)
          obj.put("providerCls", item.providerClass)
        }
        is HomeItem.ClockWidgetItem -> {
          obj.put("type", "clock")
          obj.put("style", item.style.name)
          obj.put("is24Hour", item.is24Hour)
          obj.put("showSeconds", item.showSeconds)
          obj.put("showDate", item.showDate)
          obj.put("showCardBg", item.showCardBackground)
          obj.put("colorArgb", item.colorArgb)
          obj.put("fontPreset", item.fontPreset.name)
          obj.put("customFontId", item.customFontId ?: "")
          obj.put("weatherCity", item.weatherCity)
          obj.put("weatherTemp", item.weatherTemp)
          obj.put("weatherCond", item.weatherCondition.name)
        }
      }
      array.put(obj)
    }
    return array.toString()
  }

  private fun decodeHomeItems(raw: String?): List<HomeItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val id = obj.optString("id")
          val page = obj.optInt("page", 0)
          val row = obj.optInt("row", 0)
          val col = obj.optInt("col", 0)
          val colSpan = obj.optInt("colSpan", 1).coerceAtLeast(1)
          val rowSpan = obj.optInt("rowSpan", 1).coerceAtLeast(1)
          if (id.isBlank()) continue
          when (obj.optString("type")) {
            "app" -> {
              val key = obj.optString("key")
              if (key.isNotBlank()) {
                add(HomeItem.AppShortcut(id, page, row, col, key, colSpan, rowSpan))
              }
            }
            "folder" -> {
              val folderId = obj.optString("folderId")
              if (folderId.isNotBlank()) {
                add(HomeItem.FolderShortcut(id, page, row, col, folderId, colSpan, rowSpan))
              }
            }
            "widget" -> {
              val widgetId = obj.optInt("widgetId", -1)
              val pkg = obj.optString("providerPkg")
              val cls = obj.optString("providerCls")
              if (widgetId >= 0) {
                add(HomeItem.AppWidgetItem(id, page, row, col, colSpan, rowSpan, widgetId, pkg, cls))
              }
            }
            "clock" -> {
              add(
                HomeItem.ClockWidgetItem(
                  id = id,
                  page = page,
                  row = row,
                  col = col,
                  colSpan = obj.optInt("colSpan", 3).coerceAtLeast(1),
                  rowSpan = obj.optInt("rowSpan", 1).coerceAtLeast(1),
                  style = parseEnum(obj.optString("style"), ClockWidgetStyle.DIGITAL),
                  is24Hour = obj.optBoolean("is24Hour", false),
                  showSeconds = obj.optBoolean("showSeconds", false),
                  showDate = obj.optBoolean("showDate", true),
                  showCardBackground = obj.optBoolean("showCardBg", true),
                  colorArgb = obj.optLong("colorArgb", 0xFFFFFFFF),
                  fontPreset = parseEnum(obj.optString("fontPreset"), PresetFont.AUTO),
                  customFontId = obj.optString("customFontId").takeIf { it.isNotBlank() },
                  weatherCity = obj.optString("weatherCity"),
                  weatherTemp = obj.optString("weatherTemp"),
                  weatherCondition = parseEnum(obj.optString("weatherCond"), WeatherCondition.SUNNY),
                )
              )
            }
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeFolders(folders: List<LauncherFolder>): String {
    val array = JSONArray()
    folders.forEach { folder ->
      val obj = JSONObject()
      obj.put("id", folder.id)
      obj.put("name", folder.name)
      val appsArray = JSONArray()
      folder.appKeys.forEach { appsArray.put(it) }
      obj.put("apps", appsArray)
      array.put(obj)
    }
    return array.toString()
  }

  private fun decodeFolders(raw: String?): List<LauncherFolder> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val id = obj.optString("id")
          val name = obj.optString("name")
          val appsJson = obj.optJSONArray("apps") ?: JSONArray()
          val apps = buildList(appsJson.length()) {
            for (j in 0 until appsJson.length()) {
              appsJson.optString(j).takeIf { it.isNotBlank() }?.let(::add)
            }
          }
          if (id.isNotBlank()) {
            add(LauncherFolder(id = id, name = name, appKeys = apps))
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeStringList(list: List<String>): String {
    val array = JSONArray()
    list.forEach { array.put(it) }
    return array.toString()
  }

  private fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeLaunchCounts(map: Map<String, Int>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  private fun decodeLaunchCounts(raw: String?): Map<String, Int> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val key = keys.next()
          put(key, obj.optInt(key, 0))
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun encodeCustomIcons(map: Map<String, CustomIconOverride>): String {
    val obj = JSONObject()
    map.forEach { (key, value) ->
      val entry = JSONObject()
      entry.put("type", value.type.name)
      entry.put("value", value.value)
      entry.put("extra", value.extra)
      obj.put(key, entry)
    }
    return obj.toString()
  }

  private fun decodeCustomIcons(raw: String?): Map<String, CustomIconOverride> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val appKey = keys.next()
          val entry = obj.optJSONObject(appKey) ?: continue
          val type = parseEnum(entry.optString("type"), CustomIconType.IMAGE_FILE)
          val value = entry.optString("value")
          val extra = entry.optString("extra")
          if (value.isNotBlank()) {
            put(appKey, CustomIconOverride(type, value, extra))
          }
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun encodeImportedFonts(fonts: List<CustomFontInfo>): String {
    val array = JSONArray()
    fonts.forEach { font ->
      val obj = JSONObject()
      obj.put("id", font.id)
      obj.put("name", font.displayName)
      obj.put("file", font.fileName)
      array.put(obj)
    }
    return array.toString()
  }

  private fun decodeImportedFonts(raw: String?): List<CustomFontInfo> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val id = obj.optString("id")
          val name = obj.optString("name")
          val file = obj.optString("file")
          if (id.isNotBlank() && file.isNotBlank()) {
            add(CustomFontInfo(id, name.ifBlank { file }, file))
          }
        }
      }
    }.getOrDefault(emptyList())
  }
}
