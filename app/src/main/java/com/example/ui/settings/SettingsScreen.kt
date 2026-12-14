package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalLauncherStrings
import com.example.model.AppInfo
import com.example.model.AppLanguage
import com.example.model.AppSortOrder
import com.example.model.CustomFontInfo
import com.example.model.GestureAction
import com.example.model.GestureSettings
import com.example.model.GradientDirection
import com.example.model.GridSettings
import com.example.model.IconShape
import com.example.model.PresetFont
import com.example.model.SavedThemeProfile
import com.example.model.ThemeMode
import com.example.model.WallpaperSettings
import com.example.model.WallpaperType
import com.example.ui.components.CachedAppIcon
import com.example.ui.components.shapeFor
import com.example.ui.home.GridSliderRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TajawalFontFamily
import com.example.viewmodel.LauncherUiState
import com.example.viewmodel.LauncherViewModel
import kotlin.math.roundToInt

private enum class SettingsCategory {
  ALL,
  WALLPAPER,
  THEMES,
  GESTURES,
  GRID,
  ICONS_FONTS,
  SYSTEM,
}

private val WALLPAPER_SWATCHES = listOf(
  0xFF0A111FL,
  0xFF132238L,
  0xFF0F172AL,
  0xFF1E1B4BL,
  0xFF064E3BL,
  0xFF31102FL,
  0xFF431407L,
  0xFF18181BL,
  0xFF0C4A6EL,
  0xFFE2E8F0L,
)

