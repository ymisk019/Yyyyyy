package com.example.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LauncherWidgetHostManager
import com.example.i18n.LocalLauncherStrings
import com.example.model.AppInfo
import com.example.model.GestureAction
import com.example.model.GridSettings
import com.example.model.HomeItem
import com.example.model.LauncherFolder
import com.example.model.PresetFont
import com.example.ui.components.CachedAppIcon
import com.example.ui.components.FolderPreviewIcon
import com.example.ui.components.LauncherIconTile
import com.example.ui.components.LocalIconShape
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.shapeFor
import com.example.ui.theme.SlateSurfaceTranslucent
import com.example.ui.widgets.AndroidAppWidgetCard
import com.example.ui.widgets.ClockWidgetView
import com.example.ui.widgets.ResizeItemDialog
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  state: LauncherUiState,
  widgetHostManager: LauncherWidgetHostManager,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  loadWallpaperBitmap: suspend (String, Int) -> ImageBitmap?,
  getWallpaperVideoFile: (String) -> File?,
  resolveFontFamily: (PresetFont, String?, Boolean) -> FontFamily,
  onPageChanged: (Int) -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onOpenFolder: (String) -> Unit,
  onOpenDrawer: () -> Unit,
  onOpenSettings: () -> Unit,
  onExecuteGesture: (GestureAction) -> Unit,
  onSetEditMode: (Boolean) -> Unit,
  onAddPage: () -> Unit,
  onRemovePage: (Int) -> Unit,
  onOpenWidgetPicker: () -> Unit,
  onAddClockWidget: () -> Unit,
  onOpenClockEditor: (String) -> Unit,
  onConfigureWidget: (Int) -> Unit,
  onResizeItem: (String, Int, Int) -> Boolean,
  onStartMovingItem: (String?) -> Unit,
  onMoveItemToCell: (String, Int, Int, Int) -> Unit,
  onMoveItemToPage: (String, Int) -> Unit,
  onRemoveHomeItem: (String) -> Unit,
  onDropDrawerAppAt: (Int, Int, Int) -> Unit,
  onCancelDrawerDrag: () -> Unit,
  onRemoveFromDock: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onChangeAppIcon: (AppInfo) -> Unit,
  onUpdateGrid: ((GridSettings) -> GridSettings) -> Unit,
) {
  val strings = LocalLauncherStrings.current
  val prefs = state.preferences
  val grid = prefs.grid
  val gestures = prefs.gestures
  val scope = rememberCoroutineScope()

  val pagerState = rememberPagerState(
    initialPage = state.currentPage,
    pageCount = { prefs.pageCount.coerceAtLeast(1) },
  )

  LaunchedEffect(state.currentPage) {
    if (pagerState.currentPage != state.currentPage && state.currentPage < prefs.pageCount) {
      pagerState.animateScrollToPage(state.currentPage)
    }
  }

  LaunchedEffect(pagerState.currentPage) {
    onPageChanged(pagerState.currentPage)
  }

  var showGridSheet by remember { mutableStateOf(false) }
  var selectedItemForOptions by remember { mutableStateOf<HomeItem?>(null) }
  var resizingItem by remember { mutableStateOf<HomeItem?>(null) }
  var selectedDockKeyForOptions by remember { mutableStateOf<String?>(null) }
  var verticalDragAccum by remember { mutableFloatStateOf(0f) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(state.isEditMode, state.draggingAppFromDrawer, gestures) {
        detectVerticalDragGestures(
          onDragStart = { verticalDragAccum = 0f },
          onVerticalDrag = { _, dragAmount ->
            verticalDragAccum += dragAmount
          },
          onDragEnd = {
            if (!state.isEditMode && state.draggingAppFromDrawer == null) {
              if (verticalDragAccum < -110f) {
                onExecuteGesture(gestures.swipeUp)
              } else if (verticalDragAccum > 110f) {
                onExecuteGesture(gestures.swipeDown)
              }
            }
            verticalDragAccum = 0f
          },
        )
      },
  ) {
    WallpaperBackdrop(
      wallpaper = prefs.wallpaper,
      loadWallpaperBitmap = loadWallpaperBitmap,
      getVideoFile = getWallpaperVideoFile,
    )
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      if (state.draggingAppFromDrawer != null) {
        PlacementBanner(
          text = "${strings.dropHerePrompt}: ${state.draggingAppFromDrawer.label}",
          onCancel = onCancelDrawerDrag,
        )
        Spacer(modifier = Modifier.height(8.dp))
      } else if (state.movingHomeItemId != null) {
        PlacementBanner(
          text = strings.tapCellToMove,
          onCancel = { onStartMovingItem(null) },
        )
        Spacer(modifier = Modifier.height(8.dp))
      } else if (state.isEditMode) {
        EditModeToolbar(
          currentPage = pagerState.currentPage,
          pageCount = prefs.pageCount,
          onAddPage = onAddPage,
          onRemovePage = { onRemovePage(pagerState.currentPage) },
          onAddWidget = onOpenWidgetPicker,
          onAddClock = onAddClockWidget,
          onOpenGrid = { showGridSheet = true },
          onOpenDrawer = onOpenDrawer,
          onDone = { onSetEditMode(false) },
        )
        Spacer(modifier = Modifier.height(8.dp))
      }

      // Multi-page horizontal swipe grid
      HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .pointerInput(state.isEditMode, state.draggingAppFromDrawer, gestures) {
            detectTapGestures(
              onDoubleTap = {
                if (!state.isEditMode && state.draggingAppFromDrawer == null) {
                  onExecuteGesture(gestures.doubleTap)
                }
              },
              onLongPress = {
                if (!state.isEditMode) onSetEditMode(true)
              },
            )
          },
      ) { pageIndex ->
        val pageItems = remember(prefs.homeItems, pageIndex) {
          prefs.homeItems.filter { it.page == pageIndex }
        }
        val folderById = remember(prefs.folders) {
          prefs.folders.associateBy { it.id }
        }

        HomePageGrid(
          pageIndex = pageIndex,
          rows = grid.homeRows,
          cols = grid.homeColumns,
          grid = grid,
          items = pageItems,
          appByKey = state.appByKey,
          folderById = folderById,
          widgetHostManager = widgetHostManager,
          isArabic = strings.isRtl,
          getCachedIcon = getCachedIcon,
          loadIcon = loadIcon,
          resolveFontFamily = resolveFontFamily,
          isEditMode = state.isEditMode,
          isPlacementActive = state.draggingAppFromDrawer != null || state.movingHomeItemId != null,
          movingItemId = state.movingHomeItemId,
          onEmptyCellClick = { row, col ->
            when {
              state.draggingAppFromDrawer != null -> onDropDrawerAppAt(pageIndex, row, col)
              state.movingHomeItemId != null -> onMoveItemToCell(state.movingHomeItemId, pageIndex, row, col)
            }
          },
          onEmptyDoubleTap = {
            if (!state.isEditMode && state.draggingAppFromDrawer == null) {
              onExecuteGesture(gestures.doubleTap)
            }
          },
          onEmptyCellLongClick = {
            if (!state.isEditMode) onSetEditMode(true)
          },
          onItemClick = { item ->
            when {
              state.draggingAppFromDrawer != null -> {}
              state.movingHomeItemId != null -> {
                onMoveItemToCell(state.movingHomeItemId, pageIndex, item.row, item.col)
              }
              state.isEditMode -> {
                selectedItemForOptions = item
              }
              else -> {
                when (item) {
                  is HomeItem.AppShortcut -> state.appByKey[item.componentKey]?.let(onLaunchApp)
                  is HomeItem.FolderShortcut -> onOpenFolder(item.folderId)
                  is HomeItem.ClockWidgetItem -> Unit
                  is HomeItem.AppWidgetItem -> Unit
                }
              }
            }
          },
          onItemLongClick = { item ->
            if (!state.isEditMode) {
              onSetEditMode(true)
            } else {
              selectedItemForOptions = item
            }
          },
          onRemoveItem = { item -> onRemoveHomeItem(item.id) },
        )
      }

      // Page indicator dots
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(prefs.pageCount) { index ->
          val active = index == pagerState.currentPage
          Box(
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .size(width = if (active) 20.dp else 8.dp, height = 8.dp)
              .clip(CircleShape)
              .background(
                if (active) MaterialTheme.colorScheme.primary
                else Color.White.copy(alpha = 0.35f)
              )
              .clickable {
                scope.launch { pagerState.animateScrollToPage(index) }
              },
          )
        }
      }

      // Persistent tablet dock
      TabletDockBar(
        dockKeys = prefs.dockAppKeys,
        appByKey = state.appByKey,
        iconSizeDp = (grid.iconSizeDp - 4).coerceIn(38, 60),
        isEditMode = state.isEditMode,
        getCachedIcon = getCachedIcon,
        loadIcon = loadIcon,
        onOpenDrawer = onOpenDrawer,
        onOpenSettings = onOpenSettings,
        onLaunchApp = onLaunchApp,
        onDockAppLongClick = { key -> selectedDockKeyForOptions = key },
        onRemoveFromDock = onRemoveFromDock,
      )
    }
  }

  // Edit-mode item options dialog
  val activeOptionItem = selectedItemForOptions
  if (activeOptionItem != null) {
    val itemTitle = when (activeOptionItem) {
      is HomeItem.AppShortcut -> state.appByKey[activeOptionItem.componentKey]?.label ?: strings.appInfo
      is HomeItem.FolderShortcut ->
        prefs.folders.find { it.id == activeOptionItem.folderId }?.name ?: strings.foldersSection
      is HomeItem.ClockWidgetItem -> strings.clockWidgetTitle
      is HomeItem.AppWidgetItem ->
        widgetHostManager.getAppWidgetInfo(activeOptionItem.appWidgetId)?.loadLabel(
          androidx.compose.ui.platform.LocalContext.current.packageManager
        ) ?: strings.addWidget
    }
    AlertDialog(
      onDismissRequest = { selectedItemForOptions = null },
      title = { Text(itemTitle) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if (activeOptionItem is HomeItem.ClockWidgetItem) {
            DialogMenuOption(
              icon = Icons.Rounded.Tune,
              label = strings.customizeClock,
              onClick = {
                selectedItemForOptions = null
                onOpenClockEditor(activeOptionItem.id)
              },
            )
          }
          if (activeOptionItem is HomeItem.AppWidgetItem) {
            val info = widgetHostManager.getAppWidgetInfo(activeOptionItem.appWidgetId)
            if (info?.configure != null) {
              DialogMenuOption(
                icon = Icons.Rounded.Tune,
                label = strings.configureWidget,
                onClick = {
                  selectedItemForOptions = null
                  onConfigureWidget(activeOptionItem.appWidgetId)
                },
              )
            }
          }
          if (activeOptionItem is HomeItem.ClockWidgetItem || activeOptionItem is HomeItem.AppWidgetItem) {
            DialogMenuOption(
              icon = Icons.Rounded.AspectRatio,
              label = strings.resizeItemTitle,
              onClick = {
                selectedItemForOptions = null
                resizingItem = activeOptionItem
              },
            )
          }
          DialogMenuOption(
            icon = Icons.Rounded.OpenWith,
            label = strings.moveItemPrompt,
            onClick = {
              selectedItemForOptions = null
              onStartMovingItem(activeOptionItem.id)
            },
          )
          if (activeOptionItem.page < prefs.pageCount - 1) {
            DialogMenuOption(
              icon = Icons.Rounded.Add,
              label = strings.moveToNextPage,
              onClick = {
                selectedItemForOptions = null
                onMoveItemToPage(activeOptionItem.id, activeOptionItem.page + 1)
              },
            )
          }
          if (activeOptionItem.page > 0) {
            DialogMenuOption(
              icon = Icons.Rounded.Remove,
              label = strings.moveToPrevPage,
              onClick = {
                selectedItemForOptions = null
                onMoveItemToPage(activeOptionItem.id, activeOptionItem.page - 1)
              },
            )
          }
          if (activeOptionItem is HomeItem.AppShortcut) {
            state.appByKey[activeOptionItem.componentKey]?.let { app ->
              DialogMenuOption(
                icon = Icons.Rounded.Palette,
                label = strings.changeAppIcon,
                onClick = {
                  selectedItemForOptions = null
                  onChangeAppIcon(app)
                },
              )
              DialogMenuOption(
                icon = Icons.Rounded.Info,
                label = strings.appInfo,
                onClick = {
                  selectedItemForOptions = null
                  onOpenAppInfo(app.packageName)
                },
              )
            }
          }
          DialogMenuOption(
            icon = Icons.Rounded.DeleteOutline,
            label = strings.removeFromHome,
            tint = MaterialTheme.colorScheme.error,
            onClick = {
              selectedItemForOptions = null
              onRemoveHomeItem(activeOptionItem.id)
            },
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedItemForOptions = null }) {
          Text(strings.cancel)
        }
      },
    )
  }

  val itemToResize = resizingItem
  if (itemToResize != null) {
    ResizeItemDialog(
      item = itemToResize,
      maxCols = grid.homeColumns,
      maxRows = grid.homeRows,
      onResize = { newCols, newRows ->
        onResizeItem(itemToResize.id, newCols, newRows)
      },
      onDismiss = { resizingItem = null },
    )
  }

  // Dock item options
  val dockKey = selectedDockKeyForOptions
  if (dockKey != null) {
    val app = state.appByKey[dockKey]
    AlertDialog(
      onDismissRequest = { selectedDockKeyForOptions = null },
      title = { Text(app?.label ?: dockKey) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if (app != null) {
            DialogMenuOption(
              icon = Icons.Rounded.Palette,
              label = strings.changeAppIcon,
              onClick = {
                selectedDockKeyForOptions = null
                onChangeAppIcon(app)
              },
            )
            DialogMenuOption(
              icon = Icons.Rounded.Info,
              label = strings.appInfo,
              onClick = {
                selectedDockKeyForOptions = null
                onOpenAppInfo(app.packageName)
              },
            )
          }
          DialogMenuOption(
            icon = Icons.Rounded.DeleteOutline,
            label = strings.removeFromDock,
            tint = MaterialTheme.colorScheme.error,
            onClick = {
              selectedDockKeyForOptions = null
              onRemoveFromDock(dockKey)
            },
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedDockKeyForOptions = null }) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showGridSheet) {
    ModalBottomSheet(onDismissRequest = { showGridSheet = false }) {
      QuickGridControls(
        grid = grid,
        onUpdateGrid = onUpdateGrid,
        onClose = { showGridSheet = false },
      )
    }
  }
}

