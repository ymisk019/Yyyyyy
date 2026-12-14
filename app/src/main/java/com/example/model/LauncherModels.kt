package com.example.model

enum class AppLanguage {
  SYSTEM,
  ARABIC,
  ENGLISH,
}

enum class AppSortOrder {
  NAME_ASC,
  NAME_DESC,
  RECENTLY_UPDATED,
  MOST_USED,
}

enum class IconShape {
  DEFAULT,
  CIRCLE,
  SQUARE,
  ROUNDED_SQUARE,
  SQUIRCLE,
}

enum class CustomIconType {
  IMAGE_FILE,
  ICON_PACK_DRAWABLE,
}

data class CustomIconOverride(
  val type: CustomIconType,
  val value: String,
  val extra: String = "",
)

data class IconPackInfo(
  val packageName: String,
  val label: String,
)

enum class PresetFont {
  AUTO,
  CAIRO,
  TAJAWAL,
  AMIRI,
  PLUS_JAKARTA,
  SPACE_GROTESK,
  JETBRAINS_MONO,
  SYSTEM_DEFAULT,
  CUSTOM_FILE,
}

data class CustomFontInfo(
  val id: String,
  val displayName: String,
  val fileName: String,
)

enum class ClockWidgetStyle {
  DIGITAL,
  ANALOG,
  DATE_FOCUS,
  WEATHER_CLOCK,
}

enum class WeatherCondition {
  SUNNY,
  PARTLY_CLOUDY,
  CLOUDY,
  RAINY,
  CLEAR_NIGHT,
}

// Phase 4: Wallpaper, Themes & Gestures
enum class WallpaperType {
  GRADIENT,
  SOLID_COLOR,
  IMAGE,
  VIDEO,
  SYSTEM_WALLPAPER,
}

enum class GradientDirection {
  VERTICAL,
  HORIZONTAL,
  DIAGONAL,
}

data class WallpaperSettings(
  val type: WallpaperType = WallpaperType.GRADIENT,
  val solidColorArgb: Long = 0xFF0F172A,
  val gradientStartArgb: Long = 0xFF0A111F,
  val gradientEndArgb: Long = 0xFF132238,
  val gradientDirection: GradientDirection = GradientDirection.VERTICAL,
  val mediaFileName: String? = null,
  val blurRadius: Int = 0,
  val opacity: Float = 1f,
  val dimAlpha: Float = 0.15f,
)

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

data class SavedThemeProfile(
  val id: String,
  val name: String,
  val themeMode: ThemeMode,
  val primaryColorArgb: Long,
  val iconShape: IconShape,
  val selectedFont: PresetFont,
  val wallpaper: WallpaperSettings,
  val homeColumns: Int,
  val homeRows: Int,
  val iconSizeDp: Int,
)

enum class GestureAction {
  NONE,
  OPEN_DRAWER,
  OPEN_SETTINGS,
  LOCK_SCREEN,
  TOGGLE_EDIT_MODE,
  OPEN_WIDGET_PICKER,
}

data class GestureSettings(
  val swipeUp: GestureAction = GestureAction.OPEN_DRAWER,
  val swipeDown: GestureAction = GestureAction.OPEN_SETTINGS,
  val doubleTap: GestureAction = GestureAction.LOCK_SCREEN,
)

data class AppInfo(
  val packageName: String,
  val activityName: String,
  val label: String,
  val lastUpdateTime: Long,
) {
  val componentKey: String
    get() = "$packageName/$activityName"
}

data class GridSettings(
  val homeColumns: Int = 6,
  val homeRows: Int = 4,
  val drawerColumns: Int = 6,
  val iconSizeDp: Int = 54,
  val labelSizeSp: Int = 13,
  val hideHomeLabels: Boolean = false,
  val hideDrawerLabels: Boolean = false,
  val useSystemWallpaper: Boolean = false,
)

sealed interface HomeItem {
  val id: String
  val page: Int
  val row: Int
  val col: Int
  val colSpan: Int
  val rowSpan: Int

  data class AppShortcut(
    override val id: String,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    val componentKey: String,
    override val colSpan: Int = 1,
    override val rowSpan: Int = 1,
  ) : HomeItem

  data class FolderShortcut(
    override val id: String,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    val folderId: String,
    override val colSpan: Int = 1,
    override val rowSpan: Int = 1,
  ) : HomeItem

  data class AppWidgetItem(
    override val id: String,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    override val colSpan: Int,
    override val rowSpan: Int,
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
  ) : HomeItem

  data class ClockWidgetItem(
    override val id: String,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    override val colSpan: Int = 3,
    override val rowSpan: Int = 1,
    val style: ClockWidgetStyle = ClockWidgetStyle.DIGITAL,
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showCardBackground: Boolean = true,
    val colorArgb: Long = 0xFFFFFFFF,
    val fontPreset: PresetFont = PresetFont.AUTO,
    val customFontId: String? = null,
    val weatherCity: String = "",
    val weatherTemp: String = "",
    val weatherCondition: WeatherCondition = WeatherCondition.SUNNY,
  ) : HomeItem
}

data class LauncherFolder(
  val id: String,
  val name: String,
  val appKeys: List<String>,
)

data class LauncherPreferencesState(
  val language: AppLanguage = AppLanguage.SYSTEM,
  val sortOrder: AppSortOrder = AppSortOrder.NAME_ASC,
  val grid: GridSettings = GridSettings(),
  val pageCount: Int = 2,
  val homeItems: List<HomeItem> = emptyList(),
  val folders: List<LauncherFolder> = emptyList(),
  val dockAppKeys: List<String> = emptyList(),
  val hiddenAppKeys: Set<String> = emptySet(),
  val launchCounts: Map<String, Int> = emptyMap(),
  val hasInitializedDefaults: Boolean = false,
  // Phase 2
  val iconShape: IconShape = IconShape.SQUIRCLE,
  val activeIconPackPackage: String? = null,
  val customAppIcons: Map<String, CustomIconOverride> = emptyMap(),
  val selectedFont: PresetFont = PresetFont.AUTO,
  val activeCustomFontId: String? = null,
  val importedFonts: List<CustomFontInfo> = emptyList(),
  // Phase 4
  val wallpaper: WallpaperSettings = WallpaperSettings(),
  val themeMode: ThemeMode = ThemeMode.DARK,
  val primaryColorArgb: Long = 0xFF38BDF8,
  val savedThemes: List<SavedThemeProfile> = emptyList(),
  val gestures: GestureSettings = GestureSettings(),
)