private val ACCENT_SWATCHES = listOf(
  0xFF38BDF8L,
  0xFF2DD4BFL,
  0xFF818CF8L,
  0xFFF472B6L,
  0xFFFB923CL,
  0xFFFBBF24L,
  0xFF34D399L,
  0xFFA78BFAL,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: LauncherUiState,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  onClose: () -> Unit,
  onLanguageSelected: (AppLanguage) -> Unit,
  onSortOrderSelected: (AppSortOrder) -> Unit,
  onUpdateGrid: ((GridSettings) -> GridSettings) -> Unit,
  onIconShapeSelected: (IconShape) -> Unit,
  onIconPackSelected: (String?) -> Unit,
  onRefreshIconPacks: () -> Unit,
  onOpenCustomIconForApp: (AppInfo) -> Unit,
  onPresetFontSelected: (PresetFont) -> Unit,
  onSelectCustomFont: (String) -> Unit,
  onImportFontUri: (Uri) -> Unit,
  onDeleteImportedFont: (CustomFontInfo) -> Unit,
  onUpdateWallpaper: ((WallpaperSettings) -> WallpaperSettings) -> Unit,
  onPickWallpaperImageUri: (Uri) -> Unit,
  onPickWallpaperVideoUri: (Uri) -> Unit,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onPrimaryColorSelected: (Long) -> Unit,
  onSaveThemeProfile: (String) -> Unit,
  onApplyThemeProfile: (SavedThemeProfile) -> Unit,
  onDeleteThemeProfile: (String) -> Unit,
  onExportSettingsUri: (Uri) -> Unit,
  onImportSettingsUri: (Uri) -> Unit,
  onUpdateGestures: ((GestureSettings) -> GestureSettings) -> Unit,
  onUnhideApp: (String) -> Unit,
  onOpenDefaultLauncherSettings: () -> Unit,
  onResetAllSettings: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  val prefs = state.preferences
  val grid = prefs.grid

  BackHandler(onBack = onClose)

  val fontFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) onImportFontUri(uri)
  }

  val wallpaperImageLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) onPickWallpaperImageUri(uri)
  }

  val wallpaperVideoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) onPickWallpaperVideoUri(uri)
  }

  val exportSettingsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) onExportSettingsUri(uri)
  }

  val importSettingsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) onImportSettingsUri(uri)
  }

  var activeCategory by remember { mutableStateOf(SettingsCategory.ALL) }
  var showHiddenAppsDialog by remember { mutableStateOf(false) }
  var showCustomAppIconsDialog by remember { mutableStateOf(false) }
  var showSaveThemeDialog by remember { mutableStateOf(false) }
  var showResetConfirmDialog by remember { mutableStateOf(false) }

  val showCategory: (SettingsCategory) -> Boolean = { cat ->
    activeCategory == SettingsCategory.ALL || activeCategory == cat
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = { Text(strings.settingsTitle) },
        navigationIcon = {
          IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("settings_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.done)
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 820.dp),
      ) {
        // Organized category quick filter bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val categories = listOf(
            SettingsCategory.ALL to strings.allAppsTab.replace("Apps", "").trim().let {
              if (strings.isRtl) "الكل" else "All"
            },
            SettingsCategory.WALLPAPER to strings.wallpaperSection,
            SettingsCategory.THEMES to strings.themesSection,
            SettingsCategory.GESTURES to strings.gesturesSection,
            SettingsCategory.GRID to strings.gridSection,
            SettingsCategory.ICONS_FONTS to strings.iconsSection,
            SettingsCategory.SYSTEM to strings.systemSection,
          )
          categories.forEach { (cat, label) ->
            FilterChip(
              selected = activeCategory == cat,
              onClick = { activeCategory = cat },
              label = { Text(label) },
              modifier = Modifier.testTag("settings_cat_${cat.name.lowercase()}"),
            )
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          // 1. Language & RTL/LTR Section
          if (showCategory(SettingsCategory.SYSTEM)) {
            SettingsSectionCard(title = strings.languageSection) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Rounded.Language,
                  contentDescription = null,
                  modifier = Modifier.align(Alignment.CenterVertically),
                )
                FilterChip(
                  selected = prefs.language == AppLanguage.SYSTEM,
                  onClick = { onLanguageSelected(AppLanguage.SYSTEM) },
                  label = { Text(strings.languageSystem) },
                  modifier = Modifier.testTag("lang_system_chip"),
                )
                FilterChip(
                  selected = prefs.language == AppLanguage.ARABIC,
                  onClick = { onLanguageSelected(AppLanguage.ARABIC) },
                  label = { Text(strings.languageArabic) },
                  modifier = Modifier.testTag("lang_arabic_chip"),
                )
                FilterChip(
                  selected = prefs.language == AppLanguage.ENGLISH,
                  onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                  label = { Text(strings.languageEnglish) },
                  modifier = Modifier.testTag("lang_english_chip"),
                )
              }
            }
          }

          // 2. Wallpaper & Effects Section (Phase 4)
          if (showCategory(SettingsCategory.WALLPAPER)) {
            val wp = prefs.wallpaper
            SettingsSectionCard(title = strings.wallpaperSection) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val wpTypes = listOf(
                  WallpaperType.GRADIENT to strings.wallpaperTypeGradient,
                  WallpaperType.SOLID_COLOR to strings.wallpaperTypeSolid,
                  WallpaperType.IMAGE to strings.wallpaperTypeImage,
                  WallpaperType.VIDEO to strings.wallpaperTypeVideo,
                  WallpaperType.SYSTEM_WALLPAPER to strings.wallpaperTypeSystem,
                )
                wpTypes.forEach { (type, label) ->
                  FilterChip(
                    selected = wp.type == type,
                    onClick = {
                      onUpdateWallpaper { it.copy(type = type) }
                      onUpdateGrid { it.copy(useSystemWallpaper = type == WallpaperType.SYSTEM_WALLPAPER) }
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("wp_type_${type.name.lowercase()}"),
                  )
                }
              }

              when (wp.type) {
                WallpaperType.SOLID_COLOR -> {
                  ColorSwatchRow(
                    title = strings.wallpaperSolidColorLabel,
                    swatches = WALLPAPER_SWATCHES,
                    selectedArgb = wp.solidColorArgb,
                    onSelect = { c -> onUpdateWallpaper { it.copy(solidColorArgb = c) } },
                  )
                }

                WallpaperType.GRADIENT -> {
                  ColorSwatchRow(
                    title = strings.wallpaperGradientStartLabel,
                    swatches = WALLPAPER_SWATCHES,
                    selectedArgb = wp.gradientStartArgb,
                    onSelect = { c -> onUpdateWallpaper { it.copy(gradientStartArgb = c) } },
                  )
                  ColorSwatchRow(
                    title = strings.wallpaperGradientEndLabel,
                    swatches = WALLPAPER_SWATCHES,
                    selectedArgb = wp.gradientEndArgb,
                    onSelect = { c -> onUpdateWallpaper { it.copy(gradientEndArgb = c) } },
                  )
                  Text(strings.wallpaperDirectionLabel, style = MaterialTheme.typography.titleMedium)
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                      GradientDirection.VERTICAL to strings.directionVertical,
                      GradientDirection.HORIZONTAL to strings.directionHorizontal,
                      GradientDirection.DIAGONAL to strings.directionDiagonal,
                    ).forEach { (dir, label) ->
                      FilterChip(
                        selected = wp.gradientDirection == dir,
                        onClick = { onUpdateWallpaper { it.copy(gradientDirection = dir) } },
                        label = { Text(label) },
                      )
                    }
                  }
                }

                WallpaperType.IMAGE -> {
                  FilledTonalButton(
                    onClick = {
                      wallpaperImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("pick_wallpaper_image_button"),
                  ) {
                    Icon(Icons.Rounded.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.pickWallpaperImage)
                  }
                }

                WallpaperType.VIDEO -> {
                  FilledTonalButton(
                    onClick = {
                      wallpaperVideoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                      )
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("pick_wallpaper_video_button"),
                  ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.pickWallpaperVideo)
                  }
                }

                WallpaperType.SYSTEM_WALLPAPER -> Unit
              }

              if (wp.type != WallpaperType.SYSTEM_WALLPAPER) {
                if (wp.type == WallpaperType.IMAGE || wp.type == WallpaperType.VIDEO) {
                  GridSliderRow(
                    label = strings.wallpaperBlurLabel,
                    value = wp.blurRadius,
                    range = 0..25,
                    onValueChange = { v -> onUpdateWallpaper { it.copy(blurRadius = v) } },
                  )
                }
                FloatSliderRow(
                  label = strings.wallpaperOpacityLabel,
                  value = wp.opacity,
                  range = 0.2f..1.0f,
                  onValueChange = { v -> onUpdateWallpaper { it.copy(opacity = v) } },
                )
              }

              FloatSliderRow(
                label = strings.wallpaperDimLabel,
                value = wp.dimAlpha,
                range = 0.0f..0.75f,
                onValueChange = { v -> onUpdateWallpaper { it.copy(dimAlpha = v) } },
              )
            }
          }

          // 3. Themes, Accent Colors & Saved Profiles (Phase 4)
          if (showCategory(SettingsCategory.THEMES)) {
            SettingsSectionCard(title = strings.themesSection) {
              Text(strings.themeModeLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                  ThemeMode.SYSTEM to strings.themeModeSystem,
                  ThemeMode.LIGHT to strings.themeModeLight,
                  ThemeMode.DARK to strings.themeModeDark,
                ).forEach { (mode, label) ->
                  FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { onThemeModeSelected(mode) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                  )
                }
              }

              ColorSwatchRow(
                title = strings.primaryColorLabel,
                swatches = ACCENT_SWATCHES,
                selectedArgb = prefs.primaryColorArgb,
                onSelect = onPrimaryColorSelected,
              )

              HorizontalDivider()

              Text(strings.savedThemesLabel, style = MaterialTheme.typography.titleMedium)

              val allProfiles = LauncherViewModel.BUILTIN_THEME_PRESETS + prefs.savedThemes
              allProfiles.forEach { profile ->
                val isBuiltIn = profile.id.startsWith("preset_")
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                          Brush.linearGradient(
                            listOf(
                              Color(profile.wallpaper.gradientStartArgb),
                              Color(profile.primaryColorArgb),
                            )
                          )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "${profile.homeColumns}×${profile.homeRows} · ${profile.iconShape.name.lowercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    FilledTonalButton(
                      onClick = { onApplyThemeProfile(profile) },
                      modifier = Modifier.testTag("apply_theme_${profile.id}"),
                    ) {
                      Text(strings.applyTheme)
                    }
                    if (!isBuiltIn) {
                      IconButton(onClick = { onDeleteThemeProfile(profile.id) }) {
                        Icon(
                          imageVector = Icons.Rounded.DeleteOutline,
                          contentDescription = strings.delete,
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                }
              }

              OutlinedButton(
                onClick = { showSaveThemeDialog = true },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("save_current_theme_button"),
              ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.saveCurrentTheme)
              }

              HorizontalDivider()

              Text(strings.backupRestoreSection, style = MaterialTheme.typography.titleMedium)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FilledTonalButton(
                  onClick = { exportSettingsLauncher.launch("tabdeck_backup.json") },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("export_settings_button"),
                ) {
                  Icon(Icons.Rounded.Download, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.exportSettingsFile, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                  onClick = {
                    importSettingsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("import_settings_button"),
                ) {
                  Icon(Icons.Rounded.Upload, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.importSettingsFile, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }

          // 4. Gestures Section (Phase 4)
          if (showCategory(SettingsCategory.GESTURES)) {
            val g = prefs.gestures
            SettingsSectionCard(title = strings.gesturesSection) {
              GestureSelectorRow(
                label = strings.gestureSwipeUp,
                selected = g.swipeUp,
                onSelect = { act -> onUpdateGestures { it.copy(swipeUp = act) } },
              )
              HorizontalDivider()
              GestureSelectorRow(
                label = strings.gestureSwipeDown,
                selected = g.swipeDown,
                onSelect = { act -> onUpdateGestures { it.copy(swipeDown = act) } },
              )
              HorizontalDivider()
              GestureSelectorRow(
                label = strings.gestureDoubleTap,
                selected = g.doubleTap,
                onSelect = { act -> onUpdateGestures { it.copy(doubleTap = act) } },
              )
            }
          }

          // 5. Icons & Fonts Section (Phase 2)
          if (showCategory(SettingsCategory.ICONS_FONTS)) {
            SettingsSectionCard(title = strings.iconsSection) {
              Text(strings.iconShapeLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val shapes = listOf(
                  IconShape.SQUIRCLE to strings.iconShapeSquircle,
                  IconShape.CIRCLE to strings.iconShapeCircle,
                  IconShape.ROUNDED_SQUARE to strings.iconShapeRounded,
                  IconShape.SQUARE to strings.iconShapeSquare,
                  IconShape.DEFAULT to strings.iconShapeDefault,
                )
                shapes.forEach { (shapeEnum, label) ->
                  FilterChip(
                    selected = prefs.iconShape == shapeEnum,
                    onClick = { onIconShapeSelected(shapeEnum) },
                    leadingIcon = {
                      Box(
                        modifier = Modifier
                          .size(16.dp)
                          .clip(shapeFor(shapeEnum))
                          .background(
                            if (prefs.iconShape == shapeEnum) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                          ),
                      )
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("icon_shape_${shapeEnum.name.lowercase()}"),
                  )
                }
              }

              HorizontalDivider()

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(strings.iconPackLabel, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onRefreshIconPacks) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null)
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = prefs.activeIconPackPackage == null,
                  onClick = { onIconPackSelected(null) },
                  label = { Text(strings.iconPackSystem) },
                  modifier = Modifier.testTag("icon_pack_default"),
                )
                state.installedIconPacks.forEach { pack ->
                  FilterChip(
                    selected = prefs.activeIconPackPackage == pack.packageName,
                    onClick = { onIconPackSelected(pack.packageName) },
                    label = { Text(pack.label) },
                  )
                }
              }
              if (state.installedIconPacks.isEmpty()) {
                Text(
                  text = strings.noIconPacksInstalled,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              HorizontalDivider()

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showCustomAppIconsDialog = true }
                  .padding(vertical = 8.dp)
                  .testTag("custom_app_icons_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(Icons.Rounded.Palette, contentDescription = null)
                  Column {
                    Text(strings.customAppIconsTitle, style = MaterialTheme.typography.bodyLarge)
                    Text(
                      text = strings.customAppIconsDesc,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = strings.customIconsCountFormat(prefs.customAppIcons.size),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }

            SettingsSectionCard(title = strings.fontsSection) {
              Text(strings.builtInFontsLabel, style = MaterialTheme.typography.titleMedium)
              val fontChoices = listOf(
                Triple(PresetFont.AUTO, strings.fontAuto, if (strings.isRtl) CairoFontFamily else PlusJakartaFontFamily),
                Triple(PresetFont.CAIRO, "Cairo", CairoFontFamily),
                Triple(PresetFont.TAJAWAL, "Tajawal", TajawalFontFamily),
                Triple(PresetFont.AMIRI, "Amiri", AmiriFontFamily),
                Triple(PresetFont.PLUS_JAKARTA, "Plus Jakarta Sans", PlusJakartaFontFamily),
                Triple(PresetFont.SPACE_GROTESK, "Space Grotesk", SpaceGroteskFontFamily),
                Triple(PresetFont.JETBRAINS_MONO, "JetBrains Mono", JetBrainsMonoFontFamily),
                Triple(PresetFont.SYSTEM_DEFAULT, strings.fontSystem, FontFamily.Default),
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                fontChoices.forEach { (preset, label, previewFamily) ->
                  val selected = prefs.selectedFont == preset
                  FilterChip(
                    selected = selected,
                    onClick = { onPresetFontSelected(preset) },
                    leadingIcon = if (selected) {
                      { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text(text = label, fontFamily = previewFamily) },
                    modifier = Modifier.testTag("font_chip_${preset.name.lowercase()}"),
                  )
                }
              }

              HorizontalDivider()

              FilledTonalButton(
                onClick = {
                  fontFileLauncher.launch(
                    arrayOf(
                      "font/ttf",
                      "font/otf",
                      "application/x-font-ttf",
                      "application/x-font-otf",
                      "application/octet-stream",
                      "*/*",
                    )
                  )
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("import_font_button"),
              ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.importFontFile)
              }

              if (prefs.importedFonts.isNotEmpty()) {
                Text(strings.importedFontsLabel, style = MaterialTheme.typography.titleSmall)
                prefs.importedFonts.forEach { customFont ->
                  val isSelected = prefs.selectedFont == PresetFont.CUSTOM_FILE &&
                    prefs.activeCustomFontId == customFont.id
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .border(
                        width = 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(12.dp),
                      )
                      .clickable { onSelectCustomFont(customFont.id) }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.FontDownload,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = customFont.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    IconButton(onClick = { onDeleteImportedFont(customFont) }) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deleteFont,
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }

          // 6. Grid & Layout Section (Phase 1)
          if (showCategory(SettingsCategory.GRID)) {
            SettingsSectionCard(title = strings.gridSection) {
              GridSliderRow(
                label = strings.homeColumnsLabel,
                value = grid.homeColumns,
                range = 4..10,
                onValueChange = { v -> onUpdateGrid { it.copy(homeColumns = v) } },
              )
              GridSliderRow(
                label = strings.homeRowsLabel,
                value = grid.homeRows,
                range = 3..8,
                onValueChange = { v -> onUpdateGrid { it.copy(homeRows = v) } },
              )
              GridSliderRow(
                label = strings.drawerColumnsLabel,
                value = grid.drawerColumns,
                range = 4..10,
                onValueChange = { v -> onUpdateGrid { it.copy(drawerColumns = v) } },
              )
              GridSliderRow(
                label = strings.iconSizeLabel,
                value = grid.iconSizeDp,
                range = 36..84,
                suffix = "dp",
                onValueChange = { v -> onUpdateGrid { it.copy(iconSizeDp = v) } },
              )
              GridSliderRow(
                label = strings.textSizeLabel,
                value = grid.labelSizeSp,
                range = 10..18,
                suffix = "sp",
                onValueChange = { v -> onUpdateGrid { it.copy(labelSizeSp = v) } },
              )
              HorizontalDivider()
              SettingsSwitchRow(
                title = strings.hideHomeLabels,
                checked = grid.hideHomeLabels,
                onCheckedChange = { c -> onUpdateGrid { it.copy(hideHomeLabels = c) } },
                testTag = "switch_hide_home_labels",
              )
              SettingsSwitchRow(
                title = strings.hideDrawerLabels,
                checked = grid.hideDrawerLabels,
                onCheckedChange = { c -> onUpdateGrid { it.copy(hideDrawerLabels = c) } },
                testTag = "switch_hide_drawer_labels",
              )
            }
          }

          // 7. Apps, Folders & System Reset
          if (showCategory(SettingsCategory.SYSTEM)) {
            SettingsSectionCard(title = strings.appsAndFoldersSection) {
              Text(strings.sortTitle, style = MaterialTheme.typography.titleMedium)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = prefs.sortOrder == AppSortOrder.NAME_ASC,
                  onClick = { onSortOrderSelected(AppSortOrder.NAME_ASC) },
                  label = { Text(strings.sortNameAsc) },
                )
                FilterChip(
                  selected = prefs.sortOrder == AppSortOrder.NAME_DESC,
                  onClick = { onSortOrderSelected(AppSortOrder.NAME_DESC) },
                  label = { Text(strings.sortNameDesc) },
                )
                FilterChip(
                  selected = prefs.sortOrder == AppSortOrder.RECENTLY_UPDATED,
                  onClick = { onSortOrderSelected(AppSortOrder.RECENTLY_UPDATED) },
                  label = { Text(strings.sortRecent) },
                )
                FilterChip(
                  selected = prefs.sortOrder == AppSortOrder.MOST_USED,
                  onClick = { onSortOrderSelected(AppSortOrder.MOST_USED) },
                  label = { Text(strings.sortMostUsed) },
                )
              }

              HorizontalDivider()

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showHiddenAppsDialog = true }
                  .padding(vertical = 8.dp)
                  .testTag("manage_hidden_apps_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
                  Text(strings.manageHiddenApps, style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                  text = strings.hiddenCountFormat(state.hiddenAppsList.size),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }

            SettingsSectionCard(title = strings.systemSection) {
              OutlinedButton(
                onClick = onOpenDefaultLauncherSettings,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("set_default_launcher_button"),
              ) {
                Icon(Icons.Rounded.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.setDefaultLauncher)
              }
              Text(
                text = strings.setDefaultLauncherDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Spacer(modifier = Modifier.height(4.dp))

              Button(
                onClick = { showResetConfirmDialog = true },
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("reset_all_settings_button"),
              ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.resetAllSettings)
              }
            }
          }

          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }

  if (showSaveThemeDialog) {
    var themeName by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showSaveThemeDialog = false },
      title = { Text(strings.saveCurrentTheme) },
      text = {
        OutlinedTextField(
          value = themeName,
          onValueChange = { themeName = it },
          singleLine = true,
          placeholder = { Text(strings.themeNameHint) },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveThemeProfile(themeName)
            showSaveThemeDialog = false
          },
          modifier = Modifier.testTag("confirm_save_theme_button"),
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveThemeDialog = false }) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showCustomAppIconsDialog) {
    var appFilter by remember { mutableStateOf("") }
    val filteredApps = remember(state.allApps, appFilter) {
      val q = appFilter.trim()
      if (q.isEmpty()) state.allApps
      else state.allApps.filter { it.label.contains(q, ignoreCase = true) }
    }
    AlertDialog(
      onDismissRequest = { showCustomAppIconsDialog = false },
      title = { Text(strings.customAppIconsTitle) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = appFilter,
            onValueChange = { appFilter = it },
            singleLine = true,
            placeholder = { Text(strings.searchAppsHint) },
            modifier = Modifier.fillMaxWidth(),
          )
          LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
            items(filteredApps, key = { it.componentKey }) { app ->
              val hasCustom = app.componentKey in prefs.customAppIcons
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    showCustomAppIconsDialog = false
                    onOpenCustomIconForApp(app)
                  }
                  .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CachedAppIcon(
                  componentKey = app.componentKey,
                  contentDescription = null,
                  getCached = getCachedIcon,
                  loadIcon = loadIcon,
                  size = 40.dp,
                )
                Text(
                  text = app.label,
                  style = MaterialTheme.typography.bodyLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                if (hasCustom) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCustomAppIconsDialog = false }) {
          Text(strings.done)
        }
      },
    )
  }

  if (showHiddenAppsDialog) {
    AlertDialog(
      onDismissRequest = { showHiddenAppsDialog = false },
      title = { Text(strings.manageHiddenApps) },
      text = {
        if (state.hiddenAppsList.isEmpty()) {
          Text(strings.noHiddenApps)
        } else {
          LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
            items(state.hiddenAppsList, key = { it.componentKey }) { app ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  CachedAppIcon(
                    componentKey = app.componentKey,
                    contentDescription = null,
                    getCached = getCachedIcon,
                    loadIcon = loadIcon,
                    size = 36.dp,
                  )
                  Text(app.label, style = MaterialTheme.typography.bodyLarge)
                }
                IconButton(onClick = { onUnhideApp(app.componentKey) }) {
                  Icon(Icons.Rounded.Visibility, contentDescription = strings.unhideApp)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showHiddenAppsDialog = false }) {
          Text(strings.done)
        }
      },
    )
  }

  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      title = { Text(strings.resetConfirmTitle) },
      text = { Text(strings.resetConfirmMessage) },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirmDialog = false
            onResetAllSettings()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_reset_button"),
        ) {
          Text(strings.resetConfirmAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirmDialog = false }) {
          Text(strings.cancel)
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 3.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      content()
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String? = null,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      if (subtitle != null) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
  title: String,
  swatches: List<Long>,
  selectedArgb: Long,
  onSelect: (Long) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      swatches.forEach { argb ->
        val selected = selectedArgb == argb
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(
              width = if (selected) 3.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
              shape = CircleShape,
            )
            .clickable { onSelect(argb) },
        )
      }
    }
  }
}

@Composable
private fun FloatSliderRow(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.bodyLarge)
      Text(
        text = "${(value * 100f).roundToInt()}%",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value.coerceIn(range),
      onValueChange = onValueChange,
      valueRange = range,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GestureSelectorRow(
  label: String,
  selected: GestureAction,
  onSelect: (GestureAction) -> Unit,
) {
  val strings = LocalLauncherStrings.current
  val actions = listOf(
    GestureAction.OPEN_DRAWER to strings.gestureActionDrawer,
    GestureAction.OPEN_SETTINGS to strings.gestureActionSettings,
    GestureAction.LOCK_SCREEN to strings.gestureActionLock,
    GestureAction.TOGGLE_EDIT_MODE to strings.gestureActionEditMode,
    GestureAction.OPEN_WIDGET_PICKER to strings.gestureActionWidgets,
    GestureAction.NONE to strings.gestureActionNone,
  )

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(20.dp))
      Text(label, style = MaterialTheme.typography.titleMedium)
    }
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      actions.forEach { (action, actionLabel) ->
        FilterChip(
          selected = selected == action,
          onClick = { onSelect(action) },
          label = { Text(actionLabel) },
        )
      }
    }
  }
}