@Composable
private fun PlacementBanner(
  text: String,
  onCancel: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.weight(1f),
      )
      TextButton(onClick = onCancel) {
        Text(strings.cancel)
      }
    }
  }
}

@Composable
private fun EditModeToolbar(
  currentPage: Int,
  pageCount: Int,
  onAddPage: () -> Unit,
  onRemovePage: () -> Unit,
  onAddWidget: () -> Unit,
  onAddClock: () -> Unit,
  onOpenGrid: () -> Unit,
  onOpenDrawer: () -> Unit,
  onDone: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = SlateSurfaceTranslucent,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
  ) {
    Row(
      modifier = Modifier
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = strings.pageIndicatorFormat(currentPage + 1, pageCount),
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 6.dp),
      )

      FilledTonalButton(
        onClick = onAddWidget,
        modifier = Modifier.testTag("edit_add_widget_button"),
      ) {
        Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.addWidget)
      }

      FilledTonalButton(
        onClick = onAddClock,
        modifier = Modifier.testTag("edit_add_clock_button"),
      ) {
        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.addClockWidget)
      }

      FilledTonalButton(
        onClick = onAddPage,
        modifier = Modifier.testTag("edit_add_page_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.addPage)
      }

      if (pageCount > 1) {
        FilledTonalButton(
          onClick = onRemovePage,
          modifier = Modifier.testTag("edit_remove_page_button"),
        ) {
          Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.removePage)
        }
      }

      FilledTonalButton(
        onClick = onOpenGrid,
        modifier = Modifier.testTag("edit_grid_button"),
      ) {
        Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.gridQuickSettings)
      }

      FilledTonalButton(
        onClick = onOpenDrawer,
        modifier = Modifier.testTag("edit_open_drawer_button"),
      ) {
        Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.openDrawer)
      }

      FilledTonalButton(
        onClick = onDone,
        modifier = Modifier.testTag("edit_done_button"),
      ) {
        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.done)
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomePageGrid(
  pageIndex: Int,
  rows: Int,
  cols: Int,
  grid: GridSettings,
  items: List<HomeItem>,
  appByKey: Map<String, AppInfo>,
  folderById: Map<String, LauncherFolder>,
  widgetHostManager: LauncherWidgetHostManager,
  isArabic: Boolean,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  resolveFontFamily: (PresetFont, String?, Boolean) -> FontFamily,
  isEditMode: Boolean,
  isPlacementActive: Boolean,
  movingItemId: String?,
  onEmptyCellClick: (Int, Int) -> Unit,
  onEmptyDoubleTap: () -> Unit,
  onEmptyCellLongClick: () -> Unit,
  onItemClick: (HomeItem) -> Unit,
  onItemLongClick: (HomeItem) -> Unit,
  onRemoveItem: (HomeItem) -> Unit,
) {
  val strings = LocalLauncherStrings.current

  if (items.isEmpty() && !isEditMode && !isPlacementActive) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectTapGestures(
            onDoubleTap = { onEmptyDoubleTap() },
            onLongPress = { onEmptyCellLongClick() },
          )
        },
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = strings.emptyHomeHint,
          style = MaterialTheme.typography.titleLarge,
          color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.emptyHomeSubHint,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.55f),
          textAlign = TextAlign.Center,
        )
      }
    }
    return
  }

  val gap = 8.dp
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val cellW = ((maxWidth - gap * (cols - 1)) / cols).coerceAtLeast(32.dp)
    val cellH = ((maxHeight - gap * (rows - 1)) / rows).coerceAtLeast(32.dp)

    // Layer 1: Underlying grid cells (interactive in Edit Mode / Placement Mode, double-tap/long-press in Normal Mode)
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val x = (cellW + gap) * c
        val y = (cellH + gap) * r
        val cellShape = RoundedCornerShape(16.dp)
        val occupied = items.any {
          r in it.row until (it.row + it.rowSpan) && c in it.col until (it.col + it.colSpan)
        }
        val cellModifier = if (isEditMode || isPlacementActive) {
          Modifier
            .background(
              if (!occupied && isPlacementActive)
                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
              else Color.White.copy(alpha = 0.04f)
            )
            .border(
              width = 1.dp,
              color = if (!occupied && isPlacementActive)
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
              else Color.White.copy(alpha = 0.14f),
              shape = cellShape,
            )
            .combinedClickable(
              onClick = { if (!occupied) onEmptyCellClick(r, c) },
              onLongClick = onEmptyCellLongClick,
            )
        } else {
          Modifier.pointerInput(Unit) {
            detectTapGestures(
              onDoubleTap = { onEmptyDoubleTap() },
              onLongPress = { onEmptyCellLongClick() },
            )
          }
        }
        Box(
          modifier = Modifier
            .offset(x = x, y = y)
            .size(width = cellW, height = cellH)
            .clip(cellShape)
            .then(cellModifier)
            .testTag("home_cell_${pageIndex}_${r}_${c}"),
        )
      }
    }

    // Layer 2: Spanned Home items (Apps, Folders, Clock Widgets, Android AppWidgets)
    items.forEach { item ->
      val spanC = item.colSpan.coerceIn(1, cols - item.col)
      val spanR = item.rowSpan.coerceIn(1, rows - item.row)
      val itemW = cellW * spanC + gap * (spanC - 1)
      val itemH = cellH * spanR + gap * (spanR - 1)
      val x = (cellW + gap) * item.col
      val y = (cellH + gap) * item.row
      val isMovingThis = movingItemId == item.id

      Box(
        modifier = Modifier
          .offset(x = x, y = y)
          .size(width = itemW, height = itemH)
          .then(
            if (isMovingThis) {
              Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
            } else {
              Modifier
            }
          ),
        contentAlignment = Alignment.Center,
      ) {
        when (item) {
          is HomeItem.AppShortcut -> {
            val app = appByKey[item.componentKey]
            val label = app?.label ?: item.componentKey.substringAfterLast('.')
            LauncherIconTile(
              label = label,
              iconSizeDp = grid.iconSizeDp,
              labelSizeSp = grid.labelSizeSp,
              hideLabel = grid.hideHomeLabels,
              isEditMode = isEditMode,
              isSelectedForMove = isMovingThis,
              onClick = { onItemClick(item) },
              onLongClick = { onItemLongClick(item) },
              onRemoveClick = { onRemoveItem(item) },
            ) { size ->
              CachedAppIcon(
                componentKey = item.componentKey,
                contentDescription = label,
                getCached = getCachedIcon,
                loadIcon = loadIcon,
                size = size,
              )
            }
          }

          is HomeItem.FolderShortcut -> {
            val folder = folderById[item.folderId]
            if (folder != null) {
              LauncherIconTile(
                label = folder.name,
                iconSizeDp = grid.iconSizeDp,
                labelSizeSp = grid.labelSizeSp,
                hideLabel = grid.hideHomeLabels,
                isEditMode = isEditMode,
                isSelectedForMove = isMovingThis,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                onRemoveClick = { onRemoveItem(item) },
              ) { size ->
                FolderPreviewIcon(
                  folder = folder,
                  getCached = getCachedIcon,
                  loadIcon = loadIcon,
                  size = size,
                )
              }
            }
          }

          is HomeItem.ClockWidgetItem -> {
            val clockFont = remember(item.fontPreset, item.customFontId, isArabic) {
              resolveFontFamily(item.fontPreset, item.customFontId, isArabic)
            }
            Box(modifier = Modifier.fillMaxSize()) {
              ClockWidgetView(
                clock = item,
                fontFamily = clockFont,
                isEditMode = isEditMode,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
              )
              if (isEditMode) {
                IconButton(
                  onClick = { onRemoveItem(item) },
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.removeFromHome,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }

          is HomeItem.AppWidgetItem -> {
            Box(modifier = Modifier.fillMaxSize()) {
              AndroidAppWidgetCard(
                item = item,
                widgetHostManager = widgetHostManager,
                isEditMode = isEditMode,
                onEditClick = { onItemClick(item) },
              )
              if (isEditMode) {
                IconButton(
                  onClick = { onRemoveItem(item) },
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.removeFromHome,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabletDockBar(
  dockKeys: List<String>,
  appByKey: Map<String, AppInfo>,
  iconSizeDp: Int,
  isEditMode: Boolean,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  onOpenDrawer: () -> Unit,
  onOpenSettings: () -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onDockAppLongClick: (String) -> Unit,
  onRemoveFromDock: (String) -> Unit,
) {
  val strings = LocalLauncherStrings.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = SlateSurfaceTranslucent,
      modifier = Modifier
        .widthIn(max = 780.dp)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onOpenDrawer,
          modifier = Modifier
            .size(iconSizeDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
            .testTag("dock_drawer_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = strings.openDrawer,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size((iconSizeDp * 0.56f).dp),
          )
        }

        dockKeys.forEach { key ->
          val app = appByKey[key]
          if (app != null) {
            val dockIconShape = shapeFor(LocalIconShape.current)
            Box(contentAlignment = Alignment.TopEnd) {
              Box(
                modifier = Modifier
                  .size(iconSizeDp.dp)
                  .clip(dockIconShape)
                  .combinedClickable(
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onDockAppLongClick(key) },
                  ),
              ) {
                CachedAppIcon(
                  componentKey = key,
                  contentDescription = app.label,
                  getCached = getCachedIcon,
                  loadIcon = loadIcon,
                  size = iconSizeDp.dp,
                )
              }
              if (isEditMode) {
                IconButton(
                  onClick = { onRemoveFromDock(key) },
                  modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.removeFromDock,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(12.dp),
                  )
                }
              }
            }
          }
        }

        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier
            .size(iconSizeDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .testTag("dock_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = strings.settingsTitle,
            tint = Color.White,
            modifier = Modifier.size((iconSizeDp * 0.52f).dp),
          )
        }
      }
    }
  }
}

@Composable
private fun QuickGridControls(
  grid: GridSettings,
  onUpdateGrid: ((GridSettings) -> GridSettings) -> Unit,
  onClose: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 12.dp)
      .navigationBarsPadding(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.gridSection, style = MaterialTheme.typography.titleLarge)
      TextButton(onClick = onClose) { Text(strings.done) }
    }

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

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.hideHomeLabels, style = MaterialTheme.typography.bodyLarge)
      Switch(
        checked = grid.hideHomeLabels,
        onCheckedChange = { checked -> onUpdateGrid { it.copy(hideHomeLabels = checked) } },
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
fun GridSliderRow(
  label: String,
  value: Int,
  range: IntRange,
  suffix: String = "",
  onValueChange: (Int) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.bodyLarge)
      Text(
        text = "$value$suffix",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value.toFloat(),
      onValueChange = { onValueChange(it.roundToInt().coerceIn(range)) },
      valueRange = range.first.toFloat()..range.last.toFloat(),
      steps = (range.last - range.first - 1).coerceAtLeast(0),
    )
  }
}

@Composable
private fun DialogMenuOption(
  icon: ImageVector,
  label: String,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, contentDescription = null, tint = tint)
    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
  }
}
